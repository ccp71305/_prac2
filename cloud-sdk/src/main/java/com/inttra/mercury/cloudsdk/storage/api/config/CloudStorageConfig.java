package com.inttra.mercury.cloudsdk.storage.api.config;

import java.net.URI;
import java.time.Duration;

public interface CloudStorageConfig <C extends CredentialsProvider, R extends RegionIdentifier, H extends CloudHttpClient> {
    C getCredentialsProvider();
    R getRegion();
    H getHttpClient();
    URI getEndpointOverride();
    Duration getClientExecutionTimeout();
    int getThreadPoolSize();
}

