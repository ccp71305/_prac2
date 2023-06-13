package com.inttra.mercury.dynamo.util;

/**
 * Thrown to indicate that a method has failed to execute properly
 */
public class DynamoSupportException extends RuntimeException {
    public DynamoSupportException() {
        super();
    }

    public DynamoSupportException(String message) {
        super(message);
    }

    public DynamoSupportException(String message, Throwable cause) {
        super(message, cause);
    }

    public DynamoSupportException(Throwable cause) {
        super(cause);
    }
}
