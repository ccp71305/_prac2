package com.inttra.mercury.cloudsdk.notification.factory;

import com.inttra.mercury.cloudsdk.notification.api.NotificationService;
import com.inttra.mercury.cloudsdk.notification.config.NotificationClientConfig;
import com.inttra.mercury.cloudsdk.notification.impl.SnsService;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.DefaultRetryStrategy;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.SnsClientBuilder;

import java.net.URI;
import java.time.Duration;

@Slf4j
public final class NotificationClientFactory {
    
    public static final Region DEFAULT_REGION = Region.US_EAST_1;
    public final static int DEFAULT_MAX_CONNECTIONS = 50;
    public final static int DEFAULT_CONNECTION_TIMEOUT_MILLIS = 5000;
    public final static int DEFAULT_SOCKET_TIMEOUT_SECONDS = 30;
    public final static int DEFAULT_CONNECTION_ACQUISITION_TIMEOUT_MILLIS = 10000;
        
    private NotificationClientFactory() {}
    
    public static NotificationService createConfiguredClient(NotificationClientConfig config) {
        validateConfig(config);
        
        SnsClientBuilder snsClientBuilder = SnsClient.builder()
            .region(config.getRegion().getRegionDelegate())
            .credentialsProvider(config.getCredentialsProvider().getCredentialProviderDelegate())
            .overrideConfiguration(createOverrideConfig(config))
            .httpClient(config.getHttpClient() !=null ? config.getHttpClient().getTypedClient()
                : createHttpClient());
        
        if (config.getEndpointOverride() != null) {
            validateEndpoint(config.getEndpointOverride());
            snsClientBuilder.endpointOverride(config.getEndpointOverride());
        }
        
        return new SnsService(snsClientBuilder.build(), config.getTopicArn());        
    }
    
    private static ClientOverrideConfiguration createOverrideConfig(NotificationClientConfig config) {
        
        ClientOverrideConfiguration.Builder overrideBuilder = ClientOverrideConfiguration.builder();
        
        if (config.getClientExecutionTimeout() != null) {
            validateDuration(config.getClientExecutionTimeout(), "Client execution timeout");
            overrideBuilder.apiCallTimeout(config.getClientExecutionTimeout());
        }
        if (config.getRequestTimeout() != null) {
            validateDuration(config.getRequestTimeout(), "Request timeout");
            overrideBuilder.apiCallAttemptTimeout(config.getRequestTimeout());
        }
        
        if(config.getRetryStrategy() == null) {
            log.warn("No retry strategy configured, using default StandardRetryStrategy");
            return ClientOverrideConfiguration.builder()
                .retryStrategy(DefaultRetryStrategy.standardStrategyBuilder().build())
                .apiCallTimeout(config.getClientExecutionTimeout())
                .build();
        }
        return ClientOverrideConfiguration.builder()
            .retryStrategy(config.getRetryStrategy())
            .build();
    }
    
    private static ApacheHttpClient createHttpClient() {
        return (ApacheHttpClient) ApacheHttpClient.builder()
            .maxConnections(DEFAULT_MAX_CONNECTIONS)
            .connectionTimeout(Duration.ofSeconds(DEFAULT_CONNECTION_TIMEOUT_MILLIS))
            .socketTimeout(Duration.ofSeconds(DEFAULT_SOCKET_TIMEOUT_SECONDS))
            .connectionAcquisitionTimeout(Duration.ofMinutes(DEFAULT_CONNECTION_ACQUISITION_TIMEOUT_MILLIS))
            .build();
    }
    
    public static NotificationService createDefaultClient(String topicArn) {
        return new SnsService(SnsClient.builder()
                .region(DEFAULT_REGION)
                .credentialsProvider(DefaultCredentialsProvider.create())
                .overrideConfiguration(createDefaultRetryConfig())
                .httpClient(createHttpClient())
                .build(), topicArn);
    }
    
    private static ClientOverrideConfiguration createDefaultRetryConfig() {
        return ClientOverrideConfiguration.builder()
            .retryStrategy(DefaultRetryStrategy.standardStrategyBuilder().build())
            .build();
    }
    
    private static SdkHttpClient getDefaultHttpClient() {
        return UrlConnectionHttpClient.create();
    }
    
    private static void validateConfig(NotificationClientConfig config) {
        if (config == null) throw new IllegalArgumentException("NotificationClientConfig must not be null");
        if (config.getRegion() == null) throw new IllegalArgumentException("Region must not be null");
        if (config.getCredentialsProvider() == null) throw new IllegalArgumentException("CredentialsProvider must not be null");
    }
    
    private static void validateDuration(Duration duration, String name) {
        if (duration == null || duration.isZero() || duration.isNegative()) {
            throw new IllegalArgumentException(name + " must be a positive duration");
        }
    }
    
    private static void validateMaxConnections(Integer maxConnections) {
        if (maxConnections == null || maxConnections <= 0) {
            throw new IllegalArgumentException("Max connections must be greater than zero");
        }
    }
    
    private static void validateEndpoint(URI endpoint) {
        if (endpoint == null || !endpoint.isAbsolute()) {
            throw new IllegalArgumentException("Endpoint override must be an absolute URI");
        }
    }    
    
}