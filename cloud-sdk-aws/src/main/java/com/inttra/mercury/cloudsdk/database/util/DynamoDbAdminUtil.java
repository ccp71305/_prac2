package com.inttra.mercury.cloudsdk.database.util;

import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition;
import software.amazon.awssdk.services.dynamodb.model.BillingMode;
import software.amazon.awssdk.services.dynamodb.model.CreateGlobalSecondaryIndexAction;
import software.amazon.awssdk.services.dynamodb.model.CreateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.DescribeTableRequest;
import software.amazon.awssdk.services.dynamodb.model.DescribeTimeToLiveRequest;
import software.amazon.awssdk.services.dynamodb.model.GlobalSecondaryIndexUpdate;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.Projection;
import software.amazon.awssdk.services.dynamodb.model.ProjectionType;
import software.amazon.awssdk.services.dynamodb.model.ProvisionedThroughput;
import software.amazon.awssdk.services.dynamodb.model.ResourceInUseException;
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException;
import software.amazon.awssdk.services.dynamodb.model.SSESpecification;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;
import software.amazon.awssdk.services.dynamodb.model.StreamSpecification;
import software.amazon.awssdk.services.dynamodb.model.StreamViewType;
import software.amazon.awssdk.services.dynamodb.model.TimeToLiveSpecification;
import software.amazon.awssdk.services.dynamodb.model.TimeToLiveStatus;
import software.amazon.awssdk.services.dynamodb.model.UpdateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateTimeToLiveRequest;

import java.util.ArrayList;
import java.util.List;

/**
 * Utility class for DynamoDB table and index management.
 *
 * @since 1.0
 */
@Slf4j
public final class DynamoDbAdminUtil {
    
    private static final long DEFAULT_TABLE_STATUS_POLL_INTERVAL = 500L;
    private static final String TABLE_STATUS_ACTIVE = "ACTIVE";
    private static final long DEFAULT_TABLE_STATUS_TIMEOUT = 300_000L; // 5 minutes
    
    private DynamoDbAdminUtil() {
        // Prevent instantiation
    }
    
    /**
     * Creates a DynamoDB table if it does not exist.
     *
     * @param client the DynamoDbClient
     * @param tableName the table name
     * @param keySchema the key schema
     * @param attributeDefinitions the attribute definitions
     * @param provisionedThroughput the provisioned throughput
     * @throws ResourceInUseException if the table already exists
     */
    public static boolean createTableIfNotExists(
        final DynamoDbClient client,
        final String tableName,
        final List<KeySchemaElement> keySchema,
        final List<AttributeDefinition> attributeDefinitions,
        final ProvisionedThroughput provisionedThroughput, 
        final boolean onDemand
    ) {
        return createTableWithSSEEnabledIfNotExists(client, tableName, keySchema, attributeDefinitions, provisionedThroughput, onDemand, false);
    }
    
    /**
     * Creates a DynamoDB table with server-side encryption (SSE) enabled if it does not already exist.
     *
     * This method first checks if the specified table exists. If it does not, it creates the table using
     * the provided specifications (key schema, attribute definitions, provisioned throughput, and whether
     * the table billing mode should be on-demand or provisioned). The table can also be configured
     * with server-side encryption enabled.
     *
     * @param client the {@link DynamoDbClient} used to interact with Amazon DynamoDB
     * @param tableName the name of the DynamoDB table to create
     * @param keySchema the list of {@link KeySchemaElement} objects specifying the key schema for the table
     * @param attributeDefinitions the list of {@link AttributeDefinition} objects defining the table's attributes
     * @param provisionedThroughput the {@link ProvisionedThroughput} object specifying read and write capacity units
     *        for provisioned billing mode. This parameter is required if {@code onDemand} is {@code false}.
     * @param onDemand a boolean indicating whether the table should use on-demand (PAY_PER_REQUEST) billing mode.
     *        If {@code false}, provisioned throughput must be specified.
     * @param sseEnabled a boolean flag indicating whether server-side encryption (SSE) should be enabled
     *        for the table. If enabled, the table uses AWS-managed keys with SSE-S3 encryption by default.
     * @return {@code true} if a new table was created, {@code false} if the table already exists
     * @throws IllegalArgumentException if any required parameter is {@code null}, or if provisioned throughput
     *         is not provided for tables with provisioned billing mode
     */
    public static boolean createTableWithSSEEnabledIfNotExists(
        final DynamoDbClient client,
        final String tableName,
        final List<KeySchemaElement> keySchema,
        final List<AttributeDefinition> attributeDefinitions,
        final ProvisionedThroughput provisionedThroughput,
        final boolean onDemand,
        final boolean sseEnabled
    ) {
        if (client == null) {
            throw new IllegalArgumentException("client must not be null");
        }
        if (tableName == null) {
            throw new IllegalArgumentException("tableName must not be null");
        }
        if (keySchema == null) {
            throw new IllegalArgumentException("keySchema must not be null");
        }
        if (attributeDefinitions == null) {
            throw new IllegalArgumentException("attributeDefinitions must not be null");
        }
        try {
            client.describeTable(DescribeTableRequest.builder().tableName(tableName).build());
            log.info("Table '{}' already exists", tableName);
            return false;
        } catch (ResourceNotFoundException e) {
            CreateTableRequest.Builder builder = CreateTableRequest.builder()
                .tableName(tableName)
                .keySchema(keySchema)
                .attributeDefinitions(attributeDefinitions);
            if (onDemand) {
                builder.billingMode(BillingMode.PAY_PER_REQUEST);
            } else {
                if (provisionedThroughput == null) {
                    throw new IllegalArgumentException("provisionedThroughput must not be null for provisioned tables");
                }
                builder.provisionedThroughput(provisionedThroughput);
            }
            
            // Add default KMS encryption if enabled
            if (sseEnabled) {
                builder.sseSpecification(SSESpecification.builder()
                    .enabled(true) // default is KMS
                    .build());
            }

            // Diagnostic log: billing mode and number of attribute definitions
            log.info("Creating table '{}' (onDemand={}, attributeDefinitions={})", tableName, onDemand, attributeDefinitions.size());

            client.createTable(builder.build());
            waitForTableActive(client, tableName);
            log.info("Table '{}' created", tableName);
            return true;
        }
    }
    
    /**
     * Waits for a DynamoDB table to become ACTIVE.
     *
     * @param client the DynamoDbClient
     * @param tableName the table name
     */
    public static void waitForTableActive(final DynamoDbClient client, final String tableName) {
        waitForTableActive(client, tableName, DEFAULT_TABLE_STATUS_TIMEOUT, DEFAULT_TABLE_STATUS_POLL_INTERVAL);
    }
    
    /**
     * Waits for a DynamoDB table to become ACTIVE.
     *
     * @param client the DynamoDbClient
     * @param tableName the table name
     * @param timeoutMillis max time to wait in milliseconds
     * @param pollIntervalMillis polling interval in milliseconds
     * @throws RuntimeException if the table does not become ACTIVE in time
     * @since 1.1
     */
    public static void waitForTableActive(
        final DynamoDbClient client,
        final String tableName,
        final long timeoutMillis,
        final long pollIntervalMillis
    ) {
        long startTime = System.currentTimeMillis();
        while (System.currentTimeMillis() - startTime < timeoutMillis) {
            final String status = client.describeTable(b -> b.tableName(tableName))
                .table().tableStatusAsString();
            if (TABLE_STATUS_ACTIVE.equals(status)) {
                return;
            }
            if ((System.currentTimeMillis() - startTime) % 10_000 < pollIntervalMillis) {
                log.info("Waiting for table {} to become ACTIVE...", tableName);
            }
            try {
                Thread.sleep(pollIntervalMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Interrupted while waiting for table to become ACTIVE", e);
            }
        }
        throw new RuntimeException("Timeout waiting for table " + tableName + " to become active");
    }
    
    /**
     * Adds a Global Secondary Index (GSI) to an existing DynamoDB table if it does not already exist.
     *
     * @param client the DynamoDbClient
     * @param tableName the table name
     * @param gsiName the name of the GSI
     * @param partitionKey the partition key attribute name for the GSI
     * @param sortKey the sort key attribute name for the GSI (nullable)
     * @param projectionType the projection type (e.g., "ALL", "KEYS_ONLY", "INCLUDE")
     * @param nonKeyAttributes list of non-key attributes to project (for "INCLUDE" projection)
     * @param readCapacity read capacity units
     * @param writeCapacity write capacity units
     * @throws IllegalArgumentException if any required argument is null
     * @since 1.0
     */
    public static void addGlobalSecondaryIndexIfNotExists(
        final DynamoDbClient client,
        final String tableName,
        final String gsiName,
        final String partitionKey,
        final ScalarAttributeType partitionKeyType,
        final String sortKey,
        final ScalarAttributeType sortKeyType,
        final String projectionType,
        final List<String> nonKeyAttributes,
        final long readCapacity,
        final long writeCapacity
    ) {
        if (client == null) {
            throw new IllegalArgumentException("client must not be null");
        }
        if (tableName == null) {
            throw new IllegalArgumentException("tableName must not be null");
        }
        if (gsiName == null) {
            throw new IllegalArgumentException("gsiName must not be null");
        }
        if (partitionKey == null) {
            throw new IllegalArgumentException("partitionKey must not be null");
        }
        if (projectionType == null) {
            throw new IllegalArgumentException("projectionType must not be null");
        }
        
        final var describe = client.describeTable(b -> b.tableName(tableName));
        
        final boolean gsiExists = describe.table().globalSecondaryIndexes() != null &&
            describe.table().globalSecondaryIndexes().stream()
                .anyMatch(gsi -> gsi.indexName().equals(gsiName));
        
        if (gsiExists) {
            log.info("GSI {} already exists for table {}", gsiName, tableName);
            return;
        }
        
        // Build key schema for GSI 
        final var keySchemaBuilder = new ArrayList<KeySchemaElement>();
        
        keySchemaBuilder.add(KeySchemaElement.builder()
            .attributeName(partitionKey)
            .keyType(KeyType.HASH)
            .build());
        
        if (sortKey != null) {
            keySchemaBuilder.add(KeySchemaElement.builder()
                .attributeName(sortKey)
                .keyType(KeyType.RANGE)
                .build());
        }
        
        // Build attribute definition for GSI keys
        final var attributeDefinitionsBuilder = new ArrayList<AttributeDefinition>();
        
        attributeDefinitionsBuilder.add(AttributeDefinition.builder()
            .attributeName(partitionKey)
            .attributeType(partitionKeyType)
            .build());
        
        if (sortKey != null && sortKeyType != null) {
            attributeDefinitionsBuilder.add(AttributeDefinition.builder()
                .attributeName(sortKey)
                .attributeType(sortKeyType)
                .build());
        }
        
        // Build projection: map string projection types to SDK ProjectionType enum
        final ProjectionType mappedProjectionType;
        switch (projectionType.toUpperCase()) {
            case "INCLUDE":
                mappedProjectionType = ProjectionType.INCLUDE;
                break;
            case "ALL":
                mappedProjectionType = ProjectionType.ALL;
                break;
            case "KEYS":
            case "KEYS_ONLY":
            default:
                mappedProjectionType = ProjectionType.KEYS_ONLY;
                break;
        }

        final var projectionBuilder = Projection.builder()
            .projectionType(mappedProjectionType);

        if (mappedProjectionType == ProjectionType.INCLUDE && nonKeyAttributes != null && !nonKeyAttributes.isEmpty()) {
            projectionBuilder.nonKeyAttributes(nonKeyAttributes);
        }

        // Log what projection and attributes will be used for diagnostic purposes
        log.info("Preparing to create GSI '{}' on table '{}' with projection={}, nonKeyAttributes={}, readCapacity={}, writeCapacity={}",
            gsiName, tableName, mappedProjectionType, nonKeyAttributes, readCapacity, writeCapacity);
        
        // Build CreateGlobalSecondaryIndexAction 
        final var createGsiAction = CreateGlobalSecondaryIndexAction.builder()
            .indexName(gsiName)
            .keySchema(keySchemaBuilder)
            .projection(projectionBuilder.build())
            .provisionedThroughput(ProvisionedThroughput.builder()
                .readCapacityUnits(readCapacity)
                .writeCapacityUnits(writeCapacity)
                .build())
            .build();

        // Log attribute definitions that will be added to the table update request
        log.info("Attribute definitions for GSI {}: {}", gsiName, attributeDefinitionsBuilder);
        
        // Build UpdateTableRequest 
        final var updateRequest = UpdateTableRequest.builder()
            .tableName(tableName)
            .attributeDefinitions(attributeDefinitionsBuilder)
            .globalSecondaryIndexUpdates(
                GlobalSecondaryIndexUpdate.builder()
                    .create(createGsiAction)
                    .build()
            )
            .build();
        
        client.updateTable(updateRequest);
        waitForTableActive(client, tableName);
        log.info("Created GSI {} for table {}", gsiName, tableName);
    }
    
    /**
     * Enables Time To Live (TTL) on a DynamoDB table for the specified attribute.
     *
     * @param client the DynamoDbClient
     * @param tableName the table name
     * @param ttlAttributeName the name of the attribute to use for TTL
     * @throws IllegalArgumentException if any argument is null
     * @since 1.0
     */
    public static void enableTimeToLive(
        final DynamoDbClient client,
        final String tableName,
        final String ttlAttributeName
    ) {
        if (client == null) {
            throw new IllegalArgumentException("client must not be null");
        }
        if (tableName == null) {
            throw new IllegalArgumentException("tableName must not be null");
        }
        if (ttlAttributeName == null) {
            throw new IllegalArgumentException("ttlAttributeName must not be null");
        }
        
        final var describeTtl = client.describeTimeToLive(
            DescribeTimeToLiveRequest.builder().tableName(tableName).build());
        final var status = describeTtl.timeToLiveDescription().timeToLiveStatus();

        if (TimeToLiveStatus.ENABLED.equals(status)) {
            log.info("TTL already enabled on table '{}' (attribute={})", tableName, ttlAttributeName);
            return;
        }

        log.info("Enabling TTL on table '{}' for attribute '{}'", tableName, ttlAttributeName);
        client.updateTimeToLive(UpdateTimeToLiveRequest.builder()
            .tableName(tableName)
            .timeToLiveSpecification(TimeToLiveSpecification.builder()
                .attributeName(ttlAttributeName)
                .enabled(true)
                .build())
            .build());
        log.info("TTL enabled on table '{}' for attribute '{}'", tableName, ttlAttributeName);
    }
    
    /**
     * Enables DynamoDB Streams on a table with the specified view type.
     *
     * @param client the DynamoDbClient
     * @param tableName the table name
     * @param streamViewType the stream view type (e.g., NEW_IMAGE, OLD_IMAGE, NEW_AND_OLD_IMAGES, KEYS_ONLY)
     * @throws IllegalArgumentException if any argument is null
     * @since 1.0
     */
    public static void enableStreams(
        final DynamoDbClient client,
        final String tableName,
        final StreamViewType streamViewType
    ) {
        if (client == null) {
            throw new IllegalArgumentException("client must not be null");
        }
        if (tableName == null) {
            throw new IllegalArgumentException("tableName must not be null");
        }
        if (streamViewType == null) {
            throw new IllegalArgumentException("streamViewType must not be null");
        }
        
        final var describe = client.describeTable(DescribeTableRequest.builder().tableName(tableName).build());
        final var currentSpec = describe.table().streamSpecification();

        if (currentSpec != null && Boolean.TRUE.equals(currentSpec.streamEnabled())
            && streamViewType.equals(currentSpec.streamViewType())) {
            // Already enabled with the desired view type
            log.info("Streams already enabled on table '{}' with view type {}", tableName, streamViewType);
            return;
        }

        log.info("Enabling streams on table '{}' with view type {}", tableName, streamViewType);
        client.updateTable(UpdateTableRequest.builder()
            .tableName(tableName)
            .streamSpecification(StreamSpecification.builder()
                .streamEnabled(true)
                .streamViewType(streamViewType)
                .build())
            .build());

        waitForTableActive(client, tableName);
        log.info("Streams enabled on table '{}' with view type {}", tableName, streamViewType);
    }
}