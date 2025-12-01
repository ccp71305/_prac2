package com.inttra.mercury.cloudsdk.database.converter;

import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

/**
 * A custom implementation of {@link AttributeConverter} for converting {@link Long} epoch second values
 * to and from DynamoDB's {@link AttributeValue}.
 *
 * <p>This converter transforms {@link Long} values representing seconds since the Unix epoch
 * (January 1, 1970, 00:00:00 UTC) into DynamoDB numeric attribute values and vice versa.</p>
 *
 * <p>This is particularly useful for TTL (Time To Live) attributes in DynamoDB, which expect
 * epoch seconds as numeric values.</p>
 *
 * @since 1.0
 */
public final class LongEpochSecondAttributeConverter implements AttributeConverter<Long> {
    
    /**
     * Converts a {@link Long} epoch second value into a DynamoDB {@link AttributeValue}.
     *
     * @param input the {@link Long} epoch seconds to convert; may be {@code null}
     * @return the {@link AttributeValue} representing the epoch seconds, or {@code null} if the input is {@code null}
     */
    @Override
    public AttributeValue transformFrom(final Long input) {
        if (input == null) {
            return null;
        }
        return AttributeValue.builder().n(Long.toString(input)).build();
    }
    
    /**
     * Converts a DynamoDB {@link AttributeValue} into a {@link Long} epoch second value.
     *
     * @param input the {@link AttributeValue} to convert; may be {@code null}
     * @return the {@link Long} epoch seconds, or {@code null} if the input is {@code null}
     * @throws NumberFormatException if the numeric value in the {@link AttributeValue} cannot be parsed
     */
    @Override
    public Long transformTo(final AttributeValue input) {
        if (input == null || input.n() == null) {
            return null;
        }
        return Long.parseLong(input.n());
    }
    
    /**
     * Returns the {@link EnhancedType} of {@link Long} supported by this converter.
     *
     * @return the {@link EnhancedType} of {@link Long}
     */
    @Override
    public EnhancedType<Long> type() {
        return EnhancedType.of(Long.class);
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

