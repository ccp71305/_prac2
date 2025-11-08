package com.inttra.mercury.cloudsdk.database.api;

import com.inttra.mercury.cloudsdk.database.api.id.EntityId;

import java.util.List;
import java.util.Optional;

/**
 * A generic repository interface for database operations.
 * Provides CRUD operations and batch processing methods for entities.
 *
 * @param <T>  the type of the entity
 * @param <ID> the type of the entity's identifier, which must extend {@link EntityId}
 * @since 1.0
 */
public interface DatabaseRepository<T, ID extends EntityId> {
    
    /**
     * Finds an entity by its identifier.
     *
     * @param id the identifier of the entity
     * @return an {@link Optional} containing the entity if found, or empty if not found
     */
    Optional<T> findById(ID id);
    
    /**
     * Finds an entity by its identifier with optional consistent read.
     *
     * @param id the identifier of the entity
     * @param consistentRead whether to use strongly consistent read
     * @return an {@link Optional} containing the entity if found, or empty if not found
     */
    Optional<T> findById(ID id, boolean consistentRead);
    
    
    /**
     * Finds all entities by their identifiers.
     *
     * @param ids the identifiers of the entities
     * @return a list of entities matching the given identifiers
     */
    List<T> findAll(Iterable<ID> ids);
    
    /**
     * Saves a single entity to the database.
     *
     * @param item the entity to save
     * @param <S>  the type of the entity
     * @return the saved entity
     */
    <S extends T> S save(S item);
    
    /**
     * Updates an existing entity in the database, skipping null scalar attributes.
     * <p>
     * This method performs an update operation that preserves scalar attributes which are null
     * in the provided entity. Complex types (Lists, Maps, Sets) may be overwritten even if null.
     * It is advised to have @DynamoDbIgnoreNulls annotation on such fields if you do not want
     * them to be overwritten by DynamoDb if null.
     * </p>
     *
     * @param item the entity to update
     * @param <S>  the type of the entity
     * @return the updated entity
     * @since 1.0
     */
    <S extends T> S update(S item);
    
    /**
     * Saves an entity only if it does not already exist in the database.
     *
     * @param entity the entity to save
     * @param <S>    the type of the entity
     * @return the saved entity
     */
    <S extends T> java.util.Optional<S> saveIfNotExist(S entity);
    
    /**
     * Saves multiple entities to the database.
     *
     * @param entities the entities to save
     * @param <S>      the type of the entities
     * @return a list of saved entities
     */
    <S extends T> List<S> save(Iterable<S> entities);
    
    /**
     * Checks if an entity exists in the database by its identifier.
     *
     * @param id the identifier of the entity
     * @return {@code true} if the entity exists, {@code false} otherwise
     */
    boolean exists(ID id);
    
    /**
     * Queries the database using a {@link QuerySpec}.
     *
     * @param querySpec the query specification
     * @return a list of entities matching the query
     */
    List<T> query(QuerySpec querySpec);
    
    /**
     * Finds all entities in the database.
     *
     * @return a list of all entities
     */
    List<T> findAll();
    
    /**
     * Counts the total number of entities in the database.
     *
     * @return the total count of entities
     */
    long count();
    
    /**
     * Deletes an entity by its identifier.
     *
     * @param id the identifier of the entity to delete
     */
    void deleteById(ID id);
    
    /**
     * Deletes a single entity from the database.
     *
     * @param item the entity to delete
     */
    void delete(T item);
    
    /**
     * Deletes multiple entities from the database.
     *
     * @param entities the entities to delete
     */
    void delete(Iterable<? extends T> entities);
    
    /**
     * Saves multiple entities in a batch operation.
     *
     * @param items            the entities to save
     * @param ignoreDuplicates whether to ignore duplicate entries
     * @param retry            whether to retry on failure
     * @return a list of saved entities
     */
    List<T> batchSave(List<T> items, boolean ignoreDuplicates, boolean retry);
    
    /**
     * Retrieves multiple entities by their identifiers in a batch operation.
     *
     * @param ids the identifiers of the entities to retrieve
     * @return a list of entities matching the given identifiers
     */
    List<T> batchGetByIds(List<ID> ids);
    
    /**
     * Deletes multiple entities in a batch operation.
     *
     * @param items the entities to delete
     */
    void batchDelete(List<T> items);
    
    List<T> export(final String projectionExpression, final Integer limit);
}
