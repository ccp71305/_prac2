package com.inttra.mercury.cloudsdk.storage.service;


import software.amazon.awssdk.transfer.s3.model.FileDownload;
import software.amazon.awssdk.transfer.s3.model.FileUpload;

import java.io.File;

/**
 * Use a CRT based S3 Client for TransferManager
 */
public interface TransferManager {
    FileUpload uploadFile(String bucketName, String key, File file);
    FileDownload downloadFile(String bucketName, String key, File destinationFile);
    void cancelAllTransfers();
}
