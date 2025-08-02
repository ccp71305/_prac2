package com.inttra.mercury.cloudsdk.database.model;

import com.inttra.mercury.cloudsdk.database.annotation.DynamoDbField;
import com.inttra.mercury.cloudsdk.database.api.EntityMapper;
import com.inttra.mercury.cloudsdk.database.api.id.DefaultCompositeKey;
import com.inttra.mercury.cloudsdk.database.api.id.DefaultPartitionKey;
import com.inttra.mercury.cloudsdk.database.api.id.EntityId;

import java.lang.reflect.Field;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * A generic implementation of the {@link EntityMapper} interface that uses reflection
 * to map entities to and from DynamoDb attribute maps.
 *
 * <p>This class provides functionality to:
 * <ul>
 *   <li>Convert an entity of type {@code T} to a DynamoDb attribute map.</li>
 *   <li>Reconstruct an entity of type {@code T} from a DynamoDb attribute map.</li>
 *   <li>Extract the partition and sort keys from an entity to create an {@code ID}.</li>
 * </ul>
 *
 * @param <T>  the type of the entity being mapped
 * @param <ID> the type of the entity's identifier, which must extend {@link EntityId}
 * @see EntityMapper
 * @since 1.0
 */
public class ReflectionEntityMapper<T, ID extends EntityId> implements EntityMapper<T, ID> {
    
    /**
     * The class type of the entity being mapped.
     * This is used for reflection-based operations such as accessing fields and creating instances.
     */
    private final Class<T> type;
    
    /**
     * The name of the partition key field in the entity.
     * This is used to identify the primary key attribute in DynamoDb.
     */
    private final String partitionKeyName;
    
    /**
     * The name of the sort key field in the entity, if applicable.
     * This is used to identify the secondary key attribute in DynamoDb.
     * If no sort key is defined, this value may be {@code null}.
     */
    private final String sortKeyName;
    
    /**
     * Constructs a new {@code ReflectionEntityMapper} with the specified entity type, partition key name, and sort key name.
     *
     * <p>This constructor validates the provided entity type to ensure it is not null, primitive, an array, an interface,
     * or abstract. It also initializes the partition and sort key names for mapping operations.</p>
     *
     * @param type the class type of the entity being mapped; must not be null, primitive, an array, an interface, or abstract
     * @param partitionKeyName the name of the partition key field in the entity; must not be null
     * @param sortKeyName the name of the sort key field in the entity, or {@code null} if no sort key is used
     * @throws IllegalArgumentException if the type is invalid or null
     * @since 1.0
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
    
    
}
