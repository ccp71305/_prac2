package com.inttra.mercury.cloudsdk.storage.config;

import lombok.Data;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.api.RetryStrategy;
import software.amazon.awssdk.utils.Validate;

import java.net.URI;
import java.time.Duration;

@Data
public class StorageClientConfig {
    private final Region region ;  
    private final URI endpointOverride;
    private final AwsCredentialsProvider credentialsProvider = null;
    private final Duration clientExecutionTimeout = null;
    private final Boolean checksumValidationEnabled = null;
    private final RetryStrategy retryStrategy;
    
    // TODO : bake in the Retry strategy in the configuration so that it is used during client creation
    
    // Builder pattern implementation...

    private StorageClientConfig(StorageClientConfig.Builder builder) {
        this.region = Validate.paramNotNull(builder.region, "Region");
        this.endpointOverride = builder.endpointOverride;  
        this.retryStrategy = builder.retryStrategy;
        // TODO add other attributes
        
    }

    public static StorageClientConfig.Builder builder() {
        return new StorageClientConfig.Builder();
    }

    /**
     * Builder class to construct {@link StorageClientConfig} object
     */
    public static final class Builder {
        private Region region;
        private URI endpointOverride;
        private RetryStrategy retryStrategy;

        private Builder() {
        }

        /**
         * The default region to use when working with the methods in {@link StorageClientConfig} class.
         *
         * There can be methods in {@link StorageClientConfig} that don't need the region info.
         * In that case, this option will be ignored when using those methods.
         *
         * @return This object for method chaining
         */
        public StorageClientConfig.Builder region(Region region) {
            this.region = region;
            return this;
        }

        /**
         * The default endpoint to use when working with the methods in {@link StorageClientConfig} class.
         *
         * There can be methods in {@link StorageClientConfig} that don't need the endpoint info.
         * In that case, this option will be ignored when using those methods.
         *
         * @return This object for method chaining
         */
        public StorageClientConfig.Builder endpoint(URI endpoint) {
            this.endpointOverride = endpoint;
            return this;
        }

        public StorageClientConfig.Builder retryStrategy(RetryStrategy strategy) {
            this.retryStrategy = strategy;
            return this;
        }


        /**
         * Construct a {@link StorageClientConfig} object.
         */
        public StorageClientConfig build() {
            return new StorageClientConfig(this);
        }
    }
}
