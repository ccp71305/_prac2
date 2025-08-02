package com.inttra.mercury.cloudsdk.database.api.id;

import lombok.Getter;

@Getter
public final class DefaultPartitionKey<P> implements EntityId {
    private final P partitionKey;
    
    public DefaultPartitionKey(P partitionKey) {
        this.partitionKey = partitionKey;
    }
    
    @Override
    public boolean isValid() {
        return partitionKey != null;
    }
    
    @Override
    public String toString() {
        return partitionKey != null ? partitionKey.toString() : "";
    }
}
