package com.inttra.mercury.cloudsdk.storage.config;


import com.inttra.mercury.cloudsdk.storage.config.impl.AwsCredentialsProviderWrapper;
import com.inttra.mercury.cloudsdk.storage.config.impl.AwsHttpClientWrapper;
import com.inttra.mercury.cloudsdk.storage.config.impl.AwsRegionWrapper;
import lombok.Getter;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.async.SdkAsyncHttpClient;
import software.amazon.awssdk.retries.api.RetryStrategy;

/**
 * AWS-specific implementation of cloud storage configuration.
 * Provides configuration settings for AWS storage operations including retry strategy,
 * checksum validation, and multipart upload settings.
 */

@Getter
public class AwsStorageConfig extends BaseStorageConfig <AwsCredentialsProviderWrapper,
    AwsRegionWrapper,
    AwsHttpClientWrapper> {
    
    private static final long DEFAULT_MULTIPART_UPLOAD_SIZE = 5 * 1024 * 1024; // 5MB
    
    private final RetryStrategy retryStrategy;
    private final Boolean checksumValidationEnabled;    
    private final long multipartUploadPartSize;
    
    private AwsStorageConfig(Builder builder) {
        super(builder);
        this.retryStrategy = builder.retryStrategy;
        this.checksumValidationEnabled = builder.checksumValidationEnabled;
        this.multipartUploadPartSize = builder.multipartUploadPartSize;
    }

    
    public static Builder builder() {
        return new Builder();
    }
    
    public static final class Builder extends AbstractBuilder <Builder,
                                                        AwsCredentialsProviderWrapper, 
                                                        AwsRegionWrapper,
                                                        AwsHttpClientWrapper> {
        private RetryStrategy retryStrategy;
        private Boolean checksumValidationEnabled;
        private long multipartUploadPartSize = DEFAULT_MULTIPART_UPLOAD_SIZE; // 5MB
        
        public Builder syncHttpClient(SdkHttpClient client) {
            this.httpClient = AwsHttpClientWrapper.ofSync(client);            
            return this;
        }
        
        public Builder asyncHttpClient(SdkAsyncHttpClient client) {
            this.httpClient = AwsHttpClientWrapper.ofAsync(client);
            return this;
        }
        
        public Builder retryStrategy(RetryStrategy strategy) {
            this.retryStrategy = strategy;
            return this;
        }
        
        public Builder checksumValidationEnabled(Boolean enabled) {                        
            this.checksumValidationEnabled = enabled;
            return this;
        }
        
        public Builder multipartUploadPartSize(long size) {
            AwsConfigValidator .validateMultipartUploadPartSize(size);
            this.multipartUploadPartSize = size;
            return this;
        }
        
        public AwsStorageConfig build() {
            AwsConfigValidator.validateRequiredFields(region, credentialsProvider, 
                multipartUploadPartSize);
            
            return new AwsStorageConfig(this);
        }
        
    } // end of Builder
    
    private static final class AwsConfigValidator {
        static void validateRequiredFields(AwsRegionWrapper region,
                                           AwsCredentialsProviderWrapper credentialsProvider,
                                           long multipartUploadPartSize) {
            if (region == null) {
                throw new IllegalArgumentException("Region must not be null");
            }
            if (credentialsProvider == null) {
                throw new IllegalArgumentException("CredentialsProvider must not be null");
            }
            
            validateMultipartUploadPartSize(multipartUploadPartSize);
        }
        
        static void validateMultipartUploadPartSize(long size) {
            if (size < 1) {
                throw new IllegalArgumentException("Multipart upload part size must be greater than 0");
            }
        }
    }
    
    /**
     * Gets the HTTP client for testing purposes.
     * This method specifically returns a synchronous HTTP client.
     *
     * @return the underlying {@link SdkHttpClient} if present and synchronous, null otherwise
     * @throws IllegalStateException if the configured client is asynchronous
     */
    
    public SdkHttpClient getHttpClientForTesting() {
        if (this.httpClient == null) {
            return null;
        }
        
        if (this.httpClient.isAsync()) {
            throw new IllegalStateException("Cannot get sync client: configured client is async");
        }
        
        return this.httpClient.<SdkHttpClient>getTypedClient();
        
    }
    
    /**
     * Gets the async HTTP client for testing purposes.
     * This method specifically returns an asynchronous HTTP client.
     *
     * @return the underlying {@link SdkAsyncHttpClient} if present and asynchronous, null otherwise
     * @throws IllegalStateException if the configured client is synchronous
     */
    public SdkAsyncHttpClient getAsyncHttpClientForTesting() {
        if (this.httpClient == null) {
            return null;
        }
        
        if (!this.httpClient.isAsync()) {
            throw new IllegalStateException("Cannot get async client: configured client is sync");
        }
        
        return this.httpClient.<SdkAsyncHttpClient>getTypedClient();
    }
    
    
    
}

