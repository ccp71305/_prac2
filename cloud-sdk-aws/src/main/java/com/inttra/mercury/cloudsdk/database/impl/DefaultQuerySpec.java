package com.inttra.mercury.cloudsdk.database.impl;

import com.inttra.mercury.cloudsdk.database.api.QuerySpec;
import com.inttra.mercury.cloudsdk.database.model.CloudAttributeValue;
import com.inttra.mercury.cloudsdk.database.model.CloudAttributeValueConverter;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.util.Collections;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Immutable implementation of the {@link QuerySpec} interface.
 * <p>
 * This class represents the specifications for a query to be executed on a DynamoDB table or index.
 * It includes details such as the table name, index name, partition key, sort key, filter expressions,
 * and other query parameters.
 * </p>
 * <p>
 * Instances of this class are created using the {@link Builder} class, ensuring immutability and
 * thread-safety. The builder validates required fields such as {@code tableName}, {@code partitionKeyName},
 * and {@code partitionKeyValue}.
 * </p>
 *
 * @since 1.0
 * @see QuerySpec
 * @see Builder
 */
public final class DefaultQuerySpec implements QuerySpec {
    /**
     * The name of the DynamoDB table to query.
     * This field is mandatory and must not be null.
     */
    private final String tableName;
    
    /**
     * The name of the index to query, if applicable.
     * If null, the query will be executed on the main table.
     */
    private final String indexName;
    
    /**
     * The name of the partition key attribute.
     * This field is mandatory and must not be null.
     */
    private final String partitionKeyName;
    
    /**
     * The value of the partition key attribute.
     * This field is mandatory and must not be null.
     */
    private final CloudAttributeValue partitionKeyValue;
    
    /**
     * The name of the sort key attribute, if applicable.
     * If null, no sort key condition will be applied.
     */
    private final String sortKeyName;
    
    /**
     * The condition to apply to the sort key (e.g., EQ, BEGINS_WITH).
     * If null, no sort key condition will be applied.
     */
    private final String sortKeyCondition;
    
    /**
     * The value of the sort key attribute, if applicable.
     * If null, no sort key condition will be applied.
     */
    private final CloudAttributeValue sortKeyValue;
    
    /**
     * A map of filter expressions to apply to the query.
     * The key is the attribute name, and the value is the filter condition.
     * If null or empty, no filter expressions will be applied.
     */
    private final Map<String, String> filterExpressions;
    
    /**
     * A single filter expression to apply to the query.
     * If null or empty, no filter expression will be applied.
     */
    private final String filterExpression;
    
    /**
     * A map of attribute values used in the filter expressions.
     * The key is the placeholder name, and the value is the attribute value.
     * If null or empty, no attribute values will be used.
     */
    private final Map<String, CloudAttributeValue> expressionAttributeValues;
    
    /**
     * The maximum number of items to return in the query result.
     * If null, no limit will be applied.
     */
    private final Integer limit;
    
    /**
     * Whether the query results should be returned in ascending order.
     * Defaults to true.
     */
    private final boolean scanForward;
    
    /**
     * Whether the query should use strongly consistent reads.
     * Defaults to false.
     */
    private final boolean consistentRead;
    
    /**
     * A custom query expression to use for the query.
     * If null, the query will be constructed using the other fields.
     */
    private final String queryExpression;
    
    private DefaultQuerySpec(Builder builder) {
        if (builder.tableName == null) {
            throw new IllegalArgumentException("tableName must not be null");
        }
        if (builder.partitionKeyName == null) {
            throw new IllegalArgumentException("partitionKeyName must not be null");
        }
        if (builder.partitionKeyValue == null) {
            throw new IllegalArgumentException("partitionKeyValue must not be null");
        }
        this.tableName = builder.tableName;
        this.indexName = builder.indexName;
        this.partitionKeyName = builder.partitionKeyName;
        this.partitionKeyValue = builder.partitionKeyValue;
        this.sortKeyName = builder.sortKeyName;
        this.sortKeyCondition = builder.sortKeyCondition;
        this.sortKeyValue = builder.sortKeyValue;
        this.filterExpressions = builder.filterExpressions != null ? builder.filterExpressions : Collections.emptyMap();
        this.filterExpression = builder.filterExpression;
        this.expressionAttributeValues = builder.expressionAttributeValues != null ? builder.expressionAttributeValues : Collections.emptyMap();
        this.limit = builder.limit;
        this.scanForward = builder.scanForward;
        this.consistentRead = builder.consistentRead;
        this.queryExpression = builder.queryExpression;
    }
    
    @Override public String getTableName() { return tableName; }
    @Override public String getIndexName() { return indexName; }
    @Override public String getPartitionKeyName() { return partitionKeyName; }
    @Override public CloudAttributeValue getPartitionKeyValue() { return partitionKeyValue; }
    @Override public String getSortKeyName() { return sortKeyName; }
    @Override public String getSortKeyCondition() { return sortKeyCondition; }
    @Override public CloudAttributeValue getSortKeyValue() { return sortKeyValue; }
    @Override public Map<String, String> getFilterExpressions() { return filterExpressions; }
    @Override public String getFilterExpression() { return filterExpression;
    }
    
    @Override public Map<String, CloudAttributeValue> getExpressionAttributeValues() { return expressionAttributeValues; }
    @Override public Integer getLimit() { return limit; }
    @Override public boolean isScanForward() { return scanForward; }
    @Override public boolean isConsistentRead() { return consistentRead; }
    @Override public String getQueryExpression() { return queryExpression; }    
    
    public AttributeValue getPartitionKeyAttributeValue() {
        return CloudAttributeValueConverter.toAws(getPartitionKeyValue());
    }
    
    public AttributeValue getSortKeyAttributeValue() {
        return getSortKeyValue() == null ? null : CloudAttributeValueConverter.toAws(getSortKeyValue());
    }
    
    public Map<String, AttributeValue> getExpressionAttributeValuesAsAws() {
        Map<String, CloudAttributeValue> values = getExpressionAttributeValues();
        if (values == null || values.isEmpty()) {
            return Collections.emptyMap();
        }
        return values.entrySet().stream()
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                e -> CloudAttributeValueConverter.toAws(e.getValue())
            ));
    }
    
    public static Builder builder() {
        return new Builder();
    }
    
    public static final class Builder {
        private String tableName;
        private String indexName;
        private String partitionKeyName;
        private CloudAttributeValue partitionKeyValue;
        private String sortKeyName;
        private String sortKeyCondition;
        private CloudAttributeValue sortKeyValue;
        private Map<String, String> filterExpressions;
        private String filterExpression;
        private Map<String, CloudAttributeValue> expressionAttributeValues;
        private Integer limit;
        private boolean scanForward = true;
        private boolean consistentRead = false;
        private String queryExpression;
        
        public Builder tableName(String tableName) {
            this.tableName = tableName;
            return this;
        }
        public Builder indexName(String indexName) {
            this.indexName = indexName;
            return this;
        }
        public Builder partitionKeyName(String partitionKeyName) {
            this.partitionKeyName = partitionKeyName;
            return this;
        }
        public Builder partitionKeyValue(CloudAttributeValue partitionKeyValue) {
            this.partitionKeyValue = partitionKeyValue;
            return this;
        }
        public Builder sortKeyName(String sortKeyName) {
            this.sortKeyName = sortKeyName;
            return this;
        }
        public Builder sortKeyCondition(String sortKeyCondition) {
            this.sortKeyCondition = sortKeyCondition;
            return this;
        }
        public Builder sortKeyValue(CloudAttributeValue sortKeyValue) {
            this.sortKeyValue = sortKeyValue;
            return this;
        }
        public Builder filterExpressions(Map<String, String> filterExpressions) {
            this.filterExpressions = filterExpressions;
            return this;
        }
        public Builder filterExpression(String filterExpression) {
            this.filterExpression = filterExpression;
            return this;
        }   
        public Builder expressionAttributeValues(Map<String, CloudAttributeValue> expressionAttributeValues) {
            this.expressionAttributeValues = expressionAttributeValues;
            return this;
        }
        public Builder limit(Integer limit) {
            this.limit = limit;
            return this;
        }
        public Builder scanForward(boolean scanForward) {
            this.scanForward = scanForward;
            return this;
        }
        public Builder consistentRead(boolean consistentRead) {
            this.consistentRead = consistentRead;
            return this;
        }
        public Builder queryExpression(String queryExpression) {
            this.queryExpression = queryExpression;
            return this;
        }
        public DefaultQuerySpec build() {
            return new DefaultQuerySpec(this);
        }
    }
}
