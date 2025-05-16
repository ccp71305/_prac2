package com.inttra.mercury.cloudsdk.storage.impl;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketResponse;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class S3StorageClientDeleteBucketTest {
    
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
    void testDeleteBucketSuccessfully() {
        String bucketName = "test-bucket";
        
        when(s3ClientMock.listObjectsV2(any(ListObjectsV2Request.class)))
            .thenReturn(ListObjectsV2Response.builder().contents(new ArrayList<>()).build());
        
        s3StorageClient.deleteBucket(bucketName);
        
        InOrder inOrder = inOrder(s3ClientMock);
        inOrder.verify(s3ClientMock).headBucket(any(HeadBucketRequest.class));
        inOrder.verify(s3ClientMock).listObjectsV2(any(ListObjectsV2Request.class));
        inOrder.verify(s3ClientMock).deleteBucket(any(DeleteBucketRequest.class));
        
        verify(s3ClientMock).headBucket(argThat((HeadBucketRequest request) -> request.bucket().equals(bucketName)));
        
        verify(s3ClientMock).listObjectsV2(argThat((ListObjectsV2Request request) ->
            request.bucket().equals(bucketName) && request.maxKeys() == 1));
        
        verify(s3ClientMock).deleteBucket(argThat((DeleteBucketRequest request) -> request.bucket().equals(bucketName)));
    }
    
    @Test
    void testDeleteBucketDoesNotExist() {
        String bucketName = "nonexistent-bucket";
        
        doThrow(NoSuchBucketException.builder().build())
            .when(s3ClientMock)
            .headBucket(any(HeadBucketRequest.class));
        
        s3StorageClient.deleteBucket(bucketName);
        
        verify(s3ClientMock).headBucket(argThat((HeadBucketRequest request) -> request.bucket().equals(bucketName)));
        verify(s3ClientMock, never()).deleteBucket(any(DeleteBucketRequest.class));
    }
    
    @Test
    void testDeleteBucketNotEmpty() {
        String bucketName = "non-empty-bucket";
        
        // Mock bucket existence check
        when(s3ClientMock.headBucket(any(HeadBucketRequest.class))).thenReturn(HeadBucketResponse.builder().build());
        
        // Mock non-empty bucket
        when(s3ClientMock.listObjectsV2(any(ListObjectsV2Request.class)))
            .thenReturn(ListObjectsV2Response.builder()
                .contents(List.of(S3Object.builder().key("key1").build()))
                .build());
        
        assertThatThrownBy(() -> s3StorageClient.deleteBucket(bucketName))
            .hasMessage("Bucket is not empty: " + bucketName);
        
        
        verify(s3ClientMock).headBucket(argThat((HeadBucketRequest request) ->
            request.bucket().equals(bucketName)));
        
        verify(s3ClientMock).listObjectsV2(argThat((ListObjectsV2Request request) ->
            request.bucket().equals(bucketName)));
        
        verify(s3ClientMock, never()).deleteBucket(any(DeleteBucketRequest.class));
    }
    
    @Test
    void testDeleteBucketInvalidName() {
        assertThatThrownBy(() -> s3StorageClient.deleteBucket(null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Bucket name must not be null or empty");
        
        assertThatThrownBy(() -> s3StorageClient.deleteBucket(""))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Bucket name must not be null or empty");
    }
}
