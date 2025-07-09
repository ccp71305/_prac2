package com.inttra.mercury.cloudsdk.database.api;

import com.inttra.mercury.cloudsdk.database.model.CloudAttributeValue;

import java.util.Map;

/**
 * This interface provides an abstraction for defining query parameters and conditions
 */
public interface QuerySpec {
    String getTableName();
    String getIndexName();
    String getPartitionKeyName();
    CloudAttributeValue getPartitionKeyValue();
    String getSortKeyName();
    String getSortKeyCondition();
    CloudAttributeValue getSortKeyValue();
    Map<String, String> getFilterExpressions();
    Map<String, CloudAttributeValue> getExpressionAttributeValues();
    Integer getLimit();
    boolean isScanForward();
}
