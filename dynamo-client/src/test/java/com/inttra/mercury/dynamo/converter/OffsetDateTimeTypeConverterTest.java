package com.inttra.mercury.dynamo.converter;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.inttra.mercury.dynamo.util.DynamoSupportException;
import mockit.Expectations;
import mockit.Mocked;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class OffsetDateTimeTypeConverterTest {


    private OffsetDateTimeTypeConverter offsetDateTimeTypeConverter;

    @Before
    public void setUp() throws Exception {
        offsetDateTimeTypeConverter = new OffsetDateTimeTypeConverter();
    }

    @Test
    public void convertNull() {
        assertNull(offsetDateTimeTypeConverter.convert(null));
    }

    @Test
    public void convertValid() {
        OffsetDateTime offsetDateTime = OffsetDateTime.of(2020, 1, 2, 3, 4, 5, 100, ZoneOffset.UTC);
        assertEquals("2020-01-02T03:04:05.0000001Z", offsetDateTimeTypeConverter.convert(offsetDateTime));
    }

    @Test
    public void unconvertNull() {
        assertNull(offsetDateTimeTypeConverter.unconvert(null));
    }

    @Test
    public void unconvertValid() {
        String value = "2020-01-02T03:04:05.0000001Z";
        OffsetDateTime expectedOffsetDateTime = OffsetDateTime.of(2020, 1, 2, 3, 4, 5, 100, ZoneOffset.UTC);
        assertEquals(expectedOffsetDateTime, offsetDateTimeTypeConverter.unconvert(value));
    }

    @Test
    public void unconvertInValid() {
        String value = "2020-99-99T03:04:05.0000001Z";
        try {
            offsetDateTimeTypeConverter.unconvert(value);
            fail("Should have thrown an exception");
        } catch (DynamoSupportException e) {
            assertTrue(e.getMessage().startsWith(String.format("Could not convert %s into OffsetDateTime - ", value)));
        }
    }

    @Test
    public void deserializePassed(@Mocked JsonParser jsonParser,
                                  @Mocked DeserializationContext deserializationContext) throws IOException {
        String value = "2020-01-02T03:04:05.0000001Z";
        OffsetDateTime expectedOffsetDateTime = OffsetDateTime.of(2020, 1, 2, 3, 4, 5, 100, ZoneOffset.UTC);
        new Expectations() {{
            jsonParser.getText();
            result = value;
        }};
        assertEquals(expectedOffsetDateTime, offsetDateTimeTypeConverter.deserialize(jsonParser, deserializationContext));
    }

    @Test
    public void deserializeFailed(@Mocked JsonParser jsonParser,
                                  @Mocked DeserializationContext deserializationContext) throws IOException {
        String error = "mocked error";
        new Expectations() {{
            jsonParser.getText();
            result = new IOException(error);
        }};
        try {
            offsetDateTimeTypeConverter.deserialize(jsonParser, deserializationContext);
            fail("Should have thrown an exception");
        } catch (IOException e) {
          assertEquals(error, e.getMessage());
        }
    }
}