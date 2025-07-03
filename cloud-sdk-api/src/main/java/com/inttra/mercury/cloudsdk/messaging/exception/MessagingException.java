package com.inttra.mercury.cloudsdk.messaging.exception;

/**
 * Exception thrown when messaging operations fail.
 *
 * @since 1.0
 */
public class MessagingException extends RuntimeException {
    
    /**
     * Creates a new messaging exception with the specified message.
     *
     * @param message the error message
     * @since 1.0
     */
    public MessagingException(String message) {
        super(message);
    }
    
    /**
     * Creates a new messaging exception with the specified message and cause.
     *
     * @param message the error message
     * @param cause the cause of the error
     * @since 1.0
     */
    public MessagingException(String message, Throwable cause) {
        super(message, cause);
    }
}
