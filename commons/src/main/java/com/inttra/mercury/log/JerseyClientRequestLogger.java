package com.inttra.mercury.log;

import lombok.extern.slf4j.Slf4j;

import jakarta.ws.rs.client.ClientRequestContext;
import jakarta.ws.rs.client.ClientResponseContext;
import jakarta.ws.rs.core.MultivaluedMap;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;

/**
 * This class is responsible for organizing what should be logged for a jersey client request and
 * response
 *
 */
@Slf4j
public class JerseyClientRequestLogger extends MercuryRequestConsoleLogAppender {

    /**
     * This method takes a client request context object and logs detailed attributes from it,
     * including properties, headers, payload, request and service information
     *
     * @param clientRequestContext
     */
    public void logRequest(ClientRequestContext clientRequestContext) {
        if (clientRequestContext != null) {
            StringBuilder buffer = initializeBuffer("Jersey Client Request");
            extractRequestAttributesToBuffer(buffer, clientRequestContext);
            extractRequestHeadersToBuffer(buffer, clientRequestContext.getHeaders());
            extractRequestPayloadToBuffer(buffer, clientRequestContext.getEntity());
            appendToLog(buffer);
        }
    }

    /**
     * This method takes a client request context object and logs detailed attributes from it,
     * including properties, headers, payload, request and service information
     *
     * @param clientResponseContext
     */
    public void logResponse(ClientResponseContext clientResponseContext) {
        if (clientResponseContext != null) {
            StringBuilder buffer = initializeBuffer("Jersey Client Response");
            extractResponseAttributesToBuffer(buffer, clientResponseContext);
            extractResponseHeadersToBuffer(buffer, clientResponseContext.getHeaders());
            try {
                extractResponsePayloadToBuffer(buffer, clientResponseContext);
            } catch (IOException ex) {
                appendToBuffer(buffer, "Exception", ex.getMessage());
            }
            appendToLog(buffer);
        }
    }

    private void appendToLog(StringBuilder buffer) {
        log.debug(getFormattedMessage(buffer.toString()));
    }

    private String getFormattedMessage(String logMessage) {
        return "[" + logMessage + "]\n";
    }

    private void extractRequestAttributesToBuffer(StringBuilder buffer, ClientRequestContext request) {
        if (request != null) {
            appendToBuffer(buffer, "Method", request.getMethod() != null ?
                    request.getMethod() : null);
            URI uri = request.getUri();
            if (uri != null) {
                appendToBuffer(buffer, "URI host", uri.getHost() != null ?
                        uri.getHost() : null);
                appendToBuffer(buffer, "URI path", uri.getPath() != null ?
                        uri.getPath() : null);
                appendToBuffer(buffer, "URI query parameters", uri.
                        getQuery() != null ? uri.getQuery() : null);
                appendToBuffer(buffer, "URI user info",
                        uri.getUserInfo() != null ? uri.getUserInfo() : null);
            }
            appendToBuffer(buffer, "Media type", request.getMediaType() !=
                    null ? request.getMediaType().toString() : null);
        }
    }

    private void extractResponseAttributesToBuffer(StringBuilder buffer,
            ClientResponseContext response) {
        if (response != null) {
            appendToBuffer(buffer, "Language", response.getLanguage() !=
                    null ? response.getLanguage().toString() : null);
            appendToBuffer(buffer, "Allowed methods", response.
                    getAllowedMethods() != null ? response.getAllowedMethods().toString() : null);
            appendToBuffer(buffer, "Media type", response.getMediaType() !=
                    null ? response.getMediaType().toString() : null);
            appendToBuffer(buffer, "Location", response.getLocation() !=
                    null ? response.getLocation().toString() : null);
            appendToBuffer(buffer, "Status info",
                    response.getStatusInfo() != null ? response.getStatusInfo().toString() : null);
            appendToBuffer(buffer, "Links", response.getLinks() != null ?
                    response.getLinks().toString() : null);
        }
    }

    private void extractRequestHeadersToBuffer(StringBuilder buffer,
            MultivaluedMap<String, Object> headers) {
        appendMapOfObjects(buffer, "Header", headers);
    }

    private void extractResponseHeadersToBuffer(StringBuilder buffer,
            MultivaluedMap<String, String> headers) {
        appendMapOfStrings(buffer, "Header", headers);
    }

    private void extractRequestPayloadToBuffer(StringBuilder buffer, Object entity) {
        appendObjectPayload(buffer, "Payload", entity);
    }

    private void extractResponsePayloadToBuffer(StringBuilder buffer,
            ClientResponseContext clientResponseContext) throws
            IOException {
        handleInputStreamPayload(buffer, clientResponseContext);
    }

    private void handleInputStreamPayload(StringBuilder buffer,
            ClientResponseContext clientResponseContext) throws
            IOException {
        if (clientResponseContext != null) {
            try (ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()) {
                byte[] requestEntity = appendRequestEntity(buffer,
                        "Payload", clientResponseContext.getEntityStream(), byteArrayOutputStream);
                clientResponseContext.setEntityStream(new ByteArrayInputStream(requestEntity));
            }
        }
    }
}
