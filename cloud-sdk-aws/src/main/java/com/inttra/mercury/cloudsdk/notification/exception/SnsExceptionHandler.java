package com.inttra.mercury.cloudsdk.notification.exception;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SnsExceptionHandler {
    public static void handleSnsException(software.amazon.awssdk.services.sns.model.SnsException e) {
        log.error("Error performing SNS operation: {}" ,e.awsErrorDetails().errorMessage());
        // Additional logging or error handling logic
    }
}
