package com.inttra.mercury.cloudsdk.notification.factory;

import com.inttra.mercury.cloudsdk.notification.api.NotificationService;
import com.inttra.mercury.cloudsdk.notification.config.NotificationClientConfig;
import com.inttra.mercury.cloudsdk.notification.impl.SnsService;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.DefaultRetryStrategy;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.SnsClientBuilder;

import java.net.URI;
import java.time.Duration;
import java.util.Optional;

/**
 * Factory class for creating and configuring AWS SNS notification clients.
 * This class provides utility methods to create both default and custom-configured notification services.
 * 
 * <p>The factory supports configuration of:
 * <ul>
 *   <li>AWS Region</li>
 *   <li>Credentials Provider</li>
 *   <li>HTTP Client settings (connections, timeouts)</li>
 *   <li>Retry strategies</li>
 *   <li>Custom endpoints</li>
 * </ul>
 * 
 * <p>Default configuration values:
 * <ul>
 *   <li>Region: US_EAST_1</li>
 *   <li>Max Connections: 50</li>
 *   <li>Connection Timeout: 5000ms</li>
 *   <li>Socket Timeout: 30s</li>
 *   <li>Connection Acquisition Timeout: 10000ms</li>
 * </ul>
 * 
 * @see NotificationService
 * @see NotificationClientConfig
 * @see SnsService
 */
@Slf4j
public final class NotificationClientFactory {

    public static final Region DEFAULT_REGION = Region.US_EAST_1;
    public final static int DEFAULT_MAX_CONNECTIONS = 50;
    public final static int DEFAULT_CONNECTION_TIMEOUT_MILLIS = 5000;
    public final static int DEFAULT_SOCKET_TIMEOUT_SECONDS = 30;
    public final static int DEFAULT_CONNECTION_ACQUISITION_TIMEOUT_MILLIS = 10000;

    private NotificationClientFactory() {
    }

    /**
     * Creates and configures a NotificationService client based on the provided configuration.
     *
     * @param config The configuration object containing settings for the notification client including:
     *              region, credentials provider, topic ARN, endpoint override, and HTTP client settings
     * @return A configured NotificationService instance ready to interact with AWS SNS
     * @throws IllegalArgumentException if the configuration is invalid or endpoint URL is malformed
     */
    public static NotificationService createConfiguredClient(NotificationClientConfig config) {
        validateConfig(config);

        SnsClientBuilder snsClientBuilder = SnsClient.builder()
                .region(config.getRegion().getRegionDelegate())
                .credentialsProvider(config.getCredentialsProvider().getCredentialProviderDelegate())
                .overrideConfiguration(createOverrideConfig(config))
                .httpClient(config.getHttpClient() != null ? config.getHttpClient().getTypedClient()
                        : createHttpClient());

        if (config.getEndpointOverride() != null) {
            validateEndpoint(config.getEndpointOverride());
            snsClientBuilder.endpointOverride(config.getEndpointOverride());
        }



        return new SnsService(snsClientBuilder.build(), config.getTopicArn());
    }

    /**
     * Creates a ClientOverrideConfiguration object based on the provided NotificationClientConfig.
     * This configuration includes settings for timeouts and retry strategies for AWS SDK clients.
     *
     * @param config The notification client configuration containing timeout and retry strategy settings
     * @return A configured ClientOverrideConfiguration object
     *
     * The method configures:
     * - Client execution timeout (overall timeout for API operations)
     * - Request timeout (timeout for individual API attempts)
     * - Retry strategy (defaults to StandardRetryStrategy if none specified)
     *
     * Note: Timeout values are validated before being applied to the configuration.
     */
    private static ClientOverrideConfiguration createOverrideConfig(NotificationClientConfig config) {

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
     * The client is configured with:
     * - Maximum number of connections
     * - Connection timeout
     * - Socket timeout
     * - Connection acquisition timeout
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
     * Creates a default SNS notification service client with standard configuration.
     * 
     * This method initializes an SNS client with the following default settings:
     * - Default AWS region
     * - Default AWS credentials provider
     * - Default retry configuration
     * - Custom HTTP client configuration
     *
     * @param topicArn The Amazon Resource Name (ARN) of the SNS topic to publish messages to.
     *                 Must not be null or empty.
     * @return A configured {@link NotificationService} instance ready for sending notifications
     * @throws IllegalArgumentException if topicArn is null or empty
     */
    public static NotificationService createDefaultClient(String topicArn) {
        if (topicArn == null) {
            throw new IllegalArgumentException("Topic ARN must not be null");
        }
        if (topicArn.trim().isEmpty()) {
            throw new IllegalArgumentException("Topic ARN must not be empty");
        }
        return new SnsService(SnsClient.builder()
                .region(DEFAULT_REGION)
                .credentialsProvider(DefaultCredentialsProvider.create())
                .overrideConfiguration(createDefaultRetryConfig())
                .httpClient(createHttpClient())
                .build(), topicArn);
    }

    /**
     * Creates a default retry configuration for AWS SDK clients.
     * 
     * This method configures the default retry strategy using AWS SDK's standard retry strategy builder.
     * The configuration includes default retry settings for handling transient failures and throttling.
     * 
     * @return ClientOverrideConfiguration with default retry strategy settings
     */
    private static ClientOverrideConfiguration createDefaultRetryConfig() {
        return ClientOverrideConfiguration.builder()
                .retryStrategy(DefaultRetryStrategy.standardStrategyBuilder().build())
                .build();
    }


    /**
     * Validates the notification client configuration.
     *
     * @param config The notification client configuration to validate
     * @throws IllegalArgumentException if config is null, or if region is null, or if credentials provider is null
     */
    private static void validateConfig(NotificationClientConfig config) {
        if (config == null)
            throw new IllegalArgumentException("NotificationClientConfig must not be null");
        if (config.getRegion() == null)
            throw new IllegalArgumentException("Region must not be null");
        if (config.getCredentialsProvider() == null)
            throw new IllegalArgumentException("CredentialsProvider must not be null");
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

}