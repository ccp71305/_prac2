package com.inttra.mercury.cloudsdk.database.converter;

import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.util.Date;

public final class DateEpochSecondAttributeConverter implements AttributeConverter<Date> {
        

    @Override
    public AttributeValue transformFrom(Date input) {
        if (input == null) {
            return null;
        }
        final long epochSeconds = input.getTime() / 1000;
        return AttributeValue.builder().n(Long.toString(epochSeconds)).build();
    }
    
    
    @Override
    public Date transformTo(AttributeValue input) {
        if (input == null || input.n() == null) return null;
        final long epochSeconds = Long.parseLong(input.n());
        return new Date(epochSeconds * 1000);
    }
    
    /**
     * The type supported by this converter.
     */
    @Override
    public EnhancedType<Date> type() {
        return EnhancedType.of(Date.class);
    }
    
    /**
     * The {@link AttributeValueType} that a converter stores and reads values
     * from DynamoDB via the {@link AttributeValue} class.
     */
    @Override
    public AttributeValueType attributeValueType() {
        return AttributeValueType.N;
    }
}
