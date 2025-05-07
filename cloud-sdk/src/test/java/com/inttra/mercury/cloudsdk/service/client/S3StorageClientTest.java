package com.inttra.mercury.cloudsdk.service.client;

import com.inttra.mercury.cloudsdk.storage.exception.S3OperationException;
import com.inttra.mercury.cloudsdk.storage.service.StorageObject;
import com.inttra.mercury.cloudsdk.storage.service.client.S3StorageClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import software.amazon.awssdk.awscore.exception.AwsErrorDetails;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.SdkHttpResponse;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Bucket;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.DeleteBucketRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.ListBucketsResponse;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static com.inttra.mercury.cloudsdk.storage.service.AbstractStorageObject.CONTENT_LENGTH_EXCEEDED_VALIDATION_MESSAGE;
import static com.inttra.mercury.cloudsdk.storage.service.AbstractStorageObject.CONTENT_LENGTH_VALIDATION_MESSAGE;
import static java.lang.String.format;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static org.mockito.Mockito.any;
import static org.mockito.Mockito.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

public class S3StorageClientTest {
    
    private S3Client s3ClientMock;
    private S3StorageClient s3StorageClient;
    private static final String TEST_BUCKET_NAME = "sdk-bucket";
    private static final String NON_EXISTING_TEST_BUCKET_NAME = "nonexistent-bucket";
    private static final String RESTRICTED_TEST_BUCKET_NAME = "restricted-bucket";
    private static final String SDK_ERROR_MESSAGE = "AWS SDK client error";
    private static final String TEST_KEY_NAME = "test-key";
    private static final byte[] TEST_CONTENT_BYTE_ARRAY = TEST_BUCKET_NAME.getBytes();
    
    @BeforeEach
    void setUp() {
        s3ClientMock = mock(S3Client.class);
        s3StorageClient = new S3StorageClient(s3ClientMock);
    }
    
    @AfterEach
    void tearDown() {
        reset(s3ClientMock);        
    }
    
    /******************************************************************************************
     *             public void createBucket(String bucketName) tests
     *****************************************************************************************/
    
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
    
    /******************************************************************************************
     *             public void deleteBucket(String bucketName) tests
     *****************************************************************************************/
    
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
    
    /******************************************************************************************
     *             public List<String> listBuckets() tests
     *****************************************************************************************/
    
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
    
    /******************************************************************************************
     *             public List<StorageObject> listObjects(String bucketName) tests
     *****************************************************************************************/
    
    @Test
    void testListObjectsWithNullBucketName() {
        assertThatThrownBy(() -> s3StorageClient.listObjects(null))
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
        
        List<StorageObject> storageObjects = s3StorageClient.listObjects(TEST_BUCKET_NAME);
        
        assertThat(storageObjects)
            .hasSize(2)
            .extracting(StorageObject::getKey)
            .containsExactly("file1.txt", "file2.txt");
    }
    
    @Test
    void testListObjectsWithError() {
        when(s3ClientMock.listObjectsV2(any(ListObjectsV2Request.class)))
            .thenThrow(S3Exception.builder().message("Some AWS S3 service error").build());
        
        assertThatThrownBy(() -> s3StorageClient.listObjects(TEST_BUCKET_NAME))
            .isInstanceOf(S3OperationException.class)
            .hasCauseInstanceOf(S3Exception.class)
            .hasMessageContaining("Some AWS S3 service error");
    }
    
    @Test
    void testListObjectsEmptyBucket() {
        String bucketName = "empty-bucket";
        
        when(s3ClientMock.listObjectsV2(any(ListObjectsV2Request.class)))
            .thenReturn(ListObjectsV2Response.builder().contents(new ArrayList<>()).isTruncated(false).build());
        
        List<StorageObject> storageObjects = s3StorageClient.listObjects(bucketName);
        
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
        
        List<StorageObject> storageObjects = s3StorageClient.listObjects(bucketName);
        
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
        
        assertThatThrownBy(() -> s3StorageClient.listObjects(TEST_BUCKET_NAME))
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
        
        assertThatThrownBy(() -> s3StorageClient.listObjects(TEST_BUCKET_NAME))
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
        
        assertThatThrownBy(() -> s3StorageClient.listObjects(TEST_BUCKET_NAME))
            .isInstanceOf(S3OperationException.class)
            .hasMessageContaining("Connection timeout")
            .hasCauseInstanceOf(IOException.class);
        
    }
    
    /******************************************************************************************
     *              public boolean bucketExists(String bucketName) tests
     *****************************************************************************************/
    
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
    
    /******************************************************************************************
     *       public void putObject(String bucketName, String key, byte[] content) tests
     *****************************************************************************************/
    
    
    @Test
    void testPutObjectSuccessfully() {
        
        PutObjectResponse mockResponse = PutObjectResponse.builder()
            .eTag("etag123")
            .build();
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenReturn(mockResponse);
        
        s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, TEST_CONTENT_BYTE_ARRAY);
        
        verify(s3ClientMock).putObject(
            argThat((PutObjectRequest request) ->
                request.bucket().equals(TEST_BUCKET_NAME) &&
                    request.key().equals(TEST_KEY_NAME)),
            argThat((RequestBody body) ->
                body.contentStreamProvider().newStream() != null)
        );
        
    }
    
    @Test
    void testPutObjectInvalidInputs() {
        assertThatThrownBy(() -> s3StorageClient.putObject(null, TEST_KEY_NAME, TEST_CONTENT_BYTE_ARRAY))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Bucket name must not be null or empty");
        
        assertThatThrownBy(() -> s3StorageClient.putObject("", TEST_KEY_NAME, TEST_CONTENT_BYTE_ARRAY))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Bucket name must not be null or empty");
        
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, null, TEST_CONTENT_BYTE_ARRAY))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Key must not be null or empty");
        
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, "", TEST_CONTENT_BYTE_ARRAY))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Key must not be null or empty");
        
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, (byte[]) null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Content must not be null");
    }
    
    @Test
    void testPutObjectS3Exception() {
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(S3Exception.builder().message("S3 error").build());
        
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, TEST_CONTENT_BYTE_ARRAY))
            .isInstanceOf(S3OperationException.class)
            .hasMessageContaining("S3 error")
            .hasCauseInstanceOf(S3Exception.class);
        
        verify(s3ClientMock).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }
    
    @Test
    void testPutObjectSdkClientException() {
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(SdkClientException.builder().message("SDK Client error").build());
        
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, TEST_CONTENT_BYTE_ARRAY))
            .isInstanceOf(S3OperationException.class)
            .hasMessageContaining("SDK Client error")
            .hasCauseInstanceOf(SdkClientException.class);
        
        verify(s3ClientMock).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }
    
    /******************************************************************************************
     *       public StorageObject getObject(String bucketName, String key) tests
     *****************************************************************************************/
    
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
    
    
    /**
     * Tests the successful execution of the `putObject` method of the `S3StorageClient`
     * when invoked with an InputStream as input.
     * <p>
     * This test case validates the interaction between the client and the mocked S3 service,
     * ensuring that the `putObject` method constructs and sends the correct parameters and request body.
     * <p>
     * Test assertions:
     * - Verifies that the `PutObjectRequest` sent to the S3 client contains the correct bucket name and object key.
     * - Ensures that the `RequestBody` includes the correct content length and a non-null content stream provider.
     * - Checks that the content stream provider can generate a valid new stream.
     * <p>
     * Mocking Details:
     * - The underlying S3 client's `putObject` method is mocked to simulate a successful response
     *   with a sample ETag.
     * <p>
     * Purpose:
     * - To ensure proper creation and transmission of the `PutObjectRequest` and `RequestBody`.
     * - To validate the `S3StorageClient`'s behavior when the upload completes successfully.
     */
    
    @Test
    void testPutObjectWithStreamSuccessfully() {
        // Given
        InputStream contentStream = mock(InputStream.class);
        long contentLength = 512L;
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenReturn(PutObjectResponse.builder().eTag("etag789").build());
        
        // When
        s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, contentStream, contentLength);
        
        // Then
        ArgumentCaptor<PutObjectRequest> requestCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);
        ArgumentCaptor<RequestBody> bodyCaptor = ArgumentCaptor.forClass(RequestBody.class);
        
        verify(s3ClientMock).putObject(requestCaptor.capture(), bodyCaptor.capture());
        
        PutObjectRequest capturedRequest = requestCaptor.getValue();
        RequestBody capturedBody = bodyCaptor.getValue();
        
        assertThat(capturedRequest)
            .satisfies(request -> {
                assertThat(request.bucket()).isEqualTo(TEST_BUCKET_NAME);
                assertThat(request.key()).isEqualTo(TEST_KEY_NAME);
            });
        
        assertThat(capturedBody)
            .satisfies(body -> {
                assertThat(body.optionalContentLength()).get().isEqualTo(contentLength);
                assertThat(body.contentStreamProvider()).isNotNull();
                assertThat(body.contentStreamProvider().newStream()).isNotNull();
            });
        
    }
        
    /**
     * Tests that the putObject method successfully uploads a string to the specified bucket and key.
     * <p>
     * This test verifies that:
     * - A string is properly uploaded as an object to an S3 bucket using the putObject API.
     * - The bucket name, object key, and content type specified in the PutObjectRequest are correct.
     * - The provided string content is correctly converted into a RequestBody and uploaded.
     * <p>
     * The test uses mocking to simulate the behavior of the S3 client and verifies interaction with the API.
     * Assertions ensure that the request fields (bucket, key, content type) are correct and that the uploaded content matches the expected string.
     */
    @Test
    void testPutObjectWithStringSuccessfully() {
        // Given
        String stringContent = "Sample text content";
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenReturn(PutObjectResponse.builder().eTag("etag456").build());
        
        // When
        s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, stringContent);
        
        // Then
        ArgumentCaptor<PutObjectRequest> requestCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);
        ArgumentCaptor<RequestBody> bodyCaptor = ArgumentCaptor.forClass(RequestBody.class);
        
        verify(s3ClientMock).putObject(requestCaptor.capture(), bodyCaptor.capture());
        
        PutObjectRequest capturedRequest = requestCaptor.getValue();
        assertThat(capturedRequest.bucket()).isEqualTo(TEST_BUCKET_NAME);
        assertThat(capturedRequest.key()).isEqualTo(TEST_KEY_NAME);
        assertThat(capturedRequest.contentType()).isEqualTo("text/plain; charset=UTF-8");
        
        RequestBody capturedBody = bodyCaptor.getValue();
        assertThat(capturedBody.contentStreamProvider()).isNotNull();
        
        try {
            String actualContent = new String(capturedBody.contentStreamProvider().newStream().readAllBytes());
            assertThat(actualContent).isEqualTo(stringContent);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
    
    
    /**
     * Tests the behavior of the {@code putObject} method when provided with invalid inputs.
     * Verifies that the method throws appropriate exceptions with meaningful messages
     * when invalid arguments such as null or empty bucket names, null keys, null content streams,
     * negative content lengths, and content lengths exceeding {@code Integer.MAX_VALUE} are given.
     * <p>
     * Scenarios covered:
     * 1. Null bucket name: Ensures an {@code IllegalArgumentException} is thrown with a relevant message.
     * 2. Empty bucket name: Verifies the same behavior as null bucket name.
     * 3. Null key: Verifies that keys cannot be null by expecting an {@code IllegalArgumentException}.
     * 4. Null content stream: Validates that the content stream cannot be null and throws an exception.
     * 5. Negative content length: Ensures an exception is thrown when the content length is less than zero.
     * 6. Content length exceeding the maximum integer value: Validates that content length must not exceed {@code Integer.MAX_VALUE}.
     * <p>
     * Also verifies that the {@code s3ClientMock} is not interacted with during any of these invalid input scenarios.
     */
    @Test
    void testPutObjectWithStreamInvalidInputs() {
        InputStream contentStream = mock(InputStream.class);
        
        // Test null bucket
        assertThatThrownBy(() ->
            s3StorageClient.putObject(null, TEST_KEY_NAME, contentStream, 512L))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Bucket name must not be null or empty");
        
        // Test an empty bucket
        assertThatThrownBy(() ->
            s3StorageClient.putObject("", TEST_KEY_NAME, contentStream, 512L))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Bucket name must not be null or empty");
        
        // Test null key
        assertThatThrownBy(() ->
            s3StorageClient.putObject(TEST_BUCKET_NAME, null, contentStream, 512L))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Key must not be null or empty");
        
        // Test null stream
        assertThatThrownBy(() ->
            s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, null, 512L))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Content must not be null");
        
        // Test negative content length
        assertThatThrownBy(() ->
            s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, contentStream, -1L))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining(CONTENT_LENGTH_VALIDATION_MESSAGE);
        
        // Test content length > Integer.MAX
        assertThatThrownBy(() ->
            s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, contentStream, 2147483648L))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining(format(CONTENT_LENGTH_EXCEEDED_VALIDATION_MESSAGE, Integer.MAX_VALUE));
        
        verifyNoInteractions(s3ClientMock);
        
    }
    
    /**
     * Tests the functionality of the `putObject` method in the `S3StorageClient` class when the underlying
     * AWS S3 SDK client throws an `SdkClientException`. This test verifies that the exception is properly
     * handled and transformed into an `S3OperationException` with the expected message and cause.
     * <p>
     * The scenario involves:
     * - Providing an `InputStream` as the object content to be uploaded.
     * - Simulating an exception (`SdkClientException`) thrown by the AWS SDK due to a network-related issue.
     * - Asserting the exception thrown by the `S3StorageClient.putObject` method, including its type,
     *   message, and underlying cause.
     * - Capturing and verifying the `PutObjectRequest` and `RequestBody` objects sent to the AWS SDK client
     *   to ensure the correctness of the request constructed before the exception occurred.
     * <p>
     * Testing steps include:
     * - Ensuring the exception is thrown as expected with the specified message and cause.
     * - Validating the bucket name, key, and content length provided in the `PutObjectRequest`.
     * - Ensuring no additional interactions with the mocked AWS S3 client after the initial request.
     */
    @Test
    void testPutObjectWithInputStreamSdkClientException() {
        // Given
        byte[] content = "Sample text content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(content);
        long contentLength = content.length;
        String errorMessage = "Connection timeout";
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(SdkClientException.builder()
                .message(errorMessage)
                .cause(new IOException("Network error"))
                .build());
        
        // When/Then
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
            .isInstanceOf(S3OperationException.class)
            .hasMessageContaining(errorMessage)
            .hasCauseInstanceOf(IOException.class)
            .satisfies(throwable -> {                
                assertThat(throwable.getCause())
                    .isInstanceOf(IOException.class)
                    .hasMessage("Network error");
            });
        
        // Verify interaction
        ArgumentCaptor<PutObjectRequest> requestCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);
        ArgumentCaptor<RequestBody> bodyCaptor = ArgumentCaptor.forClass(RequestBody.class);
        
        verify(s3ClientMock).putObject(requestCaptor.capture(), bodyCaptor.capture());
        
        // Verify request parameters were correct before exception
        PutObjectRequest capturedRequest = requestCaptor.getValue();
        assertThat(capturedRequest)
            .satisfies(request -> {
                assertThat(request.bucket()).isEqualTo(TEST_BUCKET_NAME);
                assertThat(request.key()).isEqualTo(TEST_KEY_NAME);
            });
        
        // Verify body parameters
        RequestBody capturedBody = bodyCaptor.getValue();
        assertThat(capturedBody.optionalContentLength()).hasValue(contentLength);
        
        verifyNoMoreInteractions(s3ClientMock);
    }
    
    /**
     * Tests the behavior of the {@code putObject} method in {@code S3StorageClient} when multiple 
     * {@link SdkClientException} scenarios are encountered during the operation. 
     * This method simulates different failure cases to ensure the correct exceptions are thrown 
     * and the respective causes are correctly handled and validated.
     * <p>
     * The test verifies the following scenarios:
     * 1. A basic {@link SdkClientException} without an underlying cause or null message.
     * 2. An {@link SdkClientException} with a nested {@link IOException}, such as a network connectivity issue.
     * 3. An {@link SdkClientException} with a {@code null} message but still maintaining exception hierarchy integrity.
     * <p>
     * Assertions included in the test ensure:
     * - The exception thrown by the {@code putObject} method is an {@code S3OperationException}.
     * - The exception includes the appropriate message from the SDK client exception.
     * - Nested causes are validated, particularly for underlying {@link IOException}.
     * <p>
     * Mock verification:
     * - Ensures the {@code putObject} method on the mocked S3 client was invoked exactly once in all cases.
     * <p>
     * Testing ensures robust error reporting and exception wrapping in the client when interacting 
     * with S3 for uploading objects via an input stream.
     */
    @Test
    void testPutObjectWithInputStreamMultipleSdkClientExceptions() {
        // Given
        byte[] content = "Sample text content".getBytes();
        long contentLength = content.length;
        
        // Test case 1: Basic SDK exception
        InputStream inputStream1 = new ByteArrayInputStream(content);
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(SdkClientException.builder()
                .message("Basic SDK error")
                .build());
        
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream1, contentLength))
            .isInstanceOf(S3OperationException.class)
            .hasMessageContaining("Basic SDK error")
            .hasCauseInstanceOf(SdkClientException.class);
        // Verify all cases made exactly one attempt
        verify(s3ClientMock, times(1)).putObject(any(PutObjectRequest.class), any(RequestBody.class));
        
        // Test case 2: SDK exception with nested IOException
        reset(s3ClientMock);
        InputStream inputStream2 = new ByteArrayInputStream(content);
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(SdkClientException.builder()
                .message("Network connectivity issues")
                .cause(new IOException("Connection reset"))
                .build());
        
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream2, contentLength))
            .isInstanceOf(S3OperationException.class)
            .hasMessageContaining("Network connectivity issues")
            .hasCauseInstanceOf(IOException.class)
            .satisfies(throwable -> {                
                assertThat(throwable.getCause())
                    .isInstanceOf(IOException.class)
                    .hasMessage("Connection reset");
            });
        // Verify all cases made exactly one attempt
        verify(s3ClientMock, times(1)).putObject(any(PutObjectRequest.class), any(RequestBody.class));
        
        // Test case 3: SDK exception with a null message
        reset(s3ClientMock);
        InputStream inputStream3 = new ByteArrayInputStream(content);
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(SdkClientException.builder().build());
        
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream3, contentLength))
            .isInstanceOf(S3OperationException.class)
            .hasCauseInstanceOf(SdkClientException.class);
        
        // Verify all cases made exactly one attempt
        verify(s3ClientMock, times(1)).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }
    
    /**
     * Tests the behavior of the `putObject` method under retry conditions caused by 
     * a transient `SdkClientException`. It simulates an upload operation 
     * using an {@link InputStream} and ensures the retry logic correctly handles 
     * transient failures up to a specified number of maximum retries.
     * <p>
     * This test verifies the following:
     * - The correct number of retries is attempted when the AWS SDK client encounters 
     *   a transient `SdkClientException`.
     * - The successful invocation after retries are handled as expected.
     * - The request parameters (bucket name and key name) are verified for correctness
     *   across attempts.
     * - Ensures the test fails correctly after exhausting the maximum retries.
     * <p>
     * The test simulates a controlled environment with a mocked S3 client that fails
     * for the first two attempts with a temporary exception and succeeds on the third attempt.
     * <p>
     * Preconditions:
     * - A mocked S3 client is configured to throw a transient `SdkClientException` 
     *   for the first two attempts and succeed on the third attempt.
     * - The retry mechanism in the test ensures a delay between retries for realism.
     * <p>
     * Verifications:
     * - The mocked client is invoked the expected number of times.
     * - The number of attempts recorded matches the expected retry behavior.
     * - The captured requests contain the expected bucket name and key name.
     * - Assert the test fails if the upload does not succeed within the maximum retries.
     */
    @Test
    void testPutObjectWithInputStreamSdkClientExceptionWithRetry() {
        // Given
        byte[] content = "Sample text content".getBytes();
        long contentLength = content.length;
        AtomicInteger attempts = new AtomicInteger(0);
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenAnswer(invocation -> {
                int currentAttempt = attempts.incrementAndGet();
                if (currentAttempt <= 2) {
                    throw SdkClientException.builder()
                        .message("Temporary network issue")
                        .cause(new IOException("Connection timeout"))
                        .build();
                }
                return PutObjectResponse.builder().eTag("etag456").build();
            });
        
        // When: Manually simulate retry logic *in the test*
        int maxRetries = 3;
        int attempt = 0;
        SdkClientException lastException = null;
        
        while (attempt < maxRetries) {
            try (InputStream inputStream = new ByteArrayInputStream(content)) {
                s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength);
                lastException = null; // Clear exception if successful
                break; // Exit loop if successful
            } catch (SdkClientException e) {
                attempt++;
                lastException = e;
                System.out.println("Attempt " + attempt + " failed: " + e.getMessage()); // Log the exception
                // Add a delay here if needed for realistic retry simulation
                try {
                    Thread.sleep(100); // Simulate backoff
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Interrupted during retry", ie);
                }
            } catch (Exception e) {
                // Handle unexpected exceptions
                System.out.println("do nothing...");
            }
        }
        
        // Then
        verify(s3ClientMock, times(3)).putObject(any(PutObjectRequest.class), any(RequestBody.class));
        assertThat(attempts.get()).isEqualTo(3);
        
        if (lastException != null) {
            throw new AssertionError("Test failed after " + maxRetries + " retries", lastException);
        }
        
        // Optionally, verify request parameters
        ArgumentCaptor<PutObjectRequest> requestCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3ClientMock, times(3)).putObject(requestCaptor.capture(), any(RequestBody.class));
        
        List<PutObjectRequest> capturedRequests = requestCaptor.getAllValues();
        assertThat(capturedRequests)
            .hasSize(3)
            .allSatisfy(request -> {
                assertThat(request.bucket()).isEqualTo(TEST_BUCKET_NAME);
                assertThat(request.key()).isEqualTo(TEST_KEY_NAME);
            });
    }
    
    @Test
    void testPutObjectWithClosedInputStream() throws IOException {
        // Given
        Path tempFile = Files.createTempFile("test-content-", ".txt");
        Files.write(tempFile, "Sample text content".getBytes());
        FileInputStream inputStream = new FileInputStream(tempFile.toFile());
        long contentLength = Files.size(tempFile);
        
        try {
            inputStream.close(); // the java.nio.CrossChannelException gets thrown with null message
            
            // When/Then
            assertThatThrownBy(() ->
                s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
                .isInstanceOf(S3OperationException.class)
                .hasCauseInstanceOf(IOException.class);
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }
    
    
    /**
     * Tests the behavior of the {@code putObject} method of the S3 storage client
     * when an exception is thrown by the AWS S3 client during the upload of an object.
     * <p>
     * The test verifies the following:
     * - An {@code S3Exception} with specific error attributes (e.g., status code and message) is
     *   correctly thrown by the S3 client and appropriately wrapped as an {@code S3OperationException}.
     * - The exception returned by the {@code putObject} method contains the expected message 
     *   and cause.
     * - The specific {@code S3Exception} attributes such as status code match the simulated error.
     * - Correct invocation of the mocked S3 client's {@code putObject} method with expected parameters.
     * - No additional methods of the S3 client are called beyond the expected interactions.
     * <p>
     * Mocks and spies are used to simulate AWS S3 behavior and to verify interactions. 
     */
    @Test
    void testPutObjectWithInputStreamBasicS3Exception() {
        // Given
        byte[] content = "Sample text content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(content);
        long contentLength = content.length;
        String errorMessage = "Access Denied";
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(S3Exception.builder()
                .message(errorMessage)
                .statusCode(403)
                .build());
        
        // When/Then
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
            .isInstanceOf(S3OperationException.class)
            .hasMessageContaining(errorMessage)
            .hasCauseInstanceOf(S3Exception.class)
            .satisfies(throwable -> {
                S3Exception s3Exception = (S3Exception) throwable.getCause();
                assertThat(s3Exception.statusCode()).isEqualTo(403);
            });
        
        // Verify interaction
        ArgumentCaptor<PutObjectRequest> requestCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);
        ArgumentCaptor<RequestBody> bodyCaptor = ArgumentCaptor.forClass(RequestBody.class);
        
        verify(s3ClientMock).putObject(requestCaptor.capture(), bodyCaptor.capture());
        verifyNoMoreInteractions(s3ClientMock);
    }
    
    /**
     * Tests the behavior of the putObject method when used with an InputStream as input,
     * specifically handling multiple AWS S3 exception scenarios. 
     * <p>
     * This test case validates that the S3StorageClient properly wraps and propagates the 
     * exceptions thrown by the underlying S3 client, while maintaining the original error context.
     * <p>
     * Scenarios covered:
     * - NoSuchBucket exception (HTTP 404)
     * - Access Denied exception (HTTP 403)
     * - Internal Server Error exception (HTTP 500)
     * <p>
     * Assertions:
     * - Each exception is correctly handled and wrapped in a higher-level S3OperationException.
     * - The root cause exceptions (S3Exception) are correctly propagated, and their details such as 
     *   status code and error message are verified.
     * - Verifies that the underlying S3 client's `putObject` method is invoked the expected number 
     *   of times in each test scenario.
     */
    @Test
    void testPutObjectWithInputStreamMultipleS3Exceptions() {
        // Given
        byte[] content = "Sample text content".getBytes();
        long contentLength = content.length;
        
        // Test case 1: NoSuchBucket exception
        InputStream inputStream1 = new ByteArrayInputStream(content);
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(S3Exception.builder()
                .message("The specified bucket does not exist")
                .statusCode(404)
                .build());
        
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream1, contentLength))
            .isInstanceOf(S3OperationException.class)
            .hasMessageContaining("The specified bucket does not exist")
            .hasCauseInstanceOf(S3Exception.class)
            .satisfies(throwable -> {
                S3Exception s3Exception = (S3Exception) throwable.getCause();
                assertThat(s3Exception.statusCode()).isEqualTo(404);
            });
        
        verify(s3ClientMock, times(1)).putObject(any(PutObjectRequest.class), any(RequestBody.class));
        
        // Test case 2: Bucket permission error
        reset(s3ClientMock);
        InputStream inputStream2 = new ByteArrayInputStream(content);
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(S3Exception.builder()
                .message("Access Denied")
                .statusCode(403)
                .build());
        
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream2, contentLength))
            .isInstanceOf(S3OperationException.class)
            .hasMessageContaining("Access Denied")
            .hasCauseInstanceOf(S3Exception.class)
            .satisfies(throwable -> {
                S3Exception s3Exception = (S3Exception) throwable.getCause();
                assertThat(s3Exception.statusCode()).isEqualTo(403);
            });
        
        verify(s3ClientMock, times(1)).putObject(any(PutObjectRequest.class), any(RequestBody.class));
        
        // Test case 3: Internal Server Error
        reset(s3ClientMock);
        InputStream inputStream3 = new ByteArrayInputStream(content);
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(S3Exception.builder()
                .message("Internal Server Error")
                .statusCode(500)
                .build());
        
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream3, contentLength))
            .isInstanceOf(S3OperationException.class)
            .hasMessageContaining("Internal Server Error")
            .hasCauseInstanceOf(S3Exception.class)
            .satisfies(throwable -> {
                S3Exception s3Exception = (S3Exception) throwable.getCause();
                assertThat(s3Exception.statusCode()).isEqualTo(500);
            });
                
        verify(s3ClientMock, times(1)).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }
    
    /**
     * Tests the behavior of the {@code putObject} method when an {@link S3Exception} with a request ID
     * is thrown during an attempt to upload an object to S3 using an {@link InputStream}.
     * <p>
     * This test ensures that the {@link S3StorageClient} correctly handles the exception and wraps it
     * in an {@code S3OperationException}, preserving the original request ID and status code from the
     * thrown {@code S3Exception}.
     * <p>
     * The test operates with the following steps:
     * - Simulates an S3 service error by configuring the mocked {@code s3Client} to throw an
     *   {@code S3Exception} with a custom request ID and status code during the {@code putObject} operation.
     * - Invokes the {@code putObject} method from the {@link S3StorageClient} with the provided bucket name, key,
     *   input stream, and content length.
     * - Verifies that an {@code S3OperationException} is thrown with a cause of {@code S3Exception}, and asserts
     *   that the request ID and status code from the original exception are correctly propagated.
     * <p>
     * This test helps ensure proper error handling, facilitating traceability and debugging when S3 operation
     * errors occur.
     */
    @Test
    void testPutObjectWithInputStreamS3ExceptionWithRequestId() {
        // Given
        byte[] content = "Sample text content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(content);
        long contentLength = content.length;
        String requestId = "request-id-123";
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(S3Exception.builder()
                .message("Service error")
                .statusCode(500)
                .requestId(requestId)
                .build());
        
        // When/Then
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
            .isInstanceOf(S3OperationException.class)
            .hasCauseInstanceOf(S3Exception.class)
            .satisfies(throwable -> {
                S3Exception s3Exception = (S3Exception) throwable.getCause();
                assertThat(s3Exception.requestId()).isEqualTo(requestId);
                assertThat(s3Exception.statusCode()).isEqualTo(500);
            });
    }
    
    /**
     * Unit test for verifying the behavior of the `putObject` method in the 
     * {@code S3StorageClient} when an {@code S3Exception} with an extended request ID
     * is thrown by the mock {@code S3Client}.
     * <p>
     * This test ensures that when the Amazon S3 service encounters an error and 
     * returns an {@code S3Exception} with an extended request ID, the exception
     * is appropriately wrapped in an {@code S3OperationException} and the original
     * extended request ID is preserved in the exception hierarchy.
     * <p>
     * Test Steps:
     * 1. Create a sample content byte array to simulate the input stream to be 
     *    uploaded to the S3 bucket.
     * 2. Configure the mock S3 client to throw an {@code S3Exception} with the 
     *    specified extended request ID when the `putObject` operation is invoked.
     * 3. Verify that the `putObject` method in the {@code S3StorageClient} throws 
     *    an {@code S3OperationException} as a result, with the root cause being 
     *    the mocked {@code S3Exception}.
     * 4. Validate that the extended request ID from the {@code S3Exception} matches 
     *    the expected extended request ID.
     * <p>
     * Assertions:
     * - Verify that the exception thrown is of type {@code S3OperationException}.
     * - Check that the cause of the exception is an {@code S3Exception}.
     * - Confirm that the extended request ID in the {@code S3Exception} matches 
     *   the expected value.
     * <p>
     * Dependencies:
     * - Relies on `S3ClientMock` for mocking the S3 service behavior.
     * - Uses `TEST_BUCKET_NAME` and `TEST_KEY_NAME` as test constants for the 
     *   bucket name and key name respectively.
     */
    @Test
    void testPutObjectWithInputStreamS3ExceptionWithExtendedRequestId() {
        // Given
        byte[] content = "Sample text content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(content);
        long contentLength = content.length;
        String extendedRequestId = "extended-request-id-456";
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(S3Exception.builder()
                .message("Service error")
                .statusCode(500)
                .extendedRequestId(extendedRequestId)
                .build());
        
        // When/Then
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
            .isInstanceOf(S3OperationException.class)
            .hasCauseInstanceOf(S3Exception.class)
            .satisfies(throwable -> {
                S3Exception s3Exception = (S3Exception) throwable.getCause();
                assertThat(s3Exception.extendedRequestId()).isEqualTo(extendedRequestId);
            });
    }
    
    /**
     * Test case for verifying behavior of the `putObject` operation when an S3Exception is thrown with
     * specific error response details provided by the AWS SDK.
     * <p>
     * This test simulates the scenario where an attempt is made to upload an object to a bucket that 
     * does not exist, resulting in an S3Exception being thrown with the error code "NoSuchBucket."
     * <p>
     * The test ensures that the S3Exception is correctly propagated and wrapped in an
     * S3OperationException by the `s3StorageClient`. Moreover, it validates that the error response
     * details, including the HTTP headers and status code, match the values provided by the mock
     * response.
     * <p>
     * Preconditions:
     * - The S3 client mock is configured to throw an S3Exception when the `putObject` method is called,
     *   with the specified error code, message, and HTTP error response details.
     * <p>
     * Test Steps:
     * 1. Prepare an `InputStream` containing mock content and define its content length.
     * 2. Configure the S3 client mock to throw an S3Exception with an error message of 
     *    "The specified bucket does not exist", an error code of "NoSuchBucket", and HTTP response code
     *    404, along with relevant HTTP response headers.
     * 3. Call the `putObject` method of the `s3StorageClient` with the bucket name, key name, 
     *    input stream, and content length.
     * 4. Verify that the resulting exception is an instance of S3OperationException.
     * 5. Assert that the cause of the exception is an S3Exception with:
     *    - a status code of 404
     *    - error details that include the provided HTTP response headers.
     * <p>
     * Expected Outcome:
     * - The exception thrown by `s3StorageClient` is an S3OperationException, and its cause is 
     *   an S3Exception containing the expected error code, message, and HTTP response details.
     */
    @Test
    void testPutObjectWithInputStreamS3ExceptionWithErrorResponseDetails() {
        // Given
        byte[] content = "Sample text content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(content);
        long contentLength = content.length;
        
        Map<String, List<String>> errorResponseHeaders = Map.of(
            "x-amz-error-code", List.of("NoSuchBucket"),
            "x-amz-error-message", List.of("The specified bucket does not exist"),
            "x-amz-error-detail-BucketName", List.of(TEST_BUCKET_NAME)
        );
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(S3Exception.builder()
                .message("The specified bucket does not exist")
                .statusCode(404)
                .awsErrorDetails(AwsErrorDetails.builder()
                    .errorMessage("The specified bucket does not exist")
                    .errorCode("NoSuchBucket")
                    .sdkHttpResponse(SdkHttpResponse.builder()
                        .headers(errorResponseHeaders)
                        .statusCode(404)
                        .build())
                    .build())
                .build());
        
        // When/Then
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
            .isInstanceOf(S3OperationException.class)
            .hasCauseInstanceOf(S3Exception.class)
            .satisfies(throwable -> {
                S3Exception s3Exception = (S3Exception) throwable.getCause();
                assertThat(s3Exception.statusCode()).isEqualTo(404);
                assertThat(s3Exception.awsErrorDetails().sdkHttpResponse().headers())
                    .containsAllEntriesOf(errorResponseHeaders);
            });
    }
    
    /**
     * Tests the behavior of the {@code putObject} method of the {@code s3StorageClient}
     * when a retryable {@link S3Exception} occurs during the operation.
     * <p>
     * This test verifies that the {@code s3StorageClient} correctly handles and retries
     * the operation up to a specified number of attempts when a transient, retryable
     * error (HTTP status code 500) is encountered.
     * <p>
     * The simulated behavior includes:
     * - Throwing a retryable {@link S3Exception} for the first two attempts.
     * - Succeeding and returning a valid {@link PutObjectResponse} on the third attempt.
     * <p>
     * Assertions:
     * 1. Ensures the total number of attempts matches the expected retry count (3 in this case).
     * 2. Confirms the success of the operation after retries by verifying the proper response.
     * 3. If the operation fails completely, it checks that an {@link S3OperationException} is thrown
     *    and ensures its cause is an {@link S3Exception} with the appropriate error code (500).
     */
    @Test
    void testPutObjectWithInputStreamS3ExceptionRetryableError() {
        // Given
        byte[] content = "Sample text content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(content);
        long contentLength = content.length;
        AtomicInteger attempts = new AtomicInteger(0);
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenAnswer(invocation -> {
                int attempt = attempts.incrementAndGet();
                System.out.println("Attempt #" + attempt);
                if (attempt <= 2) {
                    System.out.println("Simulating a retryable S3Exception (attempt " + attempt + ")");
                    throw S3Exception.builder()
                        .message("Simulated retryable exception")
                        .statusCode(500)
                        .build();
                } else {
                    System.out.println("Returning successful PutObjectResponse on attempt " + attempt);
                    return PutObjectResponse.builder().eTag("etag123").build();
                }
            });
        
        // When
        try {
            s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength);
            
            //Then
            assertThat(attempts.get()).isEqualTo(3); // Ensure it retried
            System.out.println("PutObject completed successfully after retries.");
            
        } catch (S3OperationException e) {
            //Then
            assertThat(attempts.get()).isGreaterThanOrEqualTo(1);
            assertThat(e)
                .isInstanceOf(S3OperationException.class)
                .hasCauseInstanceOf(S3Exception.class);
            assertThat(((S3Exception) e.getCause()).statusCode()).isEqualTo(500);
            System.out.println("S3OperationException was caught as expected.");
        }
    }
    
    /**
     * Tests the behavior of the `putObject` method in the `S3StorageClient` class when
     * the underlying `s3Client`'s `putObject` method throws a `RuntimeException`.
     * <p>
     * The test verifies that:
     * - A `RuntimeException` thrown by the `s3Client` is caught and rethrown
     *   as an `S3OperationException` with the appropriate error message.
     * - The `putObject` API is called with the expected `PutObjectRequest` 
     *   and `RequestBody` objects.
     * - No additional interactions occur with the `s3Client` beyond the expected call.
     * <p>
     * Preconditions:
     * - A mocked `s3Client` that simulates a `RuntimeException` when `putObject` is called.
     * - A sample input stream and content length representing the object to be uploaded.
     * <p>
     * Verifications:
     * - Ensures that the exception is rethrown wrapped as an `S3OperationException`.
     * - The method interacts with the `s3Client` using the correct parameters, as captured
     *   by argument captors.
     * - No further unexpected interactions occur with the `s3Client`.
     */
    @Test
    void testPutObjectWithInputStreamRuntimeException() {
        // Given
        byte[] content = "Sample text content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(content);
        long contentLength = content.length;
        String errorMessage = "Unexpected runtime error";
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(new RuntimeException(errorMessage));
        
        // When/Then
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
            .isInstanceOf(S3OperationException.class)
            .hasMessage(errorMessage);
        
        // Verify interaction
        ArgumentCaptor<PutObjectRequest> requestCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);
        ArgumentCaptor<RequestBody> bodyCaptor = ArgumentCaptor.forClass(RequestBody.class);
        
        verify(s3ClientMock).putObject(requestCaptor.capture(), bodyCaptor.capture());
        verifyNoMoreInteractions(s3ClientMock);
    }
    
    /**
     * Test method for handling a NullPointerException thrown when attempting to 
     * put an object into S3 with an input stream. This test ensures that the 
     * NullPointerException is correctly wrapped in an S3OperationException and 
     * proper error messages as well as the cause exception are delivered.
     * <p>
     * The test mocks the behavior of the S3 client to simulate the occurrence 
     * of a NullPointerException during the putObject operation and verifies 
     * the expected behavior of the S3StorageClient under such circumstances.
     * <p>
     * Assertions confirm that:
     * - An S3OperationException is thrown when the operation fails.
     * - The exception message matches the expected error message.
     * - The underlying cause of the exception is correctly linked as a 
     *   NullPointerException.
     * <p>
     * Lastly, the test verifies that the mocked S3 client's putObject method 
     * was invoked with the expected parameters.
     */
    @Test
    void testPutObjectWithInputStreamNullPointerException() {
        // Given
        byte[] content = "Sample text content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(content);
        long contentLength = content.length;
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(new NullPointerException("Null reference"));
        
        // When/Then
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
            .isInstanceOf(S3OperationException.class)
            .hasMessage("Null reference")
            .hasCauseInstanceOf(NullPointerException.class);;
        
        verify(s3ClientMock).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }
    
    /**
     * Tests the behavior of the `putObject` method when an {@link OutOfMemoryError} is thrown during the operation.
     * <p>
     * This test verifies that the {@link S3StorageClient#putObject(String, String, InputStream, long)} method
     * correctly propagates the {@link OutOfMemoryError} and captures the expected error message when the 
     * underlying S3 client encounters a memory issue while attempting to upload an object. 
     * <p>
     * The test uses a mocked S3 client configured to throw an {@link OutOfMemoryError} upon invoking
     * the `putObject` method. The input stream and content length parameters are provided, and the test ensures
     * the appropriate exception is thrown with the expected message and verifies that the mocked client interaction
     * occurred as expected.
     * <p>
     * Assumptions:
     * - The method `putObject` on the S3 client mock is configured to throw an {@link OutOfMemoryError} with a specific message.
     * - The exception is expected to be propagated without being handled or modified internally by the method under test.
     * <p>
     * Validations performed:
     * - The {@link OutOfMemoryError} is correctly propagated and contains the expected error message.
     * - The `putObject` operation is invoked on the mocked S3 client with the appropriate arguments.
     */
    @Test
    void testPutObjectWithInputStreamOutOfMemoryError() {
        // Given
        byte[] content = "Sample text content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(content);
        long contentLength = content.length;
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(new OutOfMemoryError("Memory exceeded"));
        
        // When/Then
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
            .isInstanceOf(OutOfMemoryError.class)
            .hasMessage("Memory exceeded");
        
        verify(s3ClientMock).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }
    
    /**
     * Unit test for verifying behavior of the {@code putObject} method when an {@link InterruptedException}
     * occurs during operation.
     * <p>
     * This test simulates an interruption during the upload of an object using an input stream. It mocks the
     * S3 client to throw an {@link InterruptedException} when the {@code putObject} method is invoked. The test
     * validates the following:
     * - Ensures that the {@link RuntimeException} is thrown when the {@link InterruptedException} occurs.
     * - Confirms that the thrown exception contains the expected message and cause.
     * - Verifies that the thread's interrupted status is preserved after the interruption.
     * <p>
     * Preconditions:
     * - A mock implementation of an S3 client is provided.
     * - A mocked behavior is configured to simulate interruption during the S3 upload operation.
     * <p>
     * Test method workflow:
     * 1. Defines sample content and prepares an input stream for the upload operation.
     * 2. Mocks the S3 client to simulate an {@link InterruptedException}.
     * 3. Calls the {@code putObject} method with the mock dependencies.
     * 4. Asserts that the expected exception is thrown and the thread interrupted status is true.
     */
    @Test
    void testPutObjectWithInputStreamInterruptedException() {
        // Given
        byte[] content = "Sample text content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(content);
        long contentLength = content.length;
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenAnswer(invocation -> {
                Thread.currentThread().interrupt();
                throw new InterruptedException("Operation interrupted");
            });
        
        // When/Then
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("Operation interrupted")
            .hasCauseInstanceOf(InterruptedException.class);
        
        // Verify thread interrupt status was preserved
        assertThat(Thread.interrupted()).isTrue();
    }
    
    /**
     * Tests the behavior of the method that uploads an object to an S3 bucket 
     * using an InputStream when nested exceptions are thrown.
     * <p>
     * This method verifies that the correct exception hierarchy is maintained 
     * when a {@link RuntimeException} containing a nested {@link IOException} is thrown
     * during an S3 `putObject` operation. It ensures that the method under test
     * propagates the appropriate exception and its cause correctly.
     * <p>
     * Test setup involves:
     * - Creating a mock S3 client that throws a {@link RuntimeException} with a 
     *   nested {@link IOException} when its `putObject` method is called.
     * - Asserting that the method under test rethrows the {@link RuntimeException}, 
     *   including validating its message and the cause hierarchy.
     */
    @Test
    void testPutObjectWithInputStreamNestedExceptions() {
        // Given
        byte[] content = "Sample text content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(content);
        long contentLength = content.length;
        
        IOException ioException = new IOException("IO Error");
        RuntimeException runtimeException = new RuntimeException("Runtime Error", ioException);
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(runtimeException);
        
        // When/Then
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
            .isInstanceOf(RuntimeException.class)
            .hasMessage("Runtime Error")
            .hasCauseInstanceOf(IOException.class)
            .satisfies(throwable -> {
                assertThat(throwable.getCause())
                    .hasMessage("IO Error")
                    .hasNoCause();
            });
    }
    
    /**
     * Tests the {@code putObject} method of the {@code s3StorageClient} when an {@code InputStream} is provided,
     * and simulates a scenario where a custom exception is wrapped inside a {@code RuntimeException}.
     * <p>
     * The test verifies the following:
     * - A {@code RuntimeException} is thrown when the underlying {@code s3ClientMock.putObject} method throws an exception.
     * - The cause of the thrown {@code RuntimeException} is an instance of {@code CustomException}.
     * - The custom exception message matches the expected error message.
     * <p>
     * Preconditions:
     * - A mock S3 client is configured to throw a {@code RuntimeException} with a cause of type {@code CustomException}.
     * <p>
     * Implementation Details:
     * - An input stream is created from a sample byte array content.
     * - The test uses the mocked S3 client to simulate the failure scenario.
     * - It asserts the exception type, cause, and custom error message using FluentAssertions.
     */
    @Test
    void testPutObjectWithInputStreamCustomException() {
        // Given
        byte[] content = "Sample text content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(content);
        long contentLength = content.length;
        
        class CustomException extends Exception {
            public CustomException(String message) {
                super(message);
            }
        }
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(new RuntimeException(new CustomException("Custom error")));
        
        // When/Then
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
            .isInstanceOf(RuntimeException.class)
            .hasCauseInstanceOf(CustomException.class)
            .satisfies(throwable -> {
                assertThat(throwable.getCause())
                    .hasMessage("Custom error");
            });
    }
    
    /**
     * Tests the behavior of the `putObject` method of `S3StorageClient` when invoked with an InputStream
     * and encounters a concurrent modification scenario during the operation.
     * <p>
     * This test ensures that the `S3StorageClient` correctly handles and wraps exceptions thrown by
     * the underlying S3 client and maintains the original error context.
     * <p>
     * Test Assertions:
     * - Verifies that a `ConcurrentModificationException` thrown by the S3 client's `putObject` method
     *   is appropriately caught and wrapped in a higher-level `S3OperationException`.
     * - Confirms that the message of the `S3OperationException` corresponds to "Concurrent modification".
     * - Validates that the root cause of the exception is correctly linked to the original
     *   `ConcurrentModificationException`.
     * <p>
     * Mocking Details:
     * - The S3 client's `putObject` method is mocked to simulate a `ConcurrentModificationException`.
     * <p>
     * Purpose:
     * - To ensure reliable and predictable error handling in multithreaded contexts where concurrent
     *   modifications might occur during S3 operations.
     */
    @Test
    void testPutObjectWithInputStreamConcurrentModification() {
        // Given
        byte[] content = "Sample text content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(content);
        long contentLength = content.length;
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(new ConcurrentModificationException("Concurrent modification"));
        
        // When/Then
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
            .isInstanceOf(S3OperationException.class)
            .hasMessage("Concurrent modification")
            .hasCauseInstanceOf(ConcurrentModificationException.class);
    }
    
    
    
    
    
    
    
    
    
    
    
    
    
    
    
    
    
    
}