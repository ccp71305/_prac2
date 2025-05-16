package com.inttra.mercury.cloudsdk.aws.config;

import com.inttra.mercury.cloudsdk.storage.config.CloudStorageConfig;
import com.inttra.mercury.cloudsdk.storage.config.impl.AwsCredentialsProviderWrapper;
import com.inttra.mercury.cloudsdk.storage.config.impl.AwsHttpClientWrapper;
import com.inttra.mercury.cloudsdk.storage.config.impl.AwsRegionWrapper;
import lombok.Getter;
import software.amazon.awssdk.retries.DefaultRetryStrategy;
import software.amazon.awssdk.retries.api.RetryStrategy;

import java.net.URI;
import java.time.Duration;

@Getter
public abstract class BaseAwsConfig implements CloudStorageConfig<AwsCredentialsProviderWrapper, AwsRegionWrapper, AwsHttpClientWrapper> {
    public static final String CLIENT_EXECUTION_TIMEOUT_MUST_NOT_BE_NEGATIVE = "Client execution timeout must not be negative";
    public static final String THREAD_POOL_SIZE_MUST_NOT_BE_NEGATIVE = "Thread pool size must not be negative";
    private final AwsCredentialsProviderWrapper credentialsProvider; // AWS authentication
    private final AwsRegionWrapper region;                          // AWS region information
    private final AwsHttpClientWrapper httpClient;                  // HTTP client for AWS SDK
    private final URI endpointOverride;                             // Custom endpoint if needed
    private final Duration clientExecutionTimeout;                  // Operation timeout
    private final int threadPoolSize;                               // Thread pool configuration
    private final RetryStrategy retryStrategy;                      // AWS SDK retry behavior
    private final boolean useAsyncClient;
    
    private static final int DEFAULT_THREAD_POOL_SIZE = 10;
    private static final Duration DEFAULT_CLIENT_EXECUTION_TIMEOUT = Duration.ofSeconds(30);
    
       
    protected BaseAwsConfig(BaseAwsConfigBuilder<?, ?> builder, boolean useAsyncClient) {
        this.useAsyncClient = useAsyncClient;
        this.credentialsProvider = builder.credentialsProvider;
        this.region = builder.region;
        this.httpClient = builder.httpClient != null ? 
            builder.httpClient :
            (useAsyncClient ? AwsHttpClientWrapper.defaultAsyncClient() : AwsHttpClientWrapper.defaultClient());
        this.endpointOverride = builder.endpointOverride;
        this.clientExecutionTimeout = builder.clientExecutionTimeout != null ?
            builder.clientExecutionTimeout : DEFAULT_CLIENT_EXECUTION_TIMEOUT;
        this.threadPoolSize = builder.threadPoolSize > 0 ? builder.threadPoolSize : DEFAULT_THREAD_POOL_SIZE;
        this.retryStrategy = builder.retryStrategy != null ? builder.retryStrategy : DefaultRetryStrategy.standardStrategyBuilder().build();
    }
    
    public abstract static class BaseAwsConfigBuilder<B extends BaseAwsConfigBuilder<B, T>, T extends BaseAwsConfig> {
        protected boolean useAsyncClient;
        protected AwsCredentialsProviderWrapper credentialsProvider; 
        protected AwsRegionWrapper region; 
        protected AwsHttpClientWrapper httpClient; 
        protected URI endpointOverride; 
        protected Duration clientExecutionTimeout; 
        protected int threadPoolSize; 
        protected RetryStrategy retryStrategy; 
        
        @SuppressWarnings("unchecked")
        protected B builder() {
            
            return (B) this;
        }
        
        public B credentialsProvider(AwsCredentialsProviderWrapper provider) {
            this.credentialsProvider = provider;
            return builder();
        }
        
        public B region(AwsRegionWrapper region) {
            this.region = region;
            return builder();
        }
        
        public B httpClient(AwsHttpClientWrapper client) {
            this.httpClient = client;
            return builder();
        }
        
        public B endpointOverride(URI endpoint) {
            this.endpointOverride = endpoint;
            return builder();
        }
        
        public B clientExecutionTimeout(Duration timeout) {            
            this.clientExecutionTimeout = timeout;
            return builder();
        }
        
        public B threadPoolSize(int size) {            
            this.threadPoolSize = size;
            return builder();
        }
        
        public B retryStrategy(RetryStrategy strategy) {
            this.retryStrategy = strategy;
            return builder();
        }
        
        public B withAsyncClient() {
            this.useAsyncClient = true;
            return builder();
        }
        
        public B withSyncClient() {
            this.useAsyncClient = false;
            return builder();
        }
        
        protected void validateBaseConfig() {
            ConfigurationValidator.validateNotNull(region, "Region");
            ConfigurationValidator.validateNotNull(credentialsProvider, "CredentialsProvider");
            if (clientExecutionTimeout != null && clientExecutionTimeout.isNegative()) {
                throw new IllegalArgumentException(CLIENT_EXECUTION_TIMEOUT_MUST_NOT_BE_NEGATIVE);
            }
            if (threadPoolSize < 0) {
                throw new IllegalArgumentException(THREAD_POOL_SIZE_MUST_NOT_BE_NEGATIVE);
            }
            if (httpClient != null && httpClient.isAsync() != useAsyncClient) {
                throw new IllegalArgumentException("HTTP client type (sync/async) doesn't match the configured type");
            }
        }
        
        public abstract T build();
    }
    
    /**
     * Utility class for configuration validation logic.
     */
    private static class ConfigurationValidator {
        static <T> void validateNotNull(T value, String fieldName) {
            if (value == null) {
                throw new IllegalArgumentException(String.format("%s must not be null", fieldName));
            }
        }
        
        static void validateTimeout(Duration timeout) {
            if (timeout == null || timeout.isNegative()) {
                throw new IllegalArgumentException("Client execution timeout must not be null or negative");
            }
        }
        
        static void validateThreadPoolSize(int size) {
            if (size < 1) {
                throw new IllegalArgumentException("Thread pool size must be greater than 0");
            }
        }
    }
    
    protected AwsHttpClientWrapper getHttpClientWrapper() {
        return httpClient;
    }
}