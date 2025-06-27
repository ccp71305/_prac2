package com.inttra.mercury.cloudsdk.notification.config;

import com.inttra.mercury.cloudsdk.aws.config.BaseAwsConfig;
import lombok.Getter;

import java.net.URI;
import java.time.Duration;

/**
 * Configuration class for AWS notification client settings, extending base AWS configuration.
 * This class uses the Builder pattern to create immutable configuration instances.
 *
 * <p>The configuration includes settings for:
 * <ul>
 *   <li>Client execution timeout (defaults to 10 seconds)</li>
 *   <li>Maximum connections</li>
 *   <li>Endpoint override</li>
 *   <li>Request timeout</li>
 *   <li>API call timeout</li>
 *   <li>API call attempt timeout</li>
 *   <li>SNS Topic ARN</li>
 * </ul>
 *
 * <p>Example usage:
 * <pre>
 * NotificationClientConfig config = NotificationClientConfig.builder()
 *     .clientExecutionTimeout(Duration.ofSeconds(15))
 *     .maxConnections(50)
 *     .build();
 * </pre>
 *
 * @see BaseAwsConfig
 * @see Duration
 * @see URI
 */
@Getter
public class NotificationClientConfig extends BaseAwsConfig {
    private static final Duration DEFAULT_CLIENT_EXECUTION_TIMEOUT = Duration.ofSeconds(10);
    
    private final Duration clientExecutionTimeout;
    private final Integer maxConnections;
    private final URI endpointOverride;
    private final Duration requestTimeout;
    private final Duration apiCallTimeout;
    private final Duration apiCallAttemptTimeout;
    private final String topicArn;
    
    private NotificationClientConfig(Builder builder) {
        super(builder, false); // false: use sync client by default
        this.clientExecutionTimeout = builder.clientExecutionTimeout != null
            ? builder.clientExecutionTimeout
            : DEFAULT_CLIENT_EXECUTION_TIMEOUT;
        this.maxConnections = builder.maxConnections;
        this.endpointOverride = builder.endpointOverride;
        this.requestTimeout = builder.requestTimeout;
        this.apiCallTimeout = builder.apiCallTimeout;
        this.apiCallAttemptTimeout = builder.apiCallAttemptTimeout;
        this.topicArn = builder.topicArn;
    }
    
    public static Builder builder() {
        return new Builder();
    }
    
    public static final class Builder extends BaseAwsConfigBuilder<Builder, NotificationClientConfig> {
        private Duration clientExecutionTimeout;
        private Integer maxConnections;
        private URI endpointOverride;
        private Duration requestTimeout;
        private Duration apiCallTimeout;
        private Duration apiCallAttemptTimeout;
        private String topicArn;
        
        public Builder clientExecutionTimeout(Duration timeout) {
            this.clientExecutionTimeout = timeout;
            return this;
        }
        
        public Builder maxConnections(Integer max) {
            this.maxConnections = max;
            return this;
        }
        
        public Builder endpointOverride(URI endpoint) {
            this.endpointOverride = endpoint;
            return this;
        }
        
        public Builder requestTimeout(Duration timeout) {
            this.requestTimeout = timeout;
            return this;
        }
        
        public Builder apiCallTimeout(Duration timeout) {
            this.apiCallTimeout = timeout;
            return this;
        }
        
        public Builder apiCallAttemptTimeout(Duration timeout) {
            this.apiCallAttemptTimeout = timeout;
            return this;
        }
        
        public Builder setTopicArn(String topicArn) {
            this.topicArn = topicArn;
            return this;
        }
        
        @Override
        public NotificationClientConfig build() {
            validateBaseConfig();
            if (clientExecutionTimeout != null && (clientExecutionTimeout.isNegative() || clientExecutionTimeout.isZero())) {
                throw new IllegalArgumentException("Client execution timeout must be a positive duration.");
            }
            if (maxConnections != null && maxConnections <= 0) {
                throw new IllegalArgumentException("Max connections must be greater than zero if provided.");
            }
            if (endpointOverride != null && !endpointOverride.isAbsolute()) {
                throw new IllegalArgumentException("Endpoint override must be an absolute URI if provided.");
            }
            if (apiCallTimeout != null && (apiCallTimeout.isNegative() || apiCallTimeout.isZero())) {
                throw new IllegalArgumentException("API call timeout must be a positive duration.");
            }
            if (apiCallAttemptTimeout != null && (apiCallAttemptTimeout.isNegative() || apiCallAttemptTimeout.isZero())) {
                throw new IllegalArgumentException("API call attempt timeout must be a positive duration.");
            }
            return new NotificationClientConfig(this);
        }
        
        @Override
        protected Builder builder() {
            return this;
        }
    }
}