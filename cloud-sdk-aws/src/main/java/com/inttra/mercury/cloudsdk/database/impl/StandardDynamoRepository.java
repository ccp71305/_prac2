package com.inttra.mercury.cloudsdk.database.impl;

import com.inttra.mercury.cloudsdk.database.api.DatabaseRepository;
import com.inttra.mercury.cloudsdk.database.api.EntityMapper;
import com.inttra.mercury.cloudsdk.database.api.QuerySpec;
import com.inttra.mercury.cloudsdk.database.api.id.CompositeKey;
import com.inttra.mercury.cloudsdk.database.api.id.EntityId;
import com.inttra.mercury.cloudsdk.database.config.DynamoRepositoryConfig;
import com.inttra.mercury.cloudsdk.database.model.CloudAttributeValue;
import com.inttra.mercury.cloudsdk.database.model.CloudAttributeValueConverter;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.core.SdkBytes;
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

import java.lang.reflect.InvocationTargetException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;


@Slf4j
public class StandardDynamoRepository<T, ID extends EntityId> implements DatabaseRepository<T, ID> {
    
    private final DynamoDbClient dynamoDbClient;
    private final String tableName;
    private final EntityMapper<T, ID> entityMapper;
    private final DynamoRepositoryConfig repositoryConfig;
    
    public StandardDynamoRepository(
        final DynamoDbClient dynamoDbClient, 
        final String tableName,
        final EntityMapper<T, ID> entityMapper, 
        final DynamoRepositoryConfig repositoryConfig) {
        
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
    public <S extends T> S saveIfNotExist(final S entity) {
        if (entity == null) {
            throw new IllegalArgumentException("entity must not be null");
        }
        final ID id = entityMapper.extractId(entity);
        
        if (!exists(id)) {
            save(entity);
        }
        return entity;
    }
    
    
    @Override
    public <S extends T> List<S> save(Iterable<S> entities) {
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
    
    private <S extends T> void processBatchWrites(List<S> entityList) {
        final int batchSize = DynamoDbConstants.BATCH_WRITE_LIMIT;
        
        for (int i = 0; i < entityList.size(); i += batchSize) {
            final List<S> batch = entityList.subList(i, Math.min(i + batchSize, entityList.size()));
            processWriteBatch(batch);
        }
    }
    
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
    
    private <S extends T> List<WriteRequest> createWriteRequests(List<S> batch) {
        return batch.stream()
            .map(this::createWriteRequest)
            .toList();
    }
    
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
    
    private static class RetryPolicy {
        private final int maxRetries;
        private int attempts;
        
        RetryPolicy(int maxRetries) {
            this.maxRetries = maxRetries;
            this.attempts = 0;
        }
        
        boolean isExhausted() {
            return attempts >= maxRetries;
        }
        
        void backoff() {
            attempts++;
            try {
                Thread.sleep(calculateBackoffMillis());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Interrupted during batch save retry", e);
            }
        }
        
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
    
    @Override
    public long count() {
        final var response = dynamoDbClient.describeTable(b -> b.tableName(tableName));
        return response.table().itemCount();
    }
    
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
//        
        final ID id = (ID) entityMapper.extractId(item);
        if (id == null || !id.isValid()) {
            throw new IllegalArgumentException("item does not have a valid ID");
        }
        final Map<String, AttributeValue> keyMap = buildKeyMap(id);
        dynamoDbClient.deleteItem(b -> b.tableName(tableName).key(keyMap));
    }
    
    @Override
    public List<T> batchSave(List<T> items, boolean ignoreDuplicates, boolean retry) {
        return Collections.emptyList(); // TODO
    }
    
    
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
        
        final String tableName = querySpec.getTableName();
        if (tableName == null) {
            throw new IllegalArgumentException("tableName cannot be null");
        }
        
        // set READ Behavior 
        QueryRequest.Builder requestBuilder = QueryRequest.builder()
            .tableName(tableName)
            .consistentRead(querySpec.isConsistentRead());
        
        // Set the index name if present
        if (querySpec.getIndexName() != null && !querySpec.getIndexName().isEmpty()) {
            requestBuilder.indexName(querySpec.getIndexName());
        }
        
        // Set limit if present 
        if (querySpec.getLimit() != null && querySpec.getLimit() > 0) {
            requestBuilder.limit(querySpec.getLimit());
        }
        
        // Set scan direction if present
        if (querySpec.isScanForward()) {
            requestBuilder.scanIndexForward(querySpec.isScanForward());
        }
        
        // Prepare attribute names and values
        final Map<String, String> expressionAttributeNames = new HashMap<>();
        final Map<String, AttributeValue> expressionAttributeValues = new HashMap<>();
        
        // Key condition expression logic
        String keyConditionExpression = null;
        if (querySpec.getQueryExpression() != null && !querySpec.getQueryExpression().isEmpty()) {
            keyConditionExpression = querySpec.getQueryExpression();
            // Merge all attribute names and values for a raw expression
            if (querySpec.getFilterExpressions() != null) {
                expressionAttributeNames.putAll(querySpec.getFilterExpressions());
            }
            if (querySpec.getExpressionAttributeValues() != null) {
                querySpec.getExpressionAttributeValues().forEach((k, v) ->
                    expressionAttributeValues.put(k, CloudAttributeValueConverter.toAws(v))
                );
            }
        } else {
            // Default key condition construction
            final String partitionKeyName = querySpec.getPartitionKeyName();
            final CloudAttributeValue partitionKeyValue = querySpec.getPartitionKeyValue();
            
            if (partitionKeyName == null || partitionKeyValue == null || partitionKeyValue.getValue() == null) {
                throw new IllegalArgumentException("partition key and value must not be null");
            }
            
            final String partitionKeyPlaceholder = "#" + partitionKeyName;
            final String partitionValuePlaceholder = ":" + partitionKeyName + "val";
            expressionAttributeNames.put(partitionKeyPlaceholder, partitionKeyName);
            expressionAttributeValues.put(partitionValuePlaceholder, CloudAttributeValueConverter.toAws(partitionKeyValue));
            
            final StringBuilder keyCondition = new StringBuilder(partitionKeyPlaceholder + " = " + partitionValuePlaceholder);
            
            if (querySpec.getSortKeyName() != null && querySpec.getSortKeyValue() != null && querySpec.getSortKeyValue().getValue() != null) {
                final String sortKeyName = querySpec.getSortKeyName();
                final String sortKeyPlaceholder = "#" + sortKeyName;
                final String sortValuePlaceholder = ":" + sortKeyName + "val";
                expressionAttributeNames.put(sortKeyPlaceholder, sortKeyName);
                expressionAttributeValues.put(sortValuePlaceholder, CloudAttributeValueConverter.toAws(querySpec.getSortKeyValue()));
                keyCondition.append(" AND ").append(sortKeyPlaceholder).append(" = ").append(sortValuePlaceholder);
            }
            keyConditionExpression = keyCondition.toString();
            
            // Merge filter attribute names and values
            if (querySpec.getFilterExpressions() != null) {
                expressionAttributeNames.putAll(querySpec.getFilterExpressions());
            }
            if (querySpec.getExpressionAttributeValues() != null) {
                querySpec.getExpressionAttributeValues().forEach((k, v) ->
                    expressionAttributeValues.put(k, CloudAttributeValueConverter.toAws(v))
                );
            }
        }
        
        // Set a key condition expression
        requestBuilder.keyConditionExpression(keyConditionExpression);
        
        // Set filter expression if present
        if (querySpec.getFilterExpression() != null && !querySpec.getFilterExpression().isEmpty()) {
            requestBuilder.filterExpression(querySpec.getFilterExpression());
        }
        
        // Set attribute names and values if present
        if (!expressionAttributeNames.isEmpty()) {
            requestBuilder.expressionAttributeNames(expressionAttributeNames);
        }
        if (!expressionAttributeValues.isEmpty()) {
            requestBuilder.expressionAttributeValues(expressionAttributeValues);
        }
        
        final QueryRequest queryRequest = requestBuilder.build();
        System.out.println("Query Request: ");
        System.out.println(queryRequest.toString());
        final var response = dynamoDbClient.query(queryRequest);
        
        if (!response.hasItems()) {
            return List.of();
        }
        
        return response.items().stream()
            .map(CloudAttributeValueConverter::fromAwsMap)
            .map(entityMapper::fromAttributeMap)
            .collect(Collectors.toList());
    }
    
    /**
     * Deletes all entities in the table.
     *
     */
    public void deleteAll() {
        final List<T> allItems = findAll();
        batchDelete(allItems);
    }
    
    /**
     * Builds a DynamoDB key map from the given EntityId.
     * Supports both partition-only and composite keys.
     *
     * @param id the entity identifier
     * @return the key map for DynamoDB operations
     */
    private Map<String, AttributeValue> buildKeyMap(final EntityId id) {
        final Map<String, AttributeValue> keyMap = new HashMap<>();
        final String partitionKeyName = entityMapper.getPartitionKeyName();
        if (partitionKeyName == null) {
            throw new IllegalStateException("Partition key name cannot be null. Check your EntityMapper configuration.");
        }
        
        Object partitionKeyValue;
        Object sortKeyValue = null;
        
        if (id instanceof CompositeKey<?, ?> compositeKey) {
            partitionKeyValue = compositeKey.getPartitionKey();
            sortKeyValue = compositeKey.getSortKey();
            
            final String sortKeyName = entityMapper.getSortKeyName();
            if (sortKeyName == null) {
                throw new IllegalStateException("Sort key name cannot be null for composite key.");
            }
            
            keyMap.put(partitionKeyName, toAttributeValue(partitionKeyValue));
            keyMap.put(sortKeyName, toAttributeValue(sortKeyValue));
        } else {
            // Partition-only key: try to extract via a known method, else fallback to toString()
            partitionKeyValue = extractPartitionKeyValue(id);
            keyMap.put(partitionKeyName, toAttributeValue(partitionKeyValue));
        }
        return keyMap;
    }
    
    /**
     * Attempts to extract the partition key value from an EntityId.
     * If the ID is a known type, extract the value directly; otherwise, fallback to toString().
     *
     * @param id the entity identifier
     * @return the partition key value
     */
    private Object extractPartitionKeyValue(final EntityId id) {
        if (id == null) {
            throw new IllegalArgumentException("Entity ID cannot be null");
        }        
        try {
            // Try to call getPartitionKey() reflectively if present
            final var method = id.getClass().getMethod("getPartitionKey");
            method.setAccessible(true);            
            return method.invoke(id);
        } catch (NoSuchMethodException e) {
            log.debug("getPartitionKey method not found for {}, using toString()", id.getClass().getName());
            return id.toString();
        } catch (IllegalAccessException | InvocationTargetException e) {
            log.warn("Failed to invoke getPartitionKey on {}: {}", id.getClass().getName(), e.getMessage());
            return id.toString();
        }
        
    }
    
    private static AttributeValue toAttributeValue(final Object value) {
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
    
   
}
