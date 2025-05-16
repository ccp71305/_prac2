package com.inttra.mercury.cloudsdk.storage.config.impl;

import com.inttra.mercury.cloudsdk.storage.config.CloudHttpClient;
import lombok.Getter;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.async.SdkAsyncHttpClient;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.http.nio.netty.NettyNioAsyncHttpClient;

import java.time.Duration;

import static com.inttra.mercury.cloudsdk.storage.util.StorageConfigConstants.DEFAULT_CONNECTION_ACQUISITION_TIMEOUT_MILLIS;
import static com.inttra.mercury.cloudsdk.storage.util.StorageConfigConstants.DEFAULT_CONNECTION_TIMEOUT_MILLIS;
import static com.inttra.mercury.cloudsdk.storage.util.StorageConfigConstants.DEFAULT_MAX_ASYNC_CONCURRENCY;
import static com.inttra.mercury.cloudsdk.storage.util.StorageConfigConstants.DEFAULT_TLS_NEGOTIATION_TIMEOUT_MILLIS;

public class AwsHttpClientWrapper implements CloudHttpClient {
    private final Object underlyingClient;
    @Getter
    private final boolean isAsync;
    
    private AwsHttpClientWrapper(Object client, boolean isAsync) {
        if (client == null) {
            throw new IllegalArgumentException("HTTP client must not be null");
        }

        this.underlyingClient = client;
        this.isAsync = isAsync;
    }
    
    private static void validateClient(Object client, boolean isAsync) {
        if (client == null) {
            throw new IllegalArgumentException("HTTP client must not be null");
        }
        
        if (isAsync && !(client instanceof SdkAsyncHttpClient)) {
            throw new IllegalArgumentException("Async client must be instance of SdkAsyncHttpClient");
        }
        
        if (!isAsync && !(client instanceof SdkHttpClient)) {
            throw new IllegalArgumentException("Sync client must be instance of SdkHttpClient");
        }
    }
    
    
    public static AwsHttpClientWrapper ofSync(Object client) {
        if (client == null) {
            throw new IllegalArgumentException("Sync HTTP client must not be null");
        }
        if (!(client instanceof SdkHttpClient)) {
            throw new IllegalArgumentException("Client must be either SdkHttpClient or SdkAsyncHttpClient");
        }
        return new AwsHttpClientWrapper(client, false);
    }
    
    public static AwsHttpClientWrapper ofAsync(Object client) {
        if (client == null) {
            throw new IllegalArgumentException("Async HTTP client must not be null");
        }
        if (!(client instanceof SdkAsyncHttpClient)) {
            throw new IllegalArgumentException("Client must be either SdkHttpClient or SdkAsyncHttpClient");
        }
        return new AwsHttpClientWrapper(client, true);
    }
    
    public static AwsHttpClientWrapper defaultClient() {
        
        return defaultSyncClient();
    }
    
    public static AwsHttpClientWrapper defaultSyncClient() {
        return ofSync(
            ApacheHttpClient.builder()
                .build()
        );
    }
    
    public static AwsHttpClientWrapper defaultAsyncClient() {
        return ofAsync(
            NettyNioAsyncHttpClient.builder()
                .connectionTimeout(Duration.ofSeconds(DEFAULT_CONNECTION_TIMEOUT_MILLIS))
                .maxConcurrency(DEFAULT_MAX_ASYNC_CONCURRENCY)
                .connectionAcquisitionTimeout(Duration.ofSeconds(DEFAULT_CONNECTION_ACQUISITION_TIMEOUT_MILLIS))
                .tlsNegotiationTimeout(Duration.ofMillis(DEFAULT_TLS_NEGOTIATION_TIMEOUT_MILLIS))
                .build());        
    }
    
    @Override
    public Object getUnderlyingClient() {
        return underlyingClient;
    }
    
    @SuppressWarnings("unchecked")
    public <T> T getTypedClient() {
        try {
            return (T) underlyingClient;
        } catch (ClassCastException e) {
            String actualType = underlyingClient.getClass().getSimpleName();
            throw new ClassCastException(
                String.format("Cannot cast client of type %s to requested type. Client is %s",
                    actualType, isAsync ? "async" : "sync"));
        }
    }
    
}
