package com.inttra.mercury.security;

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
                    readerInterceptorContext.setInputStream(new ByteArrayInputStream(inputByteArr));
                }
            }
        }
        return  readerInterceptorContext.proceed();
    }
}
