package com.inttra.mercury.cloudsdk.paramstore.config;

import com.inttra.mercury.cloudsdk.aws.config.BaseAwsConfig;
import com.inttra.mercury.cloudsdk.paramstore.api.CloudParameterStore;
import lombok.Getter;

import java.time.Duration;
import java.util.Optional;

/**
 * Configuration class for AWS Parameter Store.
 * Extends {@link BaseAwsConfig} to provide additional configuration options
 * specific to AWS Systems Manager Parameter Store.
 */
@Getter
public class AwsParameterStoreConfig extends BaseAwsConfig {
    
    /**
     * Default timeout duration for client execution.
     */
    private static final Duration DEFAULT_CLIENT_EXECUTION_TIMEOUT = Duration.ofSeconds(10);
    
    /**
     * Error message for invalid client execution timeout values.
     */
    public static final String CLIENT_EXECUTION_TIMEOUT_MUST_BE_A_POSITIVE_DURATION = "Client execution timeout must be a positive duration.";
    
    /**
     * The timeout duration for client execution.
     */
    private final Duration clientExecutionTimeout;
    
    /**
     * Private constructor for initializing the configuration with the builder.
     *
     * @param builder The {@link Builder} instance used to configure the object.
     */
    private AwsParameterStoreConfig(Builder builder) {
        super(builder, false); // false: use sync client for SSM
        this.clientExecutionTimeout = builder.clientExecutionTimeout != null
            ? builder.clientExecutionTimeout
            : DEFAULT_CLIENT_EXECUTION_TIMEOUT;
    }
    
    /**
     * Creates a new builder instance for constructing {@link AwsParameterStoreConfig}.
     *
     * @return A new {@link Builder} instance.
     */
    public static Builder builder() {
        return new Builder();
    }
    
    /**
     * Builder class for constructing {@link AwsParameterStoreConfig} instances.
     * Extends {@link BaseAwsConfigBuilder} to inherit base configuration options.
     */
    public static final class Builder extends BaseAwsConfigBuilder<Builder, AwsParameterStoreConfig> {
        private Duration clientExecutionTimeout;
        
        public Builder clientExecutionTimeout(Duration timeout) {
            this.clientExecutionTimeout = timeout;
            return this;
        }
        
        /**
         * Builds and validates the {@link AwsParameterStoreConfig} instance.
         *
         * @return A new {@link AwsParameterStoreConfig} instance.
         */
        @Override
        public AwsParameterStoreConfig build() {
            validateBaseConfig();
            // validate only when explicitly set
            if (clientExecutionTimeout != null) {
                validateClientExecutionTimeout();
            }
            return new AwsParameterStoreConfig(this);
        }
        
        /**
         * Returns the current builder instance.
         *
         * @return The current {@link Builder} instance.
         */
        @Override
        protected Builder builder() {
            return this;
        }
        
        /**
         * Validates the client execution timeout to ensure it is positive.
         *
         * @throws IllegalArgumentException if the timeout is null, negative, or zero.
         */
        private void validateClientExecutionTimeout() {
            if (clientExecutionTimeout == null || clientExecutionTimeout.isNegative() || clientExecutionTimeout.isZero()) {
                throw new IllegalArgumentException(CLIENT_EXECUTION_TIMEOUT_MUST_BE_A_POSITIVE_DURATION);
            }
        }
    }
}