package com.inttra.mercury.excel.impl.csv;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.inttra.mercury.security.CSVInjectionHandler;

import java.io.IOException;

/**
 * This Custom Serializer Implementation meant for String fields only.
 */
public class CSVStringBeanSerializer extends JsonSerializer<String>{

    /**
     * Method that can be called to ask implementation to serialize
     * values of type this serializer handles.
     *
     * @param value       Value to serialize; can <b>not</b> be null.
     * @param gen         Generator used to output resulting Json content
     * @param serializers Provider that can be used to get serializers for
     */
    @Override
    public void serialize(String value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
        gen.writeString(CSVInjectionHandler.escapeValue(value));
    }
}
