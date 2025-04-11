package com.inttra.mercury.cloudsdk.storage.factory;

import com.inttra.mercury.cloudsdk.storage.config.StorageClientConfig;
import com.inttra.mercury.cloudsdk.storage.service.client.S3StorageClient;
import com.inttra.mercury.cloudsdk.storage.service.client.S3TransferManager;
import com.inttra.mercury.cloudsdk.storage.service.StorageClient;
import com.inttra.mercury.cloudsdk.storage.service.TransferManager;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * The factory pattern provides an easy way to create different variants of storage clients 
 * with the appropriate configuration
 */
public class StorageClientFactory {
    public static StorageClient createS3Client(StorageClientConfig config) {
        S3Client s3Client = S3Client.builder()
            .region(config.getRegion())
            .endpointOverride(config.getEndpointOverride())
            .credentialsProvider(config.getCredentialsProvider())
            .overrideConfiguration(b -> b
                .apiCallTimeout(config.getClientExecutionTimeout()))
            .requestChecksumCalculation(RequestChecksumCalculation.WHEN_SUPPORTED)
            .build();
        
        return new S3StorageClient(s3Client);
    }
    
    
    
    public static TransferManager createS3TransferManager(StorageClientConfig config) {
        S3Client s3Client = S3Client.builder()
            // Configuration...
            .build();
        
        return new S3TransferManager(s3Client);
    }
}
