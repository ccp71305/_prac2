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
    Map<String, CloudAttributeValue> getExpressionAttributeValues();
    Integer getLimit();
    boolean isScanForward();
}
