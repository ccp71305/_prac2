package com.inttra.mercury.cloudsdk.storage.api;

import java.io.File;

/**
 * Use a CRT-based S3 Client for StorageObjectTransferManager
 */
public interface StorageObjectTransferManager {
    void uploadFile(String bucketName, String key, File file);
    void downloadFile(String bucketName, String key, File destinationFile);    
}
