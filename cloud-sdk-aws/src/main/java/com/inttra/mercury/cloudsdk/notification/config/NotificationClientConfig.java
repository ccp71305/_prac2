package com.inttra.mercury.cloudsdk.notification.config;

import lombok.Data;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.regions.Region;

import java.net.URI;
import java.time.Duration;

@Data
public class NotificationClientConfig {
    private final Region region = null;
    private final URI endpointOverride = null;
    private final AwsCredentialsProvider credentialsProvider = null;
    private final Duration clientExecutionTimeout = null;
    private final Boolean checksumValidationEnabled = null;
    
    // Builder pattern implementation...
}
