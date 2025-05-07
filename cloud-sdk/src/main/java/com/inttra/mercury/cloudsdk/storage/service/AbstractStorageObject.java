package com.inttra.mercury.cloudsdk.storage.service;

import com.inttra.mercury.cloudsdk.storage.exception.S3OperationException;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.File;
import java.io.InputStream;

import static java.lang.String.format;

@Slf4j
public abstract class AbstractStorageObject {
    public static final String BUCKET_NAME_VALIDATION_MESSAGE = "Bucket name must not be null or empty";
    public static final String KEY_VALIDATION_MESSAGE = "Key must not be null or empty";
    public static final String CONTENT_VALIDATION_MESSAGE = "Content must not be null or empty";
    public static final String FILE_VALIDATION_MESSAGE = "File is invalid or does not exist";
    public static final String CONTENT_LENGTH_VALIDATION_MESSAGE = "Content length must be greater than 0";
    public static final String CONTENT_LENGTH_EXCEEDED_VALIDATION_MESSAGE = "Content length must be less than %d";
    
    public AbstractStorageObject() {}
    
    public void validateBucketName(String bucketName) {
        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalArgumentException(BUCKET_NAME_VALIDATION_MESSAGE);
        }
    }
    
    public void validateKey(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException(KEY_VALIDATION_MESSAGE);
        }
    }
    
    public void validateContent(byte[] content) {
        if (content == null || content.length == 0) {
            throw new IllegalArgumentException(CONTENT_VALIDATION_MESSAGE);
        }
    }
    
    public void validateFile(File file) {
        if (!file.exists() || !file.isFile()) {
            throw new IllegalArgumentException(String.format("%s : %s", FILE_VALIDATION_MESSAGE, file.getAbsolutePath()));
        }
    }
    
    public void validateInputStream(InputStream content, long contentLength) {
        if (content == null || contentLength == 0) {
            throw new IllegalArgumentException(CONTENT_VALIDATION_MESSAGE);
        }
        if (contentLength < 0) {
            throw new IllegalArgumentException(CONTENT_LENGTH_VALIDATION_MESSAGE);
        }
        if (contentLength > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(format(CONTENT_LENGTH_EXCEEDED_VALIDATION_MESSAGE, Integer.MAX_VALUE));
        }        
    }
    
    public void validateInput(String bucketName, String key, byte[] content) {
        validateBucketName(bucketName);
        validateKey(key);
        validateContent(content);
    }
    
    public void validateInput(String bucketName, String key, File file) {
        validateBucketName(bucketName);
        validateKey(key);
        validateFile(file);
    }
    
    public void validateInput(String bucketName, String key, InputStream content, long contentLength) {
        validateBucketName(bucketName);
        validateKey(key);
        validateInputStream(content, contentLength);
    }
    
    protected RuntimeException handleS3Exception(String message, S3Exception e) {
        if(e.awsErrorDetails() != null && e.awsErrorDetails().errorMessage() != null && !e.awsErrorDetails().errorMessage().isBlank())
            log.error("{}: {}", message, e.awsErrorDetails().errorMessage());
        return new S3OperationException(format("%s : ", message), e.getCause() != null ? e.getCause() : e);
    }
    
    
    protected RuntimeException handleSdkException(SdkClientException e) {
        log.error("AWS SDK client error", e);
        return new S3OperationException(format("%s : ", e.getMessage()), e.getCause() != null ? e.getCause() : e);
    }
    
    protected RuntimeException handleUnexpectedException(Exception e) {
        log.error("Unexpected error: {}", e.getMessage());
        return new S3OperationException(e.getMessage(), e.getCause() != null ? e.getCause() : e);
    }
    
    protected RuntimeException handleNoSuchKeyException(String bucketName, String key, NoSuchKeyException e) {
        log.error("Message : {}, bucket = {}, key = {}", e.getMessage(), bucketName, key, e);
        return new S3OperationException(
            format("Bucket %s does not contain key %s : %s", bucketName, key, e.getMessage()), 
            e.getCause() != null ? e.getCause() : e);
    }
    
    protected void handleNoSuchBucketException(String bucketName, NoSuchBucketException e) {}
    
    protected void handleBucketNotFoundError(String bucketName, NoSuchBucketException e) {
        log.error("Message : {}, bucket = {}", e.getMessage(), bucketName, e);
    }    
}


