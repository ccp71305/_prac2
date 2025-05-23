package com.inttra.mercury.cloudsdk.paramstore.config;

import com.inttra.mercury.cloudsdk.aws.config.BaseAwsConfig;
import lombok.Getter;

import java.time.Duration;

@Getter
public class AwsParameterStoreConfig extends BaseAwsConfig {
    
    private final Duration clientExecutionTimeout;
    
    private AwsParameterStoreConfig(Builder builder) {
        super(builder, false); // false: use sync client for SSM
        this.clientExecutionTimeout = builder.clientExecutionTimeout;
    }
    
    public static Builder builder() {
        return new Builder();
    }
    
    public static final class Builder extends BaseAwsConfigBuilder<Builder, AwsParameterStoreConfig> {
        private Duration clientExecutionTimeout;
        
        public Builder clientExecutionTimeout(Duration timeout) {
            this.clientExecutionTimeout = timeout;
            return this;
        }
        
        @Override
        public AwsParameterStoreConfig build() {
            validateBaseConfig();
            validateClientExecutionTimeout();
            return new AwsParameterStoreConfig(this);
        }
        
        @Override
        protected Builder builder() {
            return this;
        }
        
        private void validateClientExecutionTimeout() {
            if (clientExecutionTimeout == null || clientExecutionTimeout.isNegative() || clientExecutionTimeout.isZero()) {
                throw new IllegalArgumentException("Client execution timeout must be a positive duration.");
            }
        }
    }
}