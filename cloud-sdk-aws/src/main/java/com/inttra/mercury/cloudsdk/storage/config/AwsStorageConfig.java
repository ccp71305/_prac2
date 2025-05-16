package com.inttra.mercury.cloudsdk.storage.config;

import com.inttra.mercury.cloudsdk.aws.config.BaseAwsConfig;
import com.inttra.mercury.cloudsdk.storage.config.impl.AwsHttpClientWrapper;

import lombok.Getter;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.async.SdkAsyncHttpClient;

/**
 * AWS-specific implementation of cloud storage configuration.
 * Provides configuration settings for AWS storage operations including retry strategy,
 * checksum validation, and multipart upload settings.
 */

@Getter
public class AwsStorageConfig extends BaseAwsConfig {
    
    private static final long DEFAULT_MULTIPART_UPLOAD_SIZE = 5 * 1024 * 1024; // 5MB
    public static final String MULTIPART_UPLOAD_PART_SIZE_MUST_BE_GREATER_THAN_0 = "Multipart upload part size must be greater than 0";
    
    private final Boolean checksumValidationEnabled;    
    private final long multipartUploadPartSize;
    
    
    private AwsStorageConfig(Builder builder) {
        super(builder, builder.getUseAsyncClient()); 
        this.checksumValidationEnabled = builder.checksumValidationEnabled;
        this.multipartUploadPartSize = builder.multipartUploadPartSize;
    }

    
    public static Builder builder() {
        return new Builder();
    }
    
    public static final class Builder extends BaseAwsConfigBuilder <Builder, AwsStorageConfig> {
        private Boolean checksumValidationEnabled;
        private long multipartUploadPartSize = DEFAULT_MULTIPART_UPLOAD_SIZE; // 5MB
        
        public Builder checksumValidationEnabled(Boolean enabled) {
            this.checksumValidationEnabled = enabled;
            return this;
        }
        
        public Builder multipartUploadPartSize(long size) {
            validateMultipartUploadPartSize(size);            
            this.multipartUploadPartSize = size;
            return this;
        }
        
        @Override
        public AwsStorageConfig build() {
            validateBaseConfig();
            validateMultipartUploadPartSize(multipartUploadPartSize);
            return new AwsStorageConfig(this);
        }
        
        @Override
        protected Builder builder() {
            return this;
        }
        
        
        private void validateMultipartUploadPartSize(long size) {
            if (size < 1) {
                throw new IllegalArgumentException(MULTIPART_UPLOAD_PART_SIZE_MUST_BE_GREATER_THAN_0);
            }
        }
        
        protected boolean getUseAsyncClient() {
            return this.useAsyncClient;
        }
        
    } // end of Builder
    
    /**
     * Gets the HTTP client for testing purposes.
     * This method specifically returns a synchronous HTTP client.
     *
     * @return the underlying {@link SdkHttpClient} if present and synchronous, null otherwise
     * @throws IllegalStateException if the configured client is asynchronous
     */
    
    public SdkHttpClient getHttpClientForTesting() {
        AwsHttpClientWrapper clientWrapper = getHttpClientWrapper();
        if (clientWrapper == null) {
            return null;
        }
        if (clientWrapper.isAsync()) {
            throw new IllegalStateException("Cannot get sync client: configured client is async");
        }
        return clientWrapper.<SdkHttpClient>getTypedClient();
        
    }
    
    /**
     * Gets the async HTTP client for testing purposes.
     * This method specifically returns an asynchronous HTTP client.
     *
     * @return the underlying {@link SdkAsyncHttpClient} if present and asynchronous, null otherwise
     * @throws IllegalStateException if the configured client is synchronous
     */
    public SdkAsyncHttpClient getAsyncHttpClientForTesting() {
        AwsHttpClientWrapper clientWrapper = getHttpClientWrapper();
        if (clientWrapper == null) {
            return null;
        }
        if (!clientWrapper.isAsync()) {
            throw new IllegalStateException("Cannot get async client: configured client is sync");
        }
        return clientWrapper.<SdkAsyncHttpClient>getTypedClient();
    }
    
    // Add this public method
    public AwsHttpClientWrapper getHttpClient() {
        return getHttpClientWrapper();
    }
    
    
    
}

