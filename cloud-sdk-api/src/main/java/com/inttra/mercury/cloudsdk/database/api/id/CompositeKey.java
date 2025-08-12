package com.inttra.mercury.cloudsdk.database.api.id;

/**
 * Interface for composite keys consisting of partition and sort keys.
 *
 * @param <P> Type of the partition key
 * @param <S> Type of the sort key
 */
public interface CompositeKey<P, S> extends EntityId {
    /**
     * Gets the partition key part
     * @return the partition key
     */
    P getPartitionKey();
    
    /**
     * Gets the sort key part
     * @return the sort key
     */
    S getSortKey();
}

