package com.inttra.mercury.converter;

import com.fasterxml.jackson.core.JacksonException;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.inttra.mercury.util.DateConstants;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;

public class MultiFormatLocalDateTimeDeserializer extends JsonDeserializer<LocalDateTime> {

    private static final List<DateTimeFormatter> FORMATTERS = Arrays.asList(
            DateTimeFormatter.ISO_LOCAL_DATE_TIME, // "yyyy-MM-dd'T'HH:mm:ss"
            DateConstants.DEFAULT_DATE_FORMATTER);

    /**
     * @param jsonParser
     * @param deserializationContext
     * @return
     * @throws IOException
     * @throws JacksonException
     */
    @Override
    public LocalDateTime deserialize(JsonParser jsonParser, DeserializationContext deserializationContext) throws IOException, JacksonException {
        String date = jsonParser.getText();
        for (DateTimeFormatter formatter : FORMATTERS) {
            try  {
                return LocalDateTime.parse(date, formatter);
            }
            catch (Exception  ex)  {
                //  do nothing..
            }

        }
        throw new IOException("Unable to parse LocalDateTime: " + date);
    }
}
