package com.inttra.mercury.cloudsdk.database.factory;

import com.inttra.mercury.cloudsdk.database.annotation.Table;
import com.inttra.mercury.cloudsdk.database.api.DatabaseRepository;
import com.inttra.mercury.cloudsdk.database.api.id.EntityId;
import com.inttra.mercury.cloudsdk.database.config.DynamoDbClientConfig;
import com.inttra.mercury.cloudsdk.database.config.DynamoRepositoryConfig;
import com.inttra.mercury.cloudsdk.database.impl.EnhancedDynamoRepository;
import com.inttra.mercury.cloudsdk.database.impl.StandardDynamoRepository;
import com.inttra.mercury.cloudsdk.database.model.ReflectionEntityMapper;
import com.inttra.mercury.cloudsdk.database.util.DynamoDbKeyExtractor;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryMode;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.DefaultRetryStrategy;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import java.net.URI;
import java.time.Duration;
import java.util.Optional;

/**
 * Factory class for creating DynamoDB repository instances.
 * This class provides methods to create both standard and enhanced repositories
 * for interacting with DynamoDB tables. It also includes utility methods for
 * configuration validation and client creation.
 *
 * <p>This class is designed as a utility class and cannot be instantiated.</p>
 *
 * @since 1.0
 */
@Slf4j
public final class DynamoRepositoryFactory {
    
    /**
     * Default configuration constants for the DynamoDB client.
     * These constants define default values for region, connection limits, and timeouts.
     *
     * @since 1.0
     */
    public static final Region DEFAULT_REGION = Region.US_EAST_1;
    
    /**
     * The default maximum number of connections allowed for the DynamoDB client.
     * This value is used to limit the number of concurrent connections.
     *
     * @since 1.0
     */
    public static final int DEFAULT_MAX_CONNECTIONS = 100;
    
    /**
     * The default connection timeout in milliseconds for the DynamoDB client.
     * This value specifies the maximum time to wait for a connection to be established.
     *
     * @since 1.0
     */
    public static final int DEFAULT_CONNECTION_TIMEOUT_MILLIS = 5000;
    
    /**
     * The default socket timeout in seconds for the DynamoDB client.
     * This value specifies the maximum time to wait for data to be read or written.
     *
     * @since 1.0
     */
    public static final int DEFAULT_SOCKET_TIMEOUT_SECONDS = 30;
    
    /**
     * The default connection acquisition timeout in milliseconds for the DynamoDB client.
     * This value specifies the maximum time to wait for a connection to be acquired from the connection pool.
     *
     * @since 1.0
     */
    public static final int DEFAULT_CONNECTION_ACQUISITION_TIMEOUT_MILLIS = 10000;
    
    /**
     * Private constructor to prevent instantiation of the `DynamoRepositoryFactory` class.
     * This class is a utility class and should not be instantiated.
     *
     * @since 1.0
     */
    private DynamoRepositoryFactory() {
        // Prevent instantiation
    }
    
    /**
     * Creates a repository instance for interacting with a DynamoDB table.
     * Depending on the configuration, this method creates either an enhanced or standard repository.
     *
     * @param <T> the type of the entity stored in the repository
     * @param <ID> the type of the entity's identifier
     * @param config the configuration for the DynamoDB client
     * @param tableName the name of the DynamoDB table
     * @param itemClass the class of the entity stored in the repository
     * @param repositoryConfig additional configuration for the repository
     * @return a {@link DatabaseRepository} instance for the specified entity type
     * @throws IllegalArgumentException if the configuration is invalid
     * @since 1.0
     */
    public static <T, ID extends EntityId> DatabaseRepository<T, ID > createRepository(DynamoDbClientConfig config,
                                                                                     String tableName,
                                                                                     Class<T> itemClass,
                                                                                     DynamoRepositoryConfig repositoryConfig) {
        validateConfig(config);
        ReflectionEntityMapper<T, ID> mapper = createMapper(itemClass);
        
        if(Boolean.TRUE.equals(config.getEnableEnhancedClient())) {
            DynamoDbEnhancedClient enhancedClient = DynamoDbEnhancedClient.builder()
                .dynamoDbClient(createDynamoDbClient(config))
                    .build();
            
            return new EnhancedDynamoRepository<T, ID>(
                createDynamoDbClient(config),
                enhancedClient,
                tableName,
                itemClass,
                mapper,
                repositoryConfig
            );
        } else {
            return new StandardDynamoRepository<>(
                createDynamoDbClient(config), 
                tableName, 
                mapper, 
                repositoryConfig);
        }
    }
    
    /**
     * Creates a standard repository instance for interacting with a DynamoDB table.
     * This method uses the provided configuration, table name, entity class, and repository configuration
     * to create a {@link StandardDynamoRepository}.
     *
     * @param <T> the type of the entity stored in the repository
     * @param <ID> the type of the entity's identifier
     * @param config the configuration for the DynamoDB client; must not be null
     * @param tableName the name of the DynamoDB table; must not be null
     * @param itemClass the class of the entity stored in the repository; must not be null
     * @param repositoryConfig additional configuration for the repository; must not be null
     * @return a {@link StandardDynamoRepository} instance for the specified entity type
     * @throws IllegalArgumentException if any of the parameters are null
     * @since 1.0
     */
    public static <T, ID extends EntityId> StandardDynamoRepository<T, ID> createStandardRepository(
        DynamoDbClientConfig config,
        String tableName,
        Class<T> itemClass,
        DynamoRepositoryConfig repositoryConfig) {
        
        validateConfig(config);
        DynamoDbClient client = createDynamoDbClient(config);
        ReflectionEntityMapper<T, ID> mapper = createMapper(itemClass);
        
        return new StandardDynamoRepository<>(client, tableName, mapper, repositoryConfig);
    }
    
    /**
     * Creates a default standard repository instance for interacting with a DynamoDB table.
     * This method uses the provided entity class to determine the table name and repository configuration.
     * It also creates a default DynamoDB client and a reflection-based entity mapper.
     *
     * @param <T> the type of the entity stored in the repository
     * @param <ID> the type of the entity's identifier
     * @param itemClass the class of the entity stored in the repository; must not be null
     * @return a {@link StandardDynamoRepository} instance for the specified entity type
     * @throws IllegalArgumentException if the {@code itemClass} is null
     * @since 1.0
     */
    public static <T, ID extends EntityId> StandardDynamoRepository<T, ID> createDefaultStandardRepository(
        final Class<T> itemClass) {
        
        if (itemClass == null) {
            throw new IllegalArgumentException("itemClass must not be null");
        }
        final String defaultTableName = extractTableName(itemClass);
        final DynamoRepositoryConfig defaultRepoConfig = DynamoRepositoryConfig.builder().domainType(itemClass).build();
        final DynamoDbClient defaultClient = createDefaultDynamoClient(); // use the default dynamo client 
        final ReflectionEntityMapper<T, ID> mapper = createMapper(itemClass);
        
        return new StandardDynamoRepository<>(defaultClient, defaultTableName, mapper, defaultRepoConfig);
    }
    
    /**
     * Creates an enhanced repository instance for interacting with a DynamoDB table.
     * This method uses the provided configuration, table name, entity class, and repository configuration
     * to create an {@link EnhancedDynamoRepository}.
     *
     * @param <T> the type of the entity stored in the repository
     * @param <ID> the type of the entity's identifier
     * @param config the configuration for the DynamoDB client; must not be null
     * @param tableName the name of the DynamoDB table; must not be null
     * @param itemClass the class of the entity stored in the repository; must not be null
     * @param repositoryConfig additional configuration for the repository; must not be null
     * @return an {@link EnhancedDynamoRepository} instance for the specified entity type
     * @throws IllegalArgumentException if any of the parameters are null
     * @since 1.0
     */
    public static <T, ID extends EntityId> EnhancedDynamoRepository<T, ID> createEnhancedRepository(
        DynamoDbClientConfig config, 
        String tableName, 
        Class<T> itemClass, 
        DynamoRepositoryConfig repositoryConfig) {
        
        validateConfig(config);
        final DynamoDbClient client = createDynamoDbClient(config);
        final DynamoDbEnhancedClient enhancedClient = DynamoDbEnhancedClient.builder().dynamoDbClient(client).build();
        final ReflectionEntityMapper<T, ID> mapper = createMapper(itemClass);
        
        return new EnhancedDynamoRepository<>(client, enhancedClient, tableName, itemClass, mapper, repositoryConfig);
    }
    
    /**
     * Creates a default enhanced repository instance for interacting with a DynamoDB table.
     * This method uses the provided entity class to determine the table name and repository configuration.
     * It also creates a default DynamoDB client and a reflection-based entity mapper.
     *
     * @param <T> the type of the entity stored in the repository
     * @param <ID> the type of the entity's identifier
     * @param itemClass the class of the entity stored in the repository; must not be null
     * @param tableName Inttra tables have special prefix semantics which cannot be abstracted in a static @TableName annotation
     * This should be passed from the application for correct resolution
     * @return an {@link EnhancedDynamoRepository} instance for the specified entity type
     * @throws IllegalArgumentException if the {@code itemClass} is null
     * @since 1.0
     */
    public static <T, ID extends EntityId> EnhancedDynamoRepository<T, ID> createDefaultEnhancedRepository(
        final Class<T> itemClass, final String tableName) {
        
        if (itemClass == null) {
            throw new IllegalArgumentException("itemClass must not be null");
        }
        final DynamoRepositoryConfig defaultRepoConfig = DynamoRepositoryConfig.builder().domainType(itemClass).build();
        final ReflectionEntityMapper<T, ID> mapper = createMapper(itemClass);
        final DynamoDbClient defaultClient = createDefaultDynamoClient();
        final DynamoDbEnhancedClient enhancedClient = DynamoDbEnhancedClient.builder().dynamoDbClient(defaultClient).build();        
        
        return new EnhancedDynamoRepository<>(defaultClient, enhancedClient, tableName, itemClass, mapper, defaultRepoConfig);
    }
    
    /**
     * Extracts the table name from the provided entity class.
     * If the class is annotated with {@link Table}, the table name is derived from the annotation.
     * Otherwise, the simple name of the class is used as the table name.
     *
     * @param <T> the type of the entity class
     * @param itemClass the class of the entity; must not be null
     * @return the extracted table name
     * @throws IllegalArgumentException if the {@code itemClass} is null
     * @since 1.0
     */
    private static <T> String extractTableName(final Class<T> itemClass) {
        if (itemClass == null) {
            throw new IllegalArgumentException("itemClass must not be null");
        }
        final Table tableAnnotation = itemClass.getAnnotation(Table.class);
        if (tableAnnotation != null && tableAnnotation.name() != null && !tableAnnotation.name().isEmpty()) {
            return tableAnnotation.name();
        }
        return itemClass.getSimpleName();
    }
    
    /**
     * Creates a reflection-based entity mapper for the specified entity class.
     * This mapper is used to map the entity's fields to the corresponding DynamoDB attributes.
     * The partition key and optional sort key are extracted from the entity class.
     *
     * @param <T> the type of the entity
     * @param <ID> the type of the entity's identifier
     * @param itemClass the class of the entity; must not be null
     * @return a {@link ReflectionEntityMapper} instance for the specified entity type
     * @throws IllegalArgumentException if the {@code itemClass} is null
     * @since 1.0
     */
    public static <T, ID extends EntityId> ReflectionEntityMapper<T, ID> createMapper(final Class<T> itemClass) {
        if (itemClass == null) {
            throw new IllegalArgumentException("itemClass must not be null");
        }
        
        // Extract partition and sort key names
        final String partitionKeyName = DynamoDbKeyExtractor.extractPartitionKeyName(itemClass);
        final String sortKeyName = DynamoDbKeyExtractor.extractSortKeyName(itemClass).orElse(null);
        
        // Create and return the mapper
        return new ReflectionEntityMapper<>(itemClass, partitionKeyName, sortKeyName);
    }
    
    /**
     * Creates a default DynamoDB client with predefined configurations.
     * This client is configured with default region, credentials provider, 
     * connection timeout, socket timeout, and connection acquisition timeout.
     *
     * @return a {@link DynamoDbClient} instance with default configurations
     * @since 1.0
     */
    private static DynamoDbClient createDefaultDynamoClient() {
        var builder = DynamoDbClient.builder()
            .region(DEFAULT_REGION)
            .credentialsProvider(DefaultCredentialsProvider.create())
            .overrideConfiguration(createDefaultOverrideConfig())
            .httpClient(createHttpClient());
        return builder.build();
    }
    
    /**
     * Creates a DynamoDB client using the provided configuration.
     * This method configures the client with the specified region, credentials provider,
     * override configurations, and HTTP client. If an endpoint override is provided,
     * it validates and applies the endpoint to the client.
     *
     * @param config the configuration for the DynamoDB client; must not be null
     * @return a {@link DynamoDbClient} instance configured with the provided settings
     * @throws IllegalArgumentException if the {@code config} is null, or if the region,
     *                                  credentials provider, or endpoint override is invalid
     * @since 1.0
     */
    private static DynamoDbClient createDynamoDbClient(DynamoDbClientConfig config) {
        
        var builder = DynamoDbClient.builder()
            .region(config.getRegion().getRegionDelegate())
            .credentialsProvider(config.getCredentialsProvider().getCredentialProviderDelegate())
            .overrideConfiguration(createOverrideConfig(config))
            .httpClient(config.getHttpClient() != null
                ? config.getHttpClient().getTypedClient()
                : createHttpClient());
        
        if (config.getEndpointOverride() != null) {
            validateEndpoint(config.getEndpointOverride());
            builder.endpointOverride(config.getEndpointOverride());
        }
        
        return builder.build();
    }
    
    /**
     * Creates a {@link ClientOverrideConfiguration} instance using the provided {@link DynamoDbClientConfig}.
     * This method configures the client override settings such as API call timeout, API call attempt timeout,
     * and retry strategy based on the given configuration.
     *
     * @param config the configuration for the DynamoDB client; must not be null
     * @return a {@link ClientOverrideConfiguration} instance configured with the provided settings
     * @throws IllegalArgumentException if the {@code config} is null
     * @since 1.0
     */
    private static ClientOverrideConfiguration createOverrideConfig(DynamoDbClientConfig config) {
        ClientOverrideConfiguration.Builder overrideBuilder = ClientOverrideConfiguration.builder();
        
        Optional.ofNullable(config.getClientExecutionTimeout())
            .ifPresent(overrideBuilder::apiCallTimeout);
        
        Optional.ofNullable(config.getApiCallTimeout())
            .ifPresent(overrideBuilder::apiCallTimeout);
        
        Optional.ofNullable(config.getApiCallAttemptTimeout())
            .ifPresent(overrideBuilder::apiCallAttemptTimeout);
        
        Optional.ofNullable(config.getRetryMode())
            .ifPresent(mode -> overrideBuilder.retryStrategy(RetryMode.valueOf(mode.name())));
        
        return overrideBuilder.build();
    }
    
    /**
     * Creates a default {@link ClientOverrideConfiguration} instance with predefined settings.
     * This configuration includes a standard retry strategy for handling retries.
     *
     * @return a {@link ClientOverrideConfiguration} instance with default settings
     * @since 1.0
     */
    private static ClientOverrideConfiguration createDefaultOverrideConfig() {
        return ClientOverrideConfiguration.builder()
            .retryStrategy(DefaultRetryStrategy.standardStrategyBuilder().build())
            .build();
    }
    
    /**
     * Validates the provided configuration for the DynamoDB client.
     * This method ensures that the configuration, region, and credentials provider are not null.
     *
     * @param config the configuration for the DynamoDB client; must not be null
     * @throws IllegalArgumentException if the {@code config}, {@code config.getRegion()},
     *                                  or {@code config.getCredentialsProvider()} is null
     * @since 1.0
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
     * Validates the provided endpoint URI.
     * This method ensures that the endpoint is not null and is an absolute URI.
     *
     * @param endpoint the endpoint URI to validate; must not be null
     * @throws IllegalArgumentException if the {@code endpoint} is null or not an absolute URI
     * @since 1.0
     */
    private static void validateEndpoint(URI endpoint) {
        if (endpoint == null || !endpoint.isAbsolute()) {
            throw new IllegalArgumentException("Endpoint override must be an absolute URI");
        }
    }
    
    /**
     * Creates an {@link ApacheHttpClient} instance with predefined configurations.
     * This method configures the HTTP client with default settings such as maximum connections,
     * connection timeout, socket timeout, and connection acquisition timeout.
     *
     * @return an {@link ApacheHttpClient} instance configured with default settings
     * @since 1.0
     */
    private static ApacheHttpClient createHttpClient() {
        return (ApacheHttpClient) ApacheHttpClient.builder()
            .maxConnections(DEFAULT_MAX_CONNECTIONS)
            .connectionTimeout(Duration.ofMillis(DEFAULT_CONNECTION_TIMEOUT_MILLIS))
            .socketTimeout(Duration.ofSeconds(DEFAULT_SOCKET_TIMEOUT_SECONDS))
            .connectionAcquisitionTimeout(Duration.ofMillis(DEFAULT_CONNECTION_ACQUISITION_TIMEOUT_MILLIS))
            .build();
    }
}