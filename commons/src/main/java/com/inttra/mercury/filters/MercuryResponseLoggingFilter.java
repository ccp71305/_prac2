package com.inttra.mercury.filters;

import com.google.common.base.Strings;
import com.inttra.mercury.log.ContainerLogger;
import com.inttra.mercury.log.MDC_TAG;
import com.inttra.mercury.resources.util.HttpHeaderEnum;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

import jakarta.annotation.Priority;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.ext.Provider;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;

/**
 * Logging filter for mercury service request and response data
 *
 */
@Provider
@PreMatching
@Priority(1)
@Slf4j
public class MercuryResponseLoggingFilter implements ContainerResponseFilter {
    // Format: message [TAB] duration in milliseconds
    private final static String RESPONSE_LOG_FORMAT = "{}\tduration: {} ms";

    private final String MDC_IDENTIFIER = MDC_TAG.ID.getValue();
    private final String xRequestIdHeaderAttribute = HttpHeaderEnum.X_REQUEST_ID.getAttribute();
    private final String xRequestTime = HttpHeaderEnum.X_REQUEST_TIME.getAttribute();

    @Override
    public void filter(ContainerRequestContext containerRequestContext,
                       ContainerResponseContext containerResponseContext) throws IOException {
        Instant end = Instant.now();
        Instant start = getStartTime(containerRequestContext);
        double duration = getDuration(start,end);

        String xRequestIdHeader = containerRequestContext.getHeaderString(xRequestIdHeaderAttribute);
        String xRequestIdHeaderResponse = containerResponseContext.getHeaderString(xRequestIdHeaderAttribute);
        if (Strings.isNullOrEmpty(xRequestIdHeaderResponse )) {
            containerResponseContext.getHeaders().addFirst(xRequestIdHeaderAttribute, xRequestIdHeader);
        }

        if (log.isDebugEnabled()) {
            log.debug(RESPONSE_LOG_FORMAT, ContainerLogger.getDetailedResponseLogMessage(containerRequestContext, containerResponseContext), duration);
        } else if (log.isInfoEnabled()) {
            log.info(RESPONSE_LOG_FORMAT, ContainerLogger.getSimpleResponseLogMessage(containerRequestContext, containerResponseContext), duration);
        }
        MDC.remove(MDC_IDENTIFIER);
        containerRequestContext.removeProperty(xRequestTime);
    }

    private Instant getStartTime(ContainerRequestContext containerRequestContext) {
        Object start = containerRequestContext.getProperty(xRequestTime);
        if (start != null) {
            return (Instant)start;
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
