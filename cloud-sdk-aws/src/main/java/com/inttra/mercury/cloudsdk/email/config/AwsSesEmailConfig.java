package com.inttra.mercury.cloudsdk.email.config;

import com.inttra.mercury.cloudsdk.aws.config.BaseAwsConfig;
import lombok.Getter;
import software.amazon.awssdk.services.sesv2.model.MessageTag;

import java.net.URI;
import java.time.Duration;
import java.util.List;

/**
 * Configuration class for AWS SES (Simple Email Service).
 * Extends {@link BaseAwsConfig} to inherit common AWS configuration options.
 *
 * <p>This class provides additional configuration specific to AWS SES, such as
 * client execution timeout, configuration set name, default tags, and other
 * optional attributes. It uses a builder pattern for constructing instances
 * with validated attributes.</p>
 *
 * <p>Key features:</p>
 * <ul>
 *   <li>Default timeout duration for SES client execution.</li>
 *   <li>Validation for optional attributes like configuration set name, sending rate limit, etc.</li>
 *   <li>Support for endpoint override and suppression list override.</li>
 * </ul>
 *
 * <p>Usage:</p>
 * <pre>
 * AwsSesEmailConfig config = AwsSesEmailConfig.builder()
 *     .region(AwsRegionWrapper.of(Region.US_EAST_1.id()))
 *     .credentialsProvider(AwsCredentialsProviderWrapper.of(DefaultCredentialsProvider.create()))
 *     .clientExecutionTimeout(Duration.ofSeconds(10))
 *     .build();
 * </pre>
 */
@Getter
public class AwsSesEmailConfig extends BaseAwsConfig {
    
    /**
     * Default timeout duration for SES client execution.
     */
    private static final Duration DEFAULT_CLIENT_EXECUTION_TIMEOUT = Duration.ofSeconds(10);
    
    /**
     * Error message for invalid client execution timeout values.
     */
    public static final String CLIENT_EXECUTION_TIMEOUT_MUST_BE_A_POSITIVE_DURATION = "Client execution timeout must be a positive duration.";
    
    /**
     * The timeout duration for SES client execution.
     */
    private final Duration clientExecutionTimeout;
    
    /**
     * The name of the configuration set to use for SES.
     */
    private final String configurationSetName;
    
    /**
     * Default tags to apply to outgoing SES messages.
     */
    private final List<MessageTag> defaultTags;
    
    /**
     * Email address for feedback forwarding.
     */
    private final String feedbackForwardingEmailAddress;
    
    /**
     * The sending rate limit for SES, in messages per second.
     */
    private final Double sendingRateLimit;
    
    /**
     * Maximum number of connections to the SES service.
     */
    private final Integer maxConnections;
    
    /**
     * Custom endpoint URI for SES service.
     */
    private final URI endpointOverride;
    
    /**
     * Timeout duration for SES requests.
     */
    private final Duration requestTimeout;
    
    /**
     * List of email addresses to override the suppression list.
     */
    private final List<String> suppressionListOverride;
    
    /**
     * Flag indicating whether TLS is enabled for SES connections.
     */
    private final boolean enableTls;
    
    /**
     * Flag indicating whether audit logging is enabled.
     */
    private final boolean auditLoggingEnabled;
    
    /**
     * Private constructor for initializing the configuration with the builder.
     *
     * @param builder The {@link Builder} instance used to configure the object.
     */
    private AwsSesEmailConfig(Builder builder) {
        super(builder, false); // false: use sync client for SES
        this.clientExecutionTimeout = builder.clientExecutionTimeout != null
            ? builder.clientExecutionTimeout
            : DEFAULT_CLIENT_EXECUTION_TIMEOUT;
        this.configurationSetName = builder.configurationSetName;
        this.defaultTags = builder.defaultTags;
        this.feedbackForwardingEmailAddress = builder.feedbackForwardingEmailAddress;
        this.sendingRateLimit = builder.sendingRateLimit;
        this.maxConnections = builder.maxConnections;
        this.endpointOverride = builder.endpointOverride;
        this.requestTimeout = builder.requestTimeout;
        this.suppressionListOverride = builder.suppressionListOverride;
        this.enableTls = builder.enableTls;
        this.auditLoggingEnabled = builder.auditLoggingEnabled;
    }
    
    /**
     * Creates a new builder instance for constructing {@link AwsSesEmailConfig}.
     *
     * @return A new {@link Builder} instance.
     */
    public static Builder builder() {
        return new Builder();
    }
    
    /**
     * Builder class for constructing {@link AwsSesEmailConfig} instances.
     * Extends {@link BaseAwsConfigBuilder} to inherit base configuration options.
     */
    public static final class Builder extends BaseAwsConfigBuilder<Builder, AwsSesEmailConfig> {
        private Duration clientExecutionTimeout;
        private String configurationSetName;
        private List<MessageTag> defaultTags;
        private String feedbackForwardingEmailAddress;
        private Double sendingRateLimit;
        private Integer maxConnections;
        private URI endpointOverride;
        private Duration requestTimeout;
        private List<String> suppressionListOverride;
        private boolean enableTls;
        private boolean auditLoggingEnabled;
        
        /**
         * Sets the client execution timeout for SES.
         *
         * @param timeout The timeout duration.
         * @return The builder instance.
         */
        public Builder clientExecutionTimeout(Duration timeout) {
            this.clientExecutionTimeout = timeout;
            return this;
        }
        
        /**
         * Sets the configuration set name for SES.
         *
         * @param name The configuration set name.
         * @return The builder instance.
         */
        public Builder configurationSetName(String name) {
            this.configurationSetName = name;
            return this;
        }
        
        /**
         * Sets the default tags for outgoing SES messages.
         *
         * @param tags The list of tags.
         * @return The builder instance.
         */
        public Builder defaultTags(List<MessageTag> tags) {
            this.defaultTags = tags;
            return this;
        }
        
        /**
         * Sets the feedback forwarding email address.
         *
         * @param address The email address.
         * @return The builder instance.
         */
        public Builder feedbackForwardingEmailAddress(String address) {
            this.feedbackForwardingEmailAddress = address;
            return this;
        }
        
        /**
         * Sets the sending rate limit for SES.
         *
         * @param rate The rate limit in messages per second.
         * @return The builder instance.
         */
        public Builder sendingRateLimit(Double rate) {
            this.sendingRateLimit = rate;
            return this;
        }
        
        /**
         * Sets the maximum number of connections to SES.
         *
         * @param max The maximum number of connections.
         * @return The builder instance.
         */
        public Builder maxConnections(Integer max) {
            this.maxConnections = max;
            return this;
        }
        
        /**
         * Sets a custom endpoint URI for SES.
         *
         * @param endpoint The endpoint URI.
         * @return The builder instance.
         */
        public Builder endpointOverride(URI endpoint) {
            this.endpointOverride = endpoint;
            return this;
        }
        
        /**
         * Sets the request timeout for SES.
         *
         * @param timeout The timeout duration.
         * @return The builder instance.
         */
        public Builder requestTimeout(Duration timeout) {
            this.requestTimeout = timeout;
            return this;
        }
        
        /**
         * Sets the suppression list override for SES.
         *
         * @param list The list of email addresses.
         * @return The builder instance.
         */
        public Builder suppressionListOverride(List<String> list) {
            this.suppressionListOverride = list;
            return this;
        }
        
        /**
         * Enables or disables TLS for SES connections.
         *
         * @param enable True to enable TLS, false to disable.
         * @return The builder instance.
         */
        public Builder enableTls(boolean enable) {
            this.enableTls = enable;
            return this;
        }
        
        /**
         * Enables or disables audit logging.
         *
         * @param enable True to enable audit logging, false to disable.
         * @return The builder instance.
         */
        public Builder auditLoggingEnabled(boolean enable) {
            this.auditLoggingEnabled = enable;
            return this;
        }
        
        /**
         * Builds the {@link AwsSesEmailConfig} instance with validated attributes.
         *
         * @return The constructed {@link AwsSesEmailConfig} instance.
         */
        @Override
        public AwsSesEmailConfig build() {
            validateBaseConfig();
            if (clientExecutionTimeout != null) {
                validateClientExecutionTimeout();
            }
            validateConfigurationSetName();
            validateSendingRateLimit();
            validateMaxConnections();
            validateEndpointOverride();
            return new AwsSesEmailConfig(this);
        }
        
        @Override
        protected Builder builder() {
            return this;
        }
        
        /**
         * Validates the client execution timeout.
         *
         * @throws IllegalArgumentException If the timeout is null, zero, or negative.
         */
        private void validateClientExecutionTimeout() {
            if (clientExecutionTimeout == null || clientExecutionTimeout.isNegative() || clientExecutionTimeout.isZero()) {
                throw new IllegalArgumentException(CLIENT_EXECUTION_TIMEOUT_MUST_BE_A_POSITIVE_DURATION);
            }
        }
        
        // optional attribute validations only if provided 
        
        /**
         * Validates the configuration set name if provided.
         *
         * @throws IllegalArgumentException If the name is empty.
         */
        private void validateConfigurationSetName() {
            if (configurationSetName != null && configurationSetName.isEmpty()) {
                throw new IllegalArgumentException("Configuration set name must not be empty if provided.");
            }
        }
        
        /**
         * Validates the sending rate limit if provided.
         *
         * @throws IllegalArgumentException If the rate limit is less than or equal to zero.
         */
        private void validateSendingRateLimit() {
            if (sendingRateLimit != null && sendingRateLimit <= 0) {
                throw new IllegalArgumentException("Sending rate limit must be greater than zero if provided.");
            }
        }
        
        /**
         * Validates the maximum number of connections if provided.
         *
         * @throws IllegalArgumentException If the number of connections is less than or equal to zero.
         */
        private void validateMaxConnections() {
            if (maxConnections != null && maxConnections <= 0) {
                throw new IllegalArgumentException("Max connections must be greater than zero if provided.");
            }
        }
        
        /**
         * Validates the endpoint override URI if provided.
         *
         * @throws IllegalArgumentException If the URI is not absolute.
         */
        private void validateEndpointOverride() {
            if (endpointOverride != null && !endpointOverride.isAbsolute()) {
                throw new IllegalArgumentException("Endpoint override must be an absolute URI if provided.");
            }
        }
    }
}
