package com.inttra.mercury.log;

import org.apache.commons.lang3.exception.ExceptionUtils;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.core.UriInfo;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * Sever (Container) level logger.
 * Builds logging messages for requests and responses
 */
public class ContainerLogger extends FilterLogger {
    private final static int HTTP_STATUS_200 = 200;

    /**
     * Method for creating a simplied request log message
     * @param containerRequestContext
     * @return - String containing specific request details
     */
    public static String getSimpleRequestLogMessage(ContainerRequestContext containerRequestContext) {
        ContainerLogger containerLogger = new ContainerLogger();
        return containerLogger.removeNewlineChars(containerLogger.createSimpleRequestLogMessage(containerRequestContext));
    }

    /**
     * Method for creating a detailed request log message
     * @param containerRequestContext - Container context
     * @return - String containing specific request details
     */
    public static String getDetailedRequestLogMessage(ContainerRequestContext containerRequestContext) {
        ContainerLogger containerLogger = new ContainerLogger();
        return containerLogger.removeNewlineChars(containerLogger.createDetailedRequestLogMessage(containerRequestContext));
    }

    /**
     * Create a simplied log message for container responses
     * @param containerRequestContext - Original request
     * @param containerResponseContext - Response to that request
     * @return - String containing specific request/response information
     */
    public static String getSimpleResponseLogMessage(ContainerRequestContext containerRequestContext,
                                                 ContainerResponseContext containerResponseContext) {
        ContainerLogger containerLogger = new ContainerLogger();
        return containerLogger.removeNewlineChars(containerLogger.createSimpleResponseLogMessage(containerRequestContext,containerResponseContext));
    }

    /**
     * Build log message from client response and request payload
     * @param containerRequestContext - Containers request context
     * @param containerResponseContext - Containers response context
     * @return - String containing specific request/response information
     */
    public static String getDetailedResponseLogMessage(ContainerRequestContext containerRequestContext,
                                                   ContainerResponseContext containerResponseContext) {
        ContainerLogger containerLogger = new ContainerLogger();
        return containerLogger.removeNewlineChars(containerLogger.createDetailedResponseLogMessage(containerRequestContext,containerResponseContext));
    }

    /**
     * Return host of request.
     * @param request - Container request
     * @return Host of container request
     */
    public static String getHost(ContainerRequestContext request) {
        UriInfo uriInfo = request.getUriInfo();
        if (uriInfo != null) {
            return uriInfo.getBaseUri().getHost();
        } else {
            return null;
        }
    }

    private String createSimpleRequestLogMessage(ContainerRequestContext containerRequestContext) {
        if (containerRequestContext != null) {
            startGroup("request:");
            extractRequestURI(containerRequestContext);
            endGroup();
        }
        return buffer.toString();
    }

    private void extractRequestURI(ContainerRequestContext request) {
        UriInfo uriInfo = request.getUriInfo();
        if (uriInfo != null) {
            appendObjectToBuffer("URI", uriInfo.getRequestUri());
        }
    }

    private String createDetailedRequestLogMessage(ContainerRequestContext containerRequestContext) {
        if (containerRequestContext != null) {
            startGroup("request:");
            extractRequestURIDetails(containerRequestContext);
            extractRequestAttributes(containerRequestContext);
            extractRequestHeaders(containerRequestContext);
            extractRequestPayload(containerRequestContext);
            endGroup();
        }
        return buffer.toString();
    }

    private void extractRequestAttributes(ContainerRequestContext request) {
        appendStringToBuffer("Method", request.getMethod());
        appendObjectToBuffer("Language", request.getLanguage());
        appendObjectToBuffer( "Media type", request.getMediaType());
        appendObjectToBuffer("Cookies",request.getCookies());
    }


    private void extractRequestURIDetails(ContainerRequestContext request) {
        UriInfo uriInfo = request.getUriInfo();
        if (uriInfo != null) {
            appendObjectToBuffer("URI base", uriInfo.getBaseUri());
            appendStringToBuffer("URI path", uriInfo.getPath());
            appendObjectToBuffer("URI query parameters", uriInfo.getQueryParameters());
        }
    }

    private void extractRequestHeaders(ContainerRequestContext request) {
        appendMapOfStrings( "Header", request.getHeaders());
    }

    private void extractRequestPayload(ContainerRequestContext containerRequestContext) {
        try (ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()) {
            byte[] requestEntity = appendEntity(
                    "Payload", containerRequestContext.getEntityStream(), byteArrayOutputStream);
            containerRequestContext.setEntityStream(new ByteArrayInputStream(requestEntity));
        } catch (IOException ex) {
            appendStringToBuffer("Extract Request Payload Exception", ex.getMessage() + "\n" + ExceptionUtils.getStackTrace(ex));
        }
    }

    private String createSimpleResponseLogMessage(ContainerRequestContext containerRequestContext,
                                                 ContainerResponseContext containerResponseContext) {
        if (containerResponseContext != null) {
            startGroup("response:");
            extractResponseStatus(containerResponseContext);
            endGroup();
        }
        return buffer.toString();
    }

    private String createDetailedResponseLogMessage(ContainerRequestContext containerRequestContext,
                                                   ContainerResponseContext containerResponseContext) {
        if (containerResponseContext != null) {
            startGroup("response:");
            extractResponseStatus(containerResponseContext);
            extractResponseAttributes(containerResponseContext);
            extractResponseHeaders(containerResponseContext);
            extractResponsePayload(containerResponseContext);
            endGroup();
        }
        return buffer.toString();
    }

    private void extractResponseStatus(ContainerResponseContext response) {
        int status = response.getStatus();
        appendObjectToBuffer("Status", status);
        if (status != HTTP_STATUS_200) {
            extractResponsePayload(response);
        }
    }

    private void extractResponseAttributes(ContainerResponseContext response) {
        appendObjectToBuffer("Language", response.getLanguage());
        appendObjectToBuffer("Allowed methods", response.getAllowedMethods());
        appendObjectToBuffer("Media type", response.getMediaType());
        appendObjectToBuffer("Location type", response.getLocation());
        appendObjectToBuffer("Links", response.getLinks());
    }

    private void extractResponseHeaders(ContainerResponseContext response) {
        appendMapOfObjects( "Header", response.getHeaders());
    }

    private void extractResponsePayload(ContainerResponseContext response) {
        appendObjectToBuffer( "Payload", response.getEntity());
    }

}
