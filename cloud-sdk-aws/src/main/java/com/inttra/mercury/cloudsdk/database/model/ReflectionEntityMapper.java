package com.inttra.mercury.cloudsdk.database.model;

import com.inttra.mercury.cloudsdk.database.api.EntityMapper;

import java.lang.reflect.Field;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * A reflection-based implementation of the {@link EntityMapper} interface.
 *
 * <p>This class provides methods to map entities of type {@code T} to and from
 * attribute maps using Java reflection. It supports dynamic field access and
 * handles partition and sort key names for entity mapping.
 *
 * <p>Example usage:
 * {@code
 * ReflectionEntityMapper<MyEntity> mapper = new ReflectionEntityMapper<>(MyEntity.class, "partitionKey", "sortKey");
 * Map<String, CloudAttributeValue> attributeMap = mapper.toAttributeMap(myEntity);
 * MyEntity reconstructedEntity = mapper.fromAttributeMap(attributeMap);
 * }
 *
 * @param <T> the type of the entity being mapped
 * @see EntityMapper
 * @since 1.0.0
 */
public class ReflectionEntityMapper<T> implements EntityMapper<T> {
    
    private final Class<T> type;
    private final String partitionKeyName;
    private final String sortKeyName;
    
    /**
     * Constructs a new ReflectionEntityMapper for the given type.
     *
     * @param type the entity class
     */
    public ReflectionEntityMapper(Class<T> type) {
        
        this(type, "id", null);
    }
    
    /**
     * Constructs a new ReflectionEntityMapper for the given type and key names.
     *
     * @param type the entity class
     * @param partitionKeyName the partition key field name
     * @param sortKeyName the sort key field name (nullable)
     */
    public ReflectionEntityMapper(Class<T> type, String partitionKeyName, String sortKeyName) {
        if (type == null) {
            throw new IllegalArgumentException("type must not be null");
        }
        if (type.isPrimitive()) {
            throw new IllegalArgumentException("type must not be a primitive type: " + type.getSimpleName());
        }
        if (type.isArray()) {
            throw new IllegalArgumentException("type must not be an array type: " + type.getSimpleName());
        }
        if (type.isInterface()) {
            throw new IllegalArgumentException("type must not be an interface: " + type.getSimpleName());
        }
        if (java.lang.reflect.Modifier.isAbstract(type.getModifiers())) {
            throw new IllegalArgumentException("type must not be abstract: " + type.getSimpleName());
        }
        this.type = type;
        this.partitionKeyName = partitionKeyName;
        this.sortKeyName = sortKeyName;
    }
    
    /**
     * Converts an entity of type {@code T} to a map of attributes.
     *
     * <p>This method uses reflection to iterate over the fields of the entity
     * and creates a map where the keys are the field names and the values are
     * {@link CloudAttributeValue} objects representing the field values.
     *
     * <p>Fields with {@code null} values are excluded from the resulting map.
     * The method ensures that all fields are accessible during the conversion process.
     *
     * @param item the entity to be converted to an attribute map
     * @return a map of attributes where keys are field names and values are {@link CloudAttributeValue}
     * @throws RuntimeException if a field cannot be accessed
     * @since 1.0.0
     */
    @Override
    public Map<String, CloudAttributeValue> toAttributeMap(T item) {
        Map<String, CloudAttributeValue> map = new HashMap<>();
        for (Field field : type.getDeclaredFields()) {
            field.setAccessible(true);
            try {
                Object value = field.get(item);
                if (value != null) {
                    map.put(field.getName(), CloudAttributeValue.ofObject(value));
                }
            } catch (IllegalAccessException e) {
                throw new RuntimeException("Failed to access field: " + field.getName(), e);
            }
        }
        return map;
    }
    
    @Override
    public String getPartitionKeyName() {
        return partitionKeyName;
    }
    
    @Override
    public String getSortKeyName() {
        return sortKeyName;
    }
    
    /**
     * Converts a map of attributes to an instance of type {@code T}.
     *
     * <p>This method uses reflection to match the keys in the provided attribute map to fields in the
     * target class {@code T}. It sets the corresponding field values on a new instance of {@code T}.
     * Fields in the map that do not exist in the class {@code T} are ignored.
     *
     * @param attributeValueMap the map of attributes where the keys are field names and the values
     *                          are {@link CloudAttributeValue} objects representing the corresponding
     *                          field values
     * @return an instance of type {@code T} populated with the values from the attribute map
     * @throws RuntimeException if an instance of the class {@code T} cannot be created or if an
     *                          unexpected error occurs during field value assignment
     */
    @Override
    public T fromAttributeMap(Map<String, CloudAttributeValue> attributeValueMap) {
        try {
            T instance = type.getDeclaredConstructor().newInstance();
            for (Map.Entry<String, CloudAttributeValue> entry : attributeValueMap.entrySet()) {
                try {
                    Field field = type.getDeclaredField(entry.getKey());
                    field.setAccessible(true);
                    Object value = entry.getValue().getValue();
                    // Handle Date fields specially
                    if (field.getType().equals(Date.class) && value instanceof Number) {
                        // Convert epoch seconds to Date
                        field.set(instance, new Date(((Number) value).longValue() * 1000));
                    } else if (field.getType().equals(OffsetDateTime.class) && value instanceof String) {
                        // Convert ISO-8601 string to OffsetDateTime
                        field.set(instance, OffsetDateTime.parse((String) value, DateTimeFormatter.ISO_OFFSET_DATE_TIME));
                    }else {
                        field.set(instance, value);
                    }
                } catch (NoSuchFieldException ignored) {
                    // Ignore unknown fields
                }
            }
            return instance;
        } catch (Exception e) {
            throw new RuntimeException("Failed to instantiate " + type.getName(), e);
        }
    }
}
