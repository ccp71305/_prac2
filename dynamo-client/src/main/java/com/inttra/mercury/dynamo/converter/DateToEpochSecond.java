package com.inttra.mercury.dynamo.converter;

import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBTypeConverter;

import java.util.Date;

public class DateToEpochSecond implements DynamoDBTypeConverter<Long, Date> {
    @Override
    public Long convert(final Date date) {
        return (date != null) ? date.getTime() / 1000 : null;
    }

    @Override
    public Date unconvert(final Long epochSeconds) {
        return (epochSeconds != null) ? new Date(epochSeconds * 1000) : null;
    }
}
