package com.inttra.mercury.cloudsdk.storage.config;


import com.inttra.mercury.cloudsdk.storage.impl.config.AwsCredentialsProviderWrapper;
import com.inttra.mercury.cloudsdk.storage.impl.config.AwsHttpClientWrapper;
import com.inttra.mercury.cloudsdk.storage.impl.config.AwsRegionWrapper;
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
    
}

