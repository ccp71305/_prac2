package com.inttra.mercury.cloudsdk.database.converter;


import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public final class OffsetDateTimeTypeConverter implements AttributeConverter<OffsetDateTime> {
    
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;
    
    @Override
    public AttributeValue transformFrom(OffsetDateTime input) {
        if (input == null) {
            throw new IllegalArgumentException("OffsetDateTime value must not be null");
        }
        return AttributeValue.builder().s(input.format(FORMATTER)).build();
    }
    
    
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
    
    
    @Override
    public EnhancedType<OffsetDateTime> type() {
        return EnhancedType.of(OffsetDateTime.class);
    }
    
    
    @Override
    public AttributeValueType attributeValueType() {
        return AttributeValueType.S;
    }
}
