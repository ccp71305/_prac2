package com.inttra.mercury.filters;

import com.google.common.base.Strings;
import com.inttra.mercury.auth.model.InttraPrincipal;
import com.inttra.mercury.log.ContainerLogger;
import com.inttra.mercury.log.MDC_TAG;
import com.inttra.mercury.resources.util.HttpHeaderEnum;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

import jakarta.annotation.Priority;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.ext.Provider;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Logging filter for mercury service request and response data
 *
 */
@Provider
@PreMatching
@Priority(100)
@Slf4j
public class MercuryRequestLoggingFilter implements ContainerRequestFilter {
    // Format: message [TAB] duration in milliseconds
    private final static String RESPONSE_LOG_FORMAT = "{}\tduration: {} ms";

    private final String MDC_IDENTIFIER = MDC_TAG.ID.getValue();
    private final String xRequestIdHeaderAttribute = HttpHeaderEnum.X_REQUEST_ID.getAttribute();
    private final String xRequestTime = HttpHeaderEnum.X_REQUEST_TIME.getAttribute();

    @Override
    public void filter(ContainerRequestContext containerRequestContext) throws IOException {
        containerRequestContext.setProperty(xRequestTime, Instant.now());
        
        if (containerRequestContext.getSecurityContext() != null 
                && containerRequestContext.getSecurityContext().getUserPrincipal() != null) {
            InttraPrincipal principal = (InttraPrincipal)containerRequestContext.getSecurityContext().getUserPrincipal();
            MDC.put(MDC_TAG.USER.getValue(), principal.getPrincipalType() + ": " + principal.getId());
            MDC.put(MDC_TAG.COMPANY.getValue(), "COMPANY: " + principal.getCompanyId());
        }
        
        String mdc_value = UUID.randomUUID().toString();
        if (!Strings.isNullOrEmpty(containerRequestContext.getHeaderString(xRequestIdHeaderAttribute))) {
            mdc_value = containerRequestContext.getHeaderString(xRequestIdHeaderAttribute);
        }
        MDC.put(MDC_IDENTIFIER, mdc_value);

        if (Strings.isNullOrEmpty(containerRequestContext.getHeaderString(xRequestIdHeaderAttribute))) {
            containerRequestContext.getHeaders().add(xRequestIdHeaderAttribute, mdc_value);
        }
        if (log.isDebugEnabled()) {
            log.debug(ContainerLogger.getDetailedRequestLogMessage(containerRequestContext));
        } else if (log.isInfoEnabled()) {
            log.info(ContainerLogger.getSimpleRequestLogMessage(containerRequestContext));
        }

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
