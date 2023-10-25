package com.inttra.mercury.filters;

import com.inttra.mercury.log.ClientLogger;
import com.inttra.mercury.resources.util.HttpHeaderEnum;
import lombok.extern.slf4j.Slf4j;

import jakarta.annotation.Priority;
import jakarta.ws.rs.client.ClientRequestContext;
import jakarta.ws.rs.client.ClientRequestFilter;
import jakarta.ws.rs.client.ClientResponseContext;
import jakarta.ws.rs.client.ClientResponseFilter;
import jakarta.ws.rs.ext.Provider;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Logging filter for jersey rest client request and response data
 *
 */
@Provider
@Priority(10000)
@Slf4j
public class JerseyClientRequestLoggingFilter implements ClientRequestFilter, ClientResponseFilter {
    // Format: ID }TAB} message
    private final static String REQUEST_LOG_FORMAT = "ClientID:{}\t{}";

    // Format: ID }TAB} message [TAB} duration in milliseconds
    private final static String RESPONSE_LOG_FORMAT = "ClientID:{}\t{}\tduration: {} ms";

    private final String xRequestServiceId = HttpHeaderEnum.X_REQUEST_SERVICE_ID.getAttribute();
    private final String xRequestServiceTime = HttpHeaderEnum.X_REQUEST_SERVICE_TIME.getAttribute();

    @Override
    public void filter(ClientRequestContext clientRequestContext) throws IOException {
        clientRequestContext.setProperty(xRequestServiceTime, Instant.now());
        String serviceId = UUID.randomUUID().toString();
        clientRequestContext.setProperty(xRequestServiceId, serviceId);
        if (log.isDebugEnabled()) {
            log.debug(REQUEST_LOG_FORMAT,serviceId,ClientLogger.getDetailedRequestLogMessage(clientRequestContext));
        } else if (log.isInfoEnabled()) {
            log.info(REQUEST_LOG_FORMAT,serviceId,ClientLogger.getSimpleRequestLogMessage(clientRequestContext));
        }
    }

    @Override
    public void filter(ClientRequestContext clientRequestContext,
            ClientResponseContext clientResponseContext) throws IOException {
        Instant end = Instant.now();
        Instant start = getStartTime(clientRequestContext);
        double duration = getDuration(start,end);

        String serviceId = getServiceId(clientRequestContext);

        if (log.isDebugEnabled()) {
            log.debug(RESPONSE_LOG_FORMAT, serviceId, ClientLogger.getDetailedResponseLogMessage(clientRequestContext, clientResponseContext), duration);
        } else if (log.isInfoEnabled()) {
            log.info(RESPONSE_LOG_FORMAT, serviceId, ClientLogger.getSimpleResponseLogMessage(clientRequestContext, clientResponseContext), duration);
        }

        clientRequestContext.removeProperty(xRequestServiceId);
        clientRequestContext.removeProperty(xRequestServiceTime);
    }

    private Instant getStartTime(ClientRequestContext clientRequestContext) {
        Object start = clientRequestContext.getProperty(xRequestServiceTime);
        if (start != null) {
            return (Instant)start;
        }
        return null;
    }

    private String getServiceId(ClientRequestContext clientRequestContext) {
        Object id = clientRequestContext.getProperty(xRequestServiceId);
        if (id != null) {
            return (String)id;
        }
        return null;
    }

    private double getDuration(Instant start, Instant end) {
        if (start != null) {
            return Duration.between(start,end).toMillis() / 1.0;
        }
        return 0.0;
    }
}
