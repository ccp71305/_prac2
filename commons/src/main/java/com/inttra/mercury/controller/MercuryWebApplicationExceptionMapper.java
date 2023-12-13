package com.inttra.mercury.controller;

import com.google.common.collect.Sets;
import com.google.inject.Inject;
import com.inttra.mercury.exception.model.ExceptionResponse;
import jakarta.ws.rs.core.Context;
import lombok.extern.slf4j.Slf4j;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/**
 * Puts error message to WebApplicationException's body.
 * Status codes remain the same as WebApplicationException is Jersey default exception.
 */
@Provider
@Slf4j
public class MercuryWebApplicationExceptionMapper implements
        ExceptionMapper<WebApplicationException> {

    @Context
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
