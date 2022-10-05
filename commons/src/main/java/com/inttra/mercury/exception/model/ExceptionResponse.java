package com.inttra.mercury.exception.model;

import java.util.Set;

/**
 * rest contract object for exception responses
 *
 */
public class ExceptionResponse {

    private final String uuid;
    private final int errorCode;
    private final Set<String> errorMessages;

    public ExceptionResponse(String uuid, int errorCode, Set<String> errorMessage) {
        this.uuid = uuid;
        this.errorCode = errorCode;
        this.errorMessages = errorMessage;
    }

    public String getUuid() {
        return uuid;
    }

    public int getErrorCode() {
        return errorCode;
    }

    public Set<String> getErrorMessages() {
        return errorMessages;
    }

}
