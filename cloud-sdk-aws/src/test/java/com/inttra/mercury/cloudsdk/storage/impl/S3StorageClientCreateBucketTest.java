package com.inttra.mercury.cloudsdk.storage.impl;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

public class S3StorageClientCreateBucketTest {
    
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
    void testCreateBucketSuccessfully() {
        String bucketName = "test-bucket";
        
        doThrow(NoSuchBucketException.builder().build())
            .when(s3ClientMock)
            .headBucket(any(HeadBucketRequest.class));
        
        s3StorageClient.createBucket(bucketName);
        
        verify(s3ClientMock).createBucket(argThat((CreateBucketRequest request) -> request.bucket().equals(bucketName)));
    }
    
    @Test
    void testCreateBucketAlreadyExists() {
        String bucketName = "existing-bucket";
        
        s3StorageClient.createBucket(bucketName);
        
        verify(s3ClientMock, times(1)).headBucket(any(HeadBucketRequest.class));
        
        verify(s3ClientMock, never()).createBucket(any(CreateBucketRequest.class));
    }
    
    @Test
    void testCreateBucketInvalidInput() {
        assertThatThrownBy(() -> s3StorageClient.createBucket(null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Bucket name must not be null or empty");
        
        assertThatThrownBy(() -> s3StorageClient.createBucket(""))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Bucket name must not be null or empty");
    }
}
