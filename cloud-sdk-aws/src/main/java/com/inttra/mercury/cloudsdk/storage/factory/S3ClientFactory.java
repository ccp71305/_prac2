package com.inttra.mercury.cloudsdk.storage.factory;

import com.inttra.mercury.cloudsdk.Internal;
import com.inttra.mercury.cloudsdk.storage.util.StorageConfigConstants;
import com.inttra.mercury.cloudsdk.storage.config.AwsStorageConfig;
import com.inttra.mercury.cloudsdk.storage.exception.StorageClientInitializationException;

import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.StandardRetryStrategy;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.time.Duration;

/**
 * INTERNAL USE ONLY.
 * <p>
 * This class is intended for internal SDK usage. Clients should use {@link StorageClientFactory}
 * instead of accessing this class directly.
 */
@Slf4j
@Internal
final class S3ClientFactory implements StorageConfigConstants {
    
    private S3ClientFactory() {
        // Utility class
    }
    
    /**
     * Creates and configures an instance of {@link S3Client} using the specified AWS storage configuration.
     *
     * This method initializes an S3 client by applying the provided configuration settings, including region, 
     * credentials, endpoint override, HTTP client, and additional override settings.
     *
     * @param config the {@link AwsStorageConfig} containing the configuration details for setting up the S3Client.
     *               It includes settings such as the region, endpoint override, credential provider, retry strategy,
     *               and HTTP client.
     * @return a fully configured instance of {@link S3Client}.
     */
    static S3Client createConfiguredClient(AwsStorageConfig config) {
        return S3Client.builder()
            .region(config.getRegion().getRegionDelegate())
            .credentialsProvider(config.getCredentialsProvider().getCredentialProviderDelegate())
            .endpointOverride(config.getEndpointOverride())
            .overrideConfiguration(createOverrideConfig(config))
            .httpClient(config.getHttpClient() !=null ? config.getHttpClient().<SdkHttpClient>getTypedClient()
                : createHttpClient())
            .requestChecksumCalculation(RequestChecksumCalculation.WHEN_SUPPORTED)
            .build();
    }
    
    /**
     * Creates a default instance of {@link S3Client} configured for the specified AWS {@link Region}.
     * <p>
     * This method initializes an S3 client with a default configuration, including the specified region,
     * default credentials provider, and a default HTTP client.
     *
     * @param region the AWS region to configure the S3 client for. This parameter must not be null and is 
     *               used to set the region in which the S3 client will operate.
     * @return a fully configured {@link S3Client} instance with default settings for the specified region.
     * <p> 
     * Note that the default used by the SDK, for sync operations, when no Http client is specified is the 
     * URLConnectionHttpClient. This is suitable for basic and low-throughput use cases and has 
     * limited configurability compared to ApacheHttpClient
     * @throws IllegalArgumentException if the provided region is null.
     */
    static S3Client createDefaultS3Client(Region region) {
        if (region == null) {
            throw new IllegalArgumentException("Region cannot be null");
        }
        return S3Client.builder()
            .region(region)
            .credentialsProvider(DefaultCredentialsProvider.create())
            .httpClient(getDefaultHttpClient())
            .build();
    }
    
    private static SdkHttpClient getDefaultHttpClient() {
        return UrlConnectionHttpClient.create();
    }
    
    
    /**
     * Creates a default instance of {@link S3Client} configured using the provided {@link AwsStorageConfig}.
     *
     * This method initializes an S3 client using default region, default credentials provider,
     * retry configuration, and an HTTP client based on the provided configuration.
     *
     * @param config the {@link AwsStorageConfig} containing configuration details for setting up the client,
     *               such as HTTP client and other connection settings.
     * @return a fully configured instance of {@link S3Client}.
     * @throws StorageClientInitializationException if the S3 client initialization fails.
     */
    static S3Client createDefaultS3Client(AwsStorageConfig config) {
        try {
            return S3Client.builder()
                .region(DEFAULT_REGION)
                .credentialsProvider(DefaultCredentialsProvider.create())
                .overrideConfiguration(createDefaultRetryConfig())
                .httpClient(config.getHttpClient() !=null ? config.getHttpClient().<SdkHttpClient>getTypedClient() : createHttpClient())
                .build();
        } catch (S3Exception e) {
            log.error("Failed to build default S3 client", e);
            throw new StorageClientInitializationException("Error creating default S3 client", e);
        }
    }
    
    /**
     * Creates and configures a default instance of {@link S3Client}.
     *
     * This method initializes an S3 client with default settings, including the default region,
     * default credentials provider, retry configuration, and HTTP client.
     *
     * @return a fully configured instance of {@link S3Client} with default settings.
     * @throws StorageClientInitializationException if the initialization of the S3 client fails.
     */
    static S3Client createDefaultS3Client() {
        try {
            return S3Client.builder()
                .region(DEFAULT_REGION)
                .credentialsProvider(DefaultCredentialsProvider.create())
                .overrideConfiguration(createDefaultRetryConfig())
                .httpClient(createHttpClient())
                .build();
        } catch (S3Exception e) {
            log.error("Failed to build default S3 client", e);
            throw new StorageClientInitializationException("Error creating default S3 client", e);
        }
    }
    
    private static ClientOverrideConfiguration createOverrideConfig(AwsStorageConfig config) {
        if(config.getRetryStrategy() == null) {
            log.warn("No retry strategy configured, using default StandardRetryStrategy");
            return ClientOverrideConfiguration.builder()
                .retryStrategy(StandardRetryStrategy.builder().build())
                .apiCallTimeout(config.getClientExecutionTimeout())
                .build();
        }
        return ClientOverrideConfiguration.builder()
            .retryStrategy(config.getRetryStrategy())
            .apiCallTimeout(config.getClientExecutionTimeout())
            .build();
    }
    
    private static ClientOverrideConfiguration createDefaultRetryConfig() {
        return ClientOverrideConfiguration.builder()
            .retryStrategy(StandardRetryStrategy.builder().build())
            .build();
    }
    
    private static ApacheHttpClient createHttpClient() {
        return (ApacheHttpClient) ApacheHttpClient.builder()
            .maxConnections(DEFAULT_MAX_CONNECTIONS)
            .connectionTimeout(Duration.ofSeconds(DEFAULT_CONNECTION_TIMEOUT_MILLIS))
            .socketTimeout(Duration.ofSeconds(DEFAULT_SOCKET_TIMEOUT_SECONDS))
            .connectionAcquisitionTimeout(Duration.ofMinutes(DEFAULT_CONNECTION_ACQUISITION_TIMEOUT_MILLIS))
            .build();
    }
}