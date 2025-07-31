package com.inttra.mercury.cloudsdk.database.api;

import com.inttra.mercury.cloudsdk.database.api.id.EntityId;
import com.inttra.mercury.cloudsdk.database.model.CloudAttributeValue;

import java.util.Map;

/**
 * Interface for mapping entities to and from attribute maps.
 *
 * <p>This interface defines methods for converting an entity of type {@code T}
 * to a map of attributes and vice versa. It also provides methods to retrieve
 * the names of the partition key and sort key used in the mapping process.
 *
 * @param <T> the type of the entity being mapped
 * @since 1.0.0
 */
public interface EntityMapper<T, ID extends EntityId> {
    /**
     * Converts an entity to a map of attributes.
     *
     * @param item the entity to be converted
     * @return a map where keys are attribute names and values are {@link CloudAttributeValue}
     */
    Map<String, CloudAttributeValue> toAttributeMap(T item);
    /**
     * Retrieves the name of the partition key.
     *
     * @return the name of the partition key
     */
    String getPartitionKeyName();
    /**
     * Retrieves the name of the sort key.
     *
     * @return the name of the sort key
     */
    String getSortKeyName();
    /**
     * Converts a map of attributes to an entity.
     *
     * @param attributeValueMap a map where keys are attribute names and values are {@link CloudAttributeValue}
     * @return the entity reconstructed from the attribute map
     */
    T fromAttributeMap(Map<String, CloudAttributeValue> attributeValueMap);
    
    /**
     * Extracts the ID from the entity.
     *
     * @param entity the entity
     * @return the entity ID
     */
    ID extractId(T entity);
}
