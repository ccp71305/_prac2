package com.inttra.mercury.cloudsdk.database.impl;

import com.inttra.mercury.cloudsdk.database.api.DatabaseRepository;
import com.inttra.mercury.cloudsdk.database.api.QuerySpec;
import com.inttra.mercury.cloudsdk.database.api.id.EntityId;
import com.inttra.mercury.cloudsdk.database.config.DynamoRepositoryConfig;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.core.pagination.sync.SdkIterable;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.BatchGetItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.BatchWriteItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.IgnoreNullsMode;
import software.amazon.awssdk.enhanced.dynamodb.model.Page;
import software.amazon.awssdk.enhanced.dynamodb.model.PageIterable;
import software.amazon.awssdk.enhanced.dynamodb.model.PutItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.ReadBatch;
import software.amazon.awssdk.enhanced.dynamodb.model.ScanEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.UpdateItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.WriteBatch;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import static java.lang.Thread.sleep;

/**
 * Implementation of the {@link DatabaseRepository} interface using AWS DynamoDB Enhanced Client.
 * <p>
 * This repository provides CRUD operations and batch processing for entities stored in a DynamoDB table.
 * It leverages the AWS SDK v2 DynamoDB Enhanced Client for efficient and type-safe interactions with DynamoDB.
 * </p>
 *
 * @param <T>  the type of the entity managed by this repository
 * @param <ID> the type of the entity's identifier, which must extend {@link EntityId}
 * @since 1.0
 * @see DatabaseRepository
 * @see DynamoDbEnhancedClient
 */
@Slf4j
public class EnhancedDynamoRepository<T, ID extends EntityId> 
    extends AbstractDynamoRepository<T, ID> {
    
    /**
     * The low-level DynamoDb client used for direct interactions with DynamoDB.
     * This client is required for operations such as describing tables or retrieving metadata.
     * The low-level DynamoDb client is used here only to get the count in a performant manner.
     * All other DynamoDb operations use the high-level API DynamoDbEnhancedClient
     */
    final DynamoDbClient dynamoDbClient;
    
    /**
     * The DynamoDb Enhanced Client used for type-safe and high-level interactions with DynamoDB tables.
     * This client simplifies CRUD operations and batch processing.
     */
    private final DynamoDbEnhancedClient enhancedClient;
    
    /**
     * The representation of the DynamoDB table for the entity type {@code T}.
     * This is used to perform operations such as querying, scanning, and item management.
     */
    private final DynamoDbTable<T> table;
    
    /**
     * The class type of the entity being managed by this repository.
     * This is used for mapping and schema generation.
     */
    private final Class<T> itemClass;
    
    /**
     * Configuration settings for the repository, such as enabling/disabling certain features- e.g. scan enabling.
     * This allows customization of repository behavior.
     */
    private final DynamoRepositoryConfig repositoryConfig;
    
    /**
     * Constructs an instance of the {@link EnhancedDynamoRepository}.
     * <p>
     * This repository provides CRUD operations and batch processing for entities stored in a DynamoDB table.
     * It leverages the AWS SDK v2 DynamoDB Enhanced Client for efficient and type-safe interactions with DynamoDB.
     * </p>
     *
     * @param dynamoDbClient the low-level DynamoDB client used for direct interactions with DynamoDB; must not be {@code null}
     * @param enhancedClient the DynamoDB Enhanced Client used for high-level interactions with DynamoDB tables; must not be {@code null}
     * @param tableName the name of the DynamoDB table; must not be {@code null} or empty
     * @param itemClass the class type of the entity being managed by this repository; must not be {@code null}
     * @param repositoryConfig configuration settings for the repository, such as enabling/disabling certain features; must not be {@code null}
     * @throws IllegalArgumentException if any of the parameters are {@code null} or invalid
     * @since 1.0
     * @see DatabaseRepository
     * @see DynamoDbEnhancedClient
     */
    public EnhancedDynamoRepository(DynamoDbClient dynamoDbClient, DynamoDbEnhancedClient enhancedClient, String tableName, 
                                    Class<T> itemClass,
                                    DynamoRepositoryConfig repositoryConfig) {
        super(dynamoDbClient, tableName, TableSchema.fromBean(itemClass));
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
        if (dynamoDbClient == null) {
            throw new IllegalArgumentException("dynamoDbClient must not be null");
        }
        this.dynamoDbClient = dynamoDbClient;
        this.enhancedClient = enhancedClient;
        this.itemClass = itemClass;
        this.table = enhancedClient.table(tableName, this.schema); // schema inherited from AbstractDynamoRepository parent
        this.repositoryConfig = repositoryConfig;
    }
    
    /**
     * Retrieves an entity by its identifier from the DynamoDB table.
     * <p>
     * This method fetches the item corresponding to the given identifier from the table.
     * If the identifier is {@code null} or invalid, an {@link IllegalArgumentException} is thrown.
     * </p>
     *
     * @param id the identifier of the entity to retrieve; must not be {@code null} and must be valid
     * @return an {@link Optional} containing the entity if found, or an empty {@link Optional} if not found
     * @throws IllegalArgumentException if the {@code id} is {@code null} or invalid
     * @since 1.0
     * @see Optional
     */
    @Override
    public Optional<T> findById(final ID id) {
        return findById(id, false); // default: eventually consistent
    }
    
    /**
     * Finds and retrieves an entity by its unique identifier.
     *
     * @param id the unique identifier of the entity to retrieve; must not be null and must be valid.
     * @param consistentRead a boolean indicating whether a strongly consistent read should be used.
     * @return an {@code Optional} containing the entity if found, or empty if the entity does not exist.
     * @throws IllegalArgumentException if the provided id is null or invalid.
     */
    @Override
    public Optional<T> findById(final ID id, boolean consistentRead) {
        if (id == null) {
            throw new IllegalArgumentException("partitionKey cannot be null");
        }
        if (!id.isValid()) {
            throw new IllegalArgumentException("partition key is not valid");
        }
        final Map<String, AttributeValue> keyMap = buildKeyMap(id);
        final Key key = convertToEnhancedKey(keyMap);
        return Optional.ofNullable(
            table.getItem(r -> r.key(key).consistentRead(consistentRead))
        );
    }
    
    
    /**
     * Retrieves a list of entities from the DynamoDB table based on the provided identifiers.
     * <p>
     * This method fetches all items corresponding to the given identifiers from the table.
     * If the identifiers are {@code null} or contain {@code null} elements, an {@link IllegalArgumentException} is thrown.
     * </p>
     *
     * @param ids an {@link Iterable} of entity identifiers to retrieve; must not be {@code null} or contain {@code null} elements
     * @return a {@link List} of entities corresponding to the provided identifiers; never {@code null}
     * @throws IllegalArgumentException if {@code ids} is {@code null} or contains {@code null} elements
     * @since 1.0
     * @see #batchGetByKeys(List)
     */
    @Override
    public List<T> findAll(Iterable<ID> ids) {
        if (ids == null) {
            throw new IllegalArgumentException("ids must not be null");
        }
        final List<Key> keys = StreamSupport.stream(ids.spliterator(), false)
            .filter(Objects::nonNull)
            .map(id -> convertToEnhancedKey(buildKeyMap(id)))
            .collect(Collectors.toList());
        
        final List<T> results = new ArrayList<>();
        final int MAX_BATCH_SIZE = 100;
        
        for (int i = 0; i < keys.size(); i += MAX_BATCH_SIZE) {
            List<Key> chunk = keys.subList(i, Math.min(i + MAX_BATCH_SIZE, keys.size()));
            results.addAll(batchGetByKeys(chunk));
        }
        return results;
    }
    
    /**
     * Saves the given item to the DynamoDB table.
     * <p>
     * This method persists the provided item into the DynamoDB table using a put operation,
     * which will overwrite the item if it already exists. The item must not be {@code null}.
     * </p>
     * <p>
     * <b>Note:</b> This method does not check for existence before inserting. For conditional
     * inserts, use {@link #saveIfNotExist(Object)}. For updating existing items with null-skipping
     * semantics, use {@link #update(Object)}.
     * </p>
     *
     * @param item the item to save; must not be {@code null}
     * @param <S>  the type of the item being saved, which extends the entity type {@code T}
     * @return the saved item
     * @throws IllegalArgumentException if the {@code item} is {@code null}
     * @since 1.0
     * @see DynamoDbTable#putItem(Object)
     * @see #saveIfNotExist(Object)
     * @see #update(Object)
     */
    @Override
    public <S extends T> S save(final S item) {
        if (item == null) {
            throw new IllegalArgumentException("item cannot be null");
        }
        table.putItem(item);
        return item;
    }
    
    /**
     * Updates the given item in the DynamoDB table, skipping null attributes.
     * <p>
     * This method updates an existing item in the table, preserving attributes that are null
     * in the provided item when those fields are annotated with {@code @DynamoDbIgnoreNulls}.
     * By default, {@code IgnoreNullsMode.SCALAR_ONLY} skips null scalar values.
     * </p>
     * <p>
     * To preserve null Lists/Maps during updates, annotate those fields with {@code @DynamoDbIgnoreNulls}:
     * <pre>
     * &#64;DynamoDbIgnoreNulls
     * &#64;DynamoDbAttribute("tags")
     * public List&lt;String&gt; getTags() { return tags; }
     * </pre>
     * </p>
     * <p>
     * <b>Note:</b> This method does not verify that the item exists before updating.
     * DynamoDB will create the item if it doesn't exist (upsert semantics with null-skipping).
     * </p>
     *
     * @param item the item to update; must not be {@code null}
     * @param <S>  the type of the item being updated, which extends the entity type {@code T}
     * @return the updated item
     * @throws IllegalArgumentException if the {@code item} is {@code null}
     * @since 1.0
     * @see UpdateItemEnhancedRequest
     * @see software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbIgnoreNulls
     */
    public <S extends T> S update(final S item) {
        if (item == null) {
            throw new IllegalArgumentException("item cannot be null");
        }
        
        final UpdateItemEnhancedRequest<T> request = UpdateItemEnhancedRequest.builder(itemClass)
            .item((T) item)
            .ignoreNullsMode(IgnoreNullsMode.SCALAR_ONLY)
            .build();
        
        table.updateItem(request);
        return item;
    }
    
    /**
     * Saves the given item to the DynamoDB table if it does not already exist.
     * <p>
     * This method checks if an item with the same identifier already exists in the table.
     * If it does not exist, the item is saved. The item must not be {@code null}.
     * </p>
     *
     * @param item the item to save; must not be {@code null}
     * @param <S>  the type of the item being saved, which extends the entity type {@code T}
     * @return the saved item
     * @throws IllegalArgumentException if the {@code item} is {@code null}
     * @since 1.0
     * @see #save(Object)
     * @see #exists(EntityId)
     */
    @Override
    public <S extends T> Optional<S> saveIfNotExist(final S item) {
        if (item == null) {
            throw new IllegalArgumentException("entity must not be null");
        }

        final ID id = extractId(item);
        if (id == null) {
            throw new IllegalArgumentException("entity id cannot be null");
        }

        if (!id.isValid()) {
            throw new IllegalArgumentException("entity id is not valid");
        }

        final String pkName = schema.tableMetadata().primaryPartitionKey();
        if (pkName == null || pkName.isEmpty()) {
            throw new IllegalStateException("Partition key name is not configured in entity schema");
        }

        final Expression condition = Expression.builder()
            .expression("attribute_not_exists(#pk)")
            .expressionNames(Map.of("#pk", pkName))
            .build();

        final PutItemEnhancedRequest<T> request = PutItemEnhancedRequest.builder(itemClass)
            .item((T) item)
            .conditionExpression(condition)
            .build();

        try {
            table.putItem(request);
            return Optional.of(item);
        } catch (ConditionalCheckFailedException e) {
            log.debug("Conditional put failed - item already exists for id {}", id);
            return Optional.empty();
        }
    }
    
    /**
     * Saves a collection of entities to the DynamoDB table.
     * <p>
     * This method iterates over the provided entities, saving each one to the table.
     * If any entity in the collection is {@code null}, an {@link IllegalArgumentException} is thrown.
     * </p>
     *
     * @param entities the collection of entities to save; must not be {@code null} or contain {@code null} elements
     * @param <S>      the type of the entities being saved, which extends the entity type {@code T}
     * @return a {@link List} of the saved entities
     * @throws IllegalArgumentException if {@code entities} is {@code null} or contains {@code null} elements
     * @since 1.0
     * @see #save(Object)
     */
    @Override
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
    
    /**
     * Checks if an entity with the given identifier exists in the DynamoDB table.
     * <p>
     * This method verifies the presence of an entity by attempting to retrieve it
     * using its identifier. If the entity is found, the method returns {@code true};
     * otherwise, it returns {@code false}.
     * </p>
     *
     * @param id the identifier of the entity to check; must not be {@code null}
     * @return {@code true} if the entity exists, {@code false} otherwise
     * @throws IllegalArgumentException if the {@code id} is {@code null}
     * @since 1.0
     * @see #findById(EntityId)
     */
    @Override
    public boolean exists(final ID id) {
        if (id == null) {
            throw new IllegalArgumentException("id cannot be null");
        }
        return findById(id).isPresent();
    }
    
    /**
     * Executes a query on the DynamoDB table based on the provided {@link QuerySpec}.
     * <p>
     * This method constructs a query request using the partition key, sort key, and other
     * optional parameters specified in the {@code querySpec}. It supports conditions such as
     * {@code BEGINS_WITH}, {@code BETWEEN}, and {@code EQ} for the sort key.
     * </p>
     * <p>
     * If an index name is provided in the {@code querySpec}, the query is executed on the specified index.
     * Otherwise, it is executed on the main table. The method also supports optional filter expressions
     * and pagination.
     * </p>
     *
     * @param querySpec the query specification containing the partition key, sort key, and other parameters;
     *                  must not be {@code null}
     * @return a {@link List} of items matching the query criteria; never {@code null}
     * @throws IllegalArgumentException if {@code querySpec} is {@code null} or contains invalid parameters
     * @since 1.0
     * @see QuerySpec
     * @see QueryConditional
     * @see QueryEnhancedRequest
     */
    @Override
    public List<T> query(QuerySpec querySpec) {
        if (querySpec == null) {
            throw new IllegalArgumentException("querySpec cannot be null");
        }
        
        final AttributeValue partitionKeyValue = ((DefaultQuerySpec) querySpec).getPartitionKeyAttributeValue();
        final QueryConditional conditional = querySpec.getSortKeyCondition() != null
            && querySpec.getSortKeyValue() != null
            ? buildSortKeyConditional(querySpec, partitionKeyValue)
            : QueryConditional.keyEqualTo(Key.builder().partitionValue(partitionKeyValue).build());
        
        final QueryEnhancedRequest.Builder requestBuilder = QueryEnhancedRequest.builder()
            .queryConditional(conditional)
            .scanIndexForward(querySpec.isScanForward())
            .consistentRead(querySpec.isConsistentRead());        
        
        if (querySpec.getLimit() != null) {
            requestBuilder.limit(querySpec.getLimit());
        }        
        
        if (querySpec.getFilterExpression() != null && !querySpec.getFilterExpression().isEmpty()) {
            requestBuilder.filterExpression(buildFilterExpression(querySpec));
        }
        
        final QueryEnhancedRequest request = requestBuilder.build();
        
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
    
    private QueryConditional buildSortKeyConditional(final QuerySpec querySpec, final AttributeValue partitionKeyValue) {
        final AttributeValue sortKeyValue =
                ((DefaultQuerySpec) querySpec).getSortKeyAttributeValue();
        return switch (querySpec.getSortKeyCondition().toUpperCase()) {
            case "BEGINS_WITH" -> QueryConditional.sortBeginsWith(Key.builder()
                    .partitionValue(partitionKeyValue).sortValue(sortKeyValue).build());
            case ">=", "GE", "GTE" -> QueryConditional.sortGreaterThanOrEqualTo(Key.builder()
                    .partitionValue(partitionKeyValue).sortValue(sortKeyValue).build());
            case ">", "GT" -> QueryConditional.sortGreaterThan(Key.builder()
                    .partitionValue(partitionKeyValue).sortValue(sortKeyValue).build());
            case "<=", "LE", "LTE" -> QueryConditional.sortLessThanOrEqualTo(Key.builder()
                    .partitionValue(partitionKeyValue).sortValue(sortKeyValue).build());
            case "<", "LT" -> QueryConditional.sortLessThan(Key.builder()
                    .partitionValue(partitionKeyValue).sortValue(sortKeyValue).build());
            case "=", "EQ" -> QueryConditional.keyEqualTo(Key.builder()
                    .partitionValue(partitionKeyValue).sortValue(sortKeyValue).build());
            case "BETWEEN" -> {
                // For BETWEEN, sortKeyValue should contain a comma-separated pair or be handled
                // differently
                // DefaultQuerySpec currently supports a single CloudAttributeValue, so BETWEEN is
                // not fully supported
                throw new IllegalArgumentException(
                        "BETWEEN sort key condition is not supported yet. Use separate >= and <= conditions instead.");
            }
            default -> throw new IllegalArgumentException(
                    "Unsupported sort key condition: " + querySpec.getSortKeyCondition());
        };
    }
    
    private Expression buildFilterExpression(final QuerySpec querySpec) {
        return Expression.builder()
            .expression(querySpec.getFilterExpression())
            .expressionNames(querySpec.getFilterExpressions())
            .expressionValues(((DefaultQuerySpec) querySpec).getExpressionAttributeValuesAsAws())
            .build();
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
     * Deletes an entity from the DynamoDB table by its identifier.
     * <br>
     * This method retrieves the entity corresponding to the given identifier and deletes it
     * from the table. If the identifier is {@code null} or no entity is found for the given
     * identifier, an {@link IllegalArgumentException} is thrown.
     *
     * @param id the identifier of the entity to delete; must not be {@code null}
     * @throws IllegalArgumentException if the {@code id} is {@code null} or no entity is found for the given identifier
     * @since 1.0
     * @see #delete(Object)
     * @see #findById(EntityId)
     */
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
     * Deletes a collection of entities from the DynamoDB table.
     * <br>
     * This method iterates over the provided entities and deletes each one from the table.
     * If the collection is {@code null} or contains {@code null} elements, an {@link IllegalArgumentException} is thrown.
     *
     * @param entities the collection of entities to delete; must not be {@code null} or contain {@code null} elements
     * @throws IllegalArgumentException if {@code entities} is {@code null} or contains {@code null} elements
     * @since 1.0
     * @see #delete(Object)
     */
    @Override
    public void delete(final Iterable<? extends T> entities) {
        if (entities == null) {
            throw new IllegalArgumentException("entities must not be null");
        }
        for (final T entity : entities) {
            delete(entity);
        }
    }
    
    /**
     * Saves a batch of items to the DynamoDB table.
     * <br>
     * This method processes the provided list of items in batches of 25, as per the DynamoDB BatchWriteItem API limit.
     * If {@code ignoreDuplicates} is {@code true}, duplicate items (based on {@code equals} and {@code hashCode}) are removed
     * before processing. If {@code retry} is {@code true}, unprocessed items are retried with exponential backoff.
     * <br>
     * <b>Note:</b> The method returns a list of items that could not be processed after all attempts.
     *
     * @param items the list of items to save; must not be {@code null} or contain {@code null} elements
     * @param ignoreDuplicates whether to ignore duplicate items in the batch
     * @param retry whether to retry unprocessed items with exponential backoff
     * @return a {@link List} of items that could not be processed; never {@code null}
     * @throws IllegalArgumentException if {@code items} is {@code null} or contains {@code null} elements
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
     * Retrieves a list of entities from the DynamoDB table based on the provided identifiers.
     * <br>
     * This method fetches all items corresponding to the given identifiers from the table.
     * If the identifiers are {@code null}, empty, or contain {@code null} elements, an {@link IllegalArgumentException} is thrown.
     *
     * @param ids the list of entity identifiers to retrieve; must not be {@code null}, empty, or contain {@code null} elements
     * @return a {@link List} of entities corresponding to the provided identifiers; never {@code null}
     * @throws IllegalArgumentException if {@code ids} is {@code null}, empty, or contains {@code null} elements
     * @since 1.0
     * @see BatchGetItemEnhancedRequest
     * @see ReadBatch
     */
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
     * Retrieves a list of entities from the DynamoDB table based on the provided keys.
     * <br>
     * This method performs a batch get operation using the provided list of keys.
     * If the list of keys is empty, an empty list is returned.
     * <br>
     * <b>Note:</b> The method assumes that the keys are valid and properly constructed.
     *
     * @param keys the list of keys to retrieve; must not be {@code null} or empty
     * @return a {@link List} of entities corresponding to the provided keys; never {@code null}
     * @since 1.0
     * @see BatchGetItemEnhancedRequest
     * @see ReadBatch
     */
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
     * Executes a paginated query on the DynamoDB table based on the provided {@link QuerySpec}.
     * <br>
     * This method constructs a query request using the partition key, sort key, and other
     * optional parameters specified in the {@code querySpec}. It supports conditions such as
     * {@code BEGINS_WITH}, {@code BETWEEN}, and {@code EQ} for the sort key.
     * <br>
     * If an index name is provided in the {@code querySpec}, the query is executed on the specified index.
     * Otherwise, it is executed on the main table. The method also supports optional filter expressions
     * and pagination.
     *
     * @param querySpec the query specification containing the partition key, sort key, and other parameters;
     *                  must not be {@code null}
     * @return an {@link SdkIterable} of {@link Page} objects, each containing a page of items matching the query criteria
     * @throws IllegalArgumentException if {@code querySpec} is {@code null} or contains invalid parameters
     * @since 1.0
     * @see QuerySpec
     * @see QueryConditional
     * @see QueryEnhancedRequest
     */
    public SdkIterable<Page<T>> queryPages(final QuerySpec querySpec) {
        if (querySpec == null) {
            throw new IllegalArgumentException("querySpec cannot be null");
        }
        final AttributeValue partitionKeyValue = ((DefaultQuerySpec) querySpec).getPartitionKeyAttributeValue();
        final AttributeValue sortKeyValue = ((DefaultQuerySpec) querySpec).getSortKeyAttributeValue();
        
        final QueryConditional conditional;
        if (querySpec.getSortKeyName() != null && querySpec.getSortKeyCondition() != null && querySpec.getSortKeyValue() != null) {
            conditional = switch (querySpec.getSortKeyCondition().toUpperCase()) {
                case "BEGINS_WITH" -> QueryConditional.sortBeginsWith(
                    Key.builder()
                        .partitionValue(partitionKeyValue)
                        .sortValue(sortKeyValue)
                        .build());
                case "BETWEEN" -> throw new UnsupportedOperationException("BETWEEN not yet implemented");
                case "=", "EQ" -> QueryConditional.keyEqualTo(
                    Key.builder()
                        .partitionValue(partitionKeyValue)
                        .sortValue(sortKeyValue)
                        .build());
                default -> throw new IllegalArgumentException("Unsupported sort key condition: " + querySpec.getSortKeyCondition());
            };
        } else {
            conditional = QueryConditional.keyEqualTo(
                Key.builder()
                    .partitionValue(partitionKeyValue)
                    .build());
        }
        
        final QueryEnhancedRequest.Builder requestBuilder = QueryEnhancedRequest.builder()
            .queryConditional(conditional)
            .scanIndexForward(querySpec.isScanForward())
            .consistentRead(querySpec.isConsistentRead());
        
        if (querySpec.getLimit() != null) {
            requestBuilder.limit(querySpec.getLimit());
        }
        
        if (querySpec.getFilterExpression() != null && !querySpec.getFilterExpression().isEmpty()) {
            final Map<String, AttributeValue> exprAttrValues = ((DefaultQuerySpec) querySpec).getExpressionAttributeValuesAsAws();
            final Map<String, String> exprAttrNames = querySpec.getFilterExpressions();
            requestBuilder.filterExpression(
                Expression.builder()
                    .expression(querySpec.getFilterExpression())
                    .expressionNames(exprAttrNames)
                    .expressionValues(exprAttrValues)
                    .build()
            );
        }
        
        final QueryEnhancedRequest request = requestBuilder.build();
        
        return querySpec.getIndexName() != null
            ? table.index(querySpec.getIndexName()).query(request)
            : table.query(request);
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

        final Map<String, AttributeValue> lastEvaluatedKey = firstPage.lastEvaluatedKey();
        return new ScanResult<>(
            firstPage.items(),
            lastEvaluatedKey == null || lastEvaluatedKey.isEmpty() ? null : lastEvaluatedKey
        );
    }
    
    /**
     * Converts a map of attribute values into a DynamoDB {@link Key} object.
     * <br>
     * This method extracts the partition key and, if available, the sort key from the provided map
     * and constructs a {@link Key} object for use with the DynamoDB Enhanced Client.
     * <br>
     * <b>Note:</b> The map must contain valid entries for the partition key and, if applicable, the sort key.
     *
     * @param keyMap a map containing the attribute values for the partition key and optionally the sort key;
     *               must not be {@code null}
     * @return a {@link Key} object constructed from the provided map; never {@code null}
     * @throws IllegalArgumentException if the map is {@code null} or does not contain required key attributes
     * @since 1.0
     * @see Key
     * @see AttributeValue
     */
    private Key convertToEnhancedKey(Map<String, AttributeValue> keyMap) {
        Key.Builder keyBuilder = Key.builder();
        
        String partitionKeyName = schema.tableMetadata().primaryPartitionKey();
        AttributeValue partitionKeyValue = keyMap.get(partitionKeyName);
        if (partitionKeyValue != null) {
            keyBuilder.partitionValue(extractKeyValue(partitionKeyValue));
        }
        
        schema.tableMetadata().primarySortKey().ifPresent(sortKeyName -> {
            AttributeValue sortKeyValue = keyMap.get(sortKeyName);
            if (sortKeyValue != null) {
                keyBuilder.sortValue(extractKeyValue(sortKeyValue));
            }
        });
        
        return keyBuilder.build();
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
    
    /**
     * Performs a scan that only projects the requested attributes (comma-separated list).
     * <p>
     * This is the equivalent of the AWS SDK v1 DynamoDBMapper.scan with a
     * projection expression. The projection string is a comma-separated list of attribute names
     * (for example, "attr1, attr2, attr3"). If the projection string is null or empty the
     * full item will be returned.
     * </p>
     *
     * @param projectionExpression comma separated a list of attributes to the project (maybe null)
     * @param limit optional maximum number of items to return (maybe null)
     * @return list of items with only the projected attributes populated
     */
    @Override
    public List<T> export(final String projectionExpression, final Integer limit) {
        final ScanEnhancedRequest.Builder requestBuilder = ScanEnhancedRequest.builder()
            .consistentRead(false);
        
        if (limit != null) {
            requestBuilder.limit(limit);
        }
        
        if (projectionExpression != null && !projectionExpression.isBlank()) {
            final List<String> attrs = Stream.of(projectionExpression.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
            if (!attrs.isEmpty()) {
                requestBuilder.attributesToProject(attrs);
            }
        }
        
        return table.scan(requestBuilder.build())
            .items()
            .stream()
            .collect(Collectors.toList());
    }
}

