package com.inttra.mercury.cloudsdk.database.impl;

import com.inttra.mercury.cloudsdk.database.api.QuerySpec;
import com.inttra.mercury.cloudsdk.database.model.CloudAttributeValue;
import com.inttra.mercury.cloudsdk.database.model.CloudAttributeValueConverter;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.util.Collections;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Immutable implementation of {@link QuerySpec}.
 *
 */
public final class DefaultQuerySpec implements QuerySpec {
    private final String tableName;
    private final String indexName;
    private final String partitionKeyName;
    private final CloudAttributeValue partitionKeyValue;
    private final String sortKeyName;
    private final String sortKeyCondition;
    private final CloudAttributeValue sortKeyValue;
    private final Map<String, String> filterExpressions;
    private final String filterExpression;
    private final Map<String, CloudAttributeValue> expressionAttributeValues;
    private final Integer limit;
    private final boolean scanForward;
    private final boolean consistentRead;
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
