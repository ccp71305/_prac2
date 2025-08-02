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
    
    public static <T, ID extends EntityId> EnhancedDynamoRepository<T, ID> createDefaultEnhancedRepository(
        final Class<T> itemClass) {
        
        if (itemClass == null) {
            throw new IllegalArgumentException("itemClass must not be null");
        }
        final String defaultTableName = extractTableName(itemClass);
        final DynamoRepositoryConfig defaultRepoConfig = DynamoRepositoryConfig.builder().domainType(itemClass).build();
        final ReflectionEntityMapper<T, ID> mapper = createMapper(itemClass);
        final DynamoDbClient defaultClient = createDefaultDynamoClient();
        final DynamoDbEnhancedClient enhancedClient = DynamoDbEnhancedClient.builder().dynamoDbClient(defaultClient).build();        
        
        return new EnhancedDynamoRepository<>(defaultClient, enhancedClient, defaultTableName, itemClass, mapper, defaultRepoConfig);
    }
    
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
    
    private static DynamoDbClient createDefaultDynamoClient() {
        var builder = DynamoDbClient.builder()
            .region(DEFAULT_REGION)
            .credentialsProvider(DefaultCredentialsProvider.create())
            .overrideConfiguration(createDefaultOverrideConfig())
            .httpClient(createHttpClient());
        return builder.build();
    }
    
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
    
    private static ClientOverrideConfiguration createDefaultOverrideConfig() {
        return ClientOverrideConfiguration.builder()
            .retryStrategy(DefaultRetryStrategy.standardStrategyBuilder().build())
            .build();
    }
    
    private static void validateConfig(DynamoDbClientConfig config) {
        if (config == null)
            throw new IllegalArgumentException("DynamoDbClientConfig must not be null");
        if (config.getRegion() == null)
            throw new IllegalArgumentException("Region must not be null");
        if (config.getCredentialsProvider() == null)
            throw new IllegalArgumentException("CredentialsProvider must not be null");
    }
    
    private static void validateEndpoint(URI endpoint) {
        if (endpoint == null || !endpoint.isAbsolute()) {
            throw new IllegalArgumentException("Endpoint override must be an absolute URI");
        }
    }
    
    private static ApacheHttpClient createHttpClient() {
        return (ApacheHttpClient) ApacheHttpClient.builder()
            .maxConnections(DEFAULT_MAX_CONNECTIONS)
            .connectionTimeout(Duration.ofMillis(DEFAULT_CONNECTION_TIMEOUT_MILLIS))
            .socketTimeout(Duration.ofSeconds(DEFAULT_SOCKET_TIMEOUT_SECONDS))
            .connectionAcquisitionTimeout(Duration.ofMillis(DEFAULT_CONNECTION_ACQUISITION_TIMEOUT_MILLIS))
            .build();
    }
}