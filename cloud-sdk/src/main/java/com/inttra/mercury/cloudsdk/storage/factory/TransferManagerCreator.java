package com.inttra.mercury.cloudsdk.storage.factory;

import com.inttra.mercury.cloudsdk.storage.api.StorageConfigConstants;
import com.inttra.mercury.cloudsdk.storage.config.AwsStorageConfig;
import com.inttra.mercury.cloudsdk.storage.api.StorageObjectTransferManager;


import com.inttra.mercury.cloudsdk.storage.exception.StorageClientInitializationException;
import com.inttra.mercury.cloudsdk.storage.impl.S3TransferManagerUploader;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.http.async.SdkAsyncHttpClient;
import software.amazon.awssdk.http.nio.netty.NettyNioAsyncHttpClient;
import software.amazon.awssdk.services.s3.S3AsyncClient;
import software.amazon.awssdk.transfer.s3.S3TransferManager;

import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Utility class responsible for creating and configuring instances of 
 * {@link StorageObjectTransferManager} for S3-based file transfer operations.
 * The creation process involves setting up the necessary parts such as 
 * {@link S3AsyncClient}, {@link S3TransferManager}, and executor services.
 *
 * This class leverages the provided {@link AwsStorageConfig} for configuring 
 * region, credential provider, endpoint, thread pool size, multipart file upload 
 * settings, and other related parameters. It ensures that the configured components 
 * adhere to the requirements defined by the storage configuration.
 * <p>
 * This class is not meant to be instantiated directly, as it only includes static 
 * utility methods.
 * <p>
 * Key responsibilities:
 * - Constructing an instance of {@link S3AsyncClient} for performing AWS S3 operations.
 * - Initializing a thread pool executor service tailored to the thread pool size specified 
 *   in the provided configuration.
 * - Creating an instance of {@link S3TransferManager} using the configured client and executor service.
 * - Determining optimal part sizes for multipart upload operations based on configuration 
 *   or default constants.
 * - Logging details related to the initialization of the transfer manager.
 * - Safely managing resources by shutting down executor services in case of initialization 
 *   failure.
 * <p>
 * Exceptions:
 * Throws {@link StorageClientInitializationException} if initializing the transfer manager
 * fails due to invalid configuration or unexpected runtime issues.
 */
@Slf4j
public final class TransferManagerCreator implements StorageConfigConstants {
    
    private TransferManagerCreator() {
        // Utility class
    }
    
    /**
     * Creates and initializes an instance of {@link StorageObjectTransferManager}
     * configured for performing file transfers to and from AWS S3.
     * The method prepares all necessary components, including an executor service, 
     * asynchronous S3 client, and transfer manager. If an exception occurs during initialization, 
     * it cleans up allocated resources before throwing a {@link StorageClientInitializationException}.
     *
     * @param config the AWS storage configuration containing the settings required
     *               for initializing the transfer manager, such as region, credentials,
     *               endpoint, retry strategy, and part size for multipart uploads.
     * @return a fully configured {@link StorageObjectTransferManager} instance 
     *         ready to perform file upload and download operations.
     * @throws StorageClientInitializationException if any error occurs during initialization. 
     */
    public static StorageObjectTransferManager create(AwsStorageConfig config) {
        ExecutorService executorService = createExecutorService(config);
        try {
            S3AsyncClient asyncClient = createAsyncClient(config);
            S3TransferManager transferManager = createTransferManager(asyncClient, executorService);
            long partSize = determinePartSize(config);
            
            logTransferManagerCreation(config);
            return new S3TransferManagerUploader(transferManager, executorService, partSize);
        } catch (Exception e) {
            cleanupResources(executorService);
            throw new StorageClientInitializationException("Failed to initialize S3TransferManager", e);
        }
    }
    
    private static S3AsyncClient createAsyncClient(AwsStorageConfig config) {
        return S3AsyncClient.builder()
            .region(config.getRegion().getRegionDelegate())
            .endpointOverride(config.getEndpointOverride())
            .credentialsProvider(config.getCredentialsProvider().getCredentialProviderDelegate())
            .httpClient(config.getHttpClient() != null ? (SdkAsyncHttpClient) config.getHttpClient() 
                : createAsyncHttpClient())
            .build();
    }
    
    private static ExecutorService createExecutorService(AwsStorageConfig config) {
        int threadPoolSize = determineThreadPoolSize(config);
        AtomicInteger threadCount = new AtomicInteger(1);
        
        return Executors.newFixedThreadPool(threadPoolSize, r -> {
            Thread thread = new Thread(r);
            thread.setName("s3-transfer-" + threadCount.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        });
    }
    
    private static S3TransferManager createTransferManager(S3AsyncClient asyncClient,
                                                           ExecutorService executorService) {
        return S3TransferManager.builder()
            .s3Client(asyncClient)
            .executor(executorService)
            .build();
    }
    
    private static int determineThreadPoolSize(AwsStorageConfig config) {
        return config.getThreadPoolSize() != 0 ?
            config.getThreadPoolSize() : DEFAULT_THREAD_POOL_SIZE;
    }
    
    private static long determinePartSize(AwsStorageConfig config) {
        return config.getMultipartUploadPartSize() <= 0 ?
            DEFAULT_PART_SIZE : config.getMultipartUploadPartSize();
    }
    
    private static void cleanupResources(ExecutorService executorService) {
        if (executorService != null) {
            executorService.shutdown();
            try {
                if (!executorService.awaitTermination(DEFAULT_SHUTDOWN_TIMEOUT_MILLIS,
                    TimeUnit.SECONDS)) {
                    executorService.shutdownNow();
                    if (!executorService.awaitTermination(DEFAULT_SHUTDOWN_TIMEOUT_MILLIS,
                        TimeUnit.SECONDS)) {
                        log.error("ExecutorService did not terminate");
                    }
                }
            } catch (InterruptedException ie) {
                executorService.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }
    
    private static void logTransferManagerCreation(AwsStorageConfig config) {
        log.info("Creating S3TransferManager with region: {}, endpoint: {}, threadPool: {}",
            config.getRegion(),
            config.getEndpointOverride(),
            config.getThreadPoolSize() != 0 ?
                config.getThreadPoolSize() : DEFAULT_THREAD_POOL_SIZE);
    }
    
    private static NettyNioAsyncHttpClient createAsyncHttpClient() {
        return (NettyNioAsyncHttpClient) NettyNioAsyncHttpClient.builder()
            .connectionTimeout(Duration.ofSeconds(DEFAULT_CONNECTION_TIMEOUT_MILLIS))
            .maxConcurrency(DEFAULT_MAX_ASYNC_CONCURRENCY)
            .connectionAcquisitionTimeout(Duration.ofSeconds(DEFAULT_CONNECTION_ACQUISITION_TIMEOUT_MILLIS))
            .tlsNegotiationTimeout(Duration.ofMillis(DEFAULT_TLS_NEGOTIATION_TIMEOUT_MILLIS))
            .build();
    }
}
