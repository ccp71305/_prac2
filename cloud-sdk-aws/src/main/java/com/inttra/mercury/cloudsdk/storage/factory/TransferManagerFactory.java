package com.inttra.mercury.cloudsdk.storage.factory;

import com.inttra.mercury.cloudsdk.Internal;
import com.inttra.mercury.cloudsdk.storage.config.impl.AwsHttpClientWrapper;
import com.inttra.mercury.cloudsdk.storage.util.StorageConfigConstants;
import com.inttra.mercury.cloudsdk.storage.config.AwsStorageConfig;
import com.inttra.mercury.cloudsdk.storage.api.StorageObjectTransferManager;

import com.inttra.mercury.cloudsdk.storage.exception.StorageClientInitializationException;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.http.async.SdkAsyncHttpClient;
import software.amazon.awssdk.http.nio.netty.NettyNioAsyncHttpClient;
import software.amazon.awssdk.services.s3.S3AsyncClient;
import software.amazon.awssdk.transfer.s3.S3TransferManager;

import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * INTERNAL USE ONLY.
 * <p>
 * This class is intended for internal SDK usage. Clients should use {@link StorageClientFactory}
 * instead of accessing this class directly.
 */
@Slf4j
@Internal
public final class TransferManagerFactory implements StorageConfigConstants {
    
    private TransferManagerFactory() {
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
    static S3TransferManager create(AwsStorageConfig config, ExecutorService executorService) {
        
        try {
            S3AsyncClient asyncClient = createAsyncClient(config);
            S3TransferManager transferManager = createTransferManager(asyncClient, executorService);
            logTransferManagerCreation(config);
            return transferManager;
        } catch (Exception e) {
            cleanupResources(executorService);
            throw new StorageClientInitializationException("Failed to initialize S3TransferManager", e);
        }
    }
    
    private static S3AsyncClient createAsyncClient(AwsStorageConfig config) {
        validateAsyncConfig(config);
        return S3AsyncClient.builder()
            .region(config.getRegion().getRegionDelegate())
            .endpointOverride(config.getEndpointOverride())
            .credentialsProvider(config.getCredentialsProvider().getCredentialProviderDelegate())
            .httpClient(resolveAsyncHttpClient(config))
            .build();
    }
    
    private static void validateAsyncConfig(AwsStorageConfig config) {
        if (!config.isUseAsyncClient()) {
            throw new IllegalArgumentException("S3TransferManager requires async HTTP client configuration. Use withAsyncClient() in the config builder.");
        }
    }
    
    static SdkAsyncHttpClient resolveAsyncHttpClient(AwsStorageConfig config) {
        if (config.getHttpClient() != null && config.getHttpClient().isAsync()) {
            return ((AwsHttpClientWrapper) config.getHttpClient()).<SdkAsyncHttpClient>getTypedClient();
        }
        return AwsHttpClientWrapper.defaultAsyncClient().<SdkAsyncHttpClient>getTypedClient();
    }
    
    private static S3TransferManager createTransferManager(S3AsyncClient asyncClient,
                                                           ExecutorService executorService) {
        return S3TransferManager.builder()
            .s3Client(asyncClient)
            .executor(executorService)
            .build();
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
    
    
}
