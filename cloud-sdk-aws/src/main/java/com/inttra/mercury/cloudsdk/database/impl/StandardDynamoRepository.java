package com.inttra.mercury.cloudsdk.database.impl;

import com.inttra.mercury.cloudsdk.database.api.EntityMapper;
import com.inttra.mercury.cloudsdk.database.api.QuerySpec;
import com.inttra.mercury.cloudsdk.database.api.id.EntityId;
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
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;


@Slf4j
public class StandardDynamoRepository<T, ID extends EntityId> 
    extends AbstractDynamoRepository<T, ID> {
    
    /**
     * The DynamoDB client used to interact with the AWS DynamoDB service.
     * This client is responsible for executing all DynamoDB operations such as
     * queries, scans, and updates.
     */
    private final DynamoDbClient dynamoDbClient;
    
    /**
     * The name of the DynamoDB table associated with this repository.
     * This table is the primary data source for all operations performed by the repository.
     */
    private final String tableName;
    
    /**
     * The entity mapper responsible for converting between domain objects and
     * DynamoDB attribute maps. This mapper ensures that entities are correctly
     * serialized and deserialized during database operations.
     *
     */
    private final EntityMapper<T, ID> entityMapper;
    
    /**
     * The configuration settings for the DynamoDB repository.
     * This configuration includes options such as enabling scans and other
     * repository-specific behaviors.
     */
    private final DynamoRepositoryConfig repositoryConfig;
    
    /**
     * Constructs a new instance of the {@code StandardDynamoRepository}.
     * This repository provides CRUD operations and query capabilities for entities
     * stored in a DynamoDB table.
     *
     * @param dynamoDbClient the DynamoDB client used to interact with the AWS DynamoDB service;
     *                       must not be {@code null}
     * @param tableName the name of the DynamoDB table associated with this repository;
     *                  must not be {@code null}
     * @param entityMapper the entity mapper responsible for converting between domain objects
     *                     and DynamoDB attribute maps; must not be {@code null}
     * @param repositoryConfig the configuration settings for the DynamoDB repository;
     *                         must not be {@code null}
     * @throws IllegalArgumentException if any of the parameters are {@code null}
     * @since 1.0
     */
    public StandardDynamoRepository(
        final DynamoDbClient dynamoDbClient, 
        final String tableName,
        final EntityMapper<T, ID> entityMapper, 
        final DynamoRepositoryConfig repositoryConfig) {
        super(entityMapper, dynamoDbClient, tableName);
        
        if (dynamoDbClient == null) {
            throw new IllegalArgumentException("dynamoDbClient cannot be null");
        }
        if (tableName == null) {
            throw new IllegalArgumentException("tableName cannot be null");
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
     * Sets the value of a specified field in the given entity instance.
     *
     * <p>This method uses reflection to assign a value to a field in the provided
     * entity instance. Special handling is applied for fields of type {@link Date}
     * and {@link java.time.OffsetDateTime} to ensure proper conversion of the input value.</p>
     *
     * @param instance the entity instance whose field is to be set; must not be {@code null}
     * @param field the field to set the value for; must not be {@code null}
     * @param value the value to assign to the field; may be {@code null}
     * @throws IllegalAccessException if the field cannot be accessed
     * @throws IllegalArgumentException if the {@code instance} or {@code field} is {@code null}
     * @since 1.0
     */
    @Override
    public Optional<T> findById(final ID id) {
        if (id == null) {
            throw new IllegalArgumentException("partitionKey cannot be null");
        }
        if (!id.isValid()) {
            throw new IllegalArgumentException("partition key is not valid");
        }
        
        final Map<String, AttributeValue> keyMap = buildKeyMap(id);
        return getEntityItem(keyMap);
    }
    
    /**
     * Retrieves an entity from the DynamoDB table using a specified key map.
     * The entity is constructed using the {@code EntityMapper} after converting
     * the attribute map from the response.
     *
     * @param keyMap the map containing the attributes used as the key to identify the entity;
     *               must not be null and must follow the key structure required by the DynamoDB table
     * @return an {@code Optional} containing the retrieved entity if found; otherwise, an empty {@code Optional}
     * @throws IllegalArgumentException if the {@code keyMap} is null or does not comply with the required key structure
     */
    private Optional<T> getEntityItem(Map<String, AttributeValue> keyMap) {
        
        final GetItemRequest getItemRequest = GetItemRequest.builder()
            .tableName(tableName)
            .key(keyMap)
            .build();
        
        final GetItemResponse response = dynamoDbClient.getItem(getItemRequest);
        
        if (response.hasItem()) {
            final Map<String, CloudAttributeValue> cavMap = CloudAttributeValueConverter.fromAwsMap(response.item());
            final T item = (T) entityMapper.fromAttributeMap(cavMap);
            return Optional.of(item);
        }
        return Optional.empty();
    }
    
    /**
     * Retrieves all entities from the DynamoDB table based on the provided IDs.
     * This method fetches the associated items by their IDs, maps the results
     * back to the entity representation, and returns the list of entities.
     * 
     * Uses DynamoDb's BatchGetItem to optimize
     *
     * @param ids an iterable collection of IDs used to identify and retrieve entities; must not be null
     * @return a list of entities corresponding to the provided IDs; if no matching entities are found, an empty list is returned
     * @throws IllegalArgumentException if the {@code ids} parameter is null
     * @throws IllegalStateException if the partition key name is missing from the {@code EntityMapper} configuration
     */
    public List<T> findAll(final Iterable<ID> ids) {
        if (ids == null) {
            throw new IllegalArgumentException("ids must not be null");
        }
        
        final List<Map<String, AttributeValue>> keyMaps = StreamSupport.stream(ids.spliterator(), false)
            .filter(Objects::nonNull)
            .map(this::buildKeyMap)
            .toList();
        
        if (keyMaps.isEmpty()) {
            return List.of();
        }
        
        final Map<String, KeysAndAttributes> requestItems = Map.of(
            tableName,
            KeysAndAttributes.builder().keys(keyMaps).build()
        );
        
        final BatchGetItemResponse response = dynamoDbClient.batchGetItem(b -> b.requestItems(requestItems));
        final List<Map<String, AttributeValue>> items = response.responses().getOrDefault(tableName, List.of());
        
        return items.stream()
            .map(CloudAttributeValueConverter::fromAwsMap)
            .map(entityMapper::fromAttributeMap)
            .collect(Collectors.toList());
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
    public <S extends T> S save(final S item) {
        if (item == null) {
            throw new IllegalArgumentException("item cannot be null");
        }
        
        // Extract keys using the entityMapper
        final String partitionKeyName = entityMapper.getPartitionKeyName();
        final String sortKeyName = entityMapper.getSortKeyName();
        
        // Convert the entity to a map of CloudAttributeValue
        Map<String, CloudAttributeValue> cavMap = entityMapper.toAttributeMap(item);
        
        if (partitionKeyName == null 
            || !cavMap.containsKey(partitionKeyName) 
                || cavMap.get(partitionKeyName) == null 
                    || cavMap.get(partitionKeyName).getValue() == null) {
            throw new IllegalArgumentException("partition key cannot be null");
        }
        
        if (sortKeyName != null && 
            (!cavMap.containsKey(sortKeyName) 
                || cavMap.get(sortKeyName) == null 
                    || cavMap.get(sortKeyName).getValue() == null)) {
            throw new IllegalArgumentException("sort key cannot be null");
        }
        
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
        return item;
    }
    
    /**
     * Saves the entity only if it does not already exist.
     *
     * @param entity The entity to save
     * @return The saved entity
     * @throws IllegalArgumentException if an entity is null
     */
    public <S extends T> java.util.Optional<S> saveIfNotExist(final S entity) {
        if (entity == null) {
            throw new IllegalArgumentException("entity must not be null");
        }

        final ID id = entityMapper.extractId(entity);
        if (id == null) {
            throw new IllegalArgumentException("entity id cannot be null");
        }
        if (!idIsValid(id)) {
            throw new IllegalArgumentException("entity id is not valid");
        }

        // Convert the entity to attribute map for put
        final Map<String, CloudAttributeValue> cavMap = entityMapper.toAttributeMap(entity);
        final Map<String, AttributeValue> itemAttributes = cavMap.entrySet().stream()
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                entry -> CloudAttributeValueConverter.toAws(entry.getValue())
            ));

        final String pkName = entityMapper.getPartitionKeyName();
        if (pkName == null || pkName.isEmpty()) {
            throw new IllegalStateException("Partition key name is not configured in EntityMapper");
        }

        final String conditionExpression = "attribute_not_exists(#pk)";
        final Map<String, String> exprNames = Map.of("#pk", pkName);

        final PutItemRequest putReq = PutItemRequest.builder()
            .tableName(tableName)
            .item(itemAttributes)
            .conditionExpression(conditionExpression)
            .expressionAttributeNames(exprNames)
            .build();

        try {
            dynamoDbClient.putItem(putReq);
            return java.util.Optional.of(entity);
        } catch (software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException e) {
            log.debug("Conditional put failed - item already exists for id {}", id);
            return java.util.Optional.empty();
        }
    }

    // helper to check id validity (keeps behavior similar to other code paths)
    private boolean idIsValid(final ID id) {
        return id != null && id.isValid();
    }
    
    /**
     * Saves a collection of entities to the DynamoDB table.
     *
     * <p>This method iterates over the provided entities, validates them, and saves each entity
     * individually. The saved entities are collected into a list and returned. If the input
     * collection is empty, an empty list is returned.</p>
     *
     * @param entities the collection of entities to save; must not be {@code null} and must not contain {@code null} elements
     * @param <S> the type of the entities being saved, which must extend the repository's entity type {@code T}
     * @return a list of saved entities; if the input collection is empty, an empty list is returned
     * @throws IllegalArgumentException if the {@code entities} parameter is {@code null} or contains {@code null} elements
     * @since 1.0
     */
    @Override
    public <S extends T> List<S> save(final Iterable<S> entities) {
        if (entities == null) {
            throw new IllegalArgumentException("entities cannot be null");
        }
        
        final List<S> entityList = collectEntities(entities);
        if (entityList.isEmpty()) {
            return List.of();
        }
        
        processBatchWrites(entityList);
        return entityList;
    }
    
    /**
     * Collects entities from the provided iterable and saves each entity individually.
     *
     * <p>This method iterates over the given {@code entities}, validates that none of them
     * are {@code null}, and saves each entity using the {@link #save(Object)} method. The
     * saved entities are added to a list, which is then returned. If the input iterable
     * is empty, an empty list is returned.</p>
     *
     * @param entities the iterable collection of entities to collect and save; must not be {@code null}
     * @param <S> the type of the entities being collected, which must extend the repository's entity type {@code T}
     * @return a list of saved entities; if the input iterable is empty, an empty list is returned
     * @throws IllegalArgumentException if the {@code entities} parameter is {@code null} or contains {@code null} elements
     * @since 1.0
     */
    private <S extends T> List<S> collectEntities(Iterable<S> entities) {
        final List<S> entityList = new ArrayList<>();
        for (final S entity : entities) {
            if (entity == null) {
                throw new IllegalArgumentException("entity cannot be null");
            }
            entityList.add(save(entity));
        }
        return entityList;
    }
    
    /**
     * Processes a list of entities in batches and writes them to the DynamoDB table.
     *
     * <p>This method divides the provided list of entities into smaller batches, each
     * of a size defined by {@code DynamoDbConstants.BATCH_WRITE_LIMIT}. Each batch is
     * then processed using the {@link #processWriteBatch(List)} method. This ensures
     * compliance with DynamoDB's batch write limits and optimizes performance.</p>
     *
     * @param entityList the list of entities to be processed in batches; must not be {@code null}
     * @param <S> the type of the entities being processed, which must extend the repository's entity type {@code T}
     * @throws IllegalArgumentException if the {@code entityList} parameter is {@code null}
     * @since 1.0
     * @see #processWriteBatch(List)
     */
    private <S extends T> void processBatchWrites(List<S> entityList) {
        final int batchSize = DynamoDbConstants.BATCH_WRITE_LIMIT;
        
        for (int i = 0; i < entityList.size(); i += batchSize) {
            final List<S> batch = entityList.subList(i, Math.min(i + batchSize, entityList.size()));
            processWriteBatch(batch);
        }
    }
    
    /**
     * Processes a batch of write requests for the given list of entities.
     *
     * <p>This method creates a list of {@link WriteRequest} objects for the provided batch of entities
     * and attempts to execute the batch write operation using the DynamoDB client. If any items
     * remain unprocessed after the operation, retries are performed with exponential backoff
     * until either all items are processed or the maximum retry limit is reached.</p>
     *
     * <p>If some items cannot be processed after all retries, a warning is logged.</p>
     *
     * @param batch the list of entities to be written to the DynamoDB table; must not be {@code null}
     * @param <S> the type of the entities being processed, which must extend the repository's entity type {@code T}
     * @throws IllegalArgumentException if the {@code batch} parameter is {@code null} or contains {@code null} elements
     * @since 1.0
     */
    private <S extends T> void processWriteBatch(List<S> batch) {
        final List<WriteRequest> writeRequests = createWriteRequests(batch);
        Map<String, List<WriteRequest>> requestItems = Map.of(tableName, writeRequests);
        
        RetryPolicy retryPolicy = new RetryPolicy(DynamoDbConstants.MAX_RETRIES);
        while (!requestItems.isEmpty() && !retryPolicy.isExhausted()) {
            requestItems = executeWriteRequest(requestItems, retryPolicy);
        }
        
        if (!requestItems.isEmpty()) {
            log.warn("Some items could not be saved after {} attempts: {}",
                DynamoDbConstants.MAX_RETRIES, requestItems);
        }
    }
    
    /**
     * Creates a list of {@link WriteRequest} objects for the given batch of entities.
     *
     * <p>This method converts each entity in the provided batch into a {@link WriteRequest}
     * by mapping its attributes using the {@link EntityMapper}. The resulting list of
     * {@link WriteRequest} objects can be used for batch write operations in DynamoDB.</p>
     *
     * @param <S> the type of the entities in the batch, which must extend the repository's entity type {@code T}
     * @param batch the list of entities to be converted into {@link WriteRequest} objects; must not be {@code null}
     * @return a list of {@link WriteRequest} objects corresponding to the provided batch of entities
     * @throws IllegalArgumentException if the {@code batch} parameter is {@code null}
     * @since 1.0
     */
    private <S extends T> List<WriteRequest> createWriteRequests(List<S> batch) {
        return batch.stream()
            .map(this::createWriteRequest)
            .toList();
    }
    
    /**
     * Creates a {@link WriteRequest} object for the given entity.
     *
     * <p>This method converts the provided entity into a map of {@link CloudAttributeValue}
     * using the {@link EntityMapper}, and then transforms it into a map of {@link AttributeValue}.
     * The resulting {@link WriteRequest} is configured for a put operation, which can be used
     * in batch write operations in DynamoDB.</p>
     *
     * @param <S> the type of the entity, which must extend the repository's entity type {@code T}
     * @param item the entity to be converted into a {@link WriteRequest}; must not be {@code null}
     * @return a {@link WriteRequest} object representing the provided entity
     * @throws IllegalArgumentException if the {@code item} parameter is {@code null}
     * @since 1.0
     */
    private <S extends T> WriteRequest createWriteRequest(S item) {
        final Map<String, CloudAttributeValue> cavMap = entityMapper.toAttributeMap(item);
        final Map<String, AttributeValue> itemAttributes = cavMap.entrySet().stream()
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                entry -> CloudAttributeValueConverter.toAws(entry.getValue())
            ));
        
        return WriteRequest.builder()
            .putRequest(b -> b.item(itemAttributes))
            .build();
    }
    
    /**
     * Executes a batch write request to DynamoDB and handles unprocessed items.
     *
     * <p>This method sends a batch write request to DynamoDB using the provided map of
     * {@link WriteRequest} objects. If any items remain unprocessed after the request,
     * they are returned for further retries. The method also applies a retry policy
     * to handle transient failures.</p>
     *
     * @param requestItems a map where the key is the table name and the value is a list of
     *                     {@link WriteRequest} objects to be written; must not be {@code null}
     * @param retryPolicy the retry policy to apply for handling unprocessed items; must not be {@code null}
     * @return a map of unprocessed {@link WriteRequest} objects, where the key is the table name
     *         and the value is a list of unprocessed requests; if all items are processed, the map is empty
     * @throws IllegalArgumentException if {@code requestItems} or {@code retryPolicy} is {@code null}
     * @since 1.0
     */
    private Map<String, List<WriteRequest>> executeWriteRequest(
        Map<String, List<WriteRequest>> requestItems,
        RetryPolicy retryPolicy) {
        
        final var response = dynamoDbClient.batchWriteItem(b -> b.requestItems(requestItems));
        final Map<String, List<WriteRequest>> unprocessedItems = response.unprocessedItems();
        
        if (!unprocessedItems.isEmpty()) {
            retryPolicy.backoff();
        }
        
        return unprocessedItems;
    }
    
    /**
     * A retry policy for handling transient failures during batch operations.
     *
     * <p>This class provides a mechanism to track the number of retry attempts
     * and apply exponential backoff between retries. It is used to ensure that
     * operations are retried a limited number of times before giving up.</p>
     *
     * @since 1.0
     */
    private static class RetryPolicy {
        /**
         * The maximum number of retry attempts allowed.
         */
        private final int maxRetries;
        
        /**
         * The current number of retry attempts made.
         */
        private int attempts;
        
        /**
         * Constructs a new {@code RetryPolicy} with the specified maximum number of retries.
         *
         * @param maxRetries the maximum number of retry attempts; must be greater than zero
         */
        RetryPolicy(int maxRetries) {
            this.maxRetries = maxRetries;
            this.attempts = 0;
        }
        
        /**
         * Checks if the retry policy has been exhausted.
         *
         * @return {@code true} if the number of attempts has reached the maximum retries; {@code false} otherwise
         */
        boolean isExhausted() {
            return attempts >= maxRetries;
        }
        
        /**
         * Applies a backoff delay before the next retry attempt.
         *
         * <p>The delay increases exponentially with each attempt. If the thread is interrupted
         * during the delay, the method will rethrow the {@link RuntimeException}.</p>
         *
         * @throws RuntimeException if the thread is interrupted during the backoff delay
         */
        void backoff() {
            attempts++;
            try {
                Thread.sleep(calculateBackoffMillis());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Interrupted during batch save retry", e);
            }
        }
        
        /**
         * Calculates the backoff delay in milliseconds based on the current attempt.
         *
         * @return the backoff delay in milliseconds
         */
        private long calculateBackoffMillis() {
            return 100L * attempts; // Exponential backoff
        }
    }
    
    private static class DynamoDbConstants {
        static final int BATCH_WRITE_LIMIT = 25;
        static final int MAX_RETRIES = 5;
        
        private DynamoDbConstants() {} // Prevent instantiation
    }
    
    /**
     * Checks if an entity with the given ID exists.
     *
     * @param id The entity ID
     * @return true if entity exists, false otherwise
     * @throws IllegalArgumentException if id is null
     */
    @Override
    public boolean exists(final ID id) {
        if (id == null) {
            throw new IllegalArgumentException("id must not be null");
        }
        return findById(id).isPresent();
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
        
        final QueryRequest.Builder requestBuilder = QueryRequest.builder()
            .tableName(querySpec.getTableName())
            .consistentRead(querySpec.isConsistentRead());
        
        Optional.ofNullable(querySpec.getIndexName())
            .filter(index -> !index.isEmpty())
            .ifPresent(requestBuilder::indexName);
        
        Optional.ofNullable(querySpec.getLimit())
            .filter(limit -> limit > 0)
            .ifPresent(requestBuilder::limit);
        
        requestBuilder.scanIndexForward(querySpec.isScanForward());
        
        final Map<String, String> attributeNames = new HashMap<>();
        final Map<String, AttributeValue> attributeValues = new HashMap<>();
        
        final String keyConditionExpression = buildKeyConditionExpression(querySpec, attributeNames, attributeValues);
        requestBuilder.keyConditionExpression(keyConditionExpression);
        
        Optional.ofNullable(querySpec.getFilterExpression())
            .filter(filter -> !filter.isEmpty())
            .ifPresent(requestBuilder::filterExpression);
        
        if (!attributeNames.isEmpty()) {
            requestBuilder.expressionAttributeNames(attributeNames);
        }
        if (!attributeValues.isEmpty()) {
            requestBuilder.expressionAttributeValues(attributeValues);
        }
        
        final QueryRequest queryRequest = requestBuilder.build();
        final var response = dynamoDbClient.query(queryRequest);
        
        return response.hasItems()
            ? response.items().stream()
            .map(CloudAttributeValueConverter::fromAwsMap)
            .map(entityMapper::fromAttributeMap)
            .collect(Collectors.toList())
            : List.of();
    }
    
    /**
     * Builds the key condition expression for the query.
     *
     * @param querySpec the query specification
     * @param attributeNames the map of attribute names
     * @param attributeValues the map of attribute values
     * @return the key condition expression
     */
    private String buildKeyConditionExpression(
        final QuerySpec querySpec,
        final Map<String, String> attributeNames,
        final Map<String, AttributeValue> attributeValues) {
        
        final String queryExpression = querySpec.getQueryExpression();
        
        if (querySpec.getQueryExpression() != null && !querySpec.getQueryExpression().isEmpty()) {
            // Merge all attribute names and values for a raw expression
            if (querySpec.getFilterExpressions() != null) {
                attributeNames.putAll(querySpec.getFilterExpressions());
            }
            if (querySpec.getExpressionAttributeValues() != null) {
                querySpec.getExpressionAttributeValues().forEach((k, v) ->
                    attributeValues.put(k, CloudAttributeValueConverter.toAws(v))
                );
            }
            return queryExpression;
        }
        
        final String partitionKeyName = querySpec.getPartitionKeyName();
        final CloudAttributeValue partitionKeyValue = querySpec.getPartitionKeyValue();
        
        if (partitionKeyName == null || partitionKeyValue == null || partitionKeyValue.getValue() == null) {
            throw new IllegalArgumentException("partition key and value must not be null");
        }
        
        final String partitionKeyPlaceholder = "#" + partitionKeyName;
        final String partitionValuePlaceholder = ":" + partitionKeyName + "val";
        attributeNames.put(partitionKeyPlaceholder, partitionKeyName);
        attributeValues.put(partitionValuePlaceholder, CloudAttributeValueConverter.toAws(partitionKeyValue));
        
        final StringBuilder keyCondition = new StringBuilder(partitionKeyPlaceholder + " = " + partitionValuePlaceholder);
        
        if (querySpec.getSortKeyName() != null && querySpec.getSortKeyValue() != null
            && querySpec.getSortKeyValue().getValue() != null) {
            final String sortKeyName = querySpec.getSortKeyName();
            final String sortKeyPlaceholder = "#" + sortKeyName;
            final String sortValuePlaceholder = ":" + sortKeyName + "val";
            attributeNames.put(sortKeyPlaceholder, sortKeyName);
            attributeValues.put(sortValuePlaceholder, CloudAttributeValueConverter.toAws(querySpec.getSortKeyValue()));
            keyCondition.append(" AND ").append(sortKeyPlaceholder).append(" = ").append(sortValuePlaceholder);
        }
        
        // Always merge filter expressions and attribute values
        if (querySpec.getFilterExpressions() != null) {
            attributeNames.putAll(querySpec.getFilterExpressions());
        }
        if (querySpec.getExpressionAttributeValues() != null) {
            querySpec.getExpressionAttributeValues().forEach((k, v) ->
                attributeValues.put(k, CloudAttributeValueConverter.toAws(v))
            );
        }
        
        return keyCondition.toString();
    }
    
    /**
     * Retrieves all entities from the DynamoDB table.
     *
     * <p>This method performs a scan operation on the DynamoDB table to fetch all items.
     * By default, the scan operation is disabled for performance reasons and must be
     * explicitly enabled in the repository configuration. If the scan is enabled, the
     * method converts the retrieved items into entity objects using the {@link EntityMapper}.
     * If the scan is disabled, a warning is logged, and an empty list is returned.</p>
     *
     * @return a list of all entities in the DynamoDB table; if the scan is disabled or no items are found, an empty list is returned
     * @since 1.0
     * @see EntityMapper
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
                final T entity = (T) entityMapper.fromAttributeMap(cavMap);
                results.add(entity);
            }
            return results;
        } else {
            log.warn("Find all unpaginated scan is disabled for the entity. Please enable it explicitly in DAO.");
            return List.of();
        }
    }
    
    /**
     * Deletes an entity from the DynamoDB table by its ID.
     *
     * <p>This method constructs a key map using the provided ID and sends a delete request
     * to the DynamoDB table. If the ID is null or invalid, an {@link IllegalArgumentException}
     * is thrown.</p>
     *
     * @param id the ID of the entity to delete; must not be {@code null} and must be valid
     * @throws IllegalArgumentException if the {@code id} is {@code null} or invalid
     * @since 1.0
     */
    @Override
    public void deleteById(final ID id) {
        if (id == null) {
            throw new IllegalArgumentException("id cannot be null");
        }
        if (!id.isValid()) {
            throw new IllegalArgumentException("id is not valid");
        }
        final Map<String, AttributeValue> keyMap = buildKeyMap(id);
        dynamoDbClient.deleteItem(b -> b.tableName(tableName).key(keyMap));
    }
    
    /**
     * Deletes the specified entity from the DynamoDB table.
     *
     * <p>This method extracts the ID of the provided entity using the {@link EntityMapper},
     * validates the ID, and constructs a key map for the delete operation. If the entity
     * or its ID is null or invalid, an {@link IllegalArgumentException} is thrown.</p>
     *
     * @param item the entity to delete; must not be {@code null} and must have a valid ID
     * @throws IllegalArgumentException if the {@code item} is {@code null} or its ID is invalid
     * @since 1.0
     */
    @Override
    public void delete(T item) {
        if (item == null) {
            throw new IllegalArgumentException("item cannot be null");
        }
//        
        final ID id = (ID) entityMapper.extractId(item);
        if (id == null || !id.isValid()) {
            throw new IllegalArgumentException("item does not have a valid ID");
        }
        final Map<String, AttributeValue> keyMap = buildKeyMap(id);
        dynamoDbClient.deleteItem(b -> b.tableName(tableName).key(keyMap));
    }
    
    /**
     * Deletes multiple entities from the DynamoDB table.
     *
     * <p>This method iterates over the provided collection of entities and deletes each entity
     * individually by calling the {@link #delete(Object)} method. If the collection is null,
     * an {@link IllegalArgumentException} is thrown. If the collection is empty, the method
     * does nothing.</p>
     *
     * @param entities the collection of entities to delete; must not be {@code null} and must not contain {@code null} elements
     * @throws IllegalArgumentException if the {@code entities} parameter is {@code null}
     * @since 1.0
     */
    @Override
    public void delete(Iterable<? extends T> entities) {
        if (entities == null) {
            throw new IllegalArgumentException("entities must not be null");
        }
        for (final T entity : entities) {
            delete(entity);
        }
    }
    
    /**
     * Saves a batch of items to the DynamoDB table.
     *
     * @param items the list of items to save; must not be null or contain null elements
     * @param ignoreDuplicates if true, duplicate items are ignored
     * @param retry if true, retries unprocessed items
     * @return the list of saved items
     * @throws IllegalArgumentException if items is null or contains null elements
     * @since 1.0
     */
    @Override
    public List<T> batchSave(List<T> items, boolean ignoreDuplicates, boolean retry) {
        if (items == null || items.contains(null)) {
            throw new IllegalArgumentException("items cannot be null or contain null elements");
        }
        if (items.isEmpty()) {
            return List.of();
        }
        
        final List<T> itemsToSave = ignoreDuplicates
            ? items.stream().distinct().collect(Collectors.toList())
            : new ArrayList<>(items);
        
        final List<T> savedItems = new ArrayList<>();
        final int batchSize = DynamoDbConstants.BATCH_WRITE_LIMIT;
        
        for (int i = 0; i < itemsToSave.size(); i += batchSize) {
            final List<T> batch = itemsToSave.subList(i, Math.min(i + batchSize, itemsToSave.size()));
            final List<WriteRequest> writeRequests = batch.stream()
                .map(this::createWriteRequest)
                .toList();
            
            Map<String, List<WriteRequest>> requestItems = Map.of(tableName, writeRequests);
            int attempt = 0;
            final int maxRetries = retry ? DynamoDbConstants.MAX_RETRIES : 1;
            
            while (!requestItems.isEmpty() && attempt < maxRetries) {
                final Map<String, List<WriteRequest>> currentRequestItems = requestItems; // Make effectively final
                final var response = dynamoDbClient.batchWriteItem(b -> b.requestItems(currentRequestItems));
                requestItems = response.unprocessedItems();
                attempt++;
                if (!requestItems.isEmpty() && retry) {
                    try {
                        Thread.sleep(100L * attempt);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Interrupted during batch save retry", e);
                    }
                }
            }
            if (requestItems.isEmpty()) {
                savedItems.addAll(batch);
            } else {
                log.warn("Some items could not be saved after {} attempts: {}", maxRetries, requestItems);
            }
        }
        return savedItems;   
    }
    
    /**
     * Retrieves a list of entities from the DynamoDB table based on their IDs.
     *
     * <p>This method uses the {@link #findAll(Iterable)} method to fetch all entities
     * corresponding to the provided list of IDs. If the list of IDs is null, an
     * {@link IllegalArgumentException} is thrown.</p>
     *
     * @param ids the list of IDs used to retrieve the entities; must not be {@code null}
     * @return a list of entities corresponding to the provided IDs; if no matching entities
     *         are found, an empty list is returned
     * @throws IllegalArgumentException if the {@code ids} parameter is {@code null}
     * @since 1.0
     */
    @Override
    public List<T> batchGetByIds(final List<ID> ids) {
        return findAll(ids);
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
        
        final int batchSize = 25; // DynamoDB BatchWriteItem limit
        for (int i = 0; i < items.size(); i += batchSize) {
            final List<T> batch = items.subList(i, Math.min(i + batchSize, items.size()));
            final List<WriteRequest> writeRequests = batch.stream()
                .map(item -> {
                    final ID id = (ID) entityMapper.extractId(item);
                    if (id == null || !id.isValid()) {
                        throw new IllegalArgumentException("item does not have a valid ID");
                    }
                    final Map<String, AttributeValue> key = buildKeyMap(id);
                    return WriteRequest.builder()
                        .deleteRequest(b -> b.key(key))
                        .build();
                })
                .toList();
            
            Map<String, List<WriteRequest>> requestItems = Map.of(tableName, writeRequests);
            
            int maxRetries = 5;
            int attempt = 0;
            while (!requestItems.isEmpty() && attempt < maxRetries) {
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
     * Performs a scan that only projects the requested attributes (comma separated list).
     * This mirrors the contract declared in {@link com.inttra.mercury.cloudsdk.database.api.DatabaseRepository#export(String, Integer)}.
     *
     * @param projectionExpression comma separated list of attributes to project (may be null)
     * @param limit optional maximum number of items to return (may be null)
     * @return list of entities with only the projected attributes populated
     */
    @Override
    public List<T> export(final String projectionExpression, final Integer limit) {
        final ScanRequest.Builder requestBuilder = ScanRequest.builder()
            .tableName(tableName);

        if (limit != null) {
            requestBuilder.limit(limit);
        }

        if (projectionExpression != null && !projectionExpression.isBlank()) {
            requestBuilder.projectionExpression(projectionExpression);
        }

        final var scanResponse = dynamoDbClient.scan(requestBuilder.build());
        if (!scanResponse.hasItems()) {
            return List.of();
        }

        return scanResponse.items().stream()
            .map(CloudAttributeValueConverter::fromAwsMap)
            .map(entityMapper::fromAttributeMap)
            .collect(Collectors.toList());
    }
}
