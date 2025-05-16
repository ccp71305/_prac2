package com.inttra.mercury.cloudsdk.storage.impl;

import com.inttra.mercury.cloudsdk.storage.api.StorageObject;
import com.inttra.mercury.cloudsdk.storage.exception.S3OperationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class S3StorageClientGetObjectTest {
    
    private static final String TEST_BUCKET_NAME = "sdk-bucket";
    private static final String TEST_KEY_NAME = "test-key";
    private static final byte[] TEST_CONTENT_BYTE_ARRAY = TEST_BUCKET_NAME.getBytes();
    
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
    void testGetObjectSuccessfully() throws IOException {
        ResponseBytes<GetObjectResponse> mockObjectResponse = ResponseBytes.fromByteArray(GetObjectResponse.builder().build(), TEST_CONTENT_BYTE_ARRAY);
        HeadObjectResponse headObjectResponse = HeadObjectResponse.builder()
            .contentLength((long) TEST_CONTENT_BYTE_ARRAY.length)
            .eTag("etag123")
            .build();
        
        when(s3ClientMock.getObjectAsBytes(any(GetObjectRequest.class))).thenReturn(mockObjectResponse);
        when(s3ClientMock.headObject(any(HeadObjectRequest.class))).thenReturn(headObjectResponse);
        
        StorageObject result = s3StorageClient.getObject(TEST_BUCKET_NAME, TEST_KEY_NAME);
        
        assertThat(result).isNotNull();
        assertThat(result.getKey()).isEqualTo(TEST_KEY_NAME);
        assertThat(result.getSize()).isEqualTo(TEST_CONTENT_BYTE_ARRAY.length);
        assertThat(result.getETag()).isEqualTo("etag123");
        assertThat(result.getContent().readAllBytes()).isEqualTo(TEST_CONTENT_BYTE_ARRAY);
        
        verify(s3ClientMock).getObjectAsBytes(argThat((GetObjectRequest request) ->
            request.bucket().equals(TEST_BUCKET_NAME) && request.key().equals(TEST_KEY_NAME)));
        verify(s3ClientMock).headObject(argThat((HeadObjectRequest request) ->
            request.bucket().equals(TEST_BUCKET_NAME) && request.key().equals(TEST_KEY_NAME)));
    }
    
    @Test
    void testGetObjectInvalidBucketName() {
        assertThatThrownBy(() -> s3StorageClient.getObject(null, TEST_KEY_NAME))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Bucket name must not be null or empty");
        
        assertThatThrownBy(() -> s3StorageClient.getObject("", TEST_KEY_NAME))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Bucket name must not be null or empty");
    }
    
    @Test
    void testGetObjectNoSuchKey() {
        doThrow(NoSuchKeyException.builder().message("The specified key does not exist").build())
            .when(s3ClientMock)
            .getObjectAsBytes(any(GetObjectRequest.class));
        
        assertThatThrownBy(() -> s3StorageClient.getObject(TEST_BUCKET_NAME, TEST_KEY_NAME))
            .isInstanceOf(S3OperationException.class)
            .hasCauseInstanceOf(NoSuchKeyException.class)
            .hasMessageContaining("The specified key does not exist");
        
        verify(s3ClientMock).getObjectAsBytes(argThat((GetObjectRequest request) ->
            request.bucket().equals(TEST_BUCKET_NAME) && request.key().equals(TEST_KEY_NAME)));
    }
    
    @Test
    void testGetObjectS3Exception() {
        doThrow(S3Exception.builder().message("S3 error occurred").build())
            .when(s3ClientMock)
            .getObjectAsBytes(any(GetObjectRequest.class));
        
        assertThatThrownBy(() -> s3StorageClient.getObject(TEST_BUCKET_NAME, TEST_KEY_NAME))
            .isInstanceOf(S3OperationException.class)
            .hasMessageContaining("S3 error occurred");
        
        verify(s3ClientMock).getObjectAsBytes(argThat((GetObjectRequest request) ->
            request.bucket().equals(TEST_BUCKET_NAME) && request.key().equals(TEST_KEY_NAME)));
    }
    
    @Test
    void testGetObjectSdkClientException() {
        doThrow(SdkClientException.builder().message("SDK Client error occurred").build())
            .when(s3ClientMock)
            .getObjectAsBytes(any(GetObjectRequest.class));
        
        assertThatThrownBy(() -> s3StorageClient.getObject(TEST_BUCKET_NAME, TEST_KEY_NAME))
            .isInstanceOf(S3OperationException.class)
            .hasMessageContaining("SDK Client error occurred");
        
        verify(s3ClientMock).getObjectAsBytes(argThat((GetObjectRequest request) ->
            request.bucket().equals(TEST_BUCKET_NAME) && request.key().equals(TEST_KEY_NAME)));
    }
}
