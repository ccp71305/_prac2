package com.inttra.mercury.log;

import com.inttra.mercury.resources.util.HttpHeaderEnum;
import org.glassfish.jersey.message.internal.ReaderWriter;

import jakarta.ws.rs.core.MultivaluedMap;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

/**
 * Base class for building request/response messages
 * Expected to be used by filter classes (Server and Client filters)
 */
public class FilterLogger {
    protected final String MDC_ID = MDC_TAG.ID.getValue();
    protected final String xRequestId = HttpHeaderEnum.X_REQUEST_ID.getAttribute();
    protected final String INTTRA_HOST = "inttra.com";

    protected final static char START_GROUP_CHAR = '[';
    protected final static char END_GROUP_CHAR = ']';
    protected final StringBuilder buffer = new StringBuilder(256);

    private void appendKeyValue(String key, Object value) {
        buffer.append(key).
                append("=").
                append(value).
                append(", ");
    }

    protected void startGroup(String title) {
        buffer.append(title).append(START_GROUP_CHAR);
    }

    protected void endGroup() {
        buffer.setLength(buffer.length()-2);
        buffer.append(END_GROUP_CHAR);
    }

    protected void appendMapOfObjects(String elementName, MultivaluedMap<String, Object> headers) {
        if (headers != null) {
            startGroup(elementName + ":");
            headers.entrySet().stream().forEach((Map.Entry<String, List<Object>> headerEntry) -> {
                appendKeyValue(headerEntry.getKey(), headerEntry.getValue());
            });
            endGroup();
            buffer.append(", ");
        }
    }

    protected void appendMapOfStrings(String elementName,MultivaluedMap<String, String> headers) {
        if (headers != null) {
            startGroup(elementName + ":");
            headers.entrySet().stream().forEach((Map.Entry<String, List<String>> headerEntry) -> {
                appendKeyValue(headerEntry.getKey(), headerEntry.getValue());
            });
            endGroup();
            buffer.append(", ");
        }
    }

    protected byte[] appendEntity(String elementName,
                                  InputStream entityStream,
                                  ByteArrayOutputStream byteArrayOutputStream)
            throws IOException {
        byte[] responseEntity;
        try (BufferedInputStream bufferedInputStream = new BufferedInputStream(entityStream)) {
            ReaderWriter.writeTo(bufferedInputStream, byteArrayOutputStream);
            responseEntity = buildEntityString(elementName, byteArrayOutputStream);
        }
        return responseEntity;
    }

    protected byte[] buildEntityString(String elementName,
                                       ByteArrayOutputStream byteArrayOutputStream) {
        final StringBuilder stringBuilder = new StringBuilder();
        byte[] entity = byteArrayOutputStream.toByteArray();
        if (entity.length == 0) {
            stringBuilder.append("Emtpy Payload");
        } else {
            stringBuilder.append(new String(entity));
        }
        appendStringToBuffer(elementName, stringBuilder.toString());
        return entity;
    }

    protected void appendStringToBuffer(String elementName, String elementLine) {
        buffer.append(elementName)
                .append(":")
                .append(elementLine)
                .append(", ");
    }

    protected void appendObjectToBuffer(String elementName, Object object) {
        if (object == null) {
            appendStringToBuffer(elementName,null);
        } else {
            appendStringToBuffer(elementName,object.toString() );
        }
    }

    protected String removeNewlineChars(String message) {
        return message.replaceAll("\n","").replaceAll("\r","");
    }

}
