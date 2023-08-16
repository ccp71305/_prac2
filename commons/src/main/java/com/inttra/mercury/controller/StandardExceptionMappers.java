package com.inttra.mercury.controller;

import com.google.common.collect.Sets;
import com.inttra.mercury.exception.model.ExceptionResponse;
import org.eclipse.jetty.http.HttpStatus;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import java.util.UUID;

/**
 * Standard Exception mappers
 */
public class StandardExceptionMappers {

    private static final int ERROR_CODE_ILLEGAL_ARGS = 10001;
    public static final ExceptionMapper ILLEGAL_ARGUMENT_EXCEPTION_MAPPER;

    static {

        ILLEGAL_ARGUMENT_EXCEPTION_MAPPER = new ExceptionMapper<IllegalArgumentException>() {
            @Override
            public Response toResponse(IllegalArgumentException exception) {
                return Response.status(HttpStatus.BAD_REQUEST_400)
                        .entity(new ExceptionResponse(UUID.randomUUID().toString(), ERROR_CODE_ILLEGAL_ARGS, Sets.newHashSet(exception.getMessage())))
                        .build();
            }
        };
    }
}
