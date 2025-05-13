package com.inttra.mercury.cloudsdk.storage.factory;

import com.inttra.mercury.cloudsdk.storage.api.StorageConfigConstants;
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
 * Utility class responsible for creating and configuring instances of {@code S3Client}.
 * Provides methods to generate customized Amazon S3 clients based on provided configurations
 * or defaults.
 *
 * This class cannot be instantiated as it is designed to act as a utility helper.
 */
@Slf4j
public final class S3ClientCreator implements StorageConfigConstants {
    
    private S3ClientCreator() {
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
    public static S3Client createConfiguredClient(AwsStorageConfig config) {
        return S3Client.builder()
            .region(config.getRegion().getRegionDelegate())
            .credentialsProvider(config.getCredentialsProvider().getCredentialProviderDelegate())
            .endpointOverride(config.getEndpointOverride())
            .overrideConfiguration(createOverrideConfig(config))
            .httpClient(config.getHttpClient() !=null ? (SdkHttpClient) config.getHttpClient() : createHttpClient())
            .requestChecksumCalculation(RequestChecksumCalculation.WHEN_SUPPORTED)
            .build();
    }
    
    /**
     * Creates a default instance of {@link S3Client} configured for the specified AWS {@link Region}.
     *
     * This method initializes an S3 client with a default configuration, including the specified region,
     * default credentials provider, and a default HTTP client.
     *
     * @param region the AWS region to configure the S3 client for. This parameter must not be null and is 
     *               used to set the region in which the S3 client will operate.
     * @return a fully configured {@link S3Client} instance with default settings for the specified region.
     * @throws IllegalArgumentException if the provided region is null.
     */
    public static S3Client createDefaultS3Client(Region region) {
        return S3Client.builder()
            .region(region)
            .credentialsProvider(DefaultCredentialsProvider.create())
            .httpClient(UrlConnectionHttpClient.create())
            .build();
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
    public static S3Client createDefaultS3Client(AwsStorageConfig config) {
        try {
            return S3Client.builder()
                .region(DEFAULT_REGION)
                .credentialsProvider(DefaultCredentialsProvider.create())
                .overrideConfiguration(createDefaultRetryConfig())
                .httpClient(config.getHttpClient() !=null ? (SdkHttpClient) config.getHttpClient() : createHttpClient())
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
    public static S3Client createDefaultS3Client() {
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
            throw new IllegalArgumentException("Retry strategy must not be null");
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