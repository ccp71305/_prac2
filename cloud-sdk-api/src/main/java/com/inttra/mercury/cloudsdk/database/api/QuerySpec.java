package com.inttra.mercury.cloudsdk.database.api;

import com.inttra.mercury.cloudsdk.database.model.CloudAttributeValue;

import java.util.Map;

/**
 * This interface provides an abstraction for defining query parameters and conditions
 */
public interface QuerySpec {
    /**
     * Retrieves the name of the DynamoDB table to query.
     *
     * @return the table name
     * @since 1.0
     */
    String getTableName();
    
    /**
     * Retrieves the name of the index to query, if applicable.
     *
     * @return the index name, or {@code null} if no index is specified
     * @since 1.0
     */
    String getIndexName();
    
    /**
     * Retrieves the name of the partition key used in the query.
     *
     * @return the partition key name
     * @since 1.0
     */
    String getPartitionKeyName();
    
    /**
     * Retrieves the value of the partition key used in the query.
     *
     * @return the partition key value
     * @since 1.0
     */
    CloudAttributeValue getPartitionKeyValue();
    
    /**
     * Retrieves the name of the sort key used in the query, if applicable.
     *
     * @return the sort key name, or {@code null} if no sort key is specified
     * @since 1.0
     */
    String getSortKeyName();
    
    /**
     * Retrieves the condition applied to the sort key in the query.
     *
     * @return the sort key condition, or {@code null} if no condition is specified
     * @since 1.0
     */
    String getSortKeyCondition();
    
    /**
     * Retrieves the value of the sort key used in the query, if applicable.
     *
     * @return the sort key value, or {@code null} if no sort key is specified
     * @since 1.0
     */
    CloudAttributeValue getSortKeyValue();
    
    /**
     * Retrieves the filter expressions applied to the query.
     *
     * @return a map of filter expressions, where the key is the expression name and the value is the expression
     * @since 1.0
     */
    Map<String, String> getFilterExpressions();
    
    /**
     * Retrieves the combined filter expression applied to the query.
     *
     * @return the filter expression, or {@code null} if no filter is specified
     * @since 1.0
     */
    String getFilterExpression();
    
    /**
     * Retrieves the attribute values used in the query expressions.
     *
     * @return a map of attribute values, where the key is the attribute name and the value is the attribute value
     * @since 1.0
     */
    Map<String, CloudAttributeValue> getExpressionAttributeValues();
    
    /**
     * Retrieves the query expression used to filter results.
     *
     * @return the query expression, or {@code null} if no expression is specified
     * @since 1.0
     */
    String getQueryExpression();
    
    /**
     * Retrieves the maximum number of items to return in the query result.
     *
     * @return the limit, or {@code null} if no limit is specified
     * @since 1.0
     */
    Integer getLimit();
    
    /**
     * Indicates whether the query results should be returned in ascending order.
     *
     * @return {@code true} if results are returned in ascending order; {@code false} otherwise
     * @since 1.0
     */
    boolean isScanForward();
    
    /**
     * Indicates whether the query should use consistent reads.
     *
     * @return {@code true} if consistent reads are enabled; {@code false} otherwise
     * @since 1.0
     */
    boolean isConsistentRead();
}
