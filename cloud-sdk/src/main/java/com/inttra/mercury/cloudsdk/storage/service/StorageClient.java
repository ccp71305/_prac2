package com.inttra.mercury.cloudsdk.storage.service;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.time.Duration;
import java.util.List;

/**
 * This interface defines the core operations for interacting with storage systems. 
 * It abstracts the details of S3-specific SDK calls while providing a comprehensive set of operations.
 */
public interface StorageClient {
    // Bucket operations
    void createBucket(String bucketName);
    void deleteBucket(String bucketName);
    List<String> listBuckets();
    boolean bucketExists(String bucketName);
    
    // Object operations
    void putObject(String bucketName, String key, byte[] content);
    void putObject(String bucketName, String key, InputStream content, long contentLength);
    void putObject(String bucketName, String key, File file);
    void putObject(String bucket, String fileName, String content);
    String getContent(String bucket, String fileName, Charset charset);
    StorageObject getObject(String bucketName, String key);
    void deleteObject(String bucketName, String key);
    List<StorageObject> listObjects(String bucketName);
    List<StorageObject> listObjects(String bucketName, String prefix);
    boolean objectExists(String bucketName, String key);
    boolean copyObject(String srcBucket, String srcFileName, String dstBucket, String dstFileName);
    
    // Pre-signed URL operations
    String generatePresignedUrl(String bucketName, String key, Duration expiration);
}
