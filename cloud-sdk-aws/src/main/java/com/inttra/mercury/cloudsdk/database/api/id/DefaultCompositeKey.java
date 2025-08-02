package com.inttra.mercury.cloudsdk.database.api.id;

public final class DefaultCompositeKey<P, S> implements CompositeKey<P, S> {
    private final P partitionKey;
    private final S sortKey;
    
    public DefaultCompositeKey(P partitionKey, S sortKey) {
        this.partitionKey = partitionKey;
        this.sortKey = sortKey;
    }
    
    @Override
    public P getPartitionKey() {
        return partitionKey;
    }
    
    @Override
    public S getSortKey() {
        return sortKey;
    }
    
    @Override
    public boolean isValid() {
        return partitionKey != null && sortKey != null;
    }
    
    @Override
    public String toString() {
        return String.valueOf(partitionKey) + "#" + String.valueOf(sortKey);
    }
}
