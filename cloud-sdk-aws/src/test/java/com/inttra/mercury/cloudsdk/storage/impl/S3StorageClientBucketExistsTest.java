package com.inttra.mercury.cloudsdk.storage.impl;

import com.inttra.mercury.cloudsdk.storage.exception.S3OperationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketResponse;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class S3StorageClientBucketExistsTest {
    
    private static final String TEST_BUCKET_NAME = "sdk-bucket";
    private static final String NON_EXISTING_TEST_BUCKET_NAME = "nonexistent-bucket";
    private static final String RESTRICTED_TEST_BUCKET_NAME = "restricted-bucket";
    
    private S3Client s3ClientMock;
    private S3StorageClient s3StorageClient;
    
    @BeforeEach
    void setUp() {
        s3ClientMock = mock(S3Client.class);
        s3StorageClient = new S3StorageClient(s3ClientMock);
    }
    
    @AfterEach
    void tearDown() {
        reset(s3ClientMock);
    }
    
    @Test
    void testBucketExists() {
        
        when(s3ClientMock.headBucket(any(HeadBucketRequest.class)))
            .thenReturn(HeadBucketResponse.builder().build());
        
        boolean result = s3StorageClient.bucketExists(TEST_BUCKET_NAME);
        
        assertThat(result).isTrue();
        verify(s3ClientMock).headBucket(argThat((HeadBucketRequest request) -> request.bucket().equals(TEST_BUCKET_NAME)));
    }
    
    @Test
    void testBucketDoesNotExist() {
        
        doThrow(NoSuchBucketException.builder().build())
            .when(s3ClientMock)
            .headBucket(any(HeadBucketRequest.class));
        
        boolean result = s3StorageClient.bucketExists(NON_EXISTING_TEST_BUCKET_NAME);
        
        assertThat(result).isFalse();
        verify(s3ClientMock).headBucket(argThat((HeadBucketRequest request) -> request.bucket().equals(NON_EXISTING_TEST_BUCKET_NAME)));
    }
    
    @Test
    void testBucketExists_AccessDenied() {
        
        doThrow(S3Exception.builder().statusCode(403).build())
            .when(s3ClientMock)
            .headBucket(any(HeadBucketRequest.class));
        
        boolean result = s3StorageClient.bucketExists(RESTRICTED_TEST_BUCKET_NAME);
        
        assertThat(result).isTrue();
        verify(s3ClientMock).headBucket(argThat((HeadBucketRequest request) -> request.bucket().equals(RESTRICTED_TEST_BUCKET_NAME)));
    }
    
    @Test
    void testBucketExists_S3Exception() {
        
        doThrow(S3Exception.builder().statusCode(500).message("Internal Error").build())
            .when(s3ClientMock)
            .headBucket(any(HeadBucketRequest.class));
        
        assertThatThrownBy(() -> s3StorageClient.bucketExists(TEST_BUCKET_NAME))
            .isInstanceOf(S3OperationException.class)
            .hasMessageContaining("Internal Error")
            .hasCauseInstanceOf(S3Exception.class);
        
        verify(s3ClientMock).headBucket(argThat((HeadBucketRequest request) -> request.bucket().equals(TEST_BUCKET_NAME)));
    }
    
    @Test
    void testBucketExists_InvalidName() {
        assertThatThrownBy(() -> s3StorageClient.bucketExists(null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Bucket name must not be null or empty");
        
        assertThatThrownBy(() -> s3StorageClient.bucketExists(""))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Bucket name must not be null or empty");
    }
    
}
