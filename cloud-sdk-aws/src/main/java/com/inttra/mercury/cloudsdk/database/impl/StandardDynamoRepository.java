package com.inttra.mercury.cloudsdk.database.impl;

import com.inttra.mercury.cloudsdk.database.api.DatabaseRepository;
import com.inttra.mercury.cloudsdk.database.api.EntityMapper;
import com.inttra.mercury.cloudsdk.database.api.QuerySpec;
import com.inttra.mercury.cloudsdk.database.config.DynamoRepositoryConfig;
import com.inttra.mercury.cloudsdk.database.model.CloudAttributeValue;
import com.inttra.mercury.cloudsdk.database.model.CloudAttributeValueConverter;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.BatchGetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.KeysAndAttributes;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.ScanRequest;
import software.amazon.awssdk.services.dynamodb.model.WriteRequest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * A standard implementation of DatabaseRepository for Amazon DynamoDB operations.
 * This class provides basic CRUD operations for DynamoDB tables using the AWS SDK v2.
 *
 * @param <T> The type of entity this repository manages
 *
 * @author Your Name
 * @version 1.0
 *
 * Example usage:
 * <pre>
 * DynamoDbClient client = DynamoDbClient.builder().build();
 * EntityMapper<MyEntity> mapper = new MyEntityMapper();
 * DatabaseRepository<MyEntity> repository = new StandardDynamoRepository<>(client, "tableName", mapper);
 * </pre>
 *
 * The repository requires:
 * - A configured DynamoDbClient
 * - The target DynamoDB table name
 * - An EntityMapper implementation for converting between the entity type and DynamoDB attributes
 *
 * Note: This implementation assumes that the DynamoDB table has at least a partition key,
 * and optionally a sort key. The key structure should match the EntityMapper implementation.
 *
 * @see DatabaseRepository
 * @see EntityMapper
 * @see DynamoDbClient
 */
@Slf4j
public class StandardDynamoRepository<T> implements DatabaseRepository<T> {
    private final DynamoDbClient dynamoDbClient;
    private final String tableName;
    private final EntityMapper<T> entityMapper;
    private final DynamoRepositoryConfig repositoryConfig;
    
    public StandardDynamoRepository(
        final DynamoDbClient dynamoDbClient, final String tableName,
        final EntityMapper<T> entityMapper, final DynamoRepositoryConfig repositoryConfig) {
        
        if (dynamoDbClient == null) {
            throw new IllegalArgumentException("dynamoDbClient cannot be null");
        }
        if (tableName == null) {
            throw new IllegalArgumentException("tableName cannot be null");
        }
        if (entityMapper == null) {
            throw new IllegalArgumentException("entityMapper cannot be null");
        }
        if (repositoryConfig == null) {
            throw new IllegalArgumentException("repositoryConfig cannot be null");
        }
        this.dynamoDbClient = dynamoDbClient;
        this.tableName = tableName;
        this.entityMapper = entityMapper;
        this.repositoryConfig = repositoryConfig;
    }
    
    /**
     * Saves the specified item to the DynamoDB table. The item is first converted to a 
     * map of CloudAttributeValue using the configured EntityMapper, which is then 
     * transformed into AWS AttributeValue format before being persisted via a PutItemRequest.
     *
     * @param item the item to save; must not be null and must contain all required
     *             attributes as defined by the DynamoDB table schema
     * @throws IllegalArgumentException if the item is null or cannot be mapped to the
     *                                  required attribute structure
     * @throws RuntimeException if the DynamoDB client operation fails
     */
    @Override
    public void save(T item) {
        
        // Convert the entity to a map of CloudAttributeValue
        Map<String, CloudAttributeValue> cavMap = entityMapper.toAttributeMap(item);
        
        // Convert CloudAttributeValue to AWS AttributeValue
        Map<String, AttributeValue> itemAttributes = cavMap.entrySet().stream()
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                entry -> CloudAttributeValueConverter.toAws(entry.getValue())
            ));
        
        PutItemRequest putItemRequest = PutItemRequest.builder()
            .tableName(tableName)
            .item(itemAttributes)
            .build();
        
        dynamoDbClient.putItem(putItemRequest);
    }
    
    /**
     * Retrieves an entity from the DynamoDB table using the specified partition key and optional sort key.
     * The method constructs the key map required for the DynamoDB GetItem request based on the 
     * partition and sort key names defined by the EntityMapper configuration.
     *
     * @param partitionKey the partition key for the item to retrieve; must not be null
     * @param sortKey      the sort key for the item to retrieve; may be null if a sort key is not required
     * @return an {@code Optional} containing the retrieved entity if found; otherwise, an empty {@code Optional}
     * @throws IllegalArgumentException if the partition key is null
     * @throws IllegalStateException    if the partition key or sort key name is missing from the EntityMapper configuration
     */
    @Override
    public Optional<T> findById(String partitionKey, String sortKey) {
        if (partitionKey == null) {
            throw new IllegalArgumentException("partitionKey cannot be null");
        }
        
        final Map<String, AttributeValue> key = new HashMap<>();
        
        final String partitionKeyName = entityMapper.getPartitionKeyName();
        if (partitionKeyName == null) {
            throw new IllegalStateException("Partition key name cannot be null. Check your EntityMapper configuration.");
        }
        key.put(partitionKeyName, AttributeValue.builder().s(partitionKey).build());
        
        if (sortKey != null) {
            final String sortKeyName = entityMapper.getSortKeyName();
            if (sortKeyName == null) {
                throw new IllegalStateException("Sort key name cannot be null. If your table has a sort key, ensure your entity and EntityMapper are configured correctly.");
            }
            key.put(sortKeyName, AttributeValue.builder().s(sortKey).build());
        }
        
        final GetItemRequest getItemRequest = GetItemRequest.builder()
            .tableName(tableName)
            .key(key)
            .build();
        
        final GetItemResponse response = dynamoDbClient.getItem(getItemRequest);
        
        if (response.hasItem()) {
            final Map<String, CloudAttributeValue> cavMap =
                CloudAttributeValueConverter.fromAwsMap(response.item());
            final T item = entityMapper.fromAttributeMap(cavMap);
            return Optional.of(item);
        }
        
        return Optional.empty();
    }
    
    @Override
    public Optional<T> findById(String partitionKey) {
        return Optional.empty();
    }
    
    /**
     * Retrieves all entities from the DynamoDB table. The method performs an unpaginated scan 
     * of the table if explicitly enabled through the repository configuration. If scanning 
     * is not enabled, a warning is logged, and an empty list is returned.
     *
     * @return a list of all entities if unpaginated scanning is enabled and items are available; 
     *         otherwise, an empty list
     */
    @Override
    public List<T> findAll() {
        // By default, Scan API should be disabled and enabled explicitly in DAO via config.
        if (repositoryConfig.isFindAllUnpaginatedScanEnabled()) {
            final List<T> results = new ArrayList<>();
            final ScanRequest scanRequest = ScanRequest.builder()
                .tableName(tableName)
                .build();
            final var scanResponse = dynamoDbClient.scan(scanRequest);
            
            if (!scanResponse.hasItems()) {
                return List.of();
            }
            
            for (final Map<String, AttributeValue> item : scanResponse.items()) {
                final Map<String, CloudAttributeValue> cavMap = CloudAttributeValueConverter.fromAwsMap(item);
                final T entity = entityMapper.fromAttributeMap(cavMap);
                results.add(entity);
            }
            return results;
        } else {
            log.warn("Find all unpaginated scan is disabled for the entity. Please enable it explicitly in DAO.");
            return List.of();
        }
    }
    
    /**
     * Deletes the specified item from the DynamoDB table. The item's partition and sort keys 
     * are extracted using the configured {@code EntityMapper} and used to identify the item 
     * to be deleted. Throws exceptions if required key values are missing or invalid.
     *
     * @param item the item to be deleted; must not be null, and must contain valid partition 
     *             and (if applicable) sort key values
     * @throws IllegalArgumentException if the item is null or its partition/sort key values 
     *                                  are missing or invalid
     * @throws IllegalStateException if the partition key name is missing from the 
     *                               {@code EntityMapper} configuration
     */
    @Override
    public void delete(T item) {
        if (item == null) {
            throw new IllegalArgumentException("item cannot be null");
        }
        final String partitionKeyName = entityMapper.getPartitionKeyName();
        final String sortKeyName = entityMapper.getSortKeyName();
        final String partitionKeyValue = extractPartitionKeyValue(item);
        final String sortKeyValue = extractSortKeyValue(item);
        
        if (partitionKeyName == null) {
            throw new IllegalStateException("Partition key name cannot be null. Check your EntityMapper configuration.");
        }
        if (partitionKeyValue == null) {
            throw new IllegalArgumentException("Partition key value cannot be null");
        }
        final Map<String, AttributeValue> key = new HashMap<>();
        key.put(partitionKeyName, AttributeValue.builder().s(partitionKeyValue).build());
        
        if (sortKeyName != null) {
            if (sortKeyValue == null) {
                throw new IllegalArgumentException("Sort key value cannot be null");
            }
            key.put(sortKeyName, AttributeValue.builder().s(sortKeyValue).build());
        }
        
        dynamoDbClient.deleteItem(b -> b.tableName(tableName).key(key));
    }
    
    /**
     * Extracts the partition key value from the entity using the EntityMapper.
     *
     * @param item the entity
     * @return the partition key value
     * @throws IllegalArgumentException if the value is missing
     */
    private String extractPartitionKeyValue(final T item) {
        final String partitionKeyName = entityMapper.getPartitionKeyName();
        final Map<String, CloudAttributeValue> attrMap = entityMapper.toAttributeMap(item);
        
        final CloudAttributeValue cav = attrMap.get(partitionKeyName);
        
        if (cav == null || cav.getValue() == null) {
            throw new IllegalArgumentException("Partition key value cannot be null");
        }
        
        return cav.getValue().toString();
    }
    
    /**
     * Extracts the sort key value from the entity using the EntityMapper.
     *
     * @param item the entity
     * @return the sort key value, or null if not present
     */
    private String extractSortKeyValue(final T item) {
        final String sortKeyName = entityMapper.getSortKeyName();
        if (sortKeyName == null) {
            return null;
        }
        final Map<String, CloudAttributeValue> attrMap = entityMapper.toAttributeMap(item);
        final CloudAttributeValue cav = attrMap.get(sortKeyName);
        return cav != null && cav.getValue() != null ? cav.getValue().toString() : null;
    }
    
    @Override
    public void deleteById(String partitionKey, String sortKey) {
        // TODO 
    }
    
    @Override
    public List<T> batchSave(List<T> items, boolean ignoreDuplicates, boolean retry) {
        return Collections.emptyList(); // TODO
    }
    
    /**
     * Fetches a batch of items from the database by their partition and sort keys.
     * If only partition keys are provided (and no sort key is defined), it retrieves items based solely on the partition keys.
     * If both partition and sort keys are provided, it retrieves items using the respective key pairs.
     *
     * @param partitionKeys a list of partition key values to identify the items; must not be null or contain null values
     * @param sortKeys      a list of sort key values corresponding to the partition keys; must not be null or contain null values 
     *                      (if a sort key is defined for the table). The size of this list should match the size of partitionKeys.
     * @return a list of items matching the provided keys, or an empty list if no items are found
     * @throws IllegalArgumentException if any input parameter or key is null, or if the sizes of partitionKeys and sortKeys mismatch
     */
    @Override
    public List<T> batchGetByIds(List<String> partitionKeys, List<String> sortKeys) {
        if (partitionKeys == null) {
            throw new IllegalArgumentException("partitionKeys must not be null");
        }
        if (sortKeys == null) {
            throw new IllegalArgumentException("sortKeys must not be null");
        }
        if (partitionKeys.isEmpty()) {
            return List.of();
        }
        final String partitionKeyName = entityMapper.getPartitionKeyName();
        final String sortKeyName = entityMapper.getSortKeyName();
        
        final List<Map<String, AttributeValue>> keys = new ArrayList<>();
        if (sortKeyName == null) {
            // Partition key only
            for (final String pk : partitionKeys) {
                if (pk == null) {
                    throw new IllegalArgumentException("partitionKey value cannot be null");
                }
                final Map<String, AttributeValue> key = new HashMap<>();
                key.put(partitionKeyName, AttributeValue.builder().s(pk).build());
                keys.add(key);
            }
        } else {
            // Partition + sort key
            if (partitionKeys.size() != sortKeys.size()) {
                throw new IllegalArgumentException("partitionKeys and sortKeys must have the same size");
            }
            for (int i = 0; i < partitionKeys.size(); i++) {
                final String pk = partitionKeys.get(i);
                final String sk = sortKeys.get(i);
                if (pk == null) {
                    throw new IllegalArgumentException("partitionKey value cannot be null");
                }
                if (sk == null) {
                    throw new IllegalArgumentException("sortKey value cannot be null");
                }
                final Map<String, AttributeValue> key = new HashMap<>();
                key.put(partitionKeyName, AttributeValue.builder().s(pk).build());
                key.put(sortKeyName, AttributeValue.builder().s(sk).build());
                keys.add(key);
            }
        }
        
        if (keys.isEmpty()) {
            return List.of();
        }
        
        final Map<String, KeysAndAttributes> requestItems = Map.of(
            tableName,
            KeysAndAttributes.builder().keys(keys).build()
        );
        
        final BatchGetItemResponse response = dynamoDbClient.batchGetItem(b -> b.requestItems(requestItems));
        final List<Map<String, AttributeValue>> items = response.responses().getOrDefault(tableName, List.of());
        
        return items.stream()
            .map(CloudAttributeValueConverter::fromAwsMap)
            .map(entityMapper::fromAttributeMap)
            .collect(Collectors.toList());
    }
    
    /**
     * Deletes a batch of items from the DynamoDB table. The method processes the deletion in 
     * batches to comply with DynamoDB's BatchWriteItem limits. If any items cannot be deleted 
     * after multiple retries, a warning is logged.
     *
     * @param items the list of items to be deleted; must not be null, empty, or contain null elements
     * @throws IllegalArgumentException if the input list is null, contains null elements, or an item's 
     *                                  partition or sort key value is missing
     * @throws RuntimeException if interrupted during retry delay
     */
    @Override
    public void batchDelete(List<T> items) {
        if (items == null) {
            throw new IllegalArgumentException("items cannot be null");
        }
        if (items.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("items cannot contain null elements");
        }
        if (items.isEmpty()) {
            return;
        }
        
        final String partitionKeyName = entityMapper.getPartitionKeyName();
        final String sortKeyName = entityMapper.getSortKeyName();
        
        final int batchSize = 25; // DynamoDB BatchWriteItem limit
        for (int i = 0; i < items.size(); i += batchSize) {
            
            final List<T> batch = items.subList(i, Math.min(i + batchSize, items.size()));
            
            final List<WriteRequest> writeRequests = batch.stream()
                .map(item -> {
                    final Map<String, AttributeValue> key = new HashMap<>();
                    final String pk = extractPartitionKeyValue(item);
                    if (pk == null) {
                        throw new IllegalArgumentException("Partition key value cannot be null");
                    }
                    key.put(partitionKeyName, AttributeValue.builder().s(pk).build());
                    if (sortKeyName != null) {
                        final String sk = extractSortKeyValue(item);
                        if (sk == null) {
                            throw new IllegalArgumentException("Sort key value cannot be null");
                        }
                        key.put(sortKeyName, AttributeValue.builder().s(sk).build());
                    }
                    return WriteRequest.builder()
                        .deleteRequest(b -> b.key(key))
                        .build();
                })
                .toList();
            
            Map<String, List<WriteRequest>> requestItems =
                Map.of(tableName, writeRequests);
            
            int maxRetries = 5;
            int attempt = 0;
            while (!requestItems.isEmpty() && attempt < maxRetries) {
                
                // use a final variable for the Lambda
                final Map<String, List<WriteRequest>> currentRequestItems = requestItems;
                final var response = dynamoDbClient.batchWriteItem(b -> b.requestItems(currentRequestItems));
                requestItems = response.unprocessedItems();
                attempt++;
                if (!requestItems.isEmpty()) {
                    try {
                        Thread.sleep(100L * attempt); // Exponential backoff
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Interrupted during batch delete retry", e);
                    }
                }
            }
            if (!requestItems.isEmpty()) {
                log.warn("Some items could not be deleted after {} attempts: {}", maxRetries, requestItems);
            }
        }
    }
    
    /**
     * Queries the DynamoDB table using the provided QuerySpec.
     *
     * @param querySpec the query specification; must not be null
     * @return a list of matching entities, or an empty list if no matches are found
     * @throws IllegalArgumentException if querySpec is null
     * @see QuerySpec
     * @since 1.0
     */
    @Override
    public List<T> query(QuerySpec querySpec) {
        if (querySpec == null) {
            throw new IllegalArgumentException("querySpec cannot be null");
        }
        final String partitionKeyName = querySpec.getPartitionKeyName();
        final CloudAttributeValue partitionKeyValue = querySpec.getPartitionKeyValue();
        
        if (partitionKeyName == null || partitionKeyValue == null || partitionKeyValue.getValue() == null) {
            return List.of();
        }
        
        final Map<String, String> expressionAttributeNames = new HashMap<>();
        final Map<String, AttributeValue> expressionAttributeValues = new HashMap<>();
        
        final String partitionKeyPlaceholder = "#pk";
        final String partitionValuePlaceholder = ":pkval";
        
        expressionAttributeNames.put(partitionKeyPlaceholder, partitionKeyName);
        expressionAttributeValues.put(partitionValuePlaceholder, CloudAttributeValueConverter.toAws(partitionKeyValue));
        
        final StringBuilder keyCondition = new StringBuilder(partitionKeyPlaceholder + " = " + partitionValuePlaceholder);
        
        // Optionally handle sort key condition
        if (querySpec.getSortKeyName() != null && querySpec.getSortKeyValue() != null && querySpec.getSortKeyValue().getValue() != null) {
            final String sortKeyPlaceholder = "#sk";
            final String sortValuePlaceholder = ":skval";
            
            expressionAttributeNames.put(sortKeyPlaceholder, querySpec.getSortKeyName());
            expressionAttributeValues.put(sortValuePlaceholder, CloudAttributeValueConverter.toAws(querySpec.getSortKeyValue()));
            keyCondition.append(" AND ").append(sortKeyPlaceholder).append(" = ").append(sortValuePlaceholder);
        }
        
        final QueryRequest queryRequest = QueryRequest.builder()
            .tableName(tableName)
            .keyConditionExpression(keyCondition.toString())
            .expressionAttributeNames(expressionAttributeNames)
            .expressionAttributeValues(expressionAttributeValues)
            .build();
        
        final var response = dynamoDbClient.query(queryRequest);
        
        if (!response.hasItems()) {
            return List.of();
        }
        
        return response.items().stream()
            .map(CloudAttributeValueConverter::fromAwsMap)
            .map(entityMapper::fromAttributeMap)
            .collect(Collectors.toList());
    }
}
