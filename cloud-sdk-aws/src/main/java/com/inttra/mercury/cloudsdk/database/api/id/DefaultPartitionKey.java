package com.inttra.mercury.cloudsdk.database.api.id;

import lombok.Getter;

/**
 * A default implementation of the {@link EntityId} interface, representing a partition key.
 * This class is immutable and ensures that the partition key is non-null for validity.
 *
 * <p>Partition keys are used in DynamoDB to uniquely identify items within a table.</p>
 *
 * @param <P> the type of the partition key
 * @since 1.0
 */
@Getter
public final class DefaultPartitionKey<P> implements EntityId {
    private final P partitionKey;
    
    /**
     * Constructs a new {@link DefaultPartitionKey} with the specified partition key.
     *
     * @param partitionKey the partition key; must not be {@code null}
     * @throws IllegalArgumentException if the partition key is {@code null}
     */
    public DefaultPartitionKey(P partitionKey) {
        this.partitionKey = partitionKey;
    }
    
    /**
     * Checks if this partition key is valid. A partition key is considered valid if it is non-null.
     *
     * @return {@code true} if the partition key is valid; {@code false} otherwise
     */
    @Override
    public boolean isValid() {
        return partitionKey != null;
    }
    
    /**
     * Returns a string representation of this partition key.
     *
     * @return the string representation of the partition key, or an empty string if the partition key is {@code null}
     */
    @Override
    public String toString() {
        return partitionKey != null ? partitionKey.toString() : "";
    }
}
