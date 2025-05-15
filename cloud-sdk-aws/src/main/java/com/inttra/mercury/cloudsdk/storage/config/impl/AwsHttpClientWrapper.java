package com.inttra.mercury.cloudsdk.storage.config.impl;

import com.inttra.mercury.cloudsdk.storage.config.CloudHttpClient;
import lombok.Getter;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.async.SdkAsyncHttpClient;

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
