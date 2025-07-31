package com.inttra.mercury.cloudsdk.database.api;

import com.inttra.mercury.cloudsdk.database.model.CloudAttributeValue;

import java.util.Map;

/**
 * This interface provides an abstraction for defining query parameters and conditions
 */
public interface QuerySpec {
    String getTableName();
    String getIndexName(); // TODO Consider Optional<T>
    String getPartitionKeyName();
    CloudAttributeValue getPartitionKeyValue();
    String getSortKeyName(); // TODO Consider Optional<T>
    String getSortKeyCondition();
    CloudAttributeValue getSortKeyValue();
    Map<String, String> getFilterExpressions();
    String getFilterExpression();
    Map<String, CloudAttributeValue> getExpressionAttributeValues();
    String getQueryExpression();
    Integer getLimit();
    boolean isScanForward();
    boolean isConsistentRead();
}
