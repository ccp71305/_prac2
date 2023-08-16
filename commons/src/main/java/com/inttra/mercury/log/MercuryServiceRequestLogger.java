package com.inttra.mercury.log;

import lombok.extern.slf4j.Slf4j;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.UriInfo;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * This class is responsible for organizing what should be logged for a mercury service request and
 * response
 *
 */
@Slf4j
public class MercuryServiceRequestLogger extends MercuryRequestConsoleLogAppender {

    /**
     * This method takes a container request context object and logs detailed attributes from it,
     * including properties, headers, payload, request and service information
     *
     * @param containerRequestContext
     */
    public void logRequest(ContainerRequestContext containerRequestContext) {
        if (containerRequestContext != null) {
            StringBuilder buffer = initializeBuffer("Mercury Client Request");
            extractRequestAttributesToBuffer(buffer, containerRequestContext);
            extractRequestHeadersToBuffer(buffer, containerRequestContext.getHeaders());
            try {
                extractRequestPayloadToBuffer(buffer, containerRequestContext);
            } catch (IOException ex) {
                appendToBuffer(buffer, "Exception", ex.getMessage());
            }
            appendToLog(buffer);
        }
    }

    /**
     * This method takes a container response context object and logs detailed attributes from it,
     * including properties, headers, payload, request and service information
     *
     * @param containerResponseContext
     */
    public void logResponse(ContainerResponseContext containerResponseContext) {
        if (containerResponseContext != null) {
            StringBuilder buffer = initializeBuffer("Mercury Client Response");
            extractResponseAttributesToBuffer(buffer, containerResponseContext);
            extractResponseHeadersToBuffer(buffer, containerResponseContext.getHeaders());
            extractResponsePayloadToBuffer(buffer, containerResponseContext.getEntity());
            appendToLog(buffer);
        }
    }

    private void appendToLog(StringBuilder buffer) {
        log.debug(getFormattedMessage(buffer.toString()));
    }

    private String getFormattedMessage(String logMessage) {
        return "[" + logMessage + "]\n";
    }

    private void extractRequestAttributesToBuffer(StringBuilder buffer,
            ContainerRequestContext request) {
        if (request != null) {
            appendToBuffer(buffer, "Method", request.getMethod() != null ?
                    request.getMethod() : null);
            appendToBuffer(buffer, "Language", request.getLanguage() !=
                    null ? request.getLanguage().toString() : null);
            UriInfo uriInfo = request.getUriInfo();
            if (uriInfo != null) {
                if (uriInfo.getBaseUri() != null) {
                    appendToBuffer(buffer, "URI base", uriInfo.getBaseUri().toString() !=
                            null ? uriInfo.getBaseUri().toString() : null);
                }
                appendToBuffer(buffer, "URI path", uriInfo.getPath() !=
                        null ? uriInfo.getPath() : null);
                appendToBuffer(buffer, "URI query parameters", uriInfo.
                        getQueryParameters() != null ? uriInfo.getQueryParameters().toString() :
                                null);
            }
            appendToBuffer(buffer, "Media type", request.getMediaType() !=
                    null ? request.getMediaType().toString() : null);
            if (request.getCookies() != null) {
                appendToBuffer(buffer, "Cookies", request.getCookies().toString() != null ?
                        request.getCookies().toString() : null);
            }
        }
    }

    private void extractResponseAttributesToBuffer(StringBuilder buffer,
            ContainerResponseContext response) {
        if (response != null) {
            appendToBuffer(buffer, "Language",
                    response.getLanguage() != null ? response.getLanguage().toString() : null);
            appendToBuffer(buffer, "Allowed methods",
                    response.getAllowedMethods() != null ? response.getAllowedMethods().toString() :
                    null);
            appendToBuffer(buffer, "Media type",
                    response.getMediaType() != null ? response.getMediaType().toString() : null);
            appendToBuffer(buffer, "Location",
                    response.getLocation() != null ? response.getLocation().toString() : null);
            appendToBuffer(buffer, "Status info",
                    response.getStatusInfo() != null ? response.getStatusInfo().toString() : null);
            appendToBuffer(buffer, "Links",
                    response.getLinks() != null ? response.getLinks().toString() : null);
        }
    }

    private void extractRequestHeadersToBuffer(StringBuilder buffer,
            MultivaluedMap<String, String> headers) {
        appendMapOfStrings(buffer, "Header", headers);
    }

    private void extractResponseHeadersToBuffer(StringBuilder buffer,
            MultivaluedMap<String, Object> headers) {
        appendMapOfObjects(buffer, "Header", headers);
    }

    private void extractRequestPayloadToBuffer(StringBuilder buffer,
            ContainerRequestContext containerRequestContext)
            throws IOException {
        handleInputStreamPayload(buffer, containerRequestContext);
    }

    private void extractResponsePayloadToBuffer(StringBuilder buffer, Object entity) {
        appendObjectPayload(buffer, "Payload", entity);
    }

    private void handleInputStreamPayload(StringBuilder buffer,
            ContainerRequestContext containerRequestContext) throws
            IOException {
        if (containerRequestContext != null) {
            try (ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()) {
                byte[] requestEntity = appendRequestEntity(buffer,
                        "Payload", containerRequestContext.getEntityStream(), byteArrayOutputStream);
                containerRequestContext.setEntityStream(new ByteArrayInputStream(requestEntity));
            }
        }
    }
}
