package com.inttra.mercury.log;

import org.apache.commons.lang3.exception.ExceptionUtils;

import jakarta.ws.rs.client.ClientRequestContext;
import jakarta.ws.rs.client.ClientResponseContext;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;

/**
 * Client level logger
 * Builds logging messages for requests and responses
 */
public class ClientLogger extends FilterLogger {
    private final static int HTTP_STATUS_200 = 200;

    /**
     * Method for creating a simplified request log message
     * @param clientRequestContext - Client context
     * @return - String containing specific request details
     */
    public static String getSimpleRequestLogMessage(ClientRequestContext clientRequestContext) {
        ClientLogger clientLogger = new ClientLogger();
        return clientLogger.removeNewlineChars(clientLogger.createSimpleRequestLogMessage(clientRequestContext));
    }

    /**
     * Method for creating a detailed request log message
     * @param clientRequestContext - Client context
     * @return - String containing specific request details
     */
    public static String getDetailedRequestLogMessage(ClientRequestContext clientRequestContext) {
        ClientLogger clientLogger = new ClientLogger();
        return clientLogger.removeNewlineChars(clientLogger.createDetailedRequestLogMessage(clientRequestContext));
    }

    /**
     * Create a simplied log message for container responses
     * @param clientRequestContext - Original request
     * @param clientResponseContext - Response to that request
     * @return - String containing specific request/response information
     */
    public static String getSimpleResponseLogMessage(ClientRequestContext clientRequestContext,
                                                     ClientResponseContext clientResponseContext) {
        ClientLogger clientLogger = new ClientLogger();
        return clientLogger.removeNewlineChars(clientLogger.createSimpleResponseLogMessage(clientRequestContext,clientResponseContext));
    }

    /**
     * Build log message from client response and request payload
     * @param clientRequestContext - Original request
     * @param clientResponseContext - Response to that request
     * @return - String containing specific request/response information
     */
    public static String getDetailedResponseLogMessage(ClientRequestContext clientRequestContext,
                                                       ClientResponseContext clientResponseContext) {
        ClientLogger clientLogger = new ClientLogger();
        return clientLogger.removeNewlineChars(clientLogger.createDetailedResponseLogMessage(clientRequestContext, clientResponseContext));
    }

    /**
     * Return host of request.
     * @param request - Client request
     * @return Host of client request
     */
    public static String getHost(ClientRequestContext request) {
        URI uri = request.getUri();
        if (uri != null) {
            return uri.getHost();
        } else {
            return null;
        }
    }

    private String createSimpleRequestLogMessage(ClientRequestContext clientRequestContext) {
        if (clientRequestContext != null) {
            startGroup("request:");
            extractRequestURI(clientRequestContext);
            endGroup();
        }
        return buffer.toString();
    }

    private void extractRequestURI(ClientRequestContext request) {
        URI uri = request.getUri();
        if (uri != null) {
            appendObjectToBuffer("URI", uri.toASCIIString());
        }
    }

    private String createDetailedRequestLogMessage(ClientRequestContext clientRequestContext) {
        if (clientRequestContext != null) {
            startGroup("request:");
            extractRequestURIDetails(clientRequestContext);
            extractRequestAttributes(clientRequestContext);
            extractRequestHeaders(clientRequestContext);
            extractRequestPayload(clientRequestContext);
            endGroup();
        }
        return buffer.toString();
    }

    private void extractRequestURIDetails(ClientRequestContext request) {
        URI uri = request.getUri();
        if (uri != null) {
            appendObjectToBuffer("URI host", uri.getHost());
            appendObjectToBuffer("URI port", uri.getPort());
            appendStringToBuffer("URI path", uri.getPath());
            appendObjectToBuffer("URI query parameters", uri.getQuery());
        }
    }

    private void extractRequestAttributes(ClientRequestContext request) {
        appendStringToBuffer("Method", request.getMethod());
        appendObjectToBuffer("Language", request.getLanguage());
        appendObjectToBuffer("Media type", request.getMediaType());
        appendObjectToBuffer("Cookies",request.getCookies());
    }

    private void extractRequestHeaders(ClientRequestContext request) {
        appendMapOfObjects( "Header", request.getHeaders());
    }

    private void extractRequestPayload(ClientRequestContext clientRequestContext) {
        appendObjectToBuffer( "Payload", clientRequestContext.getEntity());
    }

    private String createSimpleResponseLogMessage(ClientRequestContext clientRequestContext,
                                                 ClientResponseContext clientResponseContext) {
        if (clientResponseContext != null) {
            startGroup("response:");
            extractResponseStatus(clientResponseContext);
            endGroup();
        }
        return buffer.toString();
    }

    private void extractResponseStatus(ClientResponseContext response) {
        int status = response.getStatus();
        appendObjectToBuffer("Status", status);
        if (status != HTTP_STATUS_200) {
            extractResponsePayload(response);
        }
    }

    private String createDetailedResponseLogMessage(ClientRequestContext clientRequestContext,
                                                   ClientResponseContext clientResponseContext) {
        if (clientResponseContext != null) {
            startGroup("response:");
            extractResponseStatus(clientResponseContext);
            extractResponseAttributes(clientResponseContext);
            extractResponseHeaders(clientResponseContext);
            extractResponsePayload(clientResponseContext);
            endGroup();
        }
        return buffer.toString();
    }

    private void extractResponseAttributes(ClientResponseContext response) {
        appendObjectToBuffer("Language", response.getLanguage());
        appendObjectToBuffer("Allowed methods", response.getAllowedMethods());
        appendObjectToBuffer("Media type", response.getMediaType());
        appendObjectToBuffer("Location type", response.getLocation());
        appendObjectToBuffer("Links", response.getLinks());
    }

    private void extractResponseHeaders(ClientResponseContext response) {
        appendMapOfStrings( "Header", response.getHeaders());
    }

    private void extractResponsePayload(ClientResponseContext response) {
        try (ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()) {
            byte[] responseEntity = appendEntity(
                    "Payload", response.getEntityStream(), byteArrayOutputStream);
            response.setEntityStream(new ByteArrayInputStream(responseEntity));
        } catch (IOException ex) {
            appendStringToBuffer("Extract Request Payload Exception", ex.getMessage() + "\n" + ExceptionUtils.getStackTrace(ex));
        }
    }

}
