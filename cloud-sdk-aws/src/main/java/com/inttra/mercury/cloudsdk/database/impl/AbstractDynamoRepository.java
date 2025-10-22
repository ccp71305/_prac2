package com.inttra.mercury.cloudsdk.database.impl;

import com.inttra.mercury.cloudsdk.database.api.DatabaseRepository;
import com.inttra.mercury.cloudsdk.database.api.id.CompositeKey;
import com.inttra.mercury.cloudsdk.database.api.id.DefaultCompositeKey;
import com.inttra.mercury.cloudsdk.database.api.id.DefaultPartitionKey;
import com.inttra.mercury.cloudsdk.database.api.id.EntityId;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Abstract base for DynamoDB repositories.
 *
 * @param <T>  entity type
 * @param <ID> entity id type
 * @since 1.0
 */
@Slf4j
public abstract class AbstractDynamoRepository<T, ID extends EntityId> implements DatabaseRepository<T, ID> {
    protected final DynamoDbClient dynamoDbClient;
    protected final String tableName;
    protected final TableSchema<T> schema;
    
    protected AbstractDynamoRepository(DynamoDbClient dynamoDbClient,
                                       String tableName,
                                       TableSchema<T> schema) {
        if (dynamoDbClient == null) {
            throw new IllegalArgumentException("dynamoDbClient cannot be null");
        }
        if (tableName == null) {
            throw new IllegalArgumentException("tableName cannot be null");
        }
        if (schema == null) {
            throw new IllegalArgumentException("schema cannot be null");
        }
        this.dynamoDbClient = dynamoDbClient;
        this.tableName = tableName;
        this.schema = schema;
    }
    
    /**
     * Builds a key map for the given entity identifier.
     * <p>
     * This method constructs a map of attribute names and values representing the partition key
     * and, if applicable, the sort key for the provided {@link EntityId}.
     * </p>
     * <p>
     * If the entity identifier is a {@link CompositeKey}, both the partition key and sort key
     * are included in the map. For single-key entities, only the partition key is added.
     * </p>
     *
     * @param id the entity identifier; must not be {@code null}
     * @return a map containing the partition key and optionally the sort key
     * @throws IllegalArgumentException if the {@code id} is {@code null}, or if the partition key
     *                                  or sort key names are not properly configured
     * @since 1.0
     * @see EntityId
     * @see CompositeKey
     */
    protected Map<String, AttributeValue> buildKeyMap(final EntityId id) {
        final Map<String, AttributeValue> keyMap = new HashMap<>();
        final String partitionKeyName = schema.tableMetadata().primaryPartitionKey();
        if (partitionKeyName == null) {
            throw new IllegalStateException("Partition key name cannot be null. Check your entity's @DynamoDbPartitionKey annotation.");
        }
        
        Object partitionKeyValue;
        Object sortKeyValue = null;
        
        if (id instanceof CompositeKey<?, ?> compositeKey) {
            partitionKeyValue = compositeKey.getPartitionKey();
            sortKeyValue = compositeKey.getSortKey();
            
            final String sortKeyName = schema.tableMetadata().primarySortKey()
                .orElseThrow(() -> new IllegalStateException("Sort key name cannot be null for composite key. Check your entity's @DynamoDbSortKey annotation."));
            
            keyMap.put(partitionKeyName, toAttributeValue(partitionKeyValue));
            keyMap.put(sortKeyName, toAttributeValue(sortKeyValue));
        } else {
            partitionKeyValue = extractPartitionKeyValue(id);
            keyMap.put(partitionKeyName, toAttributeValue(partitionKeyValue));
        }
        return keyMap;
    }
    
    /**
     * Converts the given value to an {@link AttributeValue} for use with DynamoDB.
     * <br>
     * This method supports the following types:
     * <ul>
     *   <li>{@link String} - converted to a DynamoDB String attribute</li>
     *   <li>{@link Number} - converted to a DynamoDB Number attribute</li>
     *   <li>{@link ByteBuffer} - converted to a DynamoDB Binary attribute</li>
     *   <li>Other types - converted to a DynamoDB String attribute using {@code toString()}</li>
     * </ul>
     * <br>
     * If the value is {@code null}, an {@link IllegalArgumentException} is thrown.
     *
     * @param value the value to convert; must not be {@code null}
     * @return the corresponding {@link AttributeValue}
     * @throws IllegalArgumentException if {@code value} is {@code null}
     * @since 1.0
     * @see AttributeValue
     */
    protected static AttributeValue toAttributeValue(final Object value) {
        if (value == null) {
            throw new IllegalArgumentException("partitionKey cannot be null");
        }
        if (value instanceof String) {
            return AttributeValue.builder().s((String) value).build();
        }
        if (value instanceof Number) {
            return AttributeValue.builder().n(value.toString()).build();
        }
        if (value instanceof ByteBuffer) {
            return AttributeValue.builder().b(SdkBytes.fromByteBuffer((ByteBuffer) value)).build();
        }
        return AttributeValue.builder().s(value.toString()).build();
    }
    
    /**
     * Extracts the partition key value from the given {@link EntityId}.
     * <br>
     * This method attempts to invoke the {@code getPartitionKey} method on the provided {@code EntityId}.
     * If the method is not found or cannot be accessed, the {@code toString()} representation of the {@code EntityId} is used instead.
     * <br>
     * <b>Note:</b> This method assumes that the {@code EntityId} class or its subclasses define a {@code getPartitionKey} method.
     *
     * @param id the {@link EntityId} from which to extract the partition key value; must not be {@code null}
     * @return the partition key value as an {@link Object}; never {@code null}
     * @throws IllegalArgumentException if the {@code id} is {@code null}
     * @since 1.0
     * @see EntityId
     */
    protected Object extractPartitionKeyValue(final EntityId id) {
        if (id == null) {
            throw new IllegalArgumentException("Entity ID cannot be null");
        }
        try {
            final var method = id.getClass().getMethod("getPartitionKey");
            method.setAccessible(true);
            return method.invoke(id);
        } catch (NoSuchMethodException e) {
            log.debug("getPartitionKey method not found for {}, using toString()", id.getClass().getName());
            return id.toString();
        } catch (ReflectiveOperationException e) {
            log.warn("Failed to invoke getPartitionKey on {}: {}", id.getClass().getName(), e.getMessage());
            return id.toString();
        }
    }
    
    /**
     * Extracts the ID from an entity using TableSchema metadata.
     * <p>
     * This method uses the schema to extract a partition key and optionally sort key values
     * from the entity, then constructs the appropriate EntityId implementation.
     * </p>
     *
     * @param entity the entity from which to extract the ID
     * @return the extracted ID
     * @throws IllegalStateException if the schema is not properly configured
     * @since 1.0
     */
    protected ID extractId(final T entity) {
        final String pkName = schema.tableMetadata().primaryPartitionKey();
        final AttributeValue pkValue = schema.attributeValue(entity, pkName);
        
        final Optional<String> skName = schema.tableMetadata().primarySortKey();
        
        if (skName.isPresent()) {
            final AttributeValue skValue = schema.attributeValue(entity, skName.get());
            @SuppressWarnings("unchecked")
            final ID id = (ID) new DefaultCompositeKey<>(
                extractKeyValue(pkValue),
                extractKeyValue(skValue)
            );
            return id;
        } else {
            @SuppressWarnings("unchecked")
            final ID id = (ID) new DefaultPartitionKey<>(extractKeyValue(pkValue));
            return id;
        }
    }
    
    /**
     * Extracts the key value from the given {@link AttributeValue}.
     * <br>
     * This method retrieves the string, number, or binary representation of the provided
     * {@link AttributeValue}. If none of these are present, the {@code toString()} representation
     * of the {@link AttributeValue} is returned.
     * <br>
     * <b>Note:</b> This method assumes that the {@link AttributeValue} is properly constructed
     * and contains at least one valid value.
     *
     * @param value the {@link AttributeValue} from which to extract the key value; must not be {@code null}
     * @return the extracted key value as a {@link String}; never {@code null}
     * @throws IllegalArgumentException if the {@code value} is {@code null}
     * @since 1.0
     * @see AttributeValue
     */
    protected String extractKeyValue(AttributeValue value) {
        if (value.s() != null) return value.s();
        if (value.n() != null) return value.n();
        if (value.b() != null) return value.b().toString();
        return value.toString();
    }
    
    /**
     * Retrieves the total number of items in the DynamoDB table.
     * <br>
     * This method uses the low-level {@link DynamoDbClient#describeTable} API to fetch the item count
     * from the table's metadata. The count is accurate as of the last table update and may not reflect
     * real-time changes.
     *
     * @return the total number of items in the table
     * @since 1.0
     * @see DynamoDbClient#describeTable
     */
    @Override
    public long count() {
        final var response = dynamoDbClient.describeTable(b -> b.tableName(tableName));
        return response.table().itemCount();
    }
}