package com.inttra.mercury.dynamo.converter;

import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBTypeConverter;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.inttra.mercury.dynamo.util.DynamoSupportException;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class OffsetDateTimeTypeConverter extends StdDeserializer<OffsetDateTime> implements DynamoDBTypeConverter<String, OffsetDateTime> {

    public OffsetDateTimeTypeConverter() {
        this(OffsetDateTime.class);
    }

    protected OffsetDateTimeTypeConverter(Class<OffsetDateTime> clazz) {
        super(clazz);
    }

    @Override
    public String convert(OffsetDateTime offsetDateTime) {
        return offsetDateTime != null ? offsetDateTime.format(DateTimeFormatter.ISO_DATE_TIME) : null;
    }

    @Override
    public OffsetDateTime unconvert(String date) {
        try {
            return date != null ? OffsetDateTime.parse(date, DateTimeFormatter.ISO_OFFSET_DATE_TIME) : null;
        } catch (DateTimeParseException e) {
            throw new DynamoSupportException(String.format("Could not convert %s into OffsetDateTime - %s", date, e.getMessage()));
        }
    }

    @Override
    public OffsetDateTime deserialize(JsonParser parser, DeserializationContext context) throws IOException, JsonProcessingException {
        return (parser != null) ? unconvert(parser.getText()) : null;
    }
}

