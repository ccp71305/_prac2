package com.inttra.mercury.filters;

import com.google.common.base.Strings;
import com.inttra.mercury.resources.util.HttpHeaderEnum;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.InternalServerErrorException;
import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;

import jakarta.annotation.Priority;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.core.MultivaluedMap;
import java.io.IOException;

import static com.google.common.net.HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS;
import static com.google.common.net.HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS;
import static com.google.common.net.HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS;
import static com.google.common.net.HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN;
import static com.google.common.net.HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS;
import static com.google.common.net.HttpHeaders.ACCESS_CONTROL_MAX_AGE;

/**
 * This filter manages browser pre-flight requests, cross-origin requests and
 * cache-control
 *
 */
@Slf4j
@Priority(1)
public class CORSCustomFilter implements ContainerResponseFilter {

    @Override
    public void filter(ContainerRequestContext requestContext,
                       ContainerResponseContext responseContext) throws IOException {
        final int ACCESS_CONTROL_MAX_AGE_IN_SECONDS = 12 * 60 * 60;
        String originHeader = requestContext.getHeaderString(HttpHeaderEnum.ORIGIN.getAttribute());

        MultivaluedMap<String, Object> headers = responseContext.getHeaders();

        log.debug("URL: " + requestContext.getUriInfo().getRequestUri().toString());
        log.debug("Method: " + requestContext.getMethod() + requestContext);
        log.debug("Header Parameters: " + headers);

        if ((!Strings.isNullOrEmpty(originHeader)) && originHeader.toLowerCase().matches(
                "(.*)\\.inttra\\.com|(.*)\\.inttra\\.e2open\\.com")) {
            headers.add(ACCESS_CONTROL_ALLOW_ORIGIN, originHeader);
            headers.add(ACCESS_CONTROL_ALLOW_HEADERS,
                    "origin, content-type, accept, authorization, " +
                            "cache-control, pragma, if-modified-since, client_id, client_secret, grant_type, code, iv-user, " +
                            HttpHeaderEnum.X_REQUEST_ID.getAttribute());
            headers.add(ACCESS_CONTROL_EXPOSE_HEADERS,
                    "origin, content-type, accept, authorization, " +
                            "cache-control, pragma, if-modified-since, location, iv-user, " +
                            HttpHeaderEnum.X_REQUEST_ID.getAttribute());
            headers.add(ACCESS_CONTROL_ALLOW_CREDENTIALS, "true");
            headers.add(ACCESS_CONTROL_ALLOW_METHODS, "GET, POST, PUT, DELETE, OPTIONS, HEAD");
            headers.add(ACCESS_CONTROL_MAX_AGE, ACCESS_CONTROL_MAX_AGE_IN_SECONDS);
        }else {
            // Throw a CORS error with a clear message
            throw new BadRequestException("The 'Origin' header value does not match allowed origins. " +
                    "Only requests from domains matching 'inttra.com' or 'inttra.e2open.com' are permitted.");
        }
    }
}