package com.inttra.mercury.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.inttra.mercury.util.JsonSupport;
import lombok.extern.slf4j.Slf4j;

import jakarta.annotation.Priority;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.ext.Provider;
import jakarta.ws.rs.ext.ReaderInterceptor;
import jakarta.ws.rs.ext.ReaderInterceptorContext;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

@Provider
@PreMatching
@Priority(91)
@Slf4j
public class XSSInterceptor implements ReaderInterceptor {
    @Override
    public Object aroundReadFrom(ReaderInterceptorContext readerInterceptorContext) throws IOException, WebApplicationException {
        if(readerInterceptorContext.getHeaders() != null) {
            String contentType =  readerInterceptorContext.getHeaders().getFirst("Content-Type");

            // Validate the input only for Json Payload messages
            if(MediaType.APPLICATION_JSON.equalsIgnoreCase(contentType)) {
                try(InputStream inputStream = readerInterceptorContext.getInputStream()) {
                    byte[] inputByteArr = inputStream.readAllBytes();
                    String requestBody = new String(inputByteArr, StandardCharsets.UTF_8);

                    if(XSSUtils.matchedXSSPattern(requestBody)) {
                        throw new IllegalArgumentException("XSS Pattern Matched in payload. Please check the request");
                    }
                    validateForHTMLTags(requestBody);
                    readerInterceptorContext.setInputStream(new ByteArrayInputStream(inputByteArr));
                }
            }
        }
        return  readerInterceptorContext.proceed();
    }

    private void validateForHTMLTags(String requestBody)  {
        try {
            validateJsonNode(JsonSupport.OBJECT_MAPPER.readTree(requestBody));
        } catch (Exception e) {
            throw new IllegalArgumentException("Error while parsing json : " +  e.getMessage(), e);
        }

    }

    private void validateJsonNode(JsonNode jsonNode) {
        if (jsonNode.isObject()) {
            jsonNode.fields().forEachRemaining(entry -> {
                validateJsonNode(entry.getValue());
            });
        } else if (jsonNode.isArray()) {
            jsonNode.elements().forEachRemaining(this::validateJsonNode);
        } else {
            // It's a leaf node
            if(XSSUtils.hasHTMLTags(jsonNode.asText())) {
                throw new IllegalArgumentException("XSS Pattern Matched in payload. Found HTML tag : " + jsonNode.asText());
            }
        }
    }
}
