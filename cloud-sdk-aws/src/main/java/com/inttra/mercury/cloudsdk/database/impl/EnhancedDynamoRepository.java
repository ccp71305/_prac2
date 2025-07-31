package com.inttra.mercury.cloudsdk.database.impl;

import com.inttra.mercury.cloudsdk.database.api.DatabaseRepository;
import com.inttra.mercury.cloudsdk.database.api.EntityMapper;
import com.inttra.mercury.cloudsdk.database.api.QuerySpec;
import com.inttra.mercury.cloudsdk.database.api.id.CompositeKey;
import com.inttra.mercury.cloudsdk.database.api.id.EntityId;
import com.inttra.mercury.cloudsdk.database.config.DynamoRepositoryConfig;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.BatchGetItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.BatchWriteItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.Page;
import software.amazon.awssdk.enhanced.dynamodb.model.PageIterable;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.ReadBatch;
import software.amazon.awssdk.enhanced.dynamodb.model.ScanEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.WriteBatch;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.lang.reflect.InvocationTargetException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import static java.lang.Thread.sleep;


@Slf4j
public class EnhancedDynamoRepository<T, ID extends EntityId> implements DatabaseRepository<T, ID> {
    final DynamoDbClient dynamoDbClient;
    private final DynamoDbEnhancedClient enhancedClient;
    private final DynamoDbTable<T> table;
    private final Class<T> itemClass;
    private final DynamoRepositoryConfig repositoryConfig;
    private final EntityMapper<T, ID> entityMapper;
    
    
    public EnhancedDynamoRepository(DynamoDbClient dynamoDbClient, DynamoDbEnhancedClient enhancedClient, String tableName, 
                                    Class<T> itemClass,
                                    EntityMapper<T, ID> entityMapper,
                                    DynamoRepositoryConfig repositoryConfig) {
        if (enhancedClient == null) {
            throw new IllegalArgumentException("enhancedClient must not be null");
        }
        if (tableName == null || tableName.isEmpty()) {
            throw new IllegalArgumentException("tableName must not be null or empty");
        }
        if (itemClass == null) {
            throw new IllegalArgumentException("itemClass must not be null");
        }
        if (repositoryConfig == null) {
            throw new IllegalArgumentException("repositoryConfig must not be null");
        }
        if (entityMapper == null) {
            throw new IllegalArgumentException("entityMapper must not be null");
        }
        if (dynamoDbClient == null) {
            throw new IllegalArgumentException("dynamoDbClient must not be null");
        }
        this.dynamoDbClient = dynamoDbClient;
        this.enhancedClient = enhancedClient;
        this.itemClass = itemClass;
        this.table = enhancedClient.table(tableName, TableSchema.fromBean(itemClass));
        this.repositoryConfig = repositoryConfig;
        this.entityMapper = entityMapper;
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
        final Key key = convertToEnhancedKey(keyMap);
        return Optional.ofNullable(table.getItem(key));
    }
    
    @Override
    public List<T> findAll(Iterable<ID> ids) {
        if (ids == null) {
            throw new IllegalArgumentException("ids must not be null");
        }
        final List<Key> keys = StreamSupport.stream(ids.spliterator(), false)
            .filter(Objects::nonNull)
            .map(id -> convertToEnhancedKey(buildKeyMap(id)))
            .collect(Collectors.toList());
        return batchGetByKeys(keys);
    }
    
    private List<T> batchGetByKeys(final List<Key> keys) {
        if (keys.isEmpty()) {
            return Collections.emptyList();
        }
        final ReadBatch.Builder<T> readBatchBuilder = ReadBatch.builder(itemClass)
            .mappedTableResource(table);
        
        keys.forEach(readBatchBuilder::addGetItem);
        
        final BatchGetItemEnhancedRequest batchRequest = BatchGetItemEnhancedRequest.builder()
            .readBatches(readBatchBuilder.build())
            .build();
        return enhancedClient.batchGetItem(batchRequest)
            .resultsForTable(table)
            .stream()
            .collect(Collectors.toList());
    }
    
    private Map<String, AttributeValue> buildKeyMap(final EntityId id) {
        // Same implementation as in StandardDynamoRepository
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
            partitionKeyValue = extractPartitionKeyValue(id);
            keyMap.put(partitionKeyName, toAttributeValue(partitionKeyValue));
        }
        return keyMap;
    }
    
    private static AttributeValue toAttributeValue(final Object value) {
        if (value == null) {
            throw new IllegalArgumentException("partitionKeys must not be null");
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
    
    private Object extractPartitionKeyValue(final EntityId id) {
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
        } catch (IllegalAccessException | InvocationTargetException e) {
            log.warn("Failed to invoke getPartitionKey on {}: {}", id.getClass().getName(), e.getMessage());
            return id.toString();
        }
    }
    
    private Key convertToEnhancedKey(Map<String, AttributeValue> keyMap) {
        Key.Builder keyBuilder = Key.builder();
        
        String partitionKeyName = entityMapper.getPartitionKeyName();
        AttributeValue partitionKeyValue = keyMap.get(partitionKeyName);
        if (partitionKeyValue != null) {
            keyBuilder.partitionValue(extractKeyValue(partitionKeyValue));
        }
        
        String sortKeyName = entityMapper.getSortKeyName();
        if (sortKeyName != null) {
            AttributeValue sortKeyValue = keyMap.get(sortKeyName);
            if (sortKeyValue != null) {
                keyBuilder.sortValue(extractKeyValue(sortKeyValue));
            }
        }
        return keyBuilder.build();
    }
    
    private String extractKeyValue(AttributeValue value) {
        if (value.s() != null) return value.s();
        if (value.n() != null) return value.n();
        if (value.b() != null) return value.b().toString();
        return value.toString();
    }
    
    @Override
    public <S extends T> S save(final S item) {
        if (item == null) {
            throw new IllegalArgumentException("item cannot be null");
        }
        table.putItem(item);
        return item;
    }
    
    @Override
    public boolean exists(final ID id) {
        if (id == null) {
            throw new IllegalArgumentException("id cannot be null");
        }
        return findById(id).isPresent();
    }
    
    @Override
    public long count() {
        return dynamoDbClient.describeTable(b -> b.tableName(table.tableName()))
            .table()
            .itemCount();
    }
    
    public <S extends T> List<S> save(final Iterable<S> entities) {
        if (entities == null) {
            throw new IllegalArgumentException("entities cannot be null");
        }
        final List<S> entityList = new ArrayList<>();
        for (final S entity : entities) {
            if (entity == null) {
                throw new IllegalArgumentException("entities cannot contain null elements");
            }
            save(entity);
            entityList.add(entity);
        }
        return entityList;
    }
    
    public <S extends T> S saveIfNotExist(final S item) {
        if (item == null) {
            throw new IllegalArgumentException("entity must not be null");
        }
        final ID id = entityMapper.extractId(item);
        if (!exists(id)) {
            save(item);
        }
        return item;
    }
    
    /**
     * Retrieves all items from the DynamoDB table using a scan operation.
     * <br>
     * By default, this operation is disabled for safety and must be explicitly enabled in the DAO
     * via {@link DynamoRepositoryConfig#isFindAllUnpaginatedScanEnabled()}.
     * <br>
     * <b>Warning:</b> Scanning large tables is not recommended for production use.
     *
     * @return an unmodifiable {@link List} of all items, or an empty list if scan is disabled
     * @since 1.0.0
     */
    @Override
    public List<T> findAll() {
        
        // By default, Scan API should be disabled and enable explicitly in DAO. 
        if(repositoryConfig.isFindAllUnpaginatedScanEnabled()) {
            return table.scan()
                .items()
                .stream()
                .toList();
        } else {
            log.warn("Find all unpaginated scan is disabled for the entity. Please enable it explicitly in DAO.");
            return Collections.emptyList();
        }        
    }
    
    /**
     * Retrieves a single page of items from the DynamoDB table using a scan operation.
     *
     * @param limit the maximum number of items to return in this page (maybe null)
     * @param exclusiveStartKey the key to start scanning from (maybe null)
     * @param filterExpression an optional filter expression (maybe null)
     * @return a {@link ScanResult} containing the items and the last evaluated key for pagination
     * @since 1.1.0
     */
    public ScanResult<T> findAll(Integer limit, Map<String, AttributeValue> exclusiveStartKey, 
                                 Expression filterExpression) {
        ScanEnhancedRequest.Builder requestBuilder = ScanEnhancedRequest.builder();
        if (limit != null) {
            requestBuilder.limit(limit);
        }
        if (exclusiveStartKey != null) {
            requestBuilder.exclusiveStartKey(exclusiveStartKey);
        }
        if (filterExpression != null) {
            requestBuilder.filterExpression(filterExpression);
        }
        
        PageIterable<T> pages = table.scan(requestBuilder.build());
        // Only process the first page for true pagination
        Page<T> firstPage = pages.stream().findFirst().orElse(null);
        
        if (firstPage == null) {
            return new ScanResult<>(Collections.emptyList(), null);
        }
        return new ScanResult<>(
            firstPage.items(),
            firstPage.lastEvaluatedKey().isEmpty() ? null : firstPage.lastEvaluatedKey()
        );
    }
    
    /**
     * Deletes the given item from DynamoDB.
     *
     * @param item the item to delete; must not be {@code null}
     * @throws IllegalArgumentException if {@code item} is null
     * @since 1.0.0
     */
    @Override
    public void delete(T item) {
        if (item == null) {
            throw new IllegalArgumentException("item cannot be null");
        }
        table.deleteItem(item);
    }
    
    @Override
    public void deleteById(final ID id) {
        if (id == null) {
            throw new IllegalArgumentException("id cannot be null");
        }
        final Optional<T> item = findById(id);
        if (item.isPresent()) {
            delete(item.get());
        } else {
            throw new IllegalArgumentException("No record found for id: " + id);
        }
    }
    
    /**
     * Saves a batch of items to DynamoDB using the enhanced client.
     * <p>
     * <b>Note:</b> This method uses the batchWriteItem API, which has a limit of 25 items per batch.
     * For larger lists, items are automatically split into multiple batches.
     * Unprocessed items are returned for further handling.
     * <p> 
     * Note: Called will need to handle unprocessed items. 
     *
     * @param items the list of items to save; must not be {@code null} or contain {@code null} elements
     * @return a list of items that were not processed (maybe empty)
     * @throws IllegalArgumentException if {@code items} is null or contains null elements
     * @since 1.1.0
     * @see <a href="https://docs.aws.amazon.com/amazondynamodb/latest/APIReference/API_BatchWriteItem.html">BatchWriteItem API</a>
     */
    @Override
    public List<T> batchSave(List<T> items, boolean ignoreDuplicates, boolean retry) {
        if (items == null) {
            throw new IllegalArgumentException("items cannot be null");
        }
        if(items.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("items cannot contain null elements");
        }
        
        // Remove duplicates if requested (based on equals/hashCode)
        List<T> inputList = ignoreDuplicates
            ? new ArrayList<>(new LinkedHashSet<>(items))
            : new ArrayList<>(items);
        
        // DynamoDb batchWriteItem limit is 25 items per batch
        final int BATCH_SIZE = 25;
        final int MAX_ATTEMPTS = retry ? 5 : 1;
        final long BASE_BACKOFF_MS = 100L;
        
        List<T> allUnprocessedItems = new ArrayList<>();
        
        /*
            AWS SDK v2 service clients (including DynamoDB) automatically retry requests for 
            retryable errors and throttling 
            (e.g., ProvisionedThroughputExceededException, ThrottlingException, and some network errors).
            
            However, DynamoDB’s BatchWriteItem API is different:

            If DynamoDB is throttled or busy, it may return a list of "unprocessed items" in the response.
            The SDK will not automatically retry only the unprocessed items returned in a successful response.
         */
        for (int i = 0; i < inputList.size(); i += BATCH_SIZE) {
            List<T> batch = inputList.subList(i, Math.min(inputList.size(), i + BATCH_SIZE));
            List<T> toProcess = new ArrayList<>(batch);
            int attempts = 0;
            
            // pseudocode 
            // while loop(toProcess not empty and attemps < Max attempts) {
            //      build WriteBatch.Builder using itemClass and table and process each item in toProcess List
            //      Create BatchWriteItemEnhancedRequest
            //      call batchWriteItem on enhancedClient and get Response 
            //      get list of unprocessed items if any from response 
            //      if unprocessed items is null or empty then log completion, clear toProcess list and break 
            //      if not retry flag then collect all unprocessed items into allUnprocessedItems List and break
            //      if control comes here, then it means retry flag is true and there are unprocessed items 
            //      - so retry them till max attempts and exponential back off  
            //      set toProcess list to point to unProcessed 
            //      increment attempts
            //      for exponential back off , if (attempts < MAX ATTEMPTS) , sleep 
            // }
            // if toProcess list is still not empty then retry attempts have exhausted, log 
            // - and add all in toProcess to allUnprocessedItems
            // return allUnprocessedItems
            
            while (!toProcess.isEmpty() && (attempts < MAX_ATTEMPTS)) {
                WriteBatch.Builder<T> writeBatchBuilder = WriteBatch.builder(itemClass)
                    .mappedTableResource(table);
                toProcess.forEach(writeBatchBuilder::addPutItem);
                
                BatchWriteItemEnhancedRequest batchRequest = BatchWriteItemEnhancedRequest.builder()
                    .writeBatches(writeBatchBuilder.build())
                    .build();
                
                var response = enhancedClient.batchWriteItem(batchRequest); 
                List<T> unprocessed = response.unprocessedPutItemsForTable(table);
                
                if (unprocessed == null || unprocessed.isEmpty()) {
                    log.info("Batch write operation completed successfully for entity {} and batch size {}", itemClass.getSimpleName(), batch.size());
                    toProcess.clear();
                    break;
                }
                
                if (!retry) {
                    allUnprocessedItems.addAll(unprocessed);
                    break;
                }
                
                toProcess = unprocessed;
                attempts++;
                if (attempts < MAX_ATTEMPTS) {
                    try {
                        log.info("Retrying batch write operation for entity {} and batch size {}. Attempts {}", itemClass.getSimpleName(), batch.size(), attempts);
                        // Thread.sleep here is acceptable and idiomatic. Using async API's like CompletableFuture or scheduled executor could be over engineering
                        sleep(BASE_BACKOFF_MS * (1L << attempts)); // Exponential backoff 
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Thread interrupted while waiting for unprocessed items to be processed", e);
                    }
                }
            } // end while 
            
            if (!toProcess.isEmpty()) {
                log.warn("Some items could not be processed after {} attempts: {}", MAX_ATTEMPTS, toProcess.size());
                allUnprocessedItems.addAll(toProcess);
            }
        }// end for loop 
        return allUnprocessedItems;
    }
    
    @Override
    public List<T> batchGetByIds(List<ID> ids) {
        if (ids == null) {
            throw new IllegalArgumentException("ids must not be null");
        }
        if (ids.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("ids cannot contain null elements");
        }
        if (ids.isEmpty()) {
            return List.of();
        }
        
        final ReadBatch.Builder<T> readBatchBuilder = ReadBatch.builder(itemClass)
            .mappedTableResource(table);
        
        for (final ID id : ids) {
            final Map<String, AttributeValue> keyMap = buildKeyMap(id);
            final Key key = convertToEnhancedKey(keyMap);
            readBatchBuilder.addGetItem(key);
        }
        
        final BatchGetItemEnhancedRequest batchRequest = BatchGetItemEnhancedRequest.builder()
            .readBatches(readBatchBuilder.build())
            .build();
        
        return enhancedClient.batchGetItem(batchRequest)
            .resultsForTable(table)
            .stream()
            .collect(Collectors.toList());
    }
    
   
    /**
     * Deletes a batch of items from DynamoDB using the enhanced client.
     * <br>
     * <b>Note:</b> This method uses the batchWriteItem API, which has a limit of 25 items per batch.
     * For larger lists, items are automatically split into multiple batches.
     * If there are unprocessed items, a warning is logged.
     *
     * @param items the list of items to delete; must not be {@code null} or contain {@code null} elements
     * @throws IllegalArgumentException if {@code items} is null or contains null elements
     * @since 1.1.0
     * @see <a href="https://docs.aws.amazon.com/amazondynamodb/latest/APIReference/API_BatchWriteItem.html">BatchWriteItem API</a>
     */
    @Override
    public void batchDelete(List<T> items) {
        if (items == null) {
            throw new IllegalArgumentException("items cannot be null");
        }
        if (items.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("items cannot contain null elements");
        }
        
        final int BATCH_SIZE = 25;
        final List<T> allUnprocessedItems = new ArrayList<>();
        
        for (int i = 0; i < items.size(); i += BATCH_SIZE) {
            final List<T> batch = items.subList(i, Math.min(items.size(), i + BATCH_SIZE));
            
            final WriteBatch.Builder<T> writeBatchBuilder = WriteBatch.builder(itemClass)
                .mappedTableResource(table);
            batch.forEach(writeBatchBuilder::addDeleteItem);
            
            final BatchWriteItemEnhancedRequest batchRequest = BatchWriteItemEnhancedRequest.builder()
                .writeBatches(writeBatchBuilder.build())
                .build();
            
            final var response = enhancedClient.batchWriteItem(batchRequest);
            
            // Log a warning if there are unprocessed items in the low-level response
            final var unprocessed = response.unprocessedPutItemsForTable(table);
            if (unprocessed != null && !unprocessed.isEmpty()) {
                log.warn("Unprocessed items in batchDelete: {}", unprocessed.size());
            }
        }
    }
    
    /**
     * Executes a query operation based on the provided {@link QuerySpec} and returns a list of matching items.
     * This method constructs the query conditional and query request dynamically based on the attributes 
     * and conditions specified in the QuerySpec. It supports optional configurations such as sort key conditions, 
     * filter expressions, limits, sorting direction, and index usage.
     *
     * @param querySpec the query specification containing the details of the query, including attributes such 
     *                  as partition key, sort key, sort key conditions, filters, limit, and index name. 
     *                  Must not be null.
     * @return a list of items of the type {@code T} that match the query conditions specified in the {@code querySpec}.
     * @throws IllegalArgumentException if the {@code querySpec} is null or has invalid configurations.
     * @throws UnsupportedOperationException if certain query conditions (e.g., BETWEEN) are not yet implemented.
     */
    @Override
    public List<T> query(QuerySpec querySpec) {
        if (querySpec == null) {
            throw new IllegalArgumentException("querySpec cannot be null");
        }
        
        // Use conversion methods from DefaultQuerySpec
        AttributeValue partitionKeyValue = ((DefaultQuerySpec) querySpec).getPartitionKeyAttributeValue();
        AttributeValue sortKeyValue = ((DefaultQuerySpec) querySpec).getSortKeyAttributeValue();
        
        // Build QueryConditional
        QueryConditional conditional;
        if (querySpec.getSortKeyName() != null && querySpec.getSortKeyCondition() != null && querySpec.getSortKeyValue() != null) {
            // Example: BETWEEN, BEGINS_WITH, etc. (expand as needed)
            conditional = switch (querySpec.getSortKeyCondition().toUpperCase()) {
                case "BEGINS_WITH" -> QueryConditional.sortBeginsWith(
                    Key.builder()
                        .partitionValue(partitionKeyValue)
                        .sortValue(sortKeyValue)
                        .build());
                case "BETWEEN" ->
                    // For BETWEEN, you may need to extend QuerySpec to support two sort key values
                    throw new UnsupportedOperationException("BETWEEN not yet implemented");
                case "=", "EQ" -> QueryConditional.keyEqualTo(
                    Key.builder()
                        .partitionValue(partitionKeyValue)
                        .sortValue(sortKeyValue)
                        .build());
                default ->
                    throw new IllegalArgumentException("Unsupported sort key condition: " + querySpec.getSortKeyCondition());
            };
        } else {
            conditional = QueryConditional.keyEqualTo(
                Key.builder()
                    .partitionValue(partitionKeyValue)
                    .build());
        }
        
        // Build QueryEnhancedRequest
        QueryEnhancedRequest.Builder requestBuilder = QueryEnhancedRequest.builder()
            .queryConditional(conditional)
            .scanIndexForward(querySpec.isScanForward())
            .consistentRead(querySpec.isConsistentRead());
        
        if (querySpec.getLimit() != null) {
            requestBuilder.limit(querySpec.getLimit());
        }
        
        if (querySpec.getFilterExpressions() != null && !querySpec.getFilterExpressions().isEmpty()) {
            // Combine filter expressions into a single expression string
            String filterExpr = String.join(" AND ", querySpec.getFilterExpressions().values());
            Map<String, AttributeValue> exprAttrValues = ((DefaultQuerySpec) querySpec).getExpressionAttributeValuesAsAws();
            requestBuilder.filterExpression(
                Expression.builder()
                    .expression(filterExpr)
                    .expressionValues(exprAttrValues)
                    .build()
            );
        }
        
        QueryEnhancedRequest request = requestBuilder.build();
        
        // Use index if specified, otherwise use table
        if (querySpec.getIndexName() != null) {
            return table.index(querySpec.getIndexName())
                .query(request)
                .stream()
                .flatMap(page -> page.items().stream())
                .collect(Collectors.toList());
        } else {
            return table.query(request)
                .items()
                .stream()
                .collect(Collectors.toList());
        }
    }
    
    public void delete(final Iterable<? extends T> entities) {
        if (entities == null) {
            throw new IllegalArgumentException("entities must not be null");
        }
        for (final T entity : entities) {
            delete(entity);
        }
    }
    
    /**
     * Result of a paginated scan operation.
     *
     * @param <T> the item type
     */
    @Getter
    public static class ScanResult<T> {
        
        private final List<T> items;
        
        private final Map<String, AttributeValue> lastEvaluatedKey;
        
        public ScanResult(List<T> items, Map<String, AttributeValue> lastEvaluatedKey) {
            this.items = items;
            this.lastEvaluatedKey = lastEvaluatedKey;
        }
        
    }
}

