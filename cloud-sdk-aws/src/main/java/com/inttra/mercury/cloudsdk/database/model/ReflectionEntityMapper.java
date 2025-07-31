package com.inttra.mercury.cloudsdk.database.model;

import com.inttra.mercury.cloudsdk.database.annotation.DynamoDbField;
import com.inttra.mercury.cloudsdk.database.api.EntityMapper;
import com.inttra.mercury.cloudsdk.database.api.id.CompositeKey;
import com.inttra.mercury.cloudsdk.database.api.id.EntityId;
import lombok.Getter;

import java.lang.reflect.Field;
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
public class ReflectionEntityMapper<T, ID extends EntityId> implements EntityMapper<T, ID> {
    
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
    public Map<String, CloudAttributeValue> toAttributeMap(final T item) {
        Map<String, CloudAttributeValue> map = new HashMap<>();
        for (Field field : type.getDeclaredFields()) {
            field.setAccessible(true);
            try {
                Object value = field.get(item);
                if (value != null) {
                    final DynamoDbField annotation = field.getAnnotation(DynamoDbField.class);
                    final String attributeName = annotation != null ? annotation.value() : field.getName();
                    map.put(attributeName, CloudAttributeValue.ofObject(value));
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
    
    
    @Override
    public T fromAttributeMap(final Map<String, CloudAttributeValue> attributeValueMap) {
        try {
            final T instance = type.getDeclaredConstructor().newInstance();
            for (final Map.Entry<String, CloudAttributeValue> entry : attributeValueMap.entrySet()) {
                final String attributeName = entry.getKey();
                Field targetField = null;
                // Find the field by annotation value or field name
                for (final Field field : type.getDeclaredFields()) {
                    field.setAccessible(true);
                    final DynamoDbField annotation = field.getAnnotation(DynamoDbField.class);
                    final String mappedName = (annotation != null) ? annotation.value() : field.getName();
                    if (mappedName.equals(attributeName)) {
                        targetField = field;
                        break;
                    }
                }
                if (targetField != null) {
                    final Object value = entry.getValue().getValue();
                    // Handle Date fields specially
                    if (targetField.getType().equals(Date.class) && value instanceof Number) {
                        // Convert epoch seconds to Date
                        targetField.set(instance, new Date(((Number) value).longValue() * 1000));
                    } else if (targetField.getType().equals(java.time.OffsetDateTime.class) && value instanceof String) {
                        // Convert ISO-8601 string to OffsetDateTime
                        targetField.set(instance, java.time.OffsetDateTime.parse((String) value, java.time.format.DateTimeFormatter.ISO_OFFSET_DATE_TIME));
                    } else {
                        targetField.set(instance, value);
                    }
                }
                // else: ignore unknown attributes
            }
            return instance;
        } catch (Exception e) {
            throw new RuntimeException("Failed to instantiate " + type.getName(), e);
        }
    }
    
    /**
     * Extracts the ID from the entity using reflection.
     * Supports both partition-only and composite keys.
     *
     * @param entity the entity
     * @return the entity ID
     */
    @Override
    public ID extractId(T entity) {
        if (entity == null) {
            throw new IllegalArgumentException("entity must not be null");
        }
        try {
            final Class<?> clazz = entity.getClass();
            final Field partitionField = clazz.getDeclaredField(partitionKeyName);
            partitionField.setAccessible(true);
            final Object partitionValue = partitionField.get(entity);
            
            if (partitionValue == null) {
                throw new IllegalArgumentException("Partition key value must not be null");
            }
            
            if (sortKeyName != null) {
                final Field sortField = clazz.getDeclaredField(sortKeyName);
                sortField.setAccessible(true);
                final Object sortValue = sortField.get(entity);
                
                if (sortValue == null) {
                    throw new IllegalArgumentException("Sort key value must not be null");
                }
                
                @SuppressWarnings("unchecked")
                final ID id = (ID) new DefaultCompositeKey<>(partitionValue, sortValue);
                return id;
            } else {
                //noinspection unchecked
                return (ID) new DefaultPartitionKey<>(partitionValue);                
            }
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw new RuntimeException("Failed to extract ID from entity", e);
        }
    }
    
    /**
     * Default implementation of partition-only EntityId for reflection-based extraction.
     */
    @Getter
    public static final class DefaultPartitionKey<P> implements EntityId {
        private final P partitionKey;
        
        public DefaultPartitionKey(P partitionKey) {
            this.partitionKey = partitionKey;
        }
        
        @Override
        public boolean isValid() {
            return partitionKey != null;
        }
        
        @Override
        public String toString() {
            return partitionKey != null ? partitionKey.toString() : "";
        }
    }
    
    /**
     * Default implementation of CompositeKey for reflection-based extraction.
     *
     * @param <P> Type of the partition key
     * @param <S> Type of the sort key
     */
    public static final class DefaultCompositeKey<P, S> implements CompositeKey<P, S> {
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
}
