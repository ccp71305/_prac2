package com.inttra.mercury.dynamo.respository.id;

public interface DynamoHashAndSortKey<HK, SK> extends DynamoDBId {

    HK getHashKey();

    void setHashKey(HK hashKey);

    SK getSortKey();

    void setSortKey(SK sortKey);
}
