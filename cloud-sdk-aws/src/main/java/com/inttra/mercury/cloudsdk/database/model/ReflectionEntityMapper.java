package com.inttra.mercury.cloudsdk.database.model;

import com.inttra.mercury.cloudsdk.database.annotation.DynamoDbField;
import com.inttra.mercury.cloudsdk.database.api.EntityMapper;
import com.inttra.mercury.cloudsdk.database.api.id.DefaultCompositeKey;
import com.inttra.mercury.cloudsdk.database.api.id.DefaultPartitionKey;
import com.inttra.mercury.cloudsdk.database.api.id.EntityId;

import java.lang.reflect.Field;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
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
    
    /**
     * Converts an entity of type {@code T} to a DynamoDb attribute map.
     *
     * <p>This method uses reflection to iterate over the fields of the entity
     * and maps each field to a corresponding DynamoDb attribute. If a field
     * is annotated with {@link DynamoDbField}, the annotation value is used
     * as the attribute name; otherwise, the field name is used.</p>
     *
     * @param item the entity to convert; must not be {@code null}
     * @return a {@link Map} where the keys are attribute names and the values
     *         are {@link CloudAttributeValue} objects representing the field values
     * @throws IllegalArgumentException if the {@code item} is {@code null}
     * @throws RuntimeException if a field cannot be accessed
     * @since 1.0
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
    
    /**
     * Converts a DynamoDb attribute map to an entity of type {@code T}.
     *
     * @param attributeValueMap the map of attribute names to {@link CloudAttributeValue} objects; must not be {@code null}
     * @return an instance of {@code T} populated with values from the attribute map
     * @throws RuntimeException if the entity cannot be instantiated or a field cannot be accessed
     * @since 1.0
     */
    @Override
    public T fromAttributeMap(final Map<String, CloudAttributeValue> attributeValueMap) {
        if (attributeValueMap == null) {
            throw new IllegalArgumentException("attributeValueMap must not be null");
        }
        try {
            final T instance = type.getDeclaredConstructor().newInstance();
            for (final Map.Entry<String, CloudAttributeValue> entry : attributeValueMap.entrySet()) {
                final String attributeName = entry.getKey();
                final Field targetField = findFieldByAttributeName(attributeName);
                if (targetField != null) {
                    final Object value = entry.getValue().getValue();
                    setFieldValue(instance, targetField, value);
                }
            }
            return instance;
        } catch (final Exception e) {
            throw new RuntimeException("Failed to instantiate " + type.getName(), e);
        }
    }
    
    /**
     * Finds a field in the entity class by its corresponding DynamoDb attribute name.
     *
     * <p>This method iterates over the declared fields of the entity class and checks
     * if the field is annotated with {@link DynamoDbField}. If the annotation is present,
     * the annotation value is compared with the provided attribute name. If no annotation
     * is present, the field name is used for comparison.</p>
     *
     * @param attributeName the name of the DynamoDb attribute to find the corresponding field for; must not be {@code null}
     * @return the {@link Field} corresponding to the given attribute name, or {@code null} if no matching field is found
     * @throws IllegalArgumentException if the {@code attributeName} is {@code null}
     * @since 1.0
     */
    private Field findFieldByAttributeName(final String attributeName) {
        for (final Field field : type.getDeclaredFields()) {
            field.setAccessible(true);
            final DynamoDbField annotation = field.getAnnotation(DynamoDbField.class);
            final String mappedName = (annotation != null) ? annotation.value() : field.getName();
            if (mappedName.equals(attributeName)) {
                return field;
            }
        }
        return null;
    }
    
    /**
     * Sets the value of a specified field in the given entity instance.
     *
     * <p>This method uses reflection to assign a value to a field in the provided
     * entity instance. Special handling is applied for fields of type {@link Date}
     * and {@link java.time.OffsetDateTime} to ensure proper conversion of the input value.</p>
     *
     * @param instance the entity instance whose field is to be set; must not be {@code null}
     * @param field the field to set the value for; must not be {@code null}
     * @param value the value to assign to the field; may be {@code null}
     * @throws IllegalAccessException if the field cannot be accessed
     * @throws IllegalArgumentException if the {@code instance} or {@code field} is {@code null}
     * @since 1.0
     */
    private void setFieldValue(final T instance, final Field field, final Object value) throws IllegalAccessException {
        // Handle Date fields specially
        if (field.getType().equals(Date.class) && value instanceof Number) {
            // Convert epoch seconds to Date
            field.set(instance, new Date(((Number) value).longValue() * 1000));
        } else if (field.getType().equals(java.time.OffsetDateTime.class) && value instanceof String) {
            // Convert ISO-8601 string to OffsetDateTime
            field.set(instance, OffsetDateTime.parse((String) value, DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        } else {
            field.set(instance, value);
        }
    }
    
    /**
     * Extracts the unique identifier (ID) from the given entity.
     *
     * <p>This method retrieves the partition key value and, if applicable, the sort key value
     * from the entity using reflection. It then constructs an {@link EntityId} instance
     * (either {@link DefaultPartitionKey} or {@link DefaultCompositeKey}) based on the presence
     * of a sort key.</p>
     *
     * @param entity the entity from which to extract the ID; must not be {@code null}
     * @return the extracted ID as an instance of {@code ID}
     * @throws IllegalArgumentException if the entity is {@code null}, or if the partition or sort key values are {@code null}
     * @throws RuntimeException if the partition or sort key fields cannot be accessed
     * @since 1.0
     * @see DefaultPartitionKey
     * @see DefaultCompositeKey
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
}
