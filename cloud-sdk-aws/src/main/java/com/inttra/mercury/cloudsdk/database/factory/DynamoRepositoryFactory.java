package com.inttra.mercury.cloudsdk.database.factory;

import com.inttra.mercury.cloudsdk.database.api.DatabaseRepository;
import com.inttra.mercury.cloudsdk.database.config.DynamoDbClientConfig;
import com.inttra.mercury.cloudsdk.database.config.DynamoRepositoryConfig;
import com.inttra.mercury.cloudsdk.database.impl.EnhancedDynamoRepository;
import com.inttra.mercury.cloudsdk.database.impl.StandardDynamoRepository;
import com.inttra.mercury.cloudsdk.database.model.ReflectionEntityMapper;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import java.net.URI;
import java.time.Duration;
import java.util.Optional;

/**
 * Factory class for creating and configuring AWS DynamoDB clients.
 * This utility class provides methods to create DynamoDB clients with various configuration options.
 *
 * @see DynamoDbClientConfig
 * @since 2.0.0
 */
@Slf4j
public final class DynamoRepositoryFactory {
    
    public static final Region DEFAULT_REGION = Region.US_EAST_1;
    public static final int DEFAULT_MAX_CONNECTIONS = 100;
    public static final int DEFAULT_CONNECTION_TIMEOUT_MILLIS = 5000;
    public static final int DEFAULT_SOCKET_TIMEOUT_SECONDS = 30;
    public static final int DEFAULT_CONNECTION_ACQUISITION_TIMEOUT_MILLIS = 10000;
    
    private DynamoRepositoryFactory() {
        // Prevent instantiation
    }
    
    /**
     * Creates and configures a DynamoDB client with the specified configuration.
     *
     * @param config The DynamoDB client configuration containing region, credentials, timeouts, etc.
     * @return A configured DatabaseClient instance
     * @throws IllegalArgumentException if the config is invalid
     */
    public static <T> DatabaseRepository<T> createRepository(DynamoDbClientConfig config,
                                                             String tableName,
                                                             Class<T> itemClass,
                                                             DynamoRepositoryConfig repositoryConfig) {
        validateConfig(config);
        if(Boolean.TRUE.equals(config.getEnableEnhancedClient())) {
            DynamoDbEnhancedClient enhancedClient = DynamoDbEnhancedClient.builder()
                .dynamoDbClient(createDynamoDbClient(config))
                    .build();
            
            return new EnhancedDynamoRepository<T>(enhancedClient, tableName, itemClass, repositoryConfig);
        } else {
            return new StandardDynamoRepository<T>(
                createDynamoDbClient(config), tableName, new ReflectionEntityMapper<>(itemClass), repositoryConfig);
        }
    }
    
    private static DynamoDbClient createDynamoDbClient(DynamoDbClientConfig config) {
        return DynamoDbClient.builder()
            .region(config.getRegion().getRegionDelegate())
            .credentialsProvider(config.getCredentialsProvider().getCredentialProviderDelegate())
            .overrideConfiguration(createOverrideConfig(config))
            .httpClient(config.getHttpClient() != null
                ? config.getHttpClient().getTypedClient()
                : createHttpClient()).build();
    }
    
    // todo default repository 
    
    /**
     * Creates an AWS client override configuration based on the provided DynamoDB client config.
     *
     * @param config The DynamoDB client configuration
     * @return A configured ClientOverrideConfiguration object
     */
    private static ClientOverrideConfiguration createOverrideConfig(DynamoDbClientConfig config) {
        ClientOverrideConfiguration.Builder overrideBuilder = ClientOverrideConfiguration.builder();
        
        Optional.ofNullable(config.getClientExecutionTimeout())
            .ifPresent(overrideBuilder::apiCallTimeout);
        
        Optional.ofNullable(config.getApiCallTimeout())
            .ifPresent(overrideBuilder::apiCallTimeout);
        
        Optional.ofNullable(config.getApiCallAttemptTimeout())
            .ifPresent(overrideBuilder::apiCallAttemptTimeout);
        
        // TODO retry mode
        
        return overrideBuilder.build();
    }
    
    /**
     * Creates a default override configuration for DynamoDB clients.
     *
     * @return ClientOverrideConfiguration with default settings
     */
    private static ClientOverrideConfiguration createDefaultOverrideConfig() {
        return ClientOverrideConfiguration.builder().build();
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
     * Validates the DynamoDB client configuration.
     *
     * @param config The DynamoDB client configuration to validate
     * @throws IllegalArgumentException if config is null, or if region or credentials provider is null
     */
    private static void validateConfig(DynamoDbClientConfig config) {
        if (config == null)
            throw new IllegalArgumentException("DynamoDbClientConfig must not be null");
        if (config.getRegion() == null)
            throw new IllegalArgumentException("Region must not be null");
        if (config.getCredentialsProvider() == null)
            throw new IllegalArgumentException("CredentialsProvider must not be null");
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