package com.inttra.mercury.cloudsdk.database.api;

import java.util.List;
import java.util.Optional;

/**
 * A generic repository interface for database operations.
 * Provides basic CRUD (Create, Read, Update, Delete) operations as well as batch processing 
 * and querying capabilities for entities of type T.
 *
 * @param <T> The type of entity this repository manages
 */
public interface DatabaseRepository<T> {
    // Basic CRUD operations
    void save(T item);
    Optional<T> findById(String partitionKey, String sortKey);
    Optional<T> findById(String partitionKey);
    List<T> findAll();
    void delete(T item);
    void deleteById(String partitionKey, String sortKey);
    
    // Batch operations
    List<T> batchSave(List<T> items, boolean ignoreDuplicates, boolean retry);
    List<T> batchGetByIds(List<String> partitionKeys, List<String> sortKeys);
    void batchDelete(List<T> items);
    
    // Query operations
    List<T> query(QuerySpec querySpec);
    
}
