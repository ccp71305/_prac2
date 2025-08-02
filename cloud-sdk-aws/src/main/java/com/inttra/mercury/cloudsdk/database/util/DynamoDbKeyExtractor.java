package com.inttra.mercury.cloudsdk.database.util;

import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Utility for extracting DynamoDB key names from entity classes.
 *
 * @since 1.0
 */
public final class DynamoDbKeyExtractor {
    private DynamoDbKeyExtractor() {
        // Prevent instantiation
    }
    
    /**
     * Extracts the partition key name from the entity class.
     *
     * @param itemClass the entity class
     * @return the partition key name
     * @throws IllegalArgumentException if no partition key is found
     */
    public static String extractPartitionKeyName(final Class<?> itemClass) {
        if (itemClass == null) {
            throw new IllegalArgumentException("entityClass must not be null");
        }
        for (final Method method : itemClass.getMethods()) {
            if (method.isAnnotationPresent(DynamoDbPartitionKey.class)) {
                return getAttributeName(method)
                    .orElse(decapitalize(stripGetterPrefix(method.getName())));
            }
        }
        throw new IllegalArgumentException("No partition key defined in " + itemClass.getName());
    }
    
    /**
     * Extracts the sort key name from the entity class.
     *
     * @param itemClass the entity class
     * @return an Optional containing the sort key name, or empty if not present
     */
    public static Optional<String> extractSortKeyName(final Class<?> itemClass) {
        if (itemClass == null) {
            throw new IllegalArgumentException("entityClass must not be null");
        }
        for (final Method method : itemClass.getMethods()) {
            if (method.isAnnotationPresent(DynamoDbSortKey.class)) {
                return getAttributeName(method)
                    .or(() -> Optional.of(decapitalize(stripGetterPrefix(method.getName()))));
            }
        }
        return Optional.empty();
    }
    
    private static Optional<String> getAttributeName(final Method method) {
        DynamoDbAttribute attr = method.getAnnotation(DynamoDbAttribute.class);
        return attr != null ? Optional.of(attr.value()) : Optional.empty();
    }
    
    private static String stripGetterPrefix(final String methodName) {
        if (methodName.startsWith("get") && methodName.length() > 3) {
            return methodName.substring(3);
        }
        return methodName;
    }
    
    private static String decapitalize(final String name) {
        if (name == null || name.isEmpty()) {
            return name;
        }
        return Character.toLowerCase(name.charAt(0)) + name.substring(1);
    }
}
