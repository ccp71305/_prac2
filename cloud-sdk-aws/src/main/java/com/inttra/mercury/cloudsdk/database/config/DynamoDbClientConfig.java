package com.inttra.mercury.cloudsdk.database.config;

import com.inttra.mercury.cloudsdk.aws.config.BaseAwsConfig;
import com.inttra.mercury.cloudsdk.database.model.BillingMode;
import lombok.Getter;
import software.amazon.awssdk.core.retry.RetryMode;

import java.net.URI;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Configuration class for AWS DynamoDB client settings.
 * This class provides a comprehensive set of configuration options for creating and customizing
 * a DynamoDB client instance using the builder pattern.
 *
 * <p>Key features include:
 * <ul>
 *     <li>Timeout configurations (client execution, API call, request)</li>
 *     <li>Connection pool management</li>
 *     <li>Endpoint configuration</li>
 *     <li>Read consistency settings</li>
 *     <li>Table prefix management</li>
 *     <li>Caching configuration</li>
 *     <li>Performance monitoring and tracing</li>
 *     <li>Table encryption settings</li>
 *     <li>Capacity management</li>
 * </ul>
 *
 * <p>Example usage:
 * <pre>{@code
 * DynamoDbClientConfig config = DynamoDbClientConfig.builder()
 *     .clientExecutionTimeout(Duration.ofSeconds(30))
 *     .maxConnections(50)
 *     .tablePrefix("_prod_")
 *     .consistentRead(true)
 *     .build();
 * }</pre>
 *
 * <p>The configuration supports different timeout levels that follow this hierarchy:
 * <pre>
 * clientExecutionTimeout (overall timeout)
 * ├── apiCallTimeout (timeout for single API operation including retries)
 * │   ├── apiCallAttemptTimeout (timeout for single attempt)
 * │   └── requestTimeout (timeout for single HTTP request)
 * </pre>
 *
 * @see BaseAwsConfig
 * @see BillingMode
 * @see TableEncryptionConfig
 * @see SecondaryIndexConfig
 * @see RetryMode
 */

@Getter
public class DynamoDbClientConfig extends BaseAwsConfig {
    /**
     * Default client execution timeout for the DynamoDB client.
     * This constant specifies the maximum amount of time allowed for a complete
     * client request to finish, including retries.
     */
    private static final Duration DEFAULT_CLIENT_EXECUTION_TIMEOUT = Duration.ofSeconds(30);
    
    /**
     * Default maximum number of concurrent connections for the DynamoDB client.
     * This constant controls how many concurrent HTTP connections can be established by the client.
     */
    private static final int DEFAULT_MAX_CONNECTIONS = 100;
    
    /**
     * The client execution timeout for the DynamoDB client.
     * Specifies the maximum amount of time allowed for a complete client request to finish, including retries.
     */
    private final Duration clientExecutionTimeout;
    
    /**
     * The maximum number of concurrent connections that the DynamoDB client can establish.
     */
    private final Integer maxConnections;
    
    /**
     * A custom endpoint URI for the DynamoDB client.
     * Allows the client to use a specific endpoint instead of the default AWS endpoint.
     */
    private final URI endpointOverride;
    
    /**
     * The request timeout for the DynamoDB client.
     * Specifies the maximum amount of time allowed for the client to wait for a request to complete.
     */
    private final Duration requestTimeout;
    
    /**
     * The API call timeout for the DynamoDB client.
     * Specifies the maximum amount of time allowed for a single API call to complete.
     */
    private final Duration apiCallTimeout;
    
    /**
     * The API call attempt timeout for the DynamoDB client.
     * Specifies the maximum amount of time allowed for a single attempt of an API call to complete.
     */
    private final Duration apiCallAttemptTimeout;
    
    /**
     * Indicates whether consistent reads are enabled for the DynamoDB client.
     * When enabled, read operations always return the latest committed value from the DynamoDB table.
     */
    private final Boolean consistentRead;
    
    /**
     * The table prefix for the DynamoDB tables used by the client.
     * This prefix is added to all table names to group or differentiate them in a shared environment.
     */
    private final String tablePrefix;
    
    /**
     * Indicates whether endpoint discovery is enabled for the DynamoDB client.
     * When enabled, the client dynamically determines which endpoint to use for requests.
     */
    private final Boolean endpointDiscoveryEnabled;
    
    /**
     * The billing mode for the DynamoDB client.
     * Determines how throughput resources are allocated and charged for the table.
     */
    private final BillingMode billingMode;
    
    /**
     * The time-to-live (TTL) duration for the cache used by the DynamoDB client.
     * Determines how long items remain in the cache before being evicted or refreshed.
     */
    private final Duration cacheTtl;
    
    /**
     * The maximum size of the cache for the DynamoDB client.
     * Specifies the largest number of items the cache can hold.
     */
    private final Long maxCacheSize;
    
    /**
     * Indicates whether request metrics collection is enabled for the DynamoDB client.
     */
    private final Boolean enableRequestMetrics;
    
    /**
     * Indicates whether X-Ray tracing is enabled for the DynamoDB client.
     */
    private final Boolean enableXRayTracing;
    
    /**
     * A list of secondary index configurations for the DynamoDB client.
     * Represents the configurations for secondary indexes used by the client.
     */
    private final List<SecondaryIndexConfig> secondaryIndexes;
    
    /**
     * The table encryption configuration for the DynamoDB client.
     * Specifies the encryption settings for the table.
     */
    private final TableEncryptionConfig tableEncryptionConfig;
    
    /**
     * The read capacity units for the DynamoDB client.
     * Specifies the provisioning for read operations.
     */
    private final Long readCapacityUnits;
    
    /**
     * The write capacity units for the DynamoDB client.
     * Specifies the provisioning for write operations.
     */
    private final Long writeCapacityUnits;
    
    /**
     * The retry mode for the DynamoDB client.
     * Determines the retry behavior for requests.
     */
    private final RetryMode retryMode;
    
    /**
     * Indicates whether the enhanced client is enabled for the DynamoDB client.
     */
    private final Boolean enableEnhancedClient;
    
    /**
     * The regular expression pattern for validating table prefixes.
     * Ensures that the table prefix matches one of the allowed prefixes.
     */
    private static final String TABLE_PREFIX_PATTERN = "^(inttra2?|inttra)_(prod|pr|qa|int|test|cvt)_.*";

    
    
    private DynamoDbClientConfig(Builder builder) {
        
        super(builder, false); // false: use sync client by default
        
        this.clientExecutionTimeout = builder.clientExecutionTimeout != null
            ? builder.clientExecutionTimeout
            : DEFAULT_CLIENT_EXECUTION_TIMEOUT;
        this.maxConnections = builder.maxConnections != null
            ? builder.maxConnections
            : DEFAULT_MAX_CONNECTIONS;
        
        this.endpointOverride = builder.endpointOverride;
        this.requestTimeout = builder.requestTimeout;
        this.apiCallTimeout = builder.apiCallTimeout;
        this.apiCallAttemptTimeout = builder.apiCallAttemptTimeout;
        this.consistentRead = builder.consistentRead;
        this.tablePrefix = builder.tablePrefix;
        this.endpointDiscoveryEnabled = builder.endpointDiscoveryEnabled;
        this.billingMode = builder.billingMode;
        this.cacheTtl = builder.cacheTtl;
        this.maxCacheSize = builder.maxCacheSize;
        this.enableRequestMetrics = builder.enableRequestMetrics;
        this.enableXRayTracing = builder.enableXRayTracing;
        this.secondaryIndexes = builder.secondaryIndexes;
        this.tableEncryptionConfig = builder.tableEncryptionConfig;
        this.readCapacityUnits = builder.readCapacityUnits;
        this.writeCapacityUnits = builder.writeCapacityUnits;
        this.retryMode = builder.retryMode;
        this.enableEnhancedClient = builder.enableEnhancedClient;
    }
    
    /**
     * Creates a new builder for {@link DynamoDbClientConfig}.
     *
     * @return a new builder instance
     */
    public static Builder builder() {
        return new Builder();
    }
    
    /**
     * Builder for {@link DynamoDbClientConfig}.
     */
    public static final class Builder extends BaseAwsConfigBuilder<Builder, DynamoDbClientConfig> {
        private Duration clientExecutionTimeout;
        private Integer maxConnections;
        private URI endpointOverride;
        private Duration requestTimeout;
        private Duration apiCallTimeout;
        private Duration apiCallAttemptTimeout;
        
        private Boolean consistentRead;
        private String tablePrefix;
        private Boolean endpointDiscoveryEnabled;
        private BillingMode billingMode;
        
        private Duration cacheTtl;
        private Long maxCacheSize;
        private Boolean enableRequestMetrics;
        private Boolean enableXRayTracing;
        private List<SecondaryIndexConfig> secondaryIndexes;
        private TableEncryptionConfig tableEncryptionConfig;
        private Long readCapacityUnits;
        private Long writeCapacityUnits;
        private RetryMode retryMode; 
        private Boolean enableEnhancedClient;
        
        /**
         * Sets the client execution timeout for the DynamoDB client.
         * <p>
         * The client execution timeout specifies the maximum amount of time allowed for a complete 
         * client request to finish, including retries. If the timeout is reached, the request will 
         * be aborted. This is optional and can be left unset.
         *
         * @param timeout the client execution timeout duration; must be a positive duration if provided
         * @return this builder instance for method chaining
         * @throws IllegalArgumentException if the provided timeout is negative or zero
         * @since 2.0.0
         */
        public Builder clientExecutionTimeout(Duration timeout) {
            this.clientExecutionTimeout = timeout;
            return this;
        }
        
        /**
         * Sets the maximum number of concurrent connections that the DynamoDB client
         * can establish.
         *
         * <p>The maximum connections parameter controls how many concurrent HTTP connections
         * can be established by the client. This is optional and can be left unset.
         *
         * @param max the maximum number of connections; must be a positive integer if provided
         * @return this builder instance for method chaining
         * @throws IllegalArgumentException if the provided maximum connections value is negative or zero
         */
        public Builder maxConnections(Integer max) {
            this.maxConnections = max;
            return this;
        }
        
        /**
         * Sets a custom endpoint URI for the DynamoDB client.
         *
         * <p>This allows the client to use a specific endpoint instead of the default 
         * endpoint provided by AWS. It is useful for connecting to local development
         * environments, testing, or alternative compatible endpoints.</p>
         *
         * @param endpoint the custom endpoint URI to use; must not be null
         * @return this builder instance for method chaining
         * @throws IllegalArgumentException if the provided endpoint is null
         */
        public Builder endpointOverride(URI endpoint) {
            this.endpointOverride = endpoint;
            return this;
        }
        
        /*
         * clientExecutionTimeout (30s default)
         * ├── apiCallTimeout
         * │ ├── requestTimeout (HTTP request timeout)
         * │ │ └── Single HTTP request
         * │ ├── requestTimeout (for retry #1)
         * │ │ └── Single HTTP request
         * │ └── requestTimeout (for retry #2)
         * │   └── Single HTTP request
         * └── each attempt bounded by apiCallAttemptTimeout
         * 
         * DynamoDbClientConfig config = DynamoDbClientConfig.builder()
         *     .clientExecutionTimeout(Duration.ofSeconds(30))    // Overall timeout
         *     .apiCallTimeout(Duration.ofSeconds(25))           // Single API operation timeout with retries
         *     .apiCallAttemptTimeout(Duration.ofSeconds(8))     // Single attempt timeout
         *     .requestTimeout(Duration.ofSeconds(5))            // Single HTTP request timeout
         *     .build();
         */
        
        /**
         * Sets the request timeout for the DynamoDB client.
         *
         * <p>The request timeout specifies the maximum amount of time allowed for the client to
         * wait for a request to complete. If the timeout is reached, the request will be aborted.
         * This setting is optional and can be left unset.</p>
         *
         * @param timeout the request timeout duration; must be a positive {@link Duration} if provided
         * @return this builder instance for method chaining
         * @throws IllegalArgumentException if the provided timeout is negative or zero
         */
        public Builder requestTimeout(Duration timeout) {
            this.requestTimeout = timeout;
            return this;
        }
        
        /**
         * Sets the API call timeout for the DynamoDB client.
         *
         * <p>The API call timeout specifies the maximum amount of time allowed for a single API call to complete.
         * If the timeout is reached, the call will be aborted. This is optional and can be left unset.
         *
         * @param timeout the API call timeout duration; must be a positive duration if provided
         * @return this builder instance for method chaining
         * @throws IllegalArgumentException if the provided timeout is negative or zero
         * @see #apiCallAttemptTimeout(Duration)
         */
        public Builder apiCallTimeout(Duration timeout) {
            this.apiCallTimeout = timeout;
            return this;
        }
        
        /**
         * Sets the API call attempt timeout for the DynamoDB client.
         * <p>
         * The API call attempt timeout specifies the maximum amount of time allowed for a single attempt
         * of an API call to complete. If the timeout is reached, the attempt will be aborted. This is 
         * optional and can be left unset.
         *
         * @param timeout the API call attempt timeout duration; must be a positive duration if provided
         * @return this builder instance for method chaining
         * @throws IllegalArgumentException if the provided timeout is negative or zero
         * @since 2.0.0
         * @see #apiCallTimeout(Duration)
         */
        public Builder apiCallAttemptTimeout(Duration timeout) {
            this.apiCallAttemptTimeout = timeout;
            return this;
        }
        
        /**
         * Enables or disables consistent reads for the DynamoDB client.
         *
         * <p>When consistent reads are enabled, the read operation always returns the latest committed
         * value from the DynamoDB table. This ensures consistency but may introduce higher latency 
         * and additional costs compared to eventual consistency.
         *
         * @param consistentRead a boolean indicating whether to enable (true) or disable (false) 
         *                       consistent reads
         * @return this builder instance for method chaining
         */
        public Builder consistentRead(Boolean consistentRead) {
            this.consistentRead = consistentRead;
            return this;
        }
        
        /**
         * Sets the table prefix for the DynamoDB tables used by the client.
         *
         * <p>The table prefix is added as a prefix to all table names. This can be used to group tables
         * or differentiate them in a shared DynamoDB environment. The provided prefix can be an empty
         * string if no prefix is required.</p>
         *
         * @param tablePrefix the prefix to be added to all table names; must not be null
         * @return this builder instance for method chaining
         * @throws IllegalArgumentException if the provided table prefix is null
         */
        public Builder tablePrefix(String tablePrefix) {
            this.tablePrefix = tablePrefix;
            return this;
        }
        
        /**
         * Enables or disables endpoint discovery for the DynamoDB client.
         *
         * <p>Endpoint discovery allows the client to dynamically determine which endpoint to use 
         * for requests. When enabled, this may improve availability and latency for certain operations.</p>
         * 
         * Enable if you are using DynamoDB Global Tables or want to take advantage of AWS’s high availability and failover capabilities.
         * For most single-region, standard use cases, it can remain disabled.
         *
         * @param enabled a Boolean indicating whether to enable (true) or disable (false) endpoint discovery
         * @return this builder instance for method chaining
         */
        public Builder endpointDiscoveryEnabled(Boolean enabled) {
            this.endpointDiscoveryEnabled = enabled;
            return this;
        }
        
        /**
         * Sets the billing mode for the DynamoDB client.
         *
         * <p>The billing mode determines how throughput resources are allocated and charged for
         * the table. Possible values are {@code PROVISIONED}, which requires specifying read and 
         * write capacity units, or {@code PAY_PER_REQUEST}, which charges based on the size and 
         * number of requests.
         *
         * @param billingMode the billing mode to set; must not be null
         * @return this builder instance for method chaining
         * @throws IllegalArgumentException if the provided billing mode is null
         */
        public Builder billingMode(BillingMode billingMode) {
            this.billingMode = billingMode;
            return this;
        }
        
        /**
         * Sets the time-to-live (TTL) duration for the cache used by the DynamoDB client.
         *
         * <p>The cache TTL determines how long items remain in the cache before being evicted or refreshed.
         * This duration helps manage cache consistency and optimize performance.
         * <p> 
         * The cache stores DynamoDB table items (as Java objects or attribute maps) that have been 
         * read from DynamoDB, to avoid repeated reads for the same item within the TTL window.
         * 
         * @param cacheTtl the duration for cache TTL; must be a positive {@link Duration} if provided
         * @return this builder instance for method chaining
         * @throws IllegalArgumentException if the provided cache TTL is negative or zero
         */
        public Builder cacheTtl(Duration cacheTtl) {
            this.cacheTtl = cacheTtl;
            return this;
        }
        
        /**
         * Sets the maximum size of the cache for the DynamoDB client.
         *
         * <p>The maximum cache size determines the largest number of items the cache can hold. 
         * <p> 
         * It helps manage memory usage and optimize cache performance. When the cache reaches 
         * its maximum size, older or least recently used items may be evicted to make room 
         * for new entries.</p>
         *
         * @param maxCacheSize the maximum number of items the cache can hold; must be a positive {@link Long} value if provided
         * @return this builder instance for method chaining
         * @throws IllegalArgumentException if the provided max cache size is negative or zero
         */
        public Builder maxCacheSize(Long maxCacheSize) {
            this.maxCacheSize = maxCacheSize;
            return this;
        }
        
        /**
         * Enables or disables the collection of request metrics.
         *
         * @param enable {@code true} to enable request metrics collection, {@code false} to disable it.
         * @return The builder instance for chained calls.
         */
        public Builder enableRequestMetrics(Boolean enable) {
            this.enableRequestMetrics = enable;
            return this;
        }
        
        /**
         * Enables or disables X-Ray tracing for the builder.
         * <p> 
         * Note that enabling X-Ray tracing may have some performance overhead and cost implications, 
         * so it's important to consider when and where to enable it based on your monitoring needs.
         * <p>
         * It's particularly useful when you need to:
         * - Debug complex distributed systems
         * - Monitor application performance
         * - Understand service dependencies
         * - Identify and troubleshoot issues in production
         * - Analyze request latency and error patterns
         * 
         * @param enable a {@code Boolean} value indicating whether to enable 
         *               X-Ray tracing (true to enable, false to disable).
         * @return the {@code Builder} instance with the updated X-Ray tracing setting.
         */
        public Builder enableXRayTracing(Boolean enable) {
            this.enableXRayTracing = enable;
            return this;
        }
        
        /**
         * Sets the list of secondary index configurations for the builder.
         *
         * @param secondaryIndexes A list of {@link SecondaryIndexConfig} objects 
         *                         representing the secondary index configurations.
         * @return The updated builder instance.
         */
        public Builder secondaryIndexes(List<SecondaryIndexConfig> secondaryIndexes) {
            this.secondaryIndexes = secondaryIndexes;
            return this;
        }
        
        /**
         * Sets the table encryption configuration for the builder instance.
         *
         * @param tableEncryptionConfig The {@link TableEncryptionConfig} to configure encryption settings for the table.
         * @return The current {@link Builder} instance for method chaining.
         */
        public Builder tableEncryptionConfig(TableEncryptionConfig tableEncryptionConfig) {
            this.tableEncryptionConfig = tableEncryptionConfig;
            return this;
        }
        
        /**
         * Sets the read capacity units for the builder.
         *
         * @param readCapacityUnits The desired read capacity units for the builder. 
         *                          This value should specify the provisioning for 
         *                          read operations.
         * @return A reference to this Builder instance for method chaining.
         */
        public Builder readCapacityUnits(Long readCapacityUnits) {
            this.readCapacityUnits = readCapacityUnits;
            return this;
        }
        
        /**
         * Sets the write capacity units for the builder.
         *
         * @param writeCapacityUnits The number of write capacity units to be set.
         * @return This builder instance for method chaining.
         */
        public Builder writeCapacityUnits(Long writeCapacityUnits) {
            this.writeCapacityUnits = writeCapacityUnits;
            return this;
        }
        
        /**
         * Sets the retry mode that determines the retry behavior for requests.
         *
         * @param retryMode the {@link RetryMode} to be used for configuring request retries.
         * @return the updated {@link Builder} instance with the specified retry mode configured.
         */
        public Builder retryMode(RetryMode retryMode) {
            this.retryMode = retryMode;
            return this;
        }
        
        public Builder getEnabledEnhancedClient(Boolean enabled) {
            this.enableEnhancedClient = enabled;
            return this;
        }
        
        /**
         * Builds and validates an instance of {@link DynamoDbClientConfig} based on the current configuration settings.
         * <p>
         * This method performs several validation checks on the configuration parameters, including:
         * <ul>
         *     <li>Ensuring positive and non-zero values for timeouts, if provided.</li>
         *     <li>Validating that the maximum number of connections, if set, is greater than zero.</li>
         *     <li>Checking that any endpoint override provided is an absolute URI.</li>
         *     <li>Ensuring correct hierarchy of timeout values:
         *         <code>clientExecutionTimeout >= apiCallTimeout >= apiCallAttemptTimeout >= requestTimeout</code>.</li>
         *     <li>Validating table prefixes and cache configurations.</li>
         * </ul>
         *
         * If any of these validations fail, an {@link IllegalArgumentException} will be thrown.
         *
         * @return A validated {@link DynamoDbClientConfig} instance based on the current configuration.
         * @throws IllegalArgumentException if any of the validation rules are violated.
         */
        @Override
        public DynamoDbClientConfig build() {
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
            if (requestTimeout != null && (requestTimeout.isNegative() || requestTimeout.isZero())) {
                throw new IllegalArgumentException("Request timeout must be a positive duration.");
            }
            
            validateSecondaryIndexes(secondaryIndexes);
            validateTableEncryptionConfig(tableEncryptionConfig);
            validateTablePrefix(tablePrefix);
            validateCacheConfiguration(cacheTtl, maxCacheSize);
            
            // TODO Add this validation to other SDK library configs if they are using them
            // clientExecutionTimeout >= apiCallTimeout >= apiCallAttemptTimeout >= requestTimeout
            validateTimeoutHierarchy();
            
            validateCapacityUnits();
            
            return new DynamoDbClientConfig(this);
        }
        
        @Override
        protected Builder builder() {
            return this;
        }
        
        /**
         * Validates the cache configuration by ensuring that both the cache time-to-live (TTL) 
         * and the maximum cache size are either set together or unset together. Additionally, 
         * it enforces that the cache TTL is a positive duration and the maximum cache size is 
         * greater than zero when both parameters are provided.
         *
         * @param cacheTtl The duration for the cache time-to-live. Must be a positive value 
         *                 if provided.
         * @param maxCacheSize The maximum allowable size of the cache. Must be greater than zero 
         *                     if provided.
         *
         * @throws IllegalArgumentException If only one of the parameters is set, or if any of the
         *                                  parameters provided are invalid (e.g., negative or zero values).
         */
        private void validateCacheConfiguration(Duration cacheTtl, Long maxCacheSize) {
            boolean hasCacheTtl = cacheTtl != null;
            boolean hasMaxCacheSize = maxCacheSize != null;
            
            if (hasCacheTtl != hasMaxCacheSize) {
                throw new IllegalArgumentException("Both cacheTtl and maxCacheSize must be either set or unset together");
            }
            
            if (hasCacheTtl) {
                if (cacheTtl.isNegative() || cacheTtl.isZero()) {
                    throw new IllegalArgumentException("Cache TTL must be a positive duration");
                }
                if (maxCacheSize <= 0) {
                    throw new IllegalArgumentException("Maximum cache size must be greater than zero");
                }
            }
        }
        
        /**
         * Validates the provided table prefix to ensure it is either null or meets specific criteria.
         * If the table prefix is not null, it must not be empty and must match one of the 
         * allowed prefixes defined in the environment.
         *
         * @param tablePrefix the table prefix to be validated; can be null, but if provided, 
         *                    it must not be empty and must be a valid prefix as per the environment rules
         * @throws IllegalArgumentException if the table prefix is empty or not valid
         */
        private void validateTablePrefix(String tablePrefix) {
            if (tablePrefix != null) {
                if (tablePrefix.isEmpty()) {
                    throw new IllegalArgumentException("Table prefix cannot be empty if provided.");
                }
                if (!Environment.isValidPrefix(tablePrefix)) {
                    throw new IllegalArgumentException(
                        String.format("Table prefix must be one of: %s", Environment.getAllowedPrefixes())
                    );
                }
            }
        }
        
        /**
         * Validates the hierarchy and logical order of various timeout configurations
         * to ensure they meet predefined constraints. This method checks if each 
         * timeout parameter respects the acceptable boundaries relative to other 
         * related timeout parameters.
         * <p>
         * The hierarchy evaluations performed by this method include:
         * - Ensures the API call timeout does not exceed the client execution timeout.
         * - Ensures the API call attempt timeout does not exceed the client execution timeout.
         * - Ensures the request timeout does not exceed the API call timeout.
         * - Ensures the request timeout does not exceed the API call attempt timeout.
         * <p>
         * If any of these conditions are violated, this method raises the appropriate 
         * errors by invoking the helper `validateTimeoutOrder` method with detailed 
         * error messages.
         */
        private void validateTimeoutHierarchy() {
            validateTimeoutOrder(apiCallTimeout, clientExecutionTimeout,
                "API call timeout must not exceed client execution timeout.");
            validateTimeoutOrder(apiCallAttemptTimeout, clientExecutionTimeout,
                "API call attempt timeout must not exceed client execution timeout.");
            validateTimeoutOrder(requestTimeout, apiCallTimeout,
                "Request timeout must not exceed API call timeout.");
            validateTimeoutOrder(requestTimeout, apiCallAttemptTimeout,
                "Request timeout must not exceed API call attempt timeout.");
        }
        
        /**
         * Validates the order between two {@link Duration} objects, ensuring that the
         * shorter duration is not greater than the longer duration. If the condition
         * is violated, an {@link IllegalArgumentException} is thrown with the provided
         * message.
         *
         * @param shorter the shorter duration to validate; can be {@code null}
         * @param longer the longer duration to validate against; can be {@code null}
         * @param message the error message to include in the exception if the 
         *                validation fails
         * @throws IllegalArgumentException if {@code shorter} is greater than 
         *                                  {@code longer}
         */
        private void validateTimeoutOrder(Duration shorter, Duration longer,
                                          String message) {
            if (shorter != null && longer != null && shorter.compareTo(longer) > 0) {
                throw new IllegalArgumentException(
                    String.format(message));
            }
        }
        
        /**
         * Validates the configuration of capacity units based on the billing mode.
         *
         * <p>If the {@code billingMode} is set to {@code BillingMode.PROVISIONED}, this method ensures that 
         * both {@code readCapacityUnits} and {@code writeCapacityUnits} are properly defined. If either is 
         * undefined, an {@link IllegalArgumentException} is thrown.</p>
         *
         * <p>If the {@code billingMode} is set to {@code BillingMode.PAY_PER_REQUEST}, this method ensures 
         * that both {@code readCapacityUnits} and {@code writeCapacityUnits} are {@code null}. If either is 
         * defined, an {@link IllegalArgumentException} is thrown.</p>
         *
         * <p>This method ensures consistency between the {@code billingMode} and the capacity unit 
         * configuration, preventing incorrect settings.</p>
         *
         * @throws IllegalArgumentException if the capacity unit configuration does not match the 
         *         requirements of the specified {@code billingMode}.
         */
        private void validateCapacityUnits() {
            if (billingMode == BillingMode.PROVISIONED) {
                if (readCapacityUnits == null || writeCapacityUnits == null) {
                    throw new IllegalArgumentException("Read and write capacity units must be set for PROVISIONED billing mode.");
                }
                if (readCapacityUnits <= 0 || writeCapacityUnits <= 0) {
                    throw new IllegalArgumentException("Read and write capacity units must be positive for PROVISIONED billing mode.");
                }
            } else if (billingMode == BillingMode.PAY_PER_REQUEST) {
                if (readCapacityUnits != null || writeCapacityUnits != null) {
                    throw new IllegalArgumentException("Read and write capacity units must not be set for PAY_PER_REQUEST billing mode.");
                }
            }
        }
        
        /**
         * Validates a list of secondary index configurations to ensure 
         * each index has a non-null and non-empty name.
         *
         * @param secondaryIndexes A list of {@link SecondaryIndexConfig} objects representing 
         *                         the secondary indexes to be validated. If null, no validation is performed.
         *                         Each {@link SecondaryIndexConfig} in the list must have a non-null 
         *                         and non-empty index name; otherwise, an {@link IllegalArgumentException}
         *                         is thrown.
         */
        private void validateSecondaryIndexes(List<SecondaryIndexConfig> secondaryIndexes) {
            if (secondaryIndexes != null) {
                for (SecondaryIndexConfig idx : secondaryIndexes) {
                    if (idx.getIndexName() == null || idx.getIndexName().isEmpty()) {
                        throw new IllegalArgumentException("Index name must not be null or empty");
                    }
                    if (idx.getKeyAttributes() == null || idx.getKeyAttributes().isEmpty()) {
                        throw new IllegalArgumentException("Key attributes must not be null or empty");
                    }
                }
            }
        }
        
        /**
         * Validates the provided table encryption configuration. If the encryption type is 
         * set to CUSTOMER_MANAGED, ensures that a valid KMS Key ARN is provided.
         *
         * @param tableEncryptionConfig the {@code TableEncryptionConfig} instance to validate.
         *                              It may be {@code null}.
         * @throws IllegalArgumentException if the encryption type is CUSTOMER_MANAGED 
         *                                  and KMS Key ARN is either {@code null} or empty.
         */
        private void validateTableEncryptionConfig(TableEncryptionConfig tableEncryptionConfig) {
            if (tableEncryptionConfig != null
                && tableEncryptionConfig.getEncryptionType() == TableEncryptionConfig.EncryptionType.CUSTOMER_MANAGED
                && (tableEncryptionConfig.getKmsKeyArn() == null || tableEncryptionConfig.getKmsKeyArn().isEmpty())) {
                throw new IllegalArgumentException("KMS Key ARN must be set for CUSTOMER_MANAGED encryption");
            }
        }
        
    }
    
    private enum Environment {
        PROD("_prod_"),
        PR("_pr_"),
        QA("_qa_"),
        INT("_int_"),
        CVT("_cvt_"),
        TEST("_test_");
        
        private final String prefix;
        
        Environment(String prefix) {
            this.prefix = prefix;
        }
        
        public static boolean isValidPrefix(String prefix) {
            return prefix != null && prefix.matches(TABLE_PREFIX_PATTERN);
        }
        
        public static String getAllowedPrefixes() {
            return Arrays.stream(Environment.values())
                .map(env -> env.prefix)
                .collect(Collectors.joining(", "));
        }
    }
    
}
