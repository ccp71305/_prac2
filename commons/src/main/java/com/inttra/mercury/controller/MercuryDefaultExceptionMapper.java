package com.inttra.mercury.controller;

import com.google.common.collect.Sets;
import com.inttra.mercury.exception.model.ExceptionResponse;
import lombok.extern.slf4j.Slf4j;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/**
 * This class maps all unchecked exceptions to an http 500 response code.
 */
@Provider
@Slf4j
public class MercuryDefaultExceptionMapper implements ExceptionMapper<Exception> {

    @Context
    private HttpServletRequest httpServletRequest;

    /**
     * This method builds the ExceptionResponse for all mercury unchecked exception
     */
    @Override
    public final Response toResponse(Exception exception) {
        String xRequestId = ExceptionMapperHelper.extractRequestId(httpServletRequest);
        log.error("Logging in MercuryExceptionMapper for request id: {}, uri: {}", xRequestId, ExceptionMapperHelper.extractUri(httpServletRequest),exception);
        return Response.status(Response.Status.INTERNAL_SERVER_ERROR).entity(
                new ExceptionResponse(xRequestId, 0, Sets.newHashSet(exception.
                        getClass().getSimpleName()))).build();
    }
}
