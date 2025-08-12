package com.inttra.mercury.cloudsdk.database.api.id;

/**
 * Base interface for entity identifiers.
 * Provides a common abstraction for different types of IDs used across the system.
 */
public interface EntityId {
    /**
     * Validates if the ID is complete and valid
     * @return true if the ID is valid, false otherwise
     */
    boolean isValid();
}
