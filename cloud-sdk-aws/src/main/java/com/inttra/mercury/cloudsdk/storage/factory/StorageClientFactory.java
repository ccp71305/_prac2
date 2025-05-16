package com.inttra.mercury.cloudsdk.storage.factory;

import com.inttra.mercury.cloudsdk.storage.config.AwsStorageConfig;
import com.inttra.mercury.cloudsdk.storage.impl.S3StorageClient;
import com.inttra.mercury.cloudsdk.storage.api.StorageClient;
import com.inttra.mercury.cloudsdk.storage.api.StorageObjectTransferManager;
import com.inttra.mercury.cloudsdk.storage.impl.S3TransferManagerUploader;

import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static com.inttra.mercury.cloudsdk.storage.config.AwsStorageConfig.MULTIPART_UPLOAD_PART_SIZE_MUST_BE_GREATER_THAN_0;
import static com.inttra.mercury.cloudsdk.storage.util.StorageConfigConstants.AWS_STORAGE_CONFIG_MUST_NOT_BE_NULL;

import static com.inttra.mercury.cloudsdk.storage.util.StorageConfigConstants.DEFAULT_THREAD_POOL_SIZE;


/**
 * The StorageClientFactory is a utility class for creating and configuring various storage-related 
 * clients specific to AWS S3. 
 * <p> 
 * It provides factory methods to simplify the initialization and setup 
 * of {@link StorageClient} and {@link StorageObjectTransferManager} instances for interacting with 
 * Amazon S3 storage services.
 * <p>
 * This class contains static methods that enable flexible client creation with different configurations,
 * such as default clients, region-specific clients, and custom-configured clients. 
 * <p> 
 * The methods centralize initialization logic, handle configuration validation, 
 * and abstract away underlying implementation details.
 * <p>
 * The factory is designed to support working with AWS services effectively, providing both general 
 * configurations and advanced features like retry strategies, multipart uploads, and transfer manager setup.
 */

@Slf4j
public class StorageClientFactory {
    
    private StorageClientFactory() {
        // Static factory methods only, no instantiation allowed.
    }
    
    // Main factory methods
    
    /**
     * Creates an instance of {@link StorageClient} configured to interact with Amazon S3 storage service.
     * This method validates the provided configuration, creates an {@link S3Client} based on the configuration,
     * and wraps it with a {@link S3StorageClient} to provide the necessary client functionalities.
     *
     * @param config the AWS S3 configuration settings encapsulated in {@link AwsStorageConfig}.
     *               It includes parameters such as region, credentials, retry strategy, and custom overrides.
     *               Must not be null.
     * @return a {@link StorageClient} instance configured for S3 storage operations.
     * @throws IllegalArgumentException if the provided {@link AwsStorageConfig} is null or invalid.
     */    
    
    public static StorageClient createS3Client(AwsStorageConfig config) {
        validateConfig(config);        
        S3Client s3Client = S3ClientFactory.createConfiguredClient (config);
        return new S3StorageClient(s3Client);
    }
    
    /**
     * Creates a {@link StorageClient} instance configured with default settings to interact 
     * with Amazon S3 storage service. 
     * This method internally initializes an {@link S3StorageClient} using a default-configured {@link S3Client}.
     *
     * @return a {@link StorageClient} instance initialized with default configurations for S3 interactions.
     */
    
    public static StorageClient createDefaultS3Client() {
        
        log.info("Creating S3Client with defaults");
        return new S3StorageClient(S3ClientFactory.createDefaultS3Client());
    }
    
    /**
     * Creates an instance of {@link StorageObjectTransferManager} configured for transferring files
     * to and from Amazon S3 using the settings provided in the {@link AwsStorageConfig}.
     * This method validates the provided configuration and initializes a transfer manager
     * with the specified settings.
     *
     * @param config the AWS S3 configuration settings encapsulated in {@link AwsStorageConfig}.
     *               It must include parameters such as region, credentials, retry strategy,
     *               and any other necessary overrides. Must not be null.
     * @return an instance of {@link StorageObjectTransferManager} configured for S3 file transfer operations.
     * @throws IllegalArgumentException if the provided {@link AwsStorageConfig} is null or invalid.
     */
    public static StorageObjectTransferManager createS3TransferManager(AwsStorageConfig config) {
        validateConfig(config);
        ExecutorService executorService = createExecutorService(config);
        long partSize = determinePartSize(config);
        return new S3TransferManagerUploader(TransferManagerFactory.create(config, executorService),
            executorService, partSize); 
    }
    
    private static void validateConfig(AwsStorageConfig config) {
        if (config == null) {
            throw new IllegalArgumentException(AWS_STORAGE_CONFIG_MUST_NOT_BE_NULL);
        }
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
    
    private static int determineThreadPoolSize(AwsStorageConfig config) {
        return config.getThreadPoolSize() != 0 ?
            config.getThreadPoolSize() : DEFAULT_THREAD_POOL_SIZE;
    }
    
    private static long determinePartSize(AwsStorageConfig config) {
        if (config.getMultipartUploadPartSize() <= 0) {
            throw new IllegalArgumentException(MULTIPART_UPLOAD_PART_SIZE_MUST_BE_GREATER_THAN_0);
        }
        return config.getMultipartUploadPartSize();
    }
    
} // End StorageClientFactory
    
    
    
    
    
    
    
    
    

