package com.inttra.mercury.dynamo.respository.id;

/**
 * - Better to use '|' for splitter combined attribute because it is not commonly used in text description
 * - Sort Key prefix is used for wildcard match all sort keys
 */
public interface DynamoDBId {
    String KEY_SPLITTER = "|";
    String SORT_KEY_PREFIX = "%";
}
