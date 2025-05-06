package com.inttra.mercury.cloudsdk.storage.service;

import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.File;

@Slf4j
public abstract class AbstractStorageObject {
    
    public AbstractStorageObject() {}
    
    protected void validateBucketName(String bucketName) {
        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalArgumentException("Bucket name must not be null or empty");
        }
    }
    protected void validateInput(String bucketName, String key, File file) {
        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalArgumentException("Bucket name must not be null or empty");
        }
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Key must not be null or empty");
        }
        if (!file.exists() || !file.isFile()) {
            throw new IllegalArgumentException("Invalid file: " + file.getAbsolutePath());
        }
    }
    
    protected RuntimeException handleS3Exception(String message, S3Exception e) {
        if(e.awsErrorDetails() != null && e.awsErrorDetails().errorMessage() != null && !e.awsErrorDetails().errorMessage().isBlank())
            log.error("{}: {}", message, e.awsErrorDetails().errorMessage());
        return new S3OperationException(String.format("%s : ",message), e);
    }
    
    
    protected RuntimeException handleSdkException(String message, SdkClientException e) {
        log.error("AWS SDK client error", e);
        return new S3OperationException(String.format("%s : ",message), e);
    }
    
    protected RuntimeException handleUnexpectedException(Exception e) {
        log.error("Unexpected error: {}", e.getMessage());
        return new S3OperationException(e.getMessage(), e);
    }
}

class S3OperationException extends RuntimeException {
    public S3OperationException(String message, Throwable cause) {
        super(message, cause);
    }
}
