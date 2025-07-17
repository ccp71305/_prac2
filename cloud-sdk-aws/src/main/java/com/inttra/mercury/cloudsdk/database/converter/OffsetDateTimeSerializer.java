package com.inttra.mercury.cloudsdk.database.converter;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.std.StdSerializer;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Jackson serializer for {@link java.time.OffsetDateTime} using ISO-8601 format.
 *
 * @see java.time.OffsetDateTime
 * @see DateTimeFormatter#ISO_DATE_TIME
 * @since 1.0
 */
public final class OffsetDateTimeSerializer extends StdSerializer<OffsetDateTime> {
        private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_DATE_TIME;
    
    public OffsetDateTimeSerializer() {
        super(OffsetDateTime.class);
    }
    
    public String convert(OffsetDateTime offsetDateTime) {
        return offsetDateTime != null ? offsetDateTime.format(FORMATTER) : null;
    }
    
    @Override
    public void serialize(OffsetDateTime value, JsonGenerator gen, SerializerProvider serializers)
        throws IOException {
        gen.writeString(convert(value));
    }
}
