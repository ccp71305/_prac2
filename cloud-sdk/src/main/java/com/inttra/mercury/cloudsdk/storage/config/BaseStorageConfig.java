package com.inttra.mercury.cloudsdk.storage.config;


import com.inttra.mercury.cloudsdk.storage.api.config.CloudHttpClient;
import com.inttra.mercury.cloudsdk.storage.api.config.CloudStorageConfig;
import com.inttra.mercury.cloudsdk.storage.api.config.CredentialsProvider;
import com.inttra.mercury.cloudsdk.storage.api.config.RegionIdentifier;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import java.net.URI;
import java.time.Duration;

/**
 * Base abstract class with common configuration elements for cloud storage configurations.
 */
@Getter
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class BaseStorageConfig<C extends CredentialsProvider, R extends RegionIdentifier,
    H extends CloudHttpClient>
    implements CloudStorageConfig<C, R, H> {
    
    private static final int DEFAULT_THREAD_POOL_SIZE = 10;
    
    protected final URI endpointOverride;
    protected final Duration clientExecutionTimeout;
    protected final int threadPoolSize;
    protected final R region;
    protected final C credentialsProvider;
    protected final H httpClient;
    
    
    protected BaseStorageConfig(AbstractBuilder<?, C, R, H> builder) {
        this.endpointOverride = builder.endpointOverride;
        this.clientExecutionTimeout = builder.clientExecutionTimeout;
        this.threadPoolSize = builder.threadPoolSize;
        this.region = ConfigurationValidator.validateNotNull(builder.region, "Region");
        this.credentialsProvider = ConfigurationValidator.validateNotNull(builder.credentialsProvider, "CredentialsProvider");
        this.httpClient = builder.httpClient;
        
    }
    
    protected abstract static class AbstractBuilder<B extends AbstractBuilder<B, C, R, H>,
        C extends CredentialsProvider, R extends RegionIdentifier, H> {
        
        protected URI endpointOverride;
        protected Duration clientExecutionTimeout;
        protected int threadPoolSize = DEFAULT_THREAD_POOL_SIZE;
        protected R region;
        protected C credentialsProvider;
        protected H httpClient;
        
        
        @SuppressWarnings("unchecked")
        public B endpointOverride(URI endpoint) {
            this.endpointOverride = endpoint;
            return (B) this;
        }
        
        @SuppressWarnings("unchecked")
        public B clientExecutionTimeout(Duration timeout) {
            ConfigurationValidator.validateTimeout(timeout);            
            this.clientExecutionTimeout = timeout;
            return (B) this;
        }
        
        @SuppressWarnings("unchecked")
        public B threadPoolSize(int size) {
            ConfigurationValidator.validateThreadPoolSize(size);
            this.threadPoolSize = size;
            return (B) this;
        }
        
        @SuppressWarnings("unchecked")
        public B region(R region) {
            this.region = ConfigurationValidator.validateNotNull(region, "Region");
            return (B) this;
        }
        
        @SuppressWarnings("unchecked")
        public B credentialsProvider(C credentialsProvider) {
            this.credentialsProvider = ConfigurationValidator.validateNotNull(credentialsProvider, "CredentialsProvider");
            return (B) this;
        }
        
        @SuppressWarnings("unchecked")        
        public B httpClient(H httpClient) {
            this.httpClient = httpClient;
            return (B) this;
        }
        
    }
    
    /**
     * Utility class for configuration validation logic.
     */
    private static class ConfigurationValidator {
        static <T> T validateNotNull(T value, String fieldName) {
            if (value == null) {
                throw new IllegalArgumentException(String.format("%s must not be null", fieldName));
            }
            return value;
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
    
    
    private static <R extends RegionIdentifier> R validateNotNull(R region) {
        if (region == null) throw new IllegalArgumentException("Region must not be null");
        return region;
    }
    
    private static <C extends CredentialsProvider> C validateNotNull(C credentialsProvider) {
        if (credentialsProvider == null) throw new IllegalArgumentException("CredentialsProvider must not be null");
        return credentialsProvider;
    }
}

