package com.inttra.mercury.cloudsdk.database.impl;

import com.inttra.mercury.cloudsdk.database.api.DatabaseRepository;
import com.inttra.mercury.cloudsdk.database.api.QuerySpec;
import com.inttra.mercury.cloudsdk.database.config.DynamoRepositoryConfig;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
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
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import static java.lang.Thread.sleep;

/**
 * A generic repository implementation for DynamoDB using the enhanced client.
 * This class provides CRUD operations and query capabilities for DynamoDB tables
 * using the DynamoDbEnhancedClient.
 *
 * @param <T> The type of the entity being stored in DynamoDB. Must be a class
 *           annotated with appropriate DynamoDB annotations.
 *
 * @see DynamoDbEnhancedClient
 * @see DatabaseRepository
 */
@Slf4j
public class EnhancedDynamoRepository<T> implements DatabaseRepository<T> {
    private final DynamoDbEnhancedClient enhancedClient;
    private final DynamoDbTable<T> table;
    private final Class<T> itemClass;
    private final DynamoRepositoryConfig repositoryConfig;
    
    public EnhancedDynamoRepository(DynamoDbEnhancedClient enhancedClient, String tableName, 
                                    Class<T> itemClass, DynamoRepositoryConfig repositoryConfig) {
        if (enhancedClient == null || tableName == null || itemClass == null || repositoryConfig == null ) {
            throw new IllegalArgumentException("Arguments cannot be null");
        }
        this.enhancedClient = enhancedClient;
        this.itemClass = itemClass;
        this.table = enhancedClient.table(tableName, TableSchema.fromBean(itemClass));
        this.repositoryConfig = repositoryConfig;
    }
    
    /**
     * Saves the given item to DynamoDB. If the item already exists, it will be
     * overwritten.
     *
     * @param item the item to save; must not be {@code null}
     * @throws IllegalArgumentException if {@code item} is null
     * @since 1.0.0
     */
    @Override
    public void save(T item) {
        if (item == null) {
            throw new IllegalArgumentException("item cannot be null");
        }
        table.putItem(item);
    }
    
    /**
     * Finds an item by its partition and sort key.
     *
     * @param partitionKey the partition key value (must not be null)
     * @param sortKey      the sort key value (nullable)
     * @return an {@link Optional} containing the found item, or empty if not found
     * @throws IllegalArgumentException if {@code partitionKey} is null
     * @since 1.0.0
     */
    @Override
    public Optional<T> findById(String partitionKey, String sortKey) {
        if (partitionKey == null) {
            throw new IllegalArgumentException("partitionKey cannot be null");
        }
        Key.Builder keyBuilder = Key.builder()
            .partitionValue(partitionKey);
        
        if (sortKey != null) {
            keyBuilder.sortValue(sortKey);
        }
        
        T item = table.getItem(keyBuilder.build());
        return Optional.ofNullable(item);
    }
    
    /**
     * Finds an item by its partition key.
     *
     * @param partitionKey the partition key value
     * @return an {@link Optional} containing the found item, or empty if not found
     * @throws IllegalArgumentException if {@code partitionKey} is null
     * @see #findById(String, String)
     * @since 1.0.0
     */
    @Override
    public Optional<T> findById(String partitionKey) {
        if (partitionKey == null) {
            throw new IllegalArgumentException("partitionKey cannot be null");
        }
        return findById(partitionKey, null);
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
    
    /**
     * Deletes an item from the DynamoDB table using the specified partition and sort keys.
     * <p>
     * If the {@code sortKey} is null, only the partition key is used to identify the item to be deleted.
     *
     * @param partitionKey the partition key value; must not be {@code null}
     * @param sortKey      the sort key value; may be {@code null}
     * @throws IllegalArgumentException if {@code partitionKey} is null
     */
    @Override
    public void deleteById(String partitionKey, String sortKey) {
        if (partitionKey == null) {
            throw new IllegalArgumentException("partitionKey cannot be null");
        }
        Key.Builder keyBuilder = Key.builder()
            .partitionValue(partitionKey);
        
        if (sortKey != null) {
            keyBuilder.sortValue(sortKey);
        }
        
        table.deleteItem(keyBuilder.build());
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
    
    /**
     * Retrieves a batch of items from the DynamoDB table by their partition keys and sort keys.
     * <p>
     * Both the partitionKeys and sortKeys lists must be of the same size (meaning each partition 
     * key must have a corresponding sort key), to retrieve an item. If any of the parameters are 
     * null or the lists do not have the same size, an {@link IllegalArgumentException} will be thrown.
     * If the lists are empty, an empty {@link List} is returned.
     *
     * @param partitionKeys the list of partition keys; must not be {@code null} or empty
     * @param sortKeys the list of sort keys; must not be {@code null} or empty
     * @return a {@link List} of items corresponding to the provided keys or an empty list if no items are found
     * @throws IllegalArgumentException if {@code partitionKeys} or {@code sortKeys} is null, if they differ in size,
     * or if the size is zero
     */
    @Override
    public List<T> batchGetByIds(List<String> partitionKeys, List<String> sortKeys) {
        
        /*  NOTE:
            Amazon DynamoDB BatchGetItem has a few limitations as mentioned below for ready reference: 
            - Maximum items per request: 100 items total across all tables
            - Maximum data size per request: 16 MB of data
            - Item size limit: Each item must be ≤ 400 KB
            - No duplicate keys: You can't specify the same key more than once in a single request
            - Unprocessed keys: If DynamoDB can't process all items (due to throttling or size limits), 
              it returns UnprocessedKeys so you can retry
         */
        
        if (partitionKeys == null) {
            throw new IllegalArgumentException("partitionKeys must not be null");
        }
        if (sortKeys == null) {
            throw new IllegalArgumentException("sortKeys must not be null");
        }
        if (partitionKeys.size() != sortKeys.size()) {
            throw new IllegalArgumentException("partitionKeys and sortKeys must have the same size");
        }
        if (partitionKeys.isEmpty()) {
            return List.of();
        }
        
        final ReadBatch.Builder<T> readBatchBuilder = ReadBatch.builder(itemClass)
            .mappedTableResource(table);
        
        for (int i = 0; i < partitionKeys.size(); i++) {
            final String pk = partitionKeys.get(i);
            final String sk = sortKeys.get(i);
            readBatchBuilder.addGetItem(
                Key.builder()
                    .partitionValue(pk)
                    .sortValue(sk)
                    .build()
            );
        }
        
        final ReadBatch readBatch = readBatchBuilder.build();
        
        final BatchGetItemEnhancedRequest batchRequest = BatchGetItemEnhancedRequest.builder()
            .readBatches(readBatch)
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
            .scanIndexForward(querySpec.isScanForward());
        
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

