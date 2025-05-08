package com.inttra.mercury.cloudsdk.storage.service;

import com.inttra.mercury.cloudsdk.storage.exception.S3OperationException;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.time.Duration;

import static java.lang.String.format;

@Slf4j
public abstract class AbstractStorageObject {
    public static final String BUCKET_NAME_VALIDATION_MESSAGE = "Bucket name must not be null or empty";
    public static final String KEY_VALIDATION_MESSAGE = "Key must not be null or empty";
    public static final String CONTENT_VALIDATION_MESSAGE = "Content must not be null or empty";
    public static final String FILE_VALIDATION_MESSAGE = "File is invalid or does not exist";
    public static final String CONTENT_LENGTH_VALIDATION_MESSAGE = "Content length must be greater than 0";
    public static final String CONTENT_LENGTH_EXCEEDED_VALIDATION_MESSAGE = "Content length must be less than %d";
    public static final String PRESIGNED_URL_EXPIRATION_VALIDATION_MESSAGE = "Presigned URL expiration must be greater than 0";
    public static final String SOURCE_FILE_NAME_MUST_NOT_BE_NULL_OR_BLANK = "Source file name must not be null or blank";
    public static final String SOURCE_BUCKET_MUST_NOT_BE_NULL_OR_BLANK = "Source bucket must not be null or blank";
    public static final String DESTINATION_BUCKET_MUST_NOT_BE_NULL_OR_BLANK = "Destination bucket must not be null or blank";
    public static final String DESTINATION_FILE_NAME_MUST_NOT_BE_NULL_OR_BLANK = "Destination file name must not be null or blank";
    public static final String FILE_NAME_MUST_NOT_BE_NULL_OR_EMPTY = "FileName must not be null or empty";
    public static final String CHARSET_MUST_NOT_BE_NULL = "Charset must not be null";
    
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
        if (file == null) {
            throw new IllegalArgumentException(FILE_VALIDATION_MESSAGE);
        }
        
        if (!file.exists() || !file.isFile()) {
            throw new IllegalArgumentException(String.format("%s : %s", FILE_VALIDATION_MESSAGE, file.getAbsolutePath()));
        }
    }
    
    public void validateFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException(FILE_NAME_MUST_NOT_BE_NULL_OR_EMPTY);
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
        try {
            if (content.available() <= 0) {
                throw new IllegalArgumentException("Input stream is closed or empty");
            }
            // Try to read one byte to verify the stream is actually accessible
            content.mark(1);
            if (content.read() == -1) {
                throw new IllegalArgumentException("Input stream is closed or empty");
            }
            content.reset();
        } catch (IOException e) {
            throw new IllegalArgumentException("Input stream is closed or empty");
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
    
    public void validatePresignedUrlParameters(String bucketName, String key, Duration expiration) {
        validateBucketName(bucketName);
        validateKey(key);
        if (expiration == null || expiration.isNegative() || expiration.isZero()) {
            throw new IllegalArgumentException(PRESIGNED_URL_EXPIRATION_VALIDATION_MESSAGE);
        }
    }
    
    public void validateInputs(String srcBucket, String srcFileName, String dstBucket, String dstFileName) {
        if (srcBucket == null || srcBucket.isBlank()) {
            throw new IllegalArgumentException(SOURCE_BUCKET_MUST_NOT_BE_NULL_OR_BLANK);
        }
        if (srcFileName == null || srcFileName.isBlank()) {
            throw new IllegalArgumentException(SOURCE_FILE_NAME_MUST_NOT_BE_NULL_OR_BLANK);
        }
        if (dstBucket == null || dstBucket.isBlank()) {
            throw new IllegalArgumentException(DESTINATION_BUCKET_MUST_NOT_BE_NULL_OR_BLANK);
        }
        if (dstFileName == null || dstFileName.isBlank()) {
            throw new IllegalArgumentException(DESTINATION_FILE_NAME_MUST_NOT_BE_NULL_OR_BLANK);
        }
    }
    
    public void validateContentParameters(String bucket, String fileName, Charset charset) {
        validateBucketName(bucket);
        validateFileName(fileName);
        validateCharset(charset);
    }
    
    private static void validateCharset(Charset charset) {
        if (charset == null) {
            throw new IllegalArgumentException(CHARSET_MUST_NOT_BE_NULL);
        }
    }
    
    
    protected RuntimeException handleS3Exception(String message, S3Exception e) {
        String errorMessage = e.awsErrorDetails() != null && e.awsErrorDetails().errorMessage() != null
            ? e.awsErrorDetails().errorMessage()
            : e.getMessage();
        
        if (errorMessage != null && !errorMessage.isBlank()) {
            log.error("{}: {}", message, errorMessage);
        }
        return new S3OperationException(errorMessage, e.getCause() != null ? e.getCause() : e);
    }
    
    protected RuntimeException handleSdkException(SdkClientException e) {
        log.error("AWS SDK client error", e);
        String message = e.getMessage();
        if (message == null) {
            message = e.getCause() != null ? e.getCause().getMessage() : "Unknown SDK client error";
        }
        return new S3OperationException(message, e);
        //return new S3OperationException(message, e.getCause() != null ? e.getCause() : e);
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


