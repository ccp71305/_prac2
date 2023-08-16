package com.inttra.mercury.log;

import lombok.extern.slf4j.Slf4j;
import org.glassfish.jersey.message.internal.ReaderWriter;

import jakarta.ws.rs.core.MultivaluedMap;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

/**
 * Console log appender for logging request and response data to the console. This class is
 * responsible for adding messaged to the logs
 *
 */
@Slf4j
public class MercuryRequestConsoleLogAppender {

    /**
     * Initialized a default buffer size of 256 characters to hold the elements of the log message
     *
     * @param loggerName
     * @return
     */
    public StringBuilder initializeBuffer(String loggerName) {
        StringBuilder buffer = new StringBuilder(256);
        buffer.setLength(0);
        buffer.append(loggerName);
        buffer.append(" ");
        return buffer;
    }

    /**
     * This method will add a single element entry to the buffer
     *
     * @param buffer
     * @param elementName
     * @param elementLine
     */
    public void appendToBuffer(StringBuilder buffer, String elementName, String elementLine) {
        buffer.append(elementName).append(" -> ").append(elementLine).append(", ");
    }

    /**
     * Helper method to append a map of string elements to the buffer
     *
     * @param buffer
     * @param elementName
     * @param headers
     */
    public void appendMapOfStrings(StringBuilder buffer, String elementName,
            MultivaluedMap<String, String> headers) {
        if (headers != null && !headers.isEmpty()) {
            headers.entrySet().stream().forEach((Map.Entry<String, List<String>> headerEntry) -> {
                appendToBuffer(buffer, elementName, headerEntry.getKey() + "=" + headerEntry.
                        getValue());
            });
        }
    }

    /**
     * Helper method to append map of object elements to the buffer
     *
     * @param buffer
     * @param elementName
     * @param headers
     */
    public void appendMapOfObjects(StringBuilder buffer, String elementName,
            MultivaluedMap<String, Object> headers) {
        if (headers != null && !headers.isEmpty()) {
            headers.entrySet().stream().forEach((Map.Entry<String, List<Object>> headerEntry) -> {
                appendToBuffer(buffer, elementName, headerEntry.getKey() + "=" + headerEntry.
                        getValue());
            });
        }
    }

    /**
     * Helper method to append a payload entity object to the buffer
     *
     * @param buffer
     * @param elementName
     * @param entity
     */
    public void appendObjectPayload(StringBuilder buffer, String elementName, Object entity) {
        if (entity == null) {
            appendToBuffer(buffer, elementName, "Empty");
        } else {
            appendToBuffer(buffer, elementName, entity.toString());
        }
    }

    /**
     * Helper method to append a request InputStream to the buffer
     *
     * @param buffer
     * @param elementName
     * @param entityStream
     * @param byteArrayOutputStream
     * @return
     * @throws IOException
     */
    public byte[] appendRequestEntity(StringBuilder buffer, String elementName,
            InputStream entityStream,
            ByteArrayOutputStream byteArrayOutputStream)
            throws IOException {
        byte[] requestEntity;
        try (BufferedInputStream bufferedInputStream = new BufferedInputStream(entityStream)) {
            ReaderWriter.writeTo(bufferedInputStream, byteArrayOutputStream);
            requestEntity = buildRequestEntityString(buffer, elementName, byteArrayOutputStream);
        }
        return requestEntity;
    }

    private byte[] buildRequestEntityString(StringBuilder buffer, String elementName,
            ByteArrayOutputStream byteArrayOutputStream) {
        final StringBuilder stringBuilder = new StringBuilder();
        byte[] requestEntity = byteArrayOutputStream.toByteArray();
        if (requestEntity.length == 0) {
            stringBuilder.append("Emtpy Payload");
        } else {
            stringBuilder.append(new String(requestEntity));
        }
        appendToBuffer(buffer, elementName, stringBuilder.toString());
        return requestEntity;
    }
}
