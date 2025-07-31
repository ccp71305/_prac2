package com.inttra.mercury.cloudsdk.database.api;

import com.inttra.mercury.cloudsdk.database.api.id.EntityId;

import java.util.List;
import java.util.Optional;

/**
 * A generic repository interface for database operations.
 * Provides basic CRUD (Create, Read, Update, Delete) operations as well as batch processing 
 * and querying capabilities for entities of type T.
 *
 * @param <T> The type of entity this repository manages
 */
public interface DatabaseRepository<T, ID extends EntityId> {
    
    
    Optional<T> findById(ID id);
    
    
    List<T> findAll(Iterable<ID> ids);
    
    <S extends T> S save(S item);
    
    <S extends T> S saveIfNotExist(S entity);
    
    <S extends T> List<S> save(Iterable<S> entities);
    
    boolean exists(ID id);
        
    List<T> findAll();
    
    long count();
    
    void deleteById(ID id);
    
    void delete(T item);
    
    void batchDelete(List<T> items);
    
    List<T> batchSave(List<T> items, boolean ignoreDuplicates, boolean retry);
    
    List<T> batchGetByIds(List<ID> ids);
    
    // Query operations
    List<T> query(QuerySpec querySpec);
    
}
