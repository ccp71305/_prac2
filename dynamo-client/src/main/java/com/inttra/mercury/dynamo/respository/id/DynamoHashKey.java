package com.inttra.mercury.dynamo.respository.id;

public interface DynamoHashKey<K> extends DynamoDBId {

    K getHashKey();

    void setHashKey(K hashKey);

}
