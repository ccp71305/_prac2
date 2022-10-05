package com.inttra.mercury.controller;

import com.google.common.collect.Sets;
import com.inttra.mercury.exception.model.ExceptionResponse;
import lombok.extern.slf4j.Slf4j;

import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

/**
 * Puts error message to WebApplicationException's body.
 * Status codes remain the same as WebApplicationException is Jersey default exception.
 */
@Provider
@Slf4j
public class MercuryWebApplicationExceptionMapper implements
        ExceptionMapper<WebApplicationException> {

    @Inject
    private HttpServletRequest httpServletRequest;

    @Override
    public Response toResponse(WebApplicationException exception) {
        String requestId = ExceptionMapperHelper.extractRequestId(httpServletRequest);
        int status = exception.getResponse().getStatus();
        ExceptionResponse exceptionResponse = new ExceptionResponse(requestId, 0,
                Sets.newHashSet(exception.getMessage()));
        return Response.status(status).entity(
                exceptionResponse).build();
    }
}
