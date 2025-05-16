package com.inttra.mercury.cloudsdk.storage.util;

import software.amazon.awssdk.regions.Region;

public interface StorageConfigConstants {
    final Region DEFAULT_REGION = Region.US_EAST_1;
    final int DEFAULT_THREAD_POOL_SIZE = Runtime.getRuntime().availableProcessors();
    final long DEFAULT_PART_SIZE = 5L * 1024 * 1024; // 5MB
    final int DEFAULT_MAX_CONNECTIONS = 50;
    final int DEFAULT_CONNECTION_TIMEOUT_MILLIS = 5000;
    final int DEFAULT_SOCKET_TIMEOUT_SECONDS = 30;
    final int DEFAULT_CONNECTION_ACQUISITION_TIMEOUT_MILLIS = 10000;
    final int DEFAULT_SHUTDOWN_TIMEOUT_MILLIS = 60;
    final int DEFAULT_MAX_ASYNC_CONCURRENCY = 100;
    final int DEFAULT_TLS_NEGOTIATION_TIMEOUT_MILLIS = 3500;
    final int DEFAULT_ASYNC_CONNECTION_TIMEOUT_SECONDS = 10;
    final String AWS_STORAGE_CONFIG_MUST_NOT_BE_NULL = "AwsStorageConfig must not be null";
    
}

