package com.inttra.mercury.cloudsdk.messaging.factory;

import com.amazon.sqs.javamessaging.AmazonSQSExtendedClient;
import com.amazon.sqs.javamessaging.ExtendedClientConfiguration;
import com.inttra.mercury.cloudsdk.messaging.api.MessagingClient;
import com.inttra.mercury.cloudsdk.messaging.aws.impl.SqsMessagingClient;
import com.inttra.mercury.cloudsdk.messaging.aws.impl.SqsMessagingClient.MessageConverter;
import com.inttra.mercury.cloudsdk.messaging.config.AwsMessagingClientConfig;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.DefaultRetryStrategy;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.SqsClientBuilder;

import java.net.URI;
import java.time.Duration;
import java.util.Optional;


/**
 * Factory class for creating and configuring AWS SQS messaging clients.
 * This utility class provides methods to create both standard and extended SQS clients
 * with various configuration options and message conversion capabilities.
 *
 * <p>The factory supports:
 * <ul>
 *   <li>Standard SQS client creation with default configurations</li>
 *   <li>Customized SQS client creation with specific AWS configurations</li>
 *   <li>Extended SQS client creation with S3 payload support for large messages</li>
 * </ul>
 *
 * <p>Default configurations include:
 * <ul>
 *   <li>Region: US_EAST_1</li>
 *   <li>Max Connections: 50</li>
 *   <li>Connection Timeout: 5000 milliseconds</li>
 *   <li>Socket Timeout: 30 seconds</li>
 *   <li>Connection Acquisition Timeout: 10000 milliseconds</li>
 * </ul>
 *
 * <p>This class cannot be instantiated and all methods are static.
 *
 * @see MessagingClient
 * @see AwsMessagingClientConfig
 * @see SqsMessagingClient
 * @since 2.0.0
 */
@Slf4j
public final class MessagingClientFactory {
    public static final Region DEFAULT_REGION = Region.US_EAST_1;
    public static final int DEFAULT_MAX_CONNECTIONS = 50;
    public static final int DEFAULT_CONNECTION_TIMEOUT_MILLIS = 5000;
    public static final int DEFAULT_SOCKET_TIMEOUT_SECONDS = 30;
    public static final int DEFAULT_CONNECTION_ACQUISITION_TIMEOUT_MILLIS = 10000;
    
    private MessagingClientFactory() {
        // Prevent instantiation
    }
    
    
    /**
     * Creates and configures a messaging client for AWS SQS with the specified configuration and message converter.
     *
     * @param <T> The type of messages that will be handled by the messaging client
     * @param config The AWS messaging client configuration containing settings for region, credentials, endpoints, etc.
     * @param messageConverter The converter used to transform messages between SQS and the desired type T
     * @return A configured MessagingClient instance
     * @throws IllegalArgumentException if the config is invalid or messageConverter is null
     * @throws IllegalStateException if the endpoint override URL is invalid
     */
    public static <T> MessagingClient<T> createConfiguredClient(
        AwsMessagingClientConfig config,
        SqsMessagingClient.MessageConverter<T> messageConverter) {
        
        validateConfig(config);
        if (messageConverter == null) {
            throw new IllegalArgumentException("MessageConverter must not be null");
        }
        
        SqsClientBuilder sqsClientBuilder = SqsClient.builder()
            .region(config.getRegion().getRegionDelegate())
            .credentialsProvider(config.getCredentialsProvider().getCredentialProviderDelegate())
            .overrideConfiguration(createOverrideConfig(config))
            .httpClient(config.getHttpClient() != null
                ? config.getHttpClient().getTypedClient()
                : createHttpClient());
        
        if (config.getEndpointOverride() != null) {
            validateEndpoint(config.getEndpointOverride());
            sqsClientBuilder.endpointOverride(config.getEndpointOverride());
        }
        
        return new SqsMessagingClient<>(sqsClientBuilder.build(), messageConverter);
    }
    
   
    /**
     * Creates an AWS client override configuration based on the provided messaging client config.
     * This configuration includes settings for execution timeouts, request timeouts, and retry strategies.
     *
     * @param config The AWS messaging client configuration containing timeout and retry settings
     *              Can be null, in which case default values will be used where applicable
     * @return A configured ClientOverrideConfiguration object with the specified settings
     *
     * @throws IllegalArgumentException if provided timeout durations are invalid
     * @see ClientOverrideConfiguration
     * @see AwsMessagingClientConfig
     */
    private static ClientOverrideConfiguration createOverrideConfig(AwsMessagingClientConfig config) {
        ClientOverrideConfiguration.Builder overrideBuilder = ClientOverrideConfiguration.builder();
        
        Optional.ofNullable(config.getClientExecutionTimeout())
            .ifPresent(timeout -> {
                validateDuration(timeout, "Client execution timeout");
                overrideBuilder.apiCallTimeout(timeout);
            });
        
        Optional.ofNullable(config.getRequestTimeout())
            .ifPresent(timeout -> {
                validateDuration(timeout, "Request timeout");
                overrideBuilder.apiCallAttemptTimeout(timeout);
            });
        
        Optional.ofNullable(config.getRetryStrategy())
            .ifPresentOrElse(overrideBuilder::retryStrategy,
                () -> {
                    log.warn("No retry strategy configured, using default StandardRetryStrategy");
                    overrideBuilder.retryStrategy(DefaultRetryStrategy.standardStrategyBuilder().build());
                });
        
        return overrideBuilder.build();
    }
    
    /**
     * Creates an Apache HTTP client with default connection settings.
     *
     * @return An instance of ApacheHttpClient configured with default settings
     */
    private static ApacheHttpClient createHttpClient() {
        return (ApacheHttpClient) ApacheHttpClient.builder()
            .maxConnections(DEFAULT_MAX_CONNECTIONS)
            .connectionTimeout(Duration.ofMillis(DEFAULT_CONNECTION_TIMEOUT_MILLIS))
            .socketTimeout(Duration.ofSeconds(DEFAULT_SOCKET_TIMEOUT_SECONDS))
            .connectionAcquisitionTimeout(Duration.ofMillis(DEFAULT_CONNECTION_ACQUISITION_TIMEOUT_MILLIS))
            .build();
    }
    
    
    /**
     * Creates a default messaging client with specified queue URL and message converter.
     * The client is configured with default AWS region, credentials provider, retry configuration,
     * and HTTP client settings.
     *
     * @param <T> the type of messages this client will handle
     * @param queueUrl the URL of the SQS queue to connect to
     * @param messageConverter the converter to transform between raw messages and type T
     * @return a new MessagingClient instance configured with default settings
     * @throws IllegalArgumentException if queueUrl is null or empty, or if messageConverter is null
     */
    public static <T> MessagingClient<T> createDefaultClient(
        String queueUrl,
        SqsMessagingClient.MessageConverter<T> messageConverter) {
        if (queueUrl == null) {
            throw new IllegalArgumentException("Queue URL must not be null");
        }
        if (queueUrl.trim().isEmpty()) {
            throw new IllegalArgumentException("Queue URL must not be empty");
        }
        if (messageConverter == null) {
            throw new IllegalArgumentException("MessageConverter must not be null");
        }
        return new SqsMessagingClient<>(
            SqsClient.builder()
                .region(DEFAULT_REGION)
                .credentialsProvider(DefaultCredentialsProvider.create())
                .overrideConfiguration(createDefaultRetryConfig())
                .httpClient(createHttpClient())
                .build(),
            messageConverter
        );
    }
    
    /**
     * Creates a default retry configuration for AWS SDK clients.
     *
     * @return ClientOverrideConfiguration with default retry strategy settings
     */
    private static ClientOverrideConfiguration createDefaultRetryConfig() {
        return ClientOverrideConfiguration.builder()
            .retryStrategy(DefaultRetryStrategy.standardStrategyBuilder().build())
            .build();
    }
    
    /**
     * Validates the messaging client configuration.
     *
     * @param config The messaging client configuration to validate
     * @throws IllegalArgumentException if config is null, or if region is null, or if credentials provider is null
     */
    private static void validateConfig(AwsMessagingClientConfig config) {
        if (config == null)
            throw new IllegalArgumentException("AwsMessagingClientConfig must not be null");
        if (config.getRegion() == null)
            throw new IllegalArgumentException("Region must not be null");
        if (config.getCredentialsProvider() == null)
            throw new IllegalArgumentException("CredentialsProvider must not be null");
        if (config.getQueueUrl() == null || config.getQueueUrl().trim().isEmpty())
            throw new IllegalArgumentException("Queue URL must not be null or empty");
    }
    
    /**
     * Validates that a Duration object is not null, zero, or negative.
     *
     * @param duration The Duration object to validate
     * @param name The name of the duration parameter for error message purposes
     * @throws IllegalArgumentException if the duration is null, zero, or negative
     */
    private static void validateDuration(Duration duration, String name) {
        if (duration == null || duration.isZero() || duration.isNegative()) {
            throw new IllegalArgumentException(name + " must be a positive duration");
        }
    }
    
    /**
     * Validates if the provided endpoint URI is valid.
     *
     * @param endpoint The URI endpoint to validate
     * @throws IllegalArgumentException if the endpoint is null or not an absolute URI
     */
    private static void validateEndpoint(URI endpoint) {
        if (endpoint == null || !endpoint.isAbsolute()) {
            throw new IllegalArgumentException("Endpoint override must be an absolute URI");
        }
    }
    
    
    /**
     * Creates an extended SQS messaging client that supports large payloads using S3.
     * This client automatically handles messages larger than the SQS size limit by storing them in S3.
     *
     * @param <T> The type of messages that will be handled by this client
     * @param config The AWS messaging client configuration containing region, credentials and other settings
     * @param s3 The S3 client used for storing large messages
     * @param messageConverter The converter used to serialize/deserialize messages of type T
     * @return A MessagingClient instance configured for extended SQS operations
     * @throws IllegalArgumentException if config is null
     * @throws IllegalArgumentException if s3 is null
     * @throws IllegalArgumentException if messageConverter is null
     * @throws IllegalArgumentException if S3 bucket name is null or empty
     */
    public static <T> MessagingClient<T> createExtendedSqsClient(
        AwsMessagingClientConfig config,
        S3Client s3,
        SqsMessagingClient.MessageConverter<T> messageConverter) {
        if (config == null) {
            throw new IllegalArgumentException("AwsMessagingClientConfig must not be null");
        }
        if (s3 == null) {
            throw new IllegalArgumentException("S3Client must not be null");
        }
        if (messageConverter == null) {
            throw new IllegalArgumentException("MessageConverter must not be null");
        }
        if (config.getS3BucketName() == null || config.getS3BucketName().trim().isEmpty()) {
            throw new IllegalArgumentException("S3 bucket name must not be null or empty for extended SQS client");
        }
        
        ExtendedClientConfiguration extendedClientConfig =
            new ExtendedClientConfiguration()
                .withPayloadSupportEnabled(s3, config.getS3BucketName());
        
        AmazonSQSExtendedClient extendedSqsClient = new AmazonSQSExtendedClient(
            SqsClient.builder()
                .region(config.getRegion().getRegionDelegate())
                .credentialsProvider(config.getCredentialsProvider().getCredentialProviderDelegate())
                .overrideConfiguration(createOverrideConfig(config))
                .httpClient(config.getHttpClient() != null
                    ? config.getHttpClient().getTypedClient()
                    : createHttpClient())
                .build(),
            extendedClientConfig
        );
        
        return new SqsMessagingClient<>(extendedSqsClient, messageConverter);
    }
    
    /**
     * Creates a default MessagingClient for String messages with a default MessageConverter.
     * The client is configured with default AWS region, credentials provider, retry configuration,
     * and HTTP client settings.
     *
     * @return a MessagingClient<String> configured with default settings and a String MessageConverter
     */
    public static MessagingClient<String> createDefaultStringClient() {
        return new SqsMessagingClient<>(
            SqsClient.builder()
                .region(DEFAULT_REGION)
                .credentialsProvider(DefaultCredentialsProvider.create())
                .overrideConfiguration(createDefaultRetryConfig())
                .httpClient(createHttpClient())
                .build(),
            new MessageConverter<String>() {
                @Override
                public String fromString(String value) {
                    return value;
                }
                @Override
                public String toString(String value) {
                    return value;
                }
            }
        );
    }

}