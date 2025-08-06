package com.inttra.mercury.cloudsdk.database.converter;


import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * A custom implementation of {@link AttributeConverter} for converting {@link OffsetDateTime} objects
 * to and from DynamoDB's {@link AttributeValue} in ISO-8601 string format.
 *
 * <p>This converter transforms {@link OffsetDateTime} objects into string attribute values
 * formatted using {@link DateTimeFormatter#ISO_OFFSET_DATE_TIME}. It also converts string
 * attribute values back into {@link OffsetDateTime} objects.</p>
 *
 * @since 1.0
 */
public final class OffsetDateTimeTypeConverter implements AttributeConverter<OffsetDateTime> {
    
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;
    
    /**
     * Converts an {@link OffsetDateTime} object into a DynamoDB {@link AttributeValue}.
     *
     * @param input the {@link OffsetDateTime} object to convert; must not be {@code null}
     * @return the {@link AttributeValue} representing the ISO-8601 formatted string
     * @throws IllegalArgumentException if the {@code input} is {@code null}
     */
    @Override
    public AttributeValue transformFrom(OffsetDateTime input) {
        if (input == null) {
            throw new IllegalArgumentException("OffsetDateTime value must not be null");
        }
        return AttributeValue.builder().s(input.format(FORMATTER)).build();
    }
    
    /**
     * Converts a DynamoDB {@link AttributeValue} into an {@link OffsetDateTime} object.
     *
     * @param attributeValue the {@link AttributeValue} to convert; may be {@code null}
     * @return the {@link OffsetDateTime} object represented by the ISO-8601 formatted string,
     *         or {@code null} if the {@code attributeValue} is {@code null}
     * @throws IllegalArgumentException if the string value cannot be parsed into an {@link OffsetDateTime}
     */
    @Override
    public OffsetDateTime transformTo(AttributeValue attributeValue) {
        final String value = attributeValue.s();
        if (value == null) {
            return null;
        }
        try {
            return OffsetDateTime.parse(value, FORMATTER);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Could not parse OffsetDateTime: " + value, e);
        }
    }
    
    /**
     * Returns the {@link EnhancedType} of {@link OffsetDateTime} supported by this converter.
     *
     * @return the {@link EnhancedType} of {@link OffsetDateTime}
     */
    @Override
    public EnhancedType<OffsetDateTime> type() {
        return EnhancedType.of(OffsetDateTime.class);
    }
    
    /**
     * Returns the {@link AttributeValueType} used by this converter.
     *
     * @return the {@link AttributeValueType#S} indicating string values
     */
    @Override
    public AttributeValueType attributeValueType() {
        return AttributeValueType.S;
    }
}
