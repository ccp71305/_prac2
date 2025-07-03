package com.inttra.mercury.cloudsdk.messaging.config;

import com.inttra.mercury.cloudsdk.aws.config.BaseAwsConfig;
import lombok.Getter;

import java.net.URI;
import java.time.Duration;


/**
 * Configuration class for AWS messaging client that extends BaseAwsConfig.
 * This class provides configuration settings for AWS SQS (Simple Queue Service) operations,
 * including queue properties, timeout settings, and connection parameters.
 * 
 * <p>This class uses the builder pattern to create immutable instances with validated configuration values.
 * All instances should be created using the {@link #builder()} method.</p>
 *
 * <p>Default values are provided for several settings:
 * <ul>
 *   <li>Client execution timeout: 30 seconds</li>
 *   <li>Maximum messages per poll: 10</li>
 *   <li>Wait time for long polling: 20 seconds</li>
 *   <li>Visibility timeout: 30 seconds</li>
 *   <li>Maximum connections: 10</li>
 * </ul></p>
 *
 * <p>Required configuration:
 * <ul>
 *   <li>Queue URL (must not be null or empty)</li>
 * </ul></p>
 *
 * <p>Optional configuration includes:
 * <ul>
 *   <li>Maximum messages (1-10)</li>
 *   <li>Wait time seconds (0-20)</li>
 *   <li>Visibility timeout (non-negative)</li>
 *   <li>Client execution timeout (positive duration)</li>
 *   <li>Maximum connections (positive integer)</li>
 *   <li>Endpoint override (absolute URI)</li>
 *   <li>Request timeout</li>
 *   <li>API call timeout (positive duration)</li>
 *   <li>API call attempt timeout (positive duration)</li>
 *   <li>S3 bucket name for extended client</li>
 * </ul></p>
 *
 * @see BaseAwsConfig
 * @see Builder
 */
@Getter
public class AwsMessagingClientConfig extends BaseAwsConfig {
    // Default timeout for client execution (30 seconds)
    private static final Duration DEFAULT_CLIENT_EXECUTION_TIMEOUT = Duration.ofSeconds(30);
    // Default maximum number of messages per poll
    private static final int DEFAULT_MAX_MESSAGES = 10;
    // Default wait time for long polling (20 seconds)
    private static final int DEFAULT_WAIT_TIME_SECONDS = 20;
    private static final int DEFAULT_VISIBILITY_TIMEOUT = 30;
    private static final int DEFAULT_MAX_CONNECTIONS = 10;
        
    // URL of the SQS queue
    private final String queueUrl;
    // Maximum number of messages to receive per poll
    private final int maxMessages;
    // Wait time for long polling in seconds
    private final int waitTimeSeconds;
    // Visibility timeout for messages in seconds
    private final int visibilityTimeout;
    // Timeout for client execution
    private final Duration clientExecutionTimeout;
    // Maximum number of connections
    private final int maxConnections;
    // Endpoint override URI
    private final URI endpointOverride;
    // Timeout for requests
    private final Duration requestTimeout;
    // Timeout for API calls
    private final Duration apiCallTimeout;
    // Timeout for API call attempts
    private final Duration apiCallAttemptTimeout;
    // S3 bucket for extended SQS client
    private final String s3BucketName; 
    
    /**
     * Private constructor for AwsMessagingClientConfig.
     * Initializes the configuration using the provided builder.
     *
     * @param builder the builder instance containing configuration values
     */
    private AwsMessagingClientConfig(Builder builder) {
        super(builder, false); // false: use sync client by default
        this.queueUrl = builder.queueUrl;
        this.maxMessages = builder.maxMessages > 0 ? builder.maxMessages : DEFAULT_MAX_MESSAGES;
        this.waitTimeSeconds = builder.waitTimeSeconds > 0 ? builder.waitTimeSeconds : DEFAULT_WAIT_TIME_SECONDS;
        this.visibilityTimeout = builder.visibilityTimeout > 0 ? builder.visibilityTimeout : DEFAULT_VISIBILITY_TIMEOUT;
        this.clientExecutionTimeout = builder.clientExecutionTimeout != null
            ? builder.clientExecutionTimeout
            : DEFAULT_CLIENT_EXECUTION_TIMEOUT;
        this.maxConnections = builder.maxConnections;
        this.endpointOverride = builder.endpointOverride;
        this.requestTimeout = builder.requestTimeout;
        this.apiCallTimeout = builder.apiCallTimeout;
        this.apiCallAttemptTimeout = builder.apiCallAttemptTimeout;
        this.s3BucketName = builder.s3BucketName;
    }
    
    /**
     * Creates a new builder for {@link AwsMessagingClientConfig}.
     *
     * @return a new builder instance
     */
    public static Builder builder() {
        return new Builder();
    }
    
    /**
     * Builder class for AwsMessagingClientConfig.
     * Provides methods to set configuration values and build an immutable instance.
     */
    public static final class Builder extends BaseAwsConfig.BaseAwsConfigBuilder<Builder, AwsMessagingClientConfig> {
        // URL of the SQS queue
        private String queueUrl;
        // Maximum number of messages to receive per poll
        private int maxMessages;
        // Wait time for long polling in seconds
        private int waitTimeSeconds;
        // Visibility timeout for messages in seconds
        private int visibilityTimeout;
        // Timeout for client execution
        private Duration clientExecutionTimeout;
        // Maximum number of connections
        private int maxConnections;
        // Endpoint override URI
        private URI endpointOverride;
        // Timeout for requests
        private Duration requestTimeout;
        // Timeout for API calls
        private Duration apiCallTimeout;
        // Timeout for API call attempts
        private Duration apiCallAttemptTimeout;
        // S3 bucket for extended SQS client
        private String s3BucketName;

        /**
         * Sets the SQS queue URL.
         *
         * @param queueUrl the SQS queue URL
         * @return this builder
         */
        public Builder queueUrl(String queueUrl) {
            this.queueUrl = queueUrl;
            return this;
        }
        
        /**
         * Sets the maximum number of messages to retrieve in a single request.
         *
         * @param maxMessages The maximum number of messages to retrieve (must be positive)
         * @return The current Builder instance for method chaining
         */
        public Builder maxMessages(int maxMessages) {
            this.maxMessages = maxMessages;
            return this;
        }
        
        /**
         * Sets the duration (in seconds) for which the receive message call will wait for a message
         * to arrive in the queue before returning. If a message is available, the call will return
         * sooner than WaitTimeSeconds. If no messages are available and the wait time expires,
         * the call returns successfully with an empty list of messages.
         *
         * @param waitTimeSeconds The duration in seconds to wait for messages (0-20 seconds)
         * @return The builder instance for method chaining
         */
        public Builder waitTimeSeconds(int waitTimeSeconds) {
            this.waitTimeSeconds = waitTimeSeconds;
            return this;
        }
        
        /**
         * Sets the visibility timeout for messages in seconds.
         * The visibility timeout is the amount of time that a message is invisible to other consumers
         * after being retrieved by a consumer. During this time, the consumer that received the message
         * has to process and delete it. If the message is not deleted within the visibility timeout period,
         * it becomes visible to other consumers.
         *
         * @param visibilityTimeout the visibility timeout in seconds
         * @return the current Builder instance for method chaining
         */
        public Builder visibilityTimeout(int visibilityTimeout) {
            this.visibilityTimeout = visibilityTimeout;
            return this;
        }
        
        /**
         * Sets the amount of time to allow the client to complete the execution of an API call.
         * This timeout covers the entire client execution except for marshalling and unmarshalling.
         * This includes request handler execution, all HTTP requests including retries, and unmarshalling responses.
         *
         * @param timeout Duration representing the client execution timeout value
         * @return Returns the builder instance for method chaining
         * @throws IllegalArgumentException if timeout is null or negative
         */
        public Builder clientExecutionTimeout(Duration timeout) {
            this.clientExecutionTimeout = timeout;
            return this;
        }
        
        /**
         * Sets the maximum number of connections allowed in the connection pool.
         *
         * @param max The maximum number of connections to allow
         * @return The current Builder instance for method chaining
         */
        public Builder maxConnections(int max) {
            this.maxConnections = max;
            return this;
        }
        
        /**
         * Sets the endpoint override URI.
         *
         * @param endpoint the endpoint override URI
         * @return this builder instance
         */
        public Builder endpointOverride(URI endpoint) {
            this.endpointOverride = endpoint;
            return this;
        }
        
        /**
         * Sets the request timeout duration for AWS messaging operations.
         *
         * @param timeout The duration to wait before timing out a request
         * @return The builder instance for method chaining
         * @throws IllegalArgumentException if timeout is null or negative
         */
        public Builder requestTimeout(Duration timeout) {
            this.requestTimeout = timeout;
            return this;
        }
        
        /**
         * Sets the API call timeout duration for AWS messaging operations.
         *
         * @param timeout The maximum time allowed for a single API call, including all
         *                attempts (retries) for that call.
         * 
         *                The whole API call, including all retry attempts, from the
         *                time the call is made until a response is received or the
         *                timeout is reached.
         * 
         * @return The builder instance for method chaining
         * @throws IllegalArgumentException if timeout is null or negative
         */
        public Builder apiCallTimeout(Duration timeout) {
            this.apiCallTimeout = timeout;
            return this;
        }
        
        /**
         * Sets the timeout duration for individual API call attempts.
         * 
         * @param timeout The maximum time allowed for a single HTTP request/attempt
         *                within an API call..
         *                If null, no timeout will be applied.
         * @return The builder instance for method chaining.
         */
        public Builder apiCallAttemptTimeout(Duration timeout) {
            this.apiCallAttemptTimeout = timeout;
            return this;
        }
        
        /**
         * Sets the S3 bucket name for extended SQS client.
         *
         * @param s3BucketName the S3 bucket name
         * @return this builder
         */
        public Builder s3BucketName(String s3BucketName) {
            this.s3BucketName = s3BucketName;
            return this;
        }
        
        /**
         * Builds an immutable AwsMessagingClientConfig instance.
         * Validates the configuration values before creating the instance.
         *
         * @return a new AwsMessagingClientConfig instance
         * @throws IllegalArgumentException if any configuration value is invalid
         */
        @Override
        public AwsMessagingClientConfig build() {
            validateBaseConfig();
            if (queueUrl == null || queueUrl.isEmpty()) {
                throw new IllegalArgumentException("Queue URL must not be null or empty.");
            }
            if (maxMessages < 1 || maxMessages > 10) {
                throw new IllegalArgumentException("Max messages must be between 1 and 10.");
            }
            if (waitTimeSeconds < 0 || waitTimeSeconds > 20) {
                throw new IllegalArgumentException("Wait time seconds must be between 0 and 20.");
            }
            if (visibilityTimeout < 0) {
                throw new IllegalArgumentException("Visibility timeout must be non-negative.");
            }
            if (clientExecutionTimeout != null && (clientExecutionTimeout.isNegative() || clientExecutionTimeout.isZero())) {
                throw new IllegalArgumentException("Client execution timeout must be a positive duration.");
            }
            if (maxConnections <= 0) {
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
            return new AwsMessagingClientConfig(this);
        }
        
        @Override
        protected Builder builder() {
            return this;
        }
    }
}
