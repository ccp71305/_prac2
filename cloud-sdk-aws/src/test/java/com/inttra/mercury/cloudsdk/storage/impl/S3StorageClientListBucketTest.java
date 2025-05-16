package com.inttra.mercury.cloudsdk.storage.impl;

import com.inttra.mercury.cloudsdk.storage.exception.S3OperationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Bucket;
import software.amazon.awssdk.services.s3.model.ListBucketsResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class S3StorageClientListBucketTest {
    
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
    void testListBucketsSuccessfully() {
        List<String> expectedBucketNames = List.of("bucket1", "bucket2", "bucket3");
        when(s3ClientMock.listBuckets())
            .thenReturn(ListBucketsResponse.builder()
                .buckets(
                    List.of(
                        Bucket.builder().name("bucket1").build(),
                        Bucket.builder().name("bucket2").build(),
                        Bucket.builder().name("bucket3").build()
                    )
                )
                .build());
        
        List<String> actualBucketNames = s3StorageClient.listBuckets();
        
        assertThat(actualBucketNames).isNotNull()
            .hasSize(expectedBucketNames.size())
            .containsExactlyElementsOf(expectedBucketNames);
        
        verify(s3ClientMock).listBuckets();
    }
    
    @Test
    void testListBucketsNoBuckets() {
        when(s3ClientMock.listBuckets())
            .thenReturn(ListBucketsResponse.builder().buckets(new ArrayList<>()).build());
        
        List<String> actualBucketNames = s3StorageClient.listBuckets();
        
        assertThat(actualBucketNames).isNotNull().isEmpty();
        verify(s3ClientMock).listBuckets();
    }
    
    @Test
    void testListBucketsS3Exception() {
        when(s3ClientMock.listBuckets())
            .thenThrow(S3Exception.builder().message("Service error").build());
        
        assertThatThrownBy(() -> s3StorageClient.listBuckets())
            .isInstanceOf(S3OperationException.class)
            .hasMessageContaining("Service error")
            .hasCauseInstanceOf(S3Exception.class);
        
        verify(s3ClientMock).listBuckets();
    }
    
    @Test
    void testListBucketsSdkClientException() {
        when(s3ClientMock.listBuckets())
            .thenThrow(SdkClientException.builder().message("SDK error").build());
        
        assertThatThrownBy(() -> s3StorageClient.listBuckets())
            .isInstanceOf(S3OperationException.class)
            .hasMessageContaining("SDK error")
            .hasCauseInstanceOf(SdkClientException.class);
        
        verify(s3ClientMock).listBuckets();
    }
    
    @Test
    void testListBucketsUnexpectedException() {
        when(s3ClientMock.listBuckets())
            .thenThrow(new IllegalStateException("Unexpected error"));
        
        assertThatThrownBy(() -> s3StorageClient.listBuckets())
            .isInstanceOf(RuntimeException.class)
            .hasCauseInstanceOf(IllegalStateException.class);
        
        verify(s3ClientMock).listBuckets();
    }
    
}
