package com.inttra.mercury.cloudsdk.storage.config;

import lombok.Value;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.api.RetryStrategy;
import software.amazon.awssdk.utils.Validate;

import java.net.URI;
import java.time.Duration;

@Value
public class StorageClientConfig {
    
    private static class Defaults {
        static final int THREAD_POOL_SIZE = 10;
        static final long MULTIPART_UPLOAD_SIZE = 5 * 1024 * 1024; // 5MB
        static final Duration EXECUTION_TIMEOUT = Duration.ofMinutes(5);
        static final boolean CHECKSUM_VALIDATION = true;
    }
    
    Region region;
    URI endpointOverride;
    AwsCredentialsProvider credentialsProvider;
    RetryStrategy retryStrategy;
    Duration clientExecutionTimeout;
    Boolean checksumValidationEnabled;
    int threadPoolSize;
    long multipartUploadPartSize;
    
    private StorageClientConfig(Builder builder) {
        validateRequiredFields(builder);
        
        this.region = builder.region;
        this.credentialsProvider = builder.credentialsProvider;
        this.endpointOverride = builder.endpointOverride;
        this.retryStrategy = builder.retryStrategy;
        
        
        this.clientExecutionTimeout = getOrDefault(
            builder.clientExecutionTimeout, Defaults.EXECUTION_TIMEOUT);
        this.checksumValidationEnabled = getOrDefault(
            builder.checksumValidationEnabled, Defaults.CHECKSUM_VALIDATION);
        this.threadPoolSize = getOrDefault(
            builder.threadPoolSize);
        this.multipartUploadPartSize = getOrDefault(
            builder.multipartUploadPartSize);
        
    }
    
    private void validateRequiredFields(Builder builder) {
        Validate.paramNotNull(builder.region, "Region");
        Validate.paramNotNull(builder.credentialsProvider, "CredentialsProvider");
    }
    
    private <T> T getOrDefault(T value, T defaultValue) {
        return value != null ? value : defaultValue;
    }
    
    private int getOrDefault(int value) {
        return value > 0 ? value : Defaults.THREAD_POOL_SIZE;
    }
    
    private long getOrDefault(long value) {
        return value > 0 ? value : Defaults.MULTIPART_UPLOAD_SIZE;
    }
    
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Builder class to construct {@link StorageClientConfig} object
     */
    public static final class Builder {
        private Region region;
        private URI endpointOverride;
        private RetryStrategy retryStrategy;
        private AwsCredentialsProvider credentialsProvider;
        private Duration clientExecutionTimeout;
        private Boolean checksumValidationEnabled;
        private int threadPoolSize;
        private long multipartUploadPartSize;

        private Builder() {
        }
        
        /**
         * Sets the AWS region (Required).
         * @param region AWS Region
         * @return Builder instance
         */
        public Builder region(Region region) {
            this.region = region;
            return this;
        }
        
        /**
         * Sets the endpoint override URI.
         * @param endpoint Custom endpoint URI
         * @return Builder instance
         */
        public Builder endpointOverride(URI endpoint) {
            this.endpointOverride = endpoint;
            return this;
        }
        
        /**
         * Sets the retry strategy for failed requests.
         * @param strategy Retry strategy
         * @return Builder instance
         */
        public Builder retryStrategy(RetryStrategy strategy) {
            this.retryStrategy = strategy;
            return this;
        }

        
        /**
         * Sets the AWS credentials provider (Required).
         * @param credentialsProvider AWS credentials provider
         * @return Builder instance
         */
        public Builder credentialsProvider(AwsCredentialsProvider credentialsProvider) {
            this.credentialsProvider = credentialsProvider;
            return this;
        }
        
        /**
         * Sets the client execution timeout.
         * @param timeout Timeout duration
         * @return Builder instance
         */
        public Builder clientExecutionTimeout(Duration timeout) {
            this.clientExecutionTimeout = timeout;
            return this;
        }
        
        /**
         * Enables or disables checksum validation.
         * @param enabled Enable/disable flag
         * @return Builder instance
         */
        public Builder checksumValidationEnabled(Boolean enabled) {
            this.checksumValidationEnabled = enabled;
            return this;
        }
        
        /**
         * Sets the thread pool size.
         * @param threadPoolSize Thread pool size (must be positive)
         * @return Builder instance
         */
        public Builder threadPoolSize(int threadPoolSize) {
            Validate.isPositive(threadPoolSize, "Thread pool size must be positive");
            this.threadPoolSize = threadPoolSize;
            return this;
        }
        
        /**
         * Sets the multipart upload part size.
         * @param partSize Part size in bytes (must be positive)
         * @return Builder instance
         */
        public Builder multipartUploadPartSize(long partSize) {
            Validate.isPositive(partSize, "Part size must be positive");
            this.multipartUploadPartSize = partSize;
            return this;
        }
        
        /**
         * Builds the StorageClientConfig instance.
         * @return New StorageClientConfig instance
         */
        public StorageClientConfig build() {
            return new StorageClientConfig(this);
        }

    }
}
