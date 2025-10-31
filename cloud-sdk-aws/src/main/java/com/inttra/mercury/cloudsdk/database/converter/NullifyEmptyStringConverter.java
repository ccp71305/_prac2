package com.inttra.mercury.cloudsdk.database.converter;

import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

/**
 * A custom {@link AttributeConverter} implementation that handles conversion between {@link String}
 * values and DynamoDB {@link AttributeValue} objects, specifically nullifying empty or null strings
 * when storing to DynamoDB and restoring them as {@code null} when reading from DynamoDB.
 * <p>
 * This converter ensures that empty strings are not stored as empty string values in DynamoDB, but
 * rather as {@code null} values, which can be useful for applications that treat empty and null
 * strings equivalently.
 * </p>
 *
 * // V2 usage:
 * <pre>
 * 
 * @DynamoDbBean public class Customer { 
 *      private String name;
 * 
 *      @DynamoDbConvertedBy(NullifyEmptyStringConverter.class) 
 *      public String getName() {
 *          return name;
 *      }
 *}
 *<p>
 * This converter is useful for DynamoDB enhanced client mappings where empty strings should not be persisted.
 *</p>
 */
public class NullifyEmptyStringConverter implements AttributeConverter<String> {
    /**
     * Converts a given {@link String} input into a DynamoDB {@link AttributeValue}.
     *
     * <p>If the input is {@code null} or empty, this method returns an {@link AttributeValue}
     * representing a null value. Otherwise, it transforms the input into an {@link AttributeValue}
     * with a string value.</p>
     *
     * @param value the {@link String} value to be converted; may be {@code null} or empty
     * @return an {@link AttributeValue} representing the transformed input
     */
    @Override
    public AttributeValue transformFrom(String value) {
        if (value == null || value.isEmpty()) {
            return AttributeValue.builder().nul(true).build();
        }
        return AttributeValue.builder().s(value).build();
    }
    
    /**
     * Converts a DynamoDB {@link AttributeValue} into a {@link String}.
     *
     * <p>If the given {@link AttributeValue} is {@code null} or represents a {@code null} value
     * in DynamoDB, this method returns {@code null}. Otherwise, it retrieves and returns the
     * string value stored in the {@link AttributeValue}.</p>
     *
     * @param attributeValue the {@link AttributeValue} to convert; may be {@code null} or represent a {@code null} value
     * @return the {@link String} value from the {@link AttributeValue}, or {@code null} if the {@link AttributeValue}
     *         is {@code null} or represents a {@code null} value
     */
    @Override
    public String transformTo(AttributeValue attributeValue) {
        if (attributeValue == null || (attributeValue.nul() != null && attributeValue.nul())) {
            return null;
        }
        return attributeValue.s();
    }
    
    /**
     * Returns the {@link EnhancedType} of {@link String} supported by this converter.
     *
     * @return the {@link EnhancedType} of {@link String}
     */
    @Override
    public EnhancedType<String> type() {
        return EnhancedType.of(String.class);
    }
    
    /**
     * @return
     */
    @Override
    public AttributeValueType attributeValueType() {
        return AttributeValueType.S;
    }
}
