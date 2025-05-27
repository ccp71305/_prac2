package com.inttra.mercury.cloudsdk.paramstore.exception;

/**
 * Custom exception class for handling errors related to the parameter store.
 * Extends the {@link RuntimeException} to allow unchecked exceptions.
 */
public class ParameterStoreException extends RuntimeException {
    public ParameterStoreException(String message, Throwable cause) {
        super(message, cause);
    }
}
