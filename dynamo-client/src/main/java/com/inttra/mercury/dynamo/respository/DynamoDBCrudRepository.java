package com.inttra.mercury.dynamo.respository;

import com.amazonaws.services.dynamodbv2.AmazonDynamoDB;
import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBMapper;
import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBMapperConfig;
import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBMapperConfig.SaveBehavior;
import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBQueryExpression;
import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBScanExpression;
import com.amazonaws.services.dynamodbv2.datamodeling.KeyPair;
import com.amazonaws.services.dynamodbv2.datamodeling.PaginatedQueryList;
import com.amazonaws.services.dynamodbv2.datamodeling.ScanResultPage;
import com.amazonaws.services.dynamodbv2.model.AttributeValue;
import com.amazonaws.services.dynamodbv2.model.ExecuteStatementRequest;
import com.amazonaws.services.dynamodbv2.model.ExecuteStatementResult;
import com.amazonaws.services.dynamodbv2.model.ReturnConsumedCapacity;
import com.amazonaws.services.dynamodbv2.model.transform.ExecuteStatementResultJsonUnmarshaller;
import com.google.common.base.Strings;
import com.inttra.mercury.dynamo.respository.exception.DBRecordNotFoundException;
import com.inttra.mercury.dynamo.respository.id.DynamoDBId;
import com.inttra.mercury.dynamo.respository.id.DynamoHashAndSortKey;
import com.inttra.mercury.dynamo.respository.id.DynamoHashKey;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
public abstract class DynamoDBCrudRepository<T, ID extends DynamoDBId> implements CrudRepository<T, ID> {

    protected DynamoRepositoryConfig entityInformation;

    protected Class<T> domainType;

    protected DynamoDBMapper dynamoDBMapper;

    protected DynamoDBMapperConfig dynamoDBMapperConfig;

    private String tableName;

    protected DynamoDBMapperConfig dynamoDBMapperConfigForUpdate;

    private AmazonDynamoDB dynamoDB;

    public DynamoDBCrudRepository(
        DynamoDBMapper dynamoDBMapper,
        DynamoDBMapperConfig dynamoDBMapperConfig,
        DynamoRepositoryConfig entityInformation) {

        this(dynamoDBMapper, dynamoDBMapperConfig, entityInformation, null);
    }

    public DynamoDBCrudRepository(
            DynamoDBMapper dynamoDBMapper,
            DynamoDBMapperConfig dynamoDBMapperConfig,
            DynamoRepositoryConfig entityInformation,
            AmazonDynamoDB amazonDynamoDB) {

        this.entityInformation = entityInformation;
        this.dynamoDBMapper = dynamoDBMapper;
        this.dynamoDBMapperConfig = dynamoDBMapperConfig;
        this.domainType = entityInformation.getDomainType();
        this.dynamoDBMapperConfigForUpdate = getClonedDynamoDBMapperConfigBuilder()
                .withSaveBehavior(SaveBehavior.UPDATE_SKIP_NULL_ATTRIBUTES).build();
        if(amazonDynamoDB != null) {
            this.dynamoDB = amazonDynamoDB;
        }
    }

    @Override
    public Optional<T> findOne(ID id) {
        if (id instanceof DynamoHashAndSortKey) {
            DynamoHashAndSortKey compositeId = (DynamoHashAndSortKey) id;
            return Optional.ofNullable(dynamoDBMapper.load(domainType, compositeId.getHashKey(), compositeId.getSortKey()));
        } else if (id instanceof DynamoHashKey) {
            DynamoHashKey hashKeyId = (DynamoHashKey) id;
            return Optional.ofNullable(dynamoDBMapper.load(domainType, hashKeyId.getHashKey()));
        } else {
            throw new RuntimeException("Dynamo Domain should implements DynamoHashAndSortKey or DynamoHashKey interface");
        }
    }

    /**
     * Batch load does not return items in any particular order
     */
    @Override
    public List<T> findAll(Iterable<ID> ids) {
        Map<Class<?>, List<KeyPair>> keyPairsMap = new HashMap<>();
        List<KeyPair> keyPairs = new ArrayList<>();
        for (ID id : ids) {
            if (id instanceof DynamoHashAndSortKey) {
                DynamoHashAndSortKey compositeId = (DynamoHashAndSortKey) id;
                keyPairs.add(new KeyPair().withHashKey(
                    compositeId.getHashKey()).withRangeKey(
                    compositeId.getSortKey()));
            } else if (id instanceof DynamoHashKey) {
                DynamoHashKey hashKeyId = (DynamoHashKey) id;
                keyPairs.add(new KeyPair().withHashKey(hashKeyId.getHashKey()));
            }
        }

        if (keyPairs.isEmpty()) {
            return Collections.EMPTY_LIST;
        } else {
            keyPairsMap.put(domainType, keyPairs);
            return (List<T>) dynamoDBMapper.batchLoad(keyPairsMap).get(getOverriddenTableName());
        }
    }

    @Override
    public <S extends T> S save(S entity) {
        dynamoDBMapper.save(entity);
        return entity;
    }

    public <S extends T> S save(S entity, SaveBehavior saveBehavior) {
        DynamoDBMapperConfig newDynamoDBConfig = getClonedDynamoDBMapperConfigBuilder().withSaveBehavior(saveBehavior).build();
        dynamoDBMapper.save(entity, newDynamoDBConfig);
        return entity;
    }

    /**
     * Update with Skip Null Attributes
     * @param entity
     * @param <S>
     * @return
     */
    public <S extends T> S update(S entity) {
        dynamoDBMapper.save(entity, dynamoDBMapperConfigForUpdate);
        return entity;
    }


    @Override
    public <S extends T> S saveIfNotExist(S entity) {
        dynamoDBMapper.newTableMapper(domainType).saveIfNotExists(entity);
        return entity;
    }

    private static final class IteratorWrapper<S> implements Iterator<S> {

    	private Iterator<S> it;
    	
    	private List<S> entityList = new ArrayList<S>();

    	public IteratorWrapper(Iterator<S> it) {
    		this.it = it;
    	}

    	@Override
    	public boolean hasNext() {
    		return it.hasNext();
    	}

    	@Override 
    	public S next() {
    		S s = it.next();
    		entityList.add(s);
    		return s;
    	}
    	
    	public List<S> getEntityList() {
    		return entityList;
    	}
    }
    
    /**
     * Note:
     * - Save up to 400KB items at one time.
     * - Exponential retry logic is already implemented by dynamo itself if throughput throttle happens.
     */
    @Override
    public <S extends T> List<S> save(Iterable<S> entities) {
    	
        // need to add each element as it is processed, so as not to drain the
        // iterator before it is passed to the dynamo mapper
        IteratorWrapper<S> wrapper = new IteratorWrapper<S>(entities.iterator());
        
        Iterable<S> iterable = () -> wrapper;
        
        List<DynamoDBMapper.FailedBatch> failedBatches = dynamoDBMapper.batchSave(iterable);

        if (!failedBatches.isEmpty()) {
            for (DynamoDBMapper.FailedBatch batch : failedBatches) {
                log.error("Failed to save items: " + batch.getException());
                log.error("Unable to save " + batch.getUnprocessedItems());
            }
        }
        return wrapper.getEntityList();
    }

    @Override
    public boolean exists(@NonNull ID id) {
        return findOne(id) != null;
    }

    @Override
    public List<T> findAll() {
        assertScanEnabled(entityInformation.isFindAllUnpaginatedScanEnabled(), "findAll");
        DynamoDBScanExpression scanExpression = new DynamoDBScanExpression();
        return dynamoDBMapper.scan(domainType, scanExpression);
    }

    public ScanResultPage<T> scanPage(Integer limit, String exclusiveStartKey) {
        DynamoDBScanExpression scanExpression = new DynamoDBScanExpression().withLimit(limit);
        if (!Strings.isNullOrEmpty(exclusiveStartKey)) {
            Map<String, AttributeValue> scanExpressionAttrs = new HashMap<>();
            scanExpressionAttrs.put("hashKey", new AttributeValue().withS(exclusiveStartKey));
            scanExpression.setExclusiveStartKey(scanExpressionAttrs);
        }
        return dynamoDBMapper.scanPage(domainType, scanExpression);
    }

    @Override
    public long count() {
        assertScanEnabled(entityInformation.isCountUnpaginatedScanEnabled(), "count");
        final DynamoDBScanExpression scanExpression = new DynamoDBScanExpression();
        return dynamoDBMapper.count(domainType, scanExpression);
    }

    @Override
    public void deleteById(@NonNull ID id) throws DBRecordNotFoundException {
        Optional<T> entity = findOne(id);
        if (!entity.isPresent()) {
            throw new DBRecordNotFoundException(String.format("No %s entity with id %s exists!", domainType, id));
        }
        dynamoDBMapper.delete(entity.get());
    }

    @Override
    public void delete(@NonNull T entity) {
        dynamoDBMapper.delete(entity);
    }

    @Override
    public void delete(@NonNull Iterable<? extends T> entities) {

        List<T> entityList = new ArrayList<>();
        for (T entity : entities) {
            entityList.add(entity);
        }
        dynamoDBMapper.batchDelete(entityList);
    }

    @Override
    public void deleteAll() {
        assertScanEnabled(entityInformation.isDeleteAllUnpaginatedScanEnabled(), "deleteAll");
        dynamoDBMapper.batchDelete(findAll());
    }

    protected List<T> query(String hashKey, String queryExpression) {
        return this.query(null, hashKey, null, queryExpression, DYNAMO_READ_BEHAVIOUR.NOT_CONSISTENT);
    }

    /*
    Provide additional method overload to check dynamo read behavior with a choice between Read Consistent or Not.
     */
    protected List<T> query(String hashKey, String queryExpression, DYNAMO_READ_BEHAVIOUR dynamo_read_behaviour) {
        return this.query(null, hashKey, null, queryExpression, dynamo_read_behaviour);
    }

    protected List<T> query(String hashKey, String sortKey, String queryExpression) {
        return this.query(null, hashKey, sortKey, queryExpression, DYNAMO_READ_BEHAVIOUR.NOT_CONSISTENT);
    }

    /*
    Provide additional method overload to check dynamo read behavior with a choice between Read Consistent or Not.
    */
    protected List<T> query(String hashKey, String sortKey, String queryExpression,  DYNAMO_READ_BEHAVIOUR dynamo_read_behaviour) {
        return this.query(null, hashKey, sortKey, queryExpression, dynamo_read_behaviour);
    }

    protected List<T> query(String globalSecondaryIndexName, AttributeValue hashKey, AttributeValue sortKey, String queryExpression) {
        final Map<String, AttributeValue> expressionAttributeValues = new HashMap<>();
        if (hashKey != null) {
            expressionAttributeValues.put(":hashKeyValue", hashKey);
        }

        if (sortKey != null) {
            expressionAttributeValues.put(":sortKeyValue", sortKey);
        }
        return query(globalSecondaryIndexName, expressionAttributeValues, queryExpression);
    }

    protected List<T> query(String globalSecondaryIndexName, String hashKey, String sortKey, String queryExpression) {
        final Map<String, AttributeValue> expressionAttributeValues = new HashMap<>();
        if (hashKey != null) {
            expressionAttributeValues.put(":hashKeyValue", new AttributeValue().withS(hashKey));
        }

        if (sortKey != null) {
            expressionAttributeValues.put(":sortKeyValue", new AttributeValue().withS(sortKey));
        }
        return query(globalSecondaryIndexName, expressionAttributeValues, queryExpression, DYNAMO_READ_BEHAVIOUR.NOT_CONSISTENT);
    }

    protected List<T> query(String globalSecondaryIndexName, String hashKey, String sortKey, String queryExpression, int limit, String exclusiveStartKey) {
        final Map<String, AttributeValue> expressionAttributeValues = new HashMap<>();
        if (!Strings.isNullOrEmpty(hashKey)) {
            expressionAttributeValues.put(":hashKeyValue", new AttributeValue().withS(hashKey));
        }

        if (!Strings.isNullOrEmpty(sortKey)) {
            expressionAttributeValues.put(":sortKeyValue", new AttributeValue().withS(sortKey));
        }
        return query(globalSecondaryIndexName, expressionAttributeValues, queryExpression, null, DYNAMO_READ_BEHAVIOUR.NOT_CONSISTENT, limit, exclusiveStartKey);
    }

    /*
    Provide additional method overload to check dynamo read behavior with a choice between Read Consistent or Not.
    */
    protected List<T> query(String globalSecondaryIndexName, String hashKey, String sortKey, String queryExpression, DYNAMO_READ_BEHAVIOUR dynamo_read_behaviour) {
        final Map<String, AttributeValue> expressionAttributeValues = new HashMap<>();
        if (hashKey != null) {
            expressionAttributeValues.put(":hashKeyValue", new AttributeValue().withS(hashKey));
        }

        if (sortKey != null) {
            expressionAttributeValues.put(":sortKeyValue", new AttributeValue().withS(sortKey));
        }
        return query(globalSecondaryIndexName, expressionAttributeValues, queryExpression, dynamo_read_behaviour);
    }

    protected List<T> query(String globalSecondaryIndexName, Map<String, AttributeValue> expressionAttributeValues, String queryExpression) {
    	return query(globalSecondaryIndexName, expressionAttributeValues, queryExpression, null, DYNAMO_READ_BEHAVIOUR.NOT_CONSISTENT);
    }

    /*
    Provide additional method overload to check dynamo read behavior with a choice between Read Consistent or Not.
    */
    protected List<T> query(String globalSecondaryIndexName, Map<String, AttributeValue> expressionAttributeValues, String queryExpression,
                            DYNAMO_READ_BEHAVIOUR dynamo_read_behaviour) {
        return query(globalSecondaryIndexName, expressionAttributeValues, queryExpression, null, dynamo_read_behaviour);
    }

    protected List<T> query(String globalSecondaryIndexName, Map<String, AttributeValue> expressionAttributeValues, String queryExpression,
                            String filterExpression) {

        final DynamoDBQueryExpression<T> dynamoDBQueryExpression = new DynamoDBQueryExpression<T>()
                .withConsistentRead(false)
                .withKeyConditionExpression(queryExpression)
                .withExpressionAttributeValues(expressionAttributeValues);

        if (globalSecondaryIndexName != null) {
            dynamoDBQueryExpression.withIndexName(globalSecondaryIndexName);
        }

        if (filterExpression != null) {
            dynamoDBQueryExpression.withFilterExpression(filterExpression);
        }

        PaginatedQueryList<T> results = this.dynamoDBMapper.query(domainType, dynamoDBQueryExpression);
        results.loadAllResults();
        return new ArrayList<>(results);
    }
    
    protected List<T> query(String globalSecondaryIndexName, Map<String, AttributeValue> expressionAttributeValues, String queryExpression,
                            String filterExpression, DYNAMO_READ_BEHAVIOUR dynamo_read_behaviour) {

        final DynamoDBQueryExpression<T> dynamoDBQueryExpression = new DynamoDBQueryExpression<T>()
            .withConsistentRead(dynamo_read_behaviour.isReadConsistent())
            .withKeyConditionExpression(queryExpression)
            .withExpressionAttributeValues(expressionAttributeValues);

        if (globalSecondaryIndexName != null) {
            dynamoDBQueryExpression.withIndexName(globalSecondaryIndexName);
        }

        if (filterExpression != null) {
        	dynamoDBQueryExpression.withFilterExpression(filterExpression);
        }
        
        PaginatedQueryList<T> results = this.dynamoDBMapper.query(domainType, dynamoDBQueryExpression);
        results.loadAllResults();
        return new ArrayList<>(results);
    }

    protected List<T> query(String globalSecondaryIndexName, Map<String, AttributeValue> expressionAttributeValues, String queryExpression,
                            String filterExpression, DYNAMO_READ_BEHAVIOUR dynamo_read_behaviour, int limit, String exclusiveStartKey) {
        final DynamoDBQueryExpression<T> dynamoDBQueryExpression = new DynamoDBQueryExpression<T>()
                .withConsistentRead(dynamo_read_behaviour.isReadConsistent())
                .withKeyConditionExpression(queryExpression)
                .withExpressionAttributeValues(expressionAttributeValues);

        if(limit > 0) {
            dynamoDBQueryExpression.withLimit(limit);
        }

        if(!Strings.isNullOrEmpty(exclusiveStartKey)) {
            Map<String, AttributeValue> exclusiveStartKeyAttribute = new HashMap<>();
            exclusiveStartKeyAttribute.put("hashKey", new AttributeValue().withS(exclusiveStartKey));
            dynamoDBQueryExpression.withExclusiveStartKey(exclusiveStartKeyAttribute);
        }

        if (globalSecondaryIndexName != null) {
            dynamoDBQueryExpression.withIndexName(globalSecondaryIndexName);
        }

        if (filterExpression != null) {
            dynamoDBQueryExpression.withFilterExpression(filterExpression);
        }

        PaginatedQueryList<T> results = this.dynamoDBMapper.query(domainType, dynamoDBQueryExpression);
        results.loadAllResults();
        return new ArrayList<>(results);
    }

    protected List<T> queryWithSizeLimit(String globalSecondaryIndexName,
                                         Map<String, AttributeValue> expressionAttributeValues,
                                         String queryExpression,
                                         String filterExpression,
                                         DYNAMO_READ_BEHAVIOUR dynamo_read_behaviour,
                                         int rowLimit) {

        final DynamoDBQueryExpression<T> dynamoDBQueryExpression = new DynamoDBQueryExpression<T>()
                .withConsistentRead(dynamo_read_behaviour.isReadConsistent())
                .withKeyConditionExpression(queryExpression)
                .withExpressionAttributeValues(expressionAttributeValues);

        if (globalSecondaryIndexName != null) {
            dynamoDBQueryExpression.withIndexName(globalSecondaryIndexName);
        }

        if (filterExpression != null) {
            dynamoDBQueryExpression.withFilterExpression(filterExpression);
        }

        PaginatedQueryList<T> results = this.dynamoDBMapper.query(domainType, dynamoDBQueryExpression);
        List<T> rows = new ArrayList<>();
        Iterator<T> iterator = results.iterator();
        while (iterator.hasNext() && rows.size() < rowLimit) {
            rows.add(iterator.next());
        }
        return rows;
    }

    /***
     *  Query the dynamodb table using SQL like statements - PartiSQL
     *  For PartiQL reads (SELECT statement), if the total number of processed items exceeds
     *  the maximum dataset size limit of 1 MB, the read stops and results are returned to
     *  the user as a LastEvaluatedKey value to continue the read in a subsequent operation.
     *  If NextToken is present, you need to paginate the result set and include NextToken.
     *  Hence do-while loop is utilized to loop through all the results.
     *  Note: Please use this option carefully as it has potential to return very large result set , leading to performance and memory issues.
     * @param statement
     * @param parameters
     * @return
     */
    protected List<T> queryWithSelectStatement(String statement, List<AttributeValue> parameters) {
        Objects.requireNonNull(statement, "Statement cannot be empty.");

        if(dynamoDB == null) {
            throw new IllegalArgumentException("DynamoDB client is not set. Use the appropriate constructor.");
        }

        ExecuteStatementRequest request = new ExecuteStatementRequest()
                .withStatement(statement)
                .withConsistentRead(false)
                .withReturnConsumedCapacity(ReturnConsumedCapacity.NONE);
        List<T> results = new ArrayList<>();
        ExecuteStatementResult statementResult;
        String nextToken = null;

        if(parameters != null && !parameters.isEmpty()) {
            request.setParameters(parameters);
        }


        do {
            statementResult = this.dynamoDB.executeStatement(request); // execute the statement
            List<Map<String, AttributeValue>>  iterResults =  statementResult.getItems();
            if(iterResults != null && !iterResults.isEmpty()) {
                results.addAll(dynamoDBMapper.marshallIntoObjects(domainType, iterResults, this.dynamoDBMapperConfig));
            }

            nextToken = statementResult.getNextToken();
            request.setNextToken(nextToken);
        }
        while (!Strings.isNullOrEmpty(nextToken));

        return results.stream().filter(Objects::nonNull).collect(Collectors.toList());
    }

    protected String getOverriddenTableName() {
        if (tableName == null) {
            tableName = new DynamoDBMapperConfig.DefaultTableNameResolver().getTableName(domainType, dynamoDBMapperConfig);
        }
        return tableName;
    }

    private void assertScanEnabled(boolean scanEnabled, String methodName) {
        if (!scanEnabled) {
            throw new RuntimeException("Scanning for " + methodName + "() queries is not enabled.");
        }
    }

    protected DynamoDBMapperConfig.Builder getClonedDynamoDBMapperConfigBuilder() {
        return DynamoDBMapperConfig.builder()
            .withSaveBehavior(dynamoDBMapperConfig.getSaveBehavior())
            .withConsistentReads(dynamoDBMapperConfig.getConsistentReads())
            .withTableNameOverride(dynamoDBMapperConfig.getTableNameOverride())
            .withTableNameResolver(dynamoDBMapperConfig.getTableNameResolver())
            .withConversionSchema(dynamoDBMapperConfig.getConversionSchema())
            .withTypeConverterFactory(dynamoDBMapperConfig.getTypeConverterFactory())
            .withBatchLoadRetryStrategy(dynamoDBMapperConfig.getBatchLoadRetryStrategy())
            .withBatchWriteRetryStrategy(dynamoDBMapperConfig.getBatchWriteRetryStrategy())
            .withObjectTableNameResolver(dynamoDBMapperConfig.getObjectTableNameResolver())
            .withPaginationLoadingStrategy(dynamoDBMapperConfig.getPaginationLoadingStrategy())
            .withRequestMetricCollector(dynamoDBMapperConfig.getRequestMetricCollector());

    }

    protected Iterable<ID> getIterable(List<T> objectList) {
        return objectList.stream().map(id -> (ID) id).collect(Collectors.toList());
    }

}
