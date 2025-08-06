package com.inttra.mercury.cloudsdk.database.converter;

import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.util.Date;

/**
 * A custom implementation of {@link AttributeConverter} for converting {@link Date} objects
 * to and from DynamoDB's {@link AttributeValue} in epoch seconds format.
 *
 * <p>This converter transforms {@link Date} objects into numeric attribute values
 * representing the number of seconds since the Unix epoch (January 1, 1970, 00:00:00 UTC).
 * It also converts numeric attribute values back into {@link Date} objects.</p>
 *
 * @since 1.0
 */
public final class DateEpochSecondAttributeConverter implements AttributeConverter<Date> {
    
    /**
     * Converts a {@link Date} object into a DynamoDB {@link AttributeValue}.
     *
     * @param input the {@link Date} object to convert; may be {@code null}
     * @return the {@link AttributeValue} representing the epoch seconds, or {@code null} if the input is {@code null}
     */
    @Override
    public AttributeValue transformFrom(Date input) {
        if (input == null) {
            return null;
        }
        final long epochSeconds = input.getTime() / 1000;
        return AttributeValue.builder().n(Long.toString(epochSeconds)).build();
    }
    
    /**
     * Converts a DynamoDB {@link AttributeValue} into a {@link Date} object.
     *
     * @param input the {@link AttributeValue} to convert; may be {@code null}
     * @return the {@link Date} object represented by the epoch seconds, or {@code null} if the input is {@code null}
     * @throws NumberFormatException if the numeric value in the {@link AttributeValue} cannot be parsed
     */
    @Override
    public Date transformTo(AttributeValue input) {
        if (input == null || input.n() == null) return null;
        final long epochSeconds = Long.parseLong(input.n());
        return new Date(epochSeconds * 1000);
    }
    
    /**
     * Returns the {@link EnhancedType} of {@link Date} supported by this converter.
     *
     * @return the {@link EnhancedType} of {@link Date}
     */
    @Override
    public EnhancedType<Date> type() {
        return EnhancedType.of(Date.class);
    }
    
    /**
     * Returns the {@link AttributeValueType} used by this converter.
     *
     * @return the {@link AttributeValueType#N} indicating numeric values
     */
    @Override
    public AttributeValueType attributeValueType() {
        return AttributeValueType.N;
    }
}
