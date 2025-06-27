package com.inttra.mercury.cloudsdk.notification.exception;

import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.sns.model.SnsException;

/**
 * Handler class for Amazon SNS (Simple Notification Service) related exceptions.
 * This class provides utility methods to handle AWS SNS exceptions in a standardized way.
 */
@Slf4j
public class SnsExceptionHandler {
    public static RuntimeException handleSnsException(SnsException e) {
        String errorMessage = e.awsErrorDetails() != null
            ? e.awsErrorDetails().errorMessage()
            : e.getMessage();
        log.error("Error performing SNS operation: {}", errorMessage);
        return new RuntimeException("SNS error: " + errorMessage, e);
    }
    
}
