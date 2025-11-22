package com.inttra.mercury.test.dynamodb;

import com.inttra.mercury.test.dynamodb.config.DynamoDbTestConfig;
import com.inttra.mercury.test.dynamodb.extension.DynamoDbExtension;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition;
import software.amazon.awssdk.services.dynamodb.model.CreateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.DeleteTableRequest;
import software.amazon.awssdk.services.dynamodb.model.DescribeTableRequest;
import software.amazon.awssdk.services.dynamodb.model.GlobalSecondaryIndex;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.Projection;
import software.amazon.awssdk.services.dynamodb.model.ProjectionType;
import software.amazon.awssdk.services.dynamodb.model.ProvisionedThroughput;
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Base class for DynamoDB integration tests using AWS SDK 2.x.
 * Provides common setup, teardown, and utility methods for testing DynamoDB operations.
 * 
 * <p>This class uses JUnit 5 and DynamoDB Local (embedded) to provide
 * an in-memory DynamoDB instance for isolated integration testing.
 * No Docker required - DynamoDB Local runs as an embedded server.
 * 
 * <p>Usage:
 * <pre>
 * {@code
 * @ExtendWith(DynamoDbExtension.class)
 * class MyDynamoDbIT extends BaseDynamoDbIT {
 *     
 *     @Test
 *     void testMyEntity() {
 *         DynamoDbTable<MyEntity> table = createTable("my-table", MyEntity.class);
 *         // perform tests
 *     }
 * }
 * }
 * </pre>
 *
 * @since 1.0.6-SNAPSHOT
 */
@Slf4j
@ExtendWith(DynamoDbExtension.class)
public abstract class BaseDynamoDbIT {

    protected DynamoDbClient dynamoDbClient;
    protected DynamoDbEnhancedClient enhancedClient;
    protected DynamoDbTestConfig testConfig;
    
    private final List<String> createdTables = new ArrayList<>();

    /**
     * Initializes DynamoDB clients before each test.
     * This method is called automatically by the DynamoDbExtension.
     *
     * @param dynamoDbClient the DynamoDB client instance
     * @param enhancedClient the DynamoDB Enhanced client instance
     * @param testConfig the test configuration
     */
    @BeforeEach
    public void setupDynamoDb(
            final DynamoDbClient dynamoDbClient,
            final DynamoDbEnhancedClient enhancedClient,
            final DynamoDbTestConfig testConfig) {
        this.dynamoDbClient = dynamoDbClient;
        this.enhancedClient = enhancedClient;
        this.testConfig = testConfig;
        log.info("DynamoDB test environment initialized: {}", testConfig.getEndpointUrl());
    }

    /**
     * Cleans up created tables after each test.
     */
    @AfterEach
    public void teardownDynamoDb() {
        createdTables.forEach(this::deleteTableIfExists);
        createdTables.clear();
        log.info("DynamoDB test cleanup completed");
    }

    /**
     * Creates a DynamoDB table for the given entity class with default configuration.
     *
     * @param tableName the name of the table to create
     * @param entityClass the entity class
     * @param <T> the entity type
     * @return the DynamoDbTable instance
     */
    protected <T> DynamoDbTable<T> createTable(final String tableName, final Class<T> entityClass) {
        final TableSchema<T> tableSchema = TableSchema.fromBean(entityClass);
        final DynamoDbTable<T> table = enhancedClient.table(tableName, tableSchema);
        
        table.createTable();
        
        createdTables.add(tableName);
        log.info("Created DynamoDB table: {}", tableName);
        
        return table;
    }

    /**
     * Creates a DynamoDB table with custom configuration including GSI indexes.
     *
     * @param tableName the name of the table to create
     * @param partitionKey the partition key attribute name
     * @param partitionKeyType the partition key data type
     * @param sortKey the sort key attribute name (can be null)
     * @param sortKeyType the sort key data type (can be null)
     * @param globalSecondaryIndexes list of GSI configurations (can be null)
     * @return the table name
     */
        protected String createTableWithGsi(
            final String tableName,
            final String partitionKey,
            final ScalarAttributeType partitionKeyType,
            final String sortKey,
            final ScalarAttributeType sortKeyType,
            final List<GlobalSecondaryIndex> globalSecondaryIndexes) {

        return createTableWithGsi(tableName, partitionKey, partitionKeyType, sortKey, sortKeyType, globalSecondaryIndexes, null);
        }

        /**
         * Extended variant of {@link #createTableWithGsi(String, String, ScalarAttributeType, String, ScalarAttributeType, List)}
         * that allows callers to specify attribute types for GSI key attributes. If a GSI attribute type is not provided
         * the method defaults to {@link ScalarAttributeType#S} to preserve backward compatibility.
         *
         * @param tableName the name of the table to create
         * @param partitionKey the partition key attribute name
         * @param partitionKeyType the partition key data type
         * @param sortKey the sort key attribute name (can be null)
         * @param sortKeyType the sort key data type (can be null)
         * @param globalSecondaryIndexes list of GSI configurations (can be null)
         * @param gsiAttributeTypes optional map of attribute name -> ScalarAttributeType for GSI key attributes
         * @return the table name
         */
        protected String createTableWithGsi(
            final String tableName,
            final String partitionKey,
            final ScalarAttributeType partitionKeyType,
            final String sortKey,
            final ScalarAttributeType sortKeyType,
            final List<GlobalSecondaryIndex> globalSecondaryIndexes,
            final Map<String, ScalarAttributeType> gsiAttributeTypes) {

        final List<KeySchemaElement> keySchema = new ArrayList<>();
        keySchema.add(KeySchemaElement.builder()
            .attributeName(partitionKey)
            .keyType(KeyType.HASH)
            .build());

        final List<AttributeDefinition> attributeDefinitions = new ArrayList<>();
        attributeDefinitions.add(AttributeDefinition.builder()
            .attributeName(partitionKey)
            .attributeType(partitionKeyType)
            .build());

        if (sortKey != null && sortKeyType != null) {
            keySchema.add(KeySchemaElement.builder()
                .attributeName(sortKey)
                .keyType(KeyType.RANGE)
                .build());
            attributeDefinitions.add(AttributeDefinition.builder()
                .attributeName(sortKey)
                .attributeType(sortKeyType)
                .build());
        }

        // Add attribute definitions for GSI keys
        if (globalSecondaryIndexes != null) {
            for (final GlobalSecondaryIndex gsi : globalSecondaryIndexes) {
            for (final KeySchemaElement keyElement : gsi.keySchema()) {
                final boolean alreadyDefined = attributeDefinitions.stream()
                    .anyMatch(attr -> attr.attributeName().equals(keyElement.attributeName()));

                if (!alreadyDefined) {
                final ScalarAttributeType attrType = (gsiAttributeTypes != null && gsiAttributeTypes.containsKey(keyElement.attributeName()))
                    ? gsiAttributeTypes.get(keyElement.attributeName())
                    : ScalarAttributeType.S;

                attributeDefinitions.add(AttributeDefinition.builder()
                    .attributeName(keyElement.attributeName())
                    .attributeType(attrType)
                    .build());
                }
            }
            }
        }

        final CreateTableRequest.Builder requestBuilder = CreateTableRequest.builder()
            .tableName(tableName)
            .keySchema(keySchema)
            .attributeDefinitions(attributeDefinitions)
            .provisionedThroughput(ProvisionedThroughput.builder()
                .readCapacityUnits(5L)
                .writeCapacityUnits(5L)
                .build());

        if (globalSecondaryIndexes != null && !globalSecondaryIndexes.isEmpty()) {
            // Add provisioned throughput to GSIs for DynamoDB Local
            final List<GlobalSecondaryIndex> gsiWithThroughput = globalSecondaryIndexes.stream()
                .map(gsi -> GlobalSecondaryIndex.builder()
                    .indexName(gsi.indexName())
                    .keySchema(gsi.keySchema())
                    .projection(gsi.projection())
                    .provisionedThroughput(ProvisionedThroughput.builder()
                        .readCapacityUnits(5L)
                        .writeCapacityUnits(5L)
                        .build())
                    .build())
                .toList();
            requestBuilder.globalSecondaryIndexes(gsiWithThroughput);
        }

        dynamoDbClient.createTable(requestBuilder.build());
        createdTables.add(tableName);

        log.info("Created DynamoDB table with GSI: {}", tableName);

        return tableName;
        }

    /**
     * Builds a composite key for DynamoDB queries.
     *
     * @param partitionKeyValue the partition key value
     * @param sortKeyValue the sort key value
     * @return the Key instance
     */
    protected Key buildCompositeKey(final String partitionKeyValue, final String sortKeyValue) {
        return Key.builder()
                .partitionValue(partitionKeyValue)
                .sortValue(sortKeyValue)
                .build();
    }

    /**
     * Builds a partition-only key for DynamoDB queries.
     *
     * @param partitionKeyValue the partition key value
     * @return the Key instance
     */
    protected Key buildPartitionKey(final String partitionKeyValue) {
        return Key.builder()
                .partitionValue(partitionKeyValue)
                .build();
    }

    /**
     * Creates a GlobalSecondaryIndex configuration.
     *
     * @param indexName the name of the GSI
     * @param partitionKey the GSI partition key
     * @param sortKey the GSI sort key (can be null)
     * @return the GlobalSecondaryIndex configuration
     */
    protected GlobalSecondaryIndex createGsi(
            final String indexName,
            final String partitionKey,
            final String sortKey) {
        
        final List<KeySchemaElement> keySchema = new ArrayList<>();
        keySchema.add(KeySchemaElement.builder()
                .attributeName(partitionKey)
                .keyType(KeyType.HASH)
                .build());

        if (sortKey != null) {
            keySchema.add(KeySchemaElement.builder()
                    .attributeName(sortKey)
                    .keyType(KeyType.RANGE)
                    .build());
        }

        return GlobalSecondaryIndex.builder()
                .indexName(indexName)
                .keySchema(keySchema)
                .projection(Projection.builder()
                        .projectionType(ProjectionType.ALL)
                        .build())
                .build();
    }

    /**
     * Deletes a table if it exists.
     *
     * @param tableName the name of the table to delete
     */
    protected void deleteTableIfExists(final String tableName) {
        try {
            dynamoDbClient.describeTable(DescribeTableRequest.builder()
                    .tableName(tableName)
                    .build());
            
            dynamoDbClient.deleteTable(DeleteTableRequest.builder()
                    .tableName(tableName)
                    .build());
            
            log.info("Deleted DynamoDB table: {}", tableName);
        } catch (final ResourceNotFoundException e) {
            log.debug("Table {} does not exist, skipping deletion", tableName);
        }
    }

    /**
     * Gets the DynamoDB client.
     *
     * @return the DynamoDB client
     */
    protected DynamoDbClient getDynamoDbClient() {
        return dynamoDbClient;
    }

    /**
     * Gets the DynamoDB Enhanced client.
     *
     * @return the DynamoDB Enhanced client
     */
    protected DynamoDbEnhancedClient getEnhancedClient() {
        return enhancedClient;
    }

    /**
     * Gets the test configuration.
     *
     * @return the test configuration
     */
    protected DynamoDbTestConfig getTestConfig() {
        return testConfig;
    }
}
