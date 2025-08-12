package com.inttra.mercury.cloudsdk.database.api.id;

/**
 * A default implementation of the {@link CompositeKey} interface, representing a composite key
 * with a partition key and a sort key. This class is immutable and ensures that both keys are
 * non-null for validity.
 *
 * <p>Composite keys are commonly used in DynamoDB to uniquely identify items within a table.</p>
 *
 * @param <P> the type of the partition key
 * @param <S> the type of the sort key
 * @since 1.0
 */
public final class DefaultCompositeKey<P, S> implements CompositeKey<P, S> {
    private final P partitionKey;
    private final S sortKey;
    
    /**
     * Constructs a new {@link DefaultCompositeKey} with the specified partition key and sort key.
     *
     * @param partitionKey the partition key; 
     * @param sortKey the sort key; 
     */
    public DefaultCompositeKey(P partitionKey, S sortKey) {
        this.partitionKey = partitionKey;
        this.sortKey = sortKey;
    }
    
    /**
     * Retrieves the partition key of this composite key.
     *
     * @return the partition key
     */
    @Override
    public P getPartitionKey() {
        return partitionKey;
    }
    
    /**
     * Retrieves the sort key of this composite key.
     *
     * @return the sort key
     */
    @Override
    public S getSortKey() {
        return sortKey;
    }
    
    /**
     * Checks if this composite key is valid. A composite key is considered valid if both
     * the partition key and sort key are non-null.
     *
     * @return {@code true} if the composite key is valid; {@code false} otherwise
     */
    @Override
    public boolean isValid() {
        return partitionKey != null && sortKey != null;
    }
    
    /**
     * Returns a string representation of this composite key in the format
     * {@code partitionKey#sortKey}.
     *
     * @return a string representation of the composite key
     */
    @Override
    public String toString() {
        return String.valueOf(partitionKey) + "#" + String.valueOf(sortKey);
    }
}
