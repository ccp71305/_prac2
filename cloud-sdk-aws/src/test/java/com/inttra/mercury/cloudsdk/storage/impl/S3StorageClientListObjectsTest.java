package com.inttra.mercury.cloudsdk.storage.impl;

import com.inttra.mercury.cloudsdk.storage.api.StorageObject;
import com.inttra.mercury.cloudsdk.storage.exception.S3OperationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

public class S3StorageClientListObjectsTest {
    
    private static final String TEST_BUCKET_NAME = "sdk-bucket";
    private static final String TEST_KEY_PREFIX = "sdk-key";
    private static final String SDK_ERROR_MESSAGE = "AWS SDK client error";
    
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
    void testListObjectsWithNullBucketName() {
        assertThatThrownBy(() -> s3StorageClient.listObjects(null, "key1"))
            .isInstanceOf(IllegalArgumentException.class);
    }
    
    @Test
    void testListObjectsWithPagination() {
        String continuationToken = "token123";
        
        List<S3Object> page1 = List.of(S3Object.builder().key("file1.txt").size(100L).build());
        List<S3Object> page2 = List.of(S3Object.builder().key("file2.txt").size(200L).build());
        
        when(s3ClientMock.listObjectsV2((ListObjectsV2Request) any()))
            .thenAnswer(invocation -> {
                ListObjectsV2Request request = invocation.getArgument(0);
                if (request.continuationToken() == null) {
                    return ListObjectsV2Response.builder()
                        .contents(page1)
                        .isTruncated(true)
                        .nextContinuationToken(continuationToken)
                        .build();
                } else {
                    return ListObjectsV2Response.builder()
                        .contents(page2)
                        .isTruncated(false)
                        .build();
                }
            });
        
        List<StorageObject> storageObjects = s3StorageClient.listObjects(TEST_BUCKET_NAME, TEST_KEY_PREFIX);
        
        assertThat(storageObjects)
            .hasSize(2)
            .extracting(StorageObject::getKey)
            .containsExactly("file1.txt", "file2.txt");
    }
    
    @Test
    void testListObjectsWithError() {
        when(s3ClientMock.listObjectsV2(any(ListObjectsV2Request.class)))
            .thenThrow(S3Exception.builder().message("Some AWS S3 service error").build());
        
        assertThatThrownBy(() -> s3StorageClient.listObjects(TEST_BUCKET_NAME, TEST_KEY_PREFIX))
            .isInstanceOf(S3OperationException.class)
            .hasCauseInstanceOf(S3Exception.class)
            .hasMessageContaining("Some AWS S3 service error");
    }
    
    @Test
    void testListObjectsEmptyBucket() {
        String bucketName = "empty-bucket";
        
        when(s3ClientMock.listObjectsV2(any(ListObjectsV2Request.class)))
            .thenReturn(ListObjectsV2Response.builder().contents(new ArrayList<>()).isTruncated(false).build());
        
        List<StorageObject> storageObjects = s3StorageClient.listObjects(bucketName, null);
        
        assertThat(storageObjects).isNotNull().isEmpty();
        
        ArgumentCaptor<ListObjectsV2Request> requestCaptor = ArgumentCaptor.forClass(ListObjectsV2Request.class);
        verify(s3ClientMock).listObjectsV2(requestCaptor.capture());
        ListObjectsV2Request capturedRequest = requestCaptor.getValue();
        assertThat(capturedRequest.bucket()).isEqualTo(bucketName);
        verifyNoMoreInteractions(s3ClientMock);
    }
    
    @Test
    void testListObjectsNoSuchBucketException() {
        String bucketName = "nonexistent-bucket";
        
        doThrow(NoSuchBucketException.builder().message("Bucket not found").build())
            .when(s3ClientMock)
            .listObjectsV2(any(ListObjectsV2Request.class));
        
        List<StorageObject> storageObjects = s3StorageClient.listObjects(bucketName, null);
        
        assertThat(storageObjects).isNotNull().isEmpty();
        
        ArgumentCaptor<ListObjectsV2Request> requestCaptor = ArgumentCaptor.forClass(ListObjectsV2Request.class);
        verify(s3ClientMock).listObjectsV2(requestCaptor.capture());
        ListObjectsV2Request capturedRequest = requestCaptor.getValue();
        assertThat(capturedRequest.bucket()).isEqualTo(bucketName);
        verifyNoMoreInteractions(s3ClientMock);
    }
    
    @Test
    void testListObjectsS3Exception() {
        
        when(s3ClientMock.listObjectsV2(any(ListObjectsV2Request.class)))
            .thenThrow(S3Exception.builder().message("Service error").build());
        
        assertThatThrownBy(() -> s3StorageClient.listObjects(TEST_BUCKET_NAME, TEST_KEY_PREFIX))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("Service error")
            .hasCauseInstanceOf(S3Exception.class);
        
        ArgumentCaptor<ListObjectsV2Request> requestCaptor = ArgumentCaptor.forClass(ListObjectsV2Request.class);
        verify(s3ClientMock).listObjectsV2(requestCaptor.capture());
        ListObjectsV2Request capturedRequest = requestCaptor.getValue();
        assertThat(capturedRequest.bucket()).isEqualTo(TEST_BUCKET_NAME);
        verifyNoMoreInteractions(s3ClientMock);
    }
    
    @Test
    void testListObjectsSdkClientException() {
        
        when(s3ClientMock.listObjectsV2(any(ListObjectsV2Request.class)))
            .thenThrow(SdkClientException.builder().message(SDK_ERROR_MESSAGE).build());
        
        assertThatThrownBy(() -> s3StorageClient.listObjects(TEST_BUCKET_NAME, TEST_KEY_PREFIX))
            .isInstanceOf(S3OperationException.class)
            .hasMessageContaining(SDK_ERROR_MESSAGE)
            .hasCauseInstanceOf(SdkClientException.class);
        
        
        ArgumentCaptor<ListObjectsV2Request> requestCaptor = ArgumentCaptor.forClass(ListObjectsV2Request.class);
        verify(s3ClientMock).listObjectsV2(requestCaptor.capture());
        ListObjectsV2Request capturedRequest = requestCaptor.getValue();
        assertThat(capturedRequest.bucket()).isEqualTo(TEST_BUCKET_NAME);
        verifyNoMoreInteractions(s3ClientMock);
        
        when(s3ClientMock.listObjectsV2(any(ListObjectsV2Request.class)))
            .thenThrow(SdkClientException.builder()
                .message("Connection timeout")
                .cause(new IOException("Network error"))
                .build());
        
        assertThatThrownBy(() -> s3StorageClient.listObjects(TEST_BUCKET_NAME, TEST_KEY_PREFIX))
            .isInstanceOf(S3OperationException.class)
            .hasMessageContaining("Connection timeout")
            .satisfies(throwable -> {
                Throwable sdkException = throwable.getCause();
                assertThat(sdkException)
                    .isInstanceOf(SdkClientException.class)
                    .hasMessage("Connection timeout")
                    .hasCauseInstanceOf(IOException.class);
                
                Throwable ioException = sdkException.getCause();
                assertThat(ioException)
                    .hasMessage("Network error");
            });
        
        
    }
}
