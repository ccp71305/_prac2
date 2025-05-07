package com.inttra.mercury.cloudsdk.storage.factory;

import com.inttra.mercury.cloudsdk.storage.config.StorageClientConfig;
import com.inttra.mercury.cloudsdk.storage.service.client.S3StorageClient;
import com.inttra.mercury.cloudsdk.storage.service.StorageClient;
import com.inttra.mercury.cloudsdk.storage.service.StorageObjectTransferManager;
import com.inttra.mercury.cloudsdk.storage.service.client.S3TransferManagerUploader;

import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.nio.netty.NettyNioAsyncHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.StandardRetryStrategy;
import software.amazon.awssdk.services.s3.S3AsyncClient;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.transfer.s3.S3TransferManager;
import software.amazon.awssdk.utils.Validate;

import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import lombok.extern.slf4j.Slf4j;
/**
 * The factory pattern provides an easy way to create different variants of storage clients 
 * with the appropriate configuration
 * 
 * Note: Examples of retryable errors are:
 * socket timeouts, 
 * service-side throttling, 
 * concurrency 
 * optimistic lock failures, 
 * transient service errors.
 */
@Slf4j
public class StorageClientFactory {
    
    public static final Region DEFAULT_REGION  = Region.US_EAST_1;
    private static final int DEFAULT_THREAD_POOL_SIZE = Runtime.getRuntime().availableProcessors();
    private static final long DEFAULT_PART_SIZE = 5L * 1024 * 1024; // 5MB
    private static final int DEFAULT_MAX_CONNECTIONS = 50;
    private static final int DEFAULT_CONNECTION_TIMEOUT_SECONDS = 10;
    private static final int DEFAULT_SOCKET_TIMEOUT_SECONDS = 30;
    private static final int DEFAULT_CONNECTION_ACQUISITION_TIMEOUT_SECONDS = 10;
    
    
    private StorageClientFactory() {
        // Utility class; prevent instantiation
    }
    
    /**
     * Creates and returns an instance of the {@link StorageClient} that interacts with an S3-compatible storage system. 
     * This method configures the S3 client based on the provided {@link StorageClientConfig}.
     *
     * @param config the configuration object containing settings such as AWS region, credentials, retry strategy, 
     *               endpoint override, and additional client behavior options. Must not be null.
     * @return a properly configured instance of {@link StorageClient} for interacting with the storage system.
     * @throws IllegalArgumentException if the provided configuration is null or invalid.
     */
    public static StorageClient createS3Client(StorageClientConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("StorageClientConfig must not be null");
        }
        ClientOverrideConfiguration overrideConfig = buildClientOverrideConfig(config);
        S3Client s3Client = buildS3Client(config, overrideConfig);
        return new S3StorageClient(s3Client);
    }
    
    /**
     * Creates a {@link StorageClient} instance configured with the provided {@link StorageClientConfig}
     * and using a default retry strategy for handling failed requests.
     *
     * @param config the configuration object containing settings such as region, credentials,
     *               and other storage client behavior options. Must not be null.
     * @return an instance of {@link StorageClient} configured with the default retry strategy.
     * @throws IllegalArgumentException if the provided configuration is null.
     */
    public static StorageClient createWithDefaultRetryStrategy(StorageClientConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("StorageClientConfig must not be null");
        }
        log.info("Creating S3 client with default RetryStrategy");
        ClientOverrideConfiguration overrideConfig = buildDefaultRetryConfig();
        return new S3StorageClient(buildDefaultS3Client(overrideConfig));
    }
    
    /**
     * Creates and initializes an instance of {@link StorageObjectTransferManager} for managing
     * S3 transfer operations, such as uploads and downloads. This method configures the transfer 
     * manager using the given {@link StorageClientConfig}, including settings for thread pooling, 
     * part sizes for multipart uploads, and other transfer-related properties.
     *
     * @param config the configuration object containing settings such as region, credentials, 
     *               retry strategy, thread pool size, multipart upload part size, and optional 
     *               endpoint overrides. Must not be null.
     * @return a properly configured instance of {@link StorageObjectTransferManager}.
     * @throws IllegalArgumentException if the provided configuration is null.
     * @throws StorageClientInitializationException if initialization of the transfer manager fails.
     */
    public static StorageObjectTransferManager createS3TransferManager(StorageClientConfig config) {
        Validate.notNull(config, "StorageClientConfig must not be null");
        
        ExecutorService executorService = createExecutorService(config);
        try {
            long partSize = determinePartSize(config);
            S3AsyncClient s3AsyncClient = buildS3AsyncClient(config);
            S3TransferManager transferManager = buildTransferManager(s3AsyncClient, executorService);
            
            logTransferManagerCreation(config);
            
            return new S3TransferManagerUploader(transferManager, executorService, partSize);
        } catch (Exception e) {
            cleanupResources(executorService);
            throw new StorageClientInitializationException("Failed to initialize S3TransferManager", e);
        }
    }
    
    /**
     * Creates and returns a default instance of {@link StorageClient} configured with the provided AWS {@link Region}.
     * This method initializes an {@link S3Client} with default credentials, a default HTTP client, and the specified region.
     *
     * @param region the AWS region where the S3 client will operate. Must not be null.
     * @return a properly configured instance of {@link StorageClient} for interacting with the storage system.
     */
    public static StorageClient createDefault(Region region) {
        log.info("Creating default S3Client with region={}", region);
        S3Client s3Client = S3Client.builder()
            .region(region)
            .credentialsProvider(DefaultCredentialsProvider.create())
            .httpClient(UrlConnectionHttpClient.create())
            .build();
        return new S3StorageClient(s3Client);
    }
    
    /**
     * Constructs a {@link ClientOverrideConfiguration} instance based on the provided {@link StorageClientConfig}.
     * This method configures client override settings such as the retry strategy and request timeout duration.
     *
     * @param config the {@link StorageClientConfig} containing configuration details, including retry strategy
     *               and client execution timeout. Must not be null.
     * @return a {@link ClientOverrideConfiguration} instance configured with the specified settings.
     */
    private static ClientOverrideConfiguration buildClientOverrideConfig(StorageClientConfig config) {
        return ClientOverrideConfiguration.builder()
            .retryStrategy(config.getRetryStrategy())
            .apiCallTimeout(config.getClientExecutionTimeout())
            .build();
    }
    
    /**
     * Builds and configures an instance of {@link S3Client} using the provided {@link StorageClientConfig} and
     * {@link ClientOverrideConfiguration}.
     *
     * @param config the configuration object containing settings such as region, credentials provider, and optional endpoint override.
     *               Must not be null. These settings are applied to configure the S3 client.
     * @param overrideConfig the additional configuration object for overriding client behavior, such as retry strategies and timeouts.
     *                       Must not be null.
     * @return a properly configured instance of {@link S3Client} for interacting with the S3 service.
     */
    private static S3Client buildS3Client(StorageClientConfig config, ClientOverrideConfiguration overrideConfig) {
        return S3Client.builder()
            .region(config.getRegion())
            .endpointOverride(config.getEndpointOverride())
            .credentialsProvider(config.getCredentialsProvider())
            .overrideConfiguration(overrideConfig)
            .requestChecksumCalculation(RequestChecksumCalculation.WHEN_SUPPORTED)
            .build();
    }
    
    /**
     * Builds a default {@link ClientOverrideConfiguration} instance with a standard retry strategy.
     * The configuration is designed to handle request retries with predefined settings 
     * suitable for general use cases.
     *
     * @return a {@link ClientOverrideConfiguration} instance configured with a standard retry strategy.
     */
    private static ClientOverrideConfiguration buildDefaultRetryConfig() {
        return ClientOverrideConfiguration.builder()
            .retryStrategy(StandardRetryStrategy.builder().build())
            .build();
    }
    
    /**
     * Builds and configures a default instance of {@link S3Client} with the specified 
     * {@link ClientOverrideConfiguration}. The S3 client is pre-configured to use a default 
     * region, a default credentials provider, an HTTP client, and any additional override 
     * settings provided in the configuration.
     * The ApacheHttpClient is most suited for S3 sync operations and provides a lot of 
     * configuration options for tuning performance and behavior.
     *
     * @param overrideConfig the {@link ClientOverrideConfiguration} instance containing 
     *                       additional settings for modifying client behavior, such as 
     *                       retry strategies and timeout options. Must not be null.
     * @return a properly configured {@link S3Client} instance for interacting with the 
     *         Amazon S3 service.
     * @throws StorageClientInitializationException if the S3 client cannot be created 
     *         due to a misconfiguration or other initialization error.
     */
    
    
    private static S3Client buildDefaultS3Client(ClientOverrideConfiguration overrideConfig) {
        try {
            return S3Client.builder()
                .region(DEFAULT_REGION)
                .credentialsProvider(DefaultCredentialsProvider.create())
                .overrideConfiguration(overrideConfig)
                .httpClient(buildHttpClient())
                .build();
        } catch (S3Exception e) {
            log.error("Failed to build default S3 client", e);
            throw new StorageClientInitializationException("Error creating default S3 client", e);
        }
    }
    
    /**
     * Constructs and configures a new instance of {@link ApacheHttpClient} with predefined
     * settings for maximum connections, connection timeout, socket timeout, and
     * connection acquisition timeout. These settings ensure optimized HTTP client
     * performance for interacting with external services.
     *
     * @return a fully configured {@link ApacheHttpClient} instance ready for making HTTP requests.
     */
    private static ApacheHttpClient buildHttpClient() {
        return (ApacheHttpClient) ApacheHttpClient.builder()
            .maxConnections(DEFAULT_MAX_CONNECTIONS)
            .connectionTimeout(Duration.ofSeconds(DEFAULT_CONNECTION_TIMEOUT_SECONDS))
            .socketTimeout(Duration.ofSeconds(DEFAULT_SOCKET_TIMEOUT_SECONDS))
            .connectionAcquisitionTimeout(Duration.ofSeconds(DEFAULT_CONNECTION_ACQUISITION_TIMEOUT_SECONDS))
            .build();
    }
    
    
    /**
     * Builds and returns an instance of {@link S3TransferManager}, which manages S3 transfer operations
     * such as multipart uploads and downloads. This method configures the transfer manager using the
     * provided asynchronous S3 client and executor service.
     *
     * @param s3AsyncClient the {@link S3AsyncClient} instance used for making asynchronous S3 requests.
     *                      Must not be null.
     * @param executorService the {@link ExecutorService} instance used for handling parallel transfer tasks.
     *                        Must not be null.
     * @return a properly configured instance of {@link S3TransferManager} for managing S3 transfer operations.
     * @throws NullPointerException if either {@code s3AsyncClient} or {@code executorService} is null.
     */
    private static S3TransferManager buildTransferManager(S3AsyncClient s3AsyncClient,
                                                          ExecutorService executorService) {
        return S3TransferManager.builder()
            .s3Client(s3AsyncClient)
            .executor(executorService)
            .build();
    }
    
    /**
     * Creates and initializes an {@link ExecutorService} configured with a fixed thread pool size 
     * to manage concurrent tasks, based on the provided {@link StorageClientConfig}.
     * If the provided configuration does not specify a thread pool size, a default value is used.
     *
     * @param config the configuration object that specifies the thread pool size and other 
     *               related settings. Must not be null.
     * @return an {@link ExecutorService} instance pre-configured with a fixed thread pool and
     *         custom thread naming to handle parallel workloads efficiently.
     */
    private static ExecutorService createExecutorService(StorageClientConfig config) {
        int threadPoolSize = config.getThreadPoolSize() != 0 ? config.getThreadPoolSize() : DEFAULT_THREAD_POOL_SIZE;
        
        AtomicInteger threadCount = new AtomicInteger(1);
        return Executors.newFixedThreadPool(threadPoolSize,
            r -> {
                Thread thread = new Thread(r);
                thread.setName("s3-transfer-" + threadCount.getAndIncrement());
                thread.setDaemon(true);
                return thread;
            });
    }
    
    /**
     * Builds and configures an instance of {@link S3AsyncClient} using the provided {@link StorageClientConfig}.
     * The asynchronous S3 client is optimized for high throughput and uses a Netty-based HTTP client with
     * non-blocking I/O to handle requests.
     *
     * @param config the configuration object containing settings such as the AWS region, credentials provider,
     *               endpoint override, and other client customization. Must not be null.
     * @return a fully configured {@link S3AsyncClient} instance, ready for asynchronous interaction with the S3 service.
     */
    private static S3AsyncClient buildS3AsyncClient(StorageClientConfig config) {
        return S3AsyncClient.builder()
            .region(config.getRegion())
            .endpointOverride(config.getEndpointOverride())
            .credentialsProvider(config.getCredentialsProvider())
             /*
             S3TransferManager is non-blocking and async by nature. 
             It is optimized for high throughput and to work with Netty
             */
            .httpClientBuilder(NettyNioAsyncHttpClient.builder()
                .maxConcurrency(100)
                .connectionTimeout(Duration.ofSeconds(10)))
            .build();
    }
    
    private static long determinePartSize(StorageClientConfig config) {
        long partSize = config.getMultipartUploadPartSize();
        return partSize <= 0 ? DEFAULT_PART_SIZE : partSize;
    }
    
    private static void logTransferManagerCreation(StorageClientConfig config) {
        log.info("Creating S3TransferManager with region: {}, endpoint: {}, threadPool: {}",
            config.getRegion(),
            config.getEndpointOverride(),
            config.getThreadPoolSize() != 0 ?
                config.getThreadPoolSize() : DEFAULT_THREAD_POOL_SIZE);
    }
    
    /**
     * Shuts down the provided {@link ExecutorService}, ensuring proper termination of its tasks.
     * Attempts graceful shutdown and forces shutdown if the tasks do not terminate within the
     * specified timeout. Logs an error message if the shutdown process fails.
     *
     * @param executorService the {@link ExecutorService} to be shut down. Can be null, in which case 
     *                        the method does nothing.
     */
    private static void cleanupResources(ExecutorService executorService) {
        if (executorService != null) {
            executorService.shutdown();
            try {
                if (!executorService.awaitTermination(60, TimeUnit.SECONDS)) {
                    executorService.shutdownNow();
                    if (!executorService.awaitTermination(60, TimeUnit.SECONDS)) {
                        log.error("ExecutorService did not terminate");
                    }
                }
            } catch (InterruptedException ie) {
                executorService.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }        
    }
}
    
    /**
     * Exception thrown when transfer manager initialization fails.
     */
    class StorageClientInitializationException extends RuntimeException {
        public StorageClientInitializationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
    
    
    
    
    
    
    

