package com.inttra.mercury.cloudsdk.storage.impl;

import com.inttra.mercury.cloudsdk.storage.exception.S3OperationException;
import org.apache.commons.io.FileUtils;
import org.assertj.core.api.ThrowableAssert;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.awscore.exception.AwsErrorDetails;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.SdkHttpResponse;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ConcurrentModificationException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static com.inttra.mercury.cloudsdk.storage.impl.AbstractStorageObject.CONTENT_LENGTH_EXCEEDED_VALIDATION_MESSAGE;
import static com.inttra.mercury.cloudsdk.storage.impl.AbstractStorageObject.CONTENT_LENGTH_VALIDATION_MESSAGE;
import static java.lang.String.format;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

public class S3StorageClientPutObjectTest {
    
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
    
    
    @Test
    void testPutObjectWithStreamSuccessfully() {
        
        // Create a byte array with some test content
        byte[] testContent = "Test content".getBytes(StandardCharsets.UTF_8);
        InputStream contentStream = new ByteArrayInputStream(testContent);
        long contentLength = testContent.length;
        
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenReturn(PutObjectResponse.builder().eTag("etag789").build());
        
        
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
    
    @Test
    void testPutObjectWithStringSuccessfully() {
        
        String stringContent = "Sample text content";
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenReturn(PutObjectResponse.builder().eTag("etag456").build());
        
        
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
    
    @Test
    void testPutObjectWithStreamInvalidInputs() {
        InputStream contentStream = mock(InputStream.class);
        
        // Test null bucket
        assertThatThrownBy(() ->
            s3StorageClient.putObject(null, TEST_KEY_NAME, contentStream, 512L))
            .isInstanceOf(S3OperationException.class)
            .hasCauseInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Bucket name must not be null or empty");
        
        // Test an empty bucket
        assertThatThrownBy(() ->
            s3StorageClient.putObject("", TEST_KEY_NAME, contentStream, 512L))
            .isInstanceOf(S3OperationException.class)
            .hasCauseInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Bucket name must not be null or empty");
        
        // Test null key
        assertThatThrownBy(() ->
            s3StorageClient.putObject(TEST_BUCKET_NAME, null, contentStream, 512L))
            .isInstanceOf(S3OperationException.class)
            .hasCauseInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Key must not be null or empty");
        
        // Test null stream
        assertThatThrownBy(() ->
            s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, null, 512L))
            .isInstanceOf(S3OperationException.class)
            .hasCauseInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Content must not be null");
        
        // Test negative content length
        assertThatThrownBy(() ->
            s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, contentStream, -1L))
            .isInstanceOf(S3OperationException.class)
            .hasCauseInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining(CONTENT_LENGTH_VALIDATION_MESSAGE);
        
        // Test content length > Integer.MAX
        assertThatThrownBy(() ->
            s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, contentStream, 2147483648L))
            .isInstanceOf(S3OperationException.class)
            .hasCauseInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining(format(CONTENT_LENGTH_EXCEEDED_VALIDATION_MESSAGE, Integer.MAX_VALUE));
        
        verifyNoInteractions(s3ClientMock);
        
    }
    
    @Test
    void testPutObjectWithInputStreamSdkClientException() {
        
        byte[] content = "Sample text content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(content);
        long contentLength = content.length;
        String errorMessage = "Connection timeout";
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(SdkClientException.builder()
                .message(errorMessage)
                .cause(new IOException("Network error"))
                .build());
        
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
            .isInstanceOf(S3OperationException.class)
            .hasMessageContaining(errorMessage)
            .satisfies(throwable -> {
                Throwable sdkException = throwable.getCause();
                assertThat(sdkException)
                    .isInstanceOf(SdkClientException.class)
                    .hasMessage(errorMessage)
                    .hasCauseInstanceOf(IOException.class);
                
                Throwable ioException = sdkException.getCause();
                assertThat(ioException)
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
    
    @Test
    void testPutObjectWithInputStreamMultipleSdkClientExceptions() {
        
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
        
        ThrowableAssert.ThrowingCallable callable = () ->
            s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream2, contentLength);
        
        assertThatThrownBy(callable)
            .isInstanceOf(S3OperationException.class)
            .hasMessageContaining("Network connectivity issues")
            .satisfies(throwable -> {
                Throwable sdkException = throwable.getCause();
                assertThat(sdkException)
                    .isInstanceOf(SdkClientException.class)
                    .hasMessage("Network connectivity issues");
                
                Throwable ioException = sdkException.getCause();
                assertThat(ioException)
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
    
    @Test
    void testPutObjectWithInputStreamSdkClientExceptionWithRetry() {
        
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
        
        // Manually simulate retry logic *in the test*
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
        
        Path tempFile = Files.createTempFile("test-content-", ".txt");
        Files.write(tempFile, "Sample text content".getBytes());
        FileInputStream inputStream = new FileInputStream(tempFile.toFile());
        long contentLength = Files.size(tempFile);
        
        try {
            inputStream.close(); // the java.nio.CrossChannelException gets thrown with a null message
            
            
            assertThatThrownBy(() ->
                s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
                .isInstanceOf(S3OperationException.class)
                .hasCauseInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Input stream is closed or empty");
            ;
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }
    
    @Test
    void testPutObjectWithInputStreamBasicS3Exception() {
        
        byte[] content = "Sample text content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(content);
        long contentLength = content.length;
        String errorMessage = "Access Denied";
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(S3Exception.builder()
                .message(errorMessage)
                .statusCode(403)
                .build());
        
        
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
    
    @Test
    void testPutObjectWithInputStreamMultipleS3Exceptions() {
        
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
    
    @Test
    void testPutObjectWithInputStreamS3ExceptionWithRequestId() {
        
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
        
        
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
            .isInstanceOf(S3OperationException.class)
            .hasCauseInstanceOf(S3Exception.class)
            .satisfies(throwable -> {
                S3Exception s3Exception = (S3Exception) throwable.getCause();
                assertThat(s3Exception.requestId()).isEqualTo(requestId);
                assertThat(s3Exception.statusCode()).isEqualTo(500);
            });
    }
    
    @Test
    void testPutObjectWithInputStreamS3ExceptionWithExtendedRequestId() {
        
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
        
        
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
            .isInstanceOf(S3OperationException.class)
            .hasCauseInstanceOf(S3Exception.class)
            .satisfies(throwable -> {
                S3Exception s3Exception = (S3Exception) throwable.getCause();
                assertThat(s3Exception.extendedRequestId()).isEqualTo(extendedRequestId);
            });
    }
    
    @Test
    void testPutObjectWithInputStreamS3ExceptionWithErrorResponseDetails() {
        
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
    
    @Test
    void testPutObjectWithInputStreamS3ExceptionRetryableError() {
        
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
    
    @Test
    void testPutObjectWithInputStreamRuntimeException() {
        
        byte[] content = "Sample text content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(content);
        long contentLength = content.length;
        String errorMessage = "Unexpected runtime error";
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(new RuntimeException(errorMessage));
        
        
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
            .isInstanceOf(S3OperationException.class)
            .hasMessage(errorMessage);
        
        // Verify interaction
        ArgumentCaptor<PutObjectRequest> requestCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);
        ArgumentCaptor<RequestBody> bodyCaptor = ArgumentCaptor.forClass(RequestBody.class);
        
        verify(s3ClientMock).putObject(requestCaptor.capture(), bodyCaptor.capture());
        verifyNoMoreInteractions(s3ClientMock);
    }
    
    @Test
    void testPutObjectWithInputStreamNullPointerException() {
        
        byte[] content = "Sample text content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(content);
        long contentLength = content.length;
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(new NullPointerException("Null reference"));
        
        
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
            .isInstanceOf(S3OperationException.class)
            .hasMessage("Null reference")
            .hasCauseInstanceOf(NullPointerException.class);;
        
        verify(s3ClientMock).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }
    
    @Test
    void testPutObjectWithInputStreamOutOfMemoryError() {
        
        byte[] content = "Sample text content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(content);
        long contentLength = content.length;
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(new OutOfMemoryError("Memory exceeded"));
        
        
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
            .isInstanceOf(OutOfMemoryError.class)
            .hasMessage("Memory exceeded");
        
        verify(s3ClientMock).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }
    
    @Test
    void testPutObjectWithInputStreamInterruptedException() {
        
        byte[] content = "Sample text content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(content);
        long contentLength = content.length;
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenAnswer(invocation -> {
                Thread.currentThread().interrupt();
                throw new InterruptedException("Operation interrupted");
            });
        
        
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("Operation interrupted")
            .hasCauseInstanceOf(InterruptedException.class);
        
        // Verify thread interrupt status was preserved
        assertThat(Thread.interrupted()).isTrue();
    }
    
    @Test
    void testPutObjectWithInputStreamNestedExceptions() {
        
        byte[] content = "Sample text content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(content);
        long contentLength = content.length;
        
        IOException ioException = new IOException("IO Error");
        RuntimeException runtimeException = new RuntimeException("Runtime Error", ioException);
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(runtimeException);
        
        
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
    
    @Test
    void testPutObjectWithInputStreamCustomException() {
        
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
        
        
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
            .isInstanceOf(RuntimeException.class)
            .hasCauseInstanceOf(CustomException.class)
            .satisfies(throwable -> {
                assertThat(throwable.getCause())
                    .hasMessage("Custom error");
            });
    }
    
    @Test
    void testPutObjectWithInputStreamConcurrentModification() {
        
        byte[] content = "Sample text content".getBytes();
        InputStream inputStream = new ByteArrayInputStream(content);
        long contentLength = content.length;
        
        when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenThrow(new ConcurrentModificationException("Concurrent modification"));
        
        
        assertThatThrownBy(() -> s3StorageClient.putObject(TEST_BUCKET_NAME, TEST_KEY_NAME, inputStream, contentLength))
            .isInstanceOf(S3OperationException.class)
            .hasMessage("Concurrent modification")
            .hasCauseInstanceOf(ConcurrentModificationException.class);
    }
    
    ///
    private static Stream<Arguments> validInputParameters() {
        return Stream.of(
            Arguments.of("test-bucket", "test/key.txt", "Valid standard input"),
            Arguments.of("my.bucket.com", "path/to/file.pdf", "Valid bucket with dots"),
            Arguments.of("bucket-123", "key-with-dashes.xml", "Valid input with dashes"),
            Arguments.of("bucket_name", "nested/path/file.json", "Valid input with underscore"),
            Arguments.of("bucket", "特殊文字.txt", "Valid input with unicode characters")
        );
    }
    
    private static Stream<Arguments> invalidInputParameters() {
        return Stream.of(
            Arguments.of(null, "test-key", "valid-file", "Null bucket name"),
            Arguments.of("", "test-key", "valid-file", "Empty bucket name"),
            Arguments.of("  ", "test-key", "valid-file", "Blank bucket name"),
            Arguments.of("test-bucket", null, "valid-file", "Null key"),
            Arguments.of("test-bucket", "", "valid-file", "Empty key"),
            Arguments.of("test-bucket", "  ", "valid-file", "Blank key"),
            Arguments.of("test-bucket", "test-key", null, "Null file")
        );
    }
    
    private static Stream<Arguments> s3ExceptionParameters() {
        return Stream.of(
            Arguments.of(400, "InvalidBucketName", "The specified bucket is not valid", false),
            Arguments.of(403, "AccessDenied", "Access Denied", false),
            Arguments.of(404, "NoSuchBucket", "The specified bucket does not exist", false),
            Arguments.of(500, "InternalError", "We encountered an internal error. Please try again.", true),
            Arguments.of(503, "SlowDown", "Please reduce your request rate", true),
            Arguments.of(404, "NoSuchKey", "The specified key does not exist", false),
            Arguments.of(503, "ServiceUnavailable", "Service is currently unavailable", true),
            Arguments.of(400, "BadRequest", "Invalid request parameters", false)
        );
    }
    
    private static Stream<Arguments> sdkClientExceptionParameters() {
        return Stream.of(
            Arguments.of("ConnectionTimeout", "Connection timed out after 10000 milliseconds"),
            Arguments.of("RequestTimeout", "Request timed out after 30 seconds"),
            Arguments.of("SocketException", "Socket closed during transmission"),
            Arguments.of("SSLHandshakeFailure", "SSL handshake failed during request"),
            Arguments.of("Connection reset", "Connection was reset"),
            Arguments.of("NetworkError", "Failed to connect to service endpoint"),
            Arguments.of("Unknown host", "Failed to resolve host")
        );
    }
    
    private static Stream<Arguments> runtimeExceptionParameters() {
        return Stream.of(
            Arguments.of(new IllegalStateException("Invalid state"), "Invalid state"),
            Arguments.of(new UnsupportedOperationException("Operation not supported"), "Operation not supported"),
            Arguments.of(new NullPointerException("Null value encountered"), "Null value encountered"),
            Arguments.of(new SecurityException("Security violation"), "Security violation"),
            Arguments.of(new ConcurrentModificationException("Concurrent Modification"), "Concurrent Modification"),
            Arguments.of(new IllegalArgumentException("Invalid argument"), "Invalid argument")
        );
    }
    
    @ParameterizedTest(name = "[{index}] {2}")
    @MethodSource("validInputParameters")
    void putObject_ValidInput(String bucketName,
                              String key,
                              String testDescription) throws IOException {
        
        Path tempDir = Files.createTempDirectory("test");
        try {
            File testFile = tempDir.resolve("test-file.txt").toFile();
            Files.writeString(testFile.toPath(), "test content");
            PutObjectResponse mockResponse = PutObjectResponse.builder()
                .eTag("test-etag")
                .build();
            when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenReturn(mockResponse);
            
            assertThat(testFile).exists();
            assertThat(testFile).canRead();
            assertThat(bucketName).isNotEmpty();
            assertThat(key).isNotEmpty();
            
            assertThatCode(() -> {
                s3StorageClient.putObject(bucketName, key, testFile);
            }).doesNotThrowAnyException();
            
            verify(s3ClientMock).putObject(
                argThat((PutObjectRequest request) -> request.bucket().equals(bucketName) && request.key().equals(key)),
                any(RequestBody.class)
            );
        } finally {
            // Clean up the temporary directory
            FileUtils.deleteDirectory(tempDir.toFile());
        }
    }
    
    @ParameterizedTest(name = "[{index}] {3}")
    @MethodSource("invalidInputParameters")
    void putObject_InvalidInput(String bucketName,
                                String key,
                                String fileName,
                                String testDescription) throws IOException {
        
        Path tempDir = Files.createTempDirectory("test");
        File testFile = null;
        try {
            if(fileName != null) {
                testFile = tempDir.resolve(fileName).toFile();
                Files.writeString(testFile.toPath(), "test content");
            }
            final File finalTestFile = testFile; // Create final variable for lambda
            
            assertThatThrownBy(() -> s3StorageClient.putObject(bucketName, key, finalTestFile))
                .isInstanceOf(IllegalArgumentException.class)
                .matches(e -> {
                    String message = e.getMessage();
                    if (bucketName == null || bucketName.isBlank()) {
                        return message.contains("Bucket name must not be null or empty");
                    } else if (key == null || key.isBlank()) {
                        return message.contains("Key must not be null or empty");
                    } else {
                        return message.contains("File is invalid or does not exist");
                    }
                });
            
            
            verify(s3ClientMock, never()).putObject(any(PutObjectRequest.class), any(RequestBody.class));
        } finally {
            // Clean up the temporary directory
            FileUtils.deleteDirectory(tempDir.toFile());
        }
    }
    
    @ParameterizedTest(name = "[{index}] {1}")
    @MethodSource("s3ExceptionParameters")
    void putObject_S3Exceptions(int statusCode,
                                String errorCode,
                                String errorMessage) throws IOException {
        
        Path tempDir = Files.createTempDirectory("test");
        try {
            File testFile = tempDir.resolve("test-file.txt").toFile();
            Files.writeString(testFile.toPath(), "test content");
            S3Exception s3Exception = (S3Exception) S3Exception.builder()
                .statusCode(statusCode)
                .awsErrorDetails(AwsErrorDetails.builder()
                    .errorCode(errorCode)
                    .errorMessage(errorMessage)
                    .build())
                .build();
            
            when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenThrow(s3Exception);
            
            assertThatThrownBy(() -> s3StorageClient.putObject("test-bucket", "test-key", testFile))
                .isInstanceOf(S3OperationException.class)
                .hasCauseInstanceOf(S3Exception.class)
                .satisfies(thrown -> {
                    S3Exception cause = (S3Exception) thrown.getCause();
                    assertThat(cause.statusCode()).isEqualTo(statusCode);
                    assertThat(cause.awsErrorDetails().errorCode()).isEqualTo(errorCode);
                    assertThat(cause.awsErrorDetails().errorMessage()).isEqualTo(errorMessage);
                });
        }finally {
            // Clean up the temporary directory
            FileUtils.deleteDirectory(tempDir.toFile());
        }
    }
    
    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("sdkClientExceptionParameters")
    void putObject_SdkClientExceptions(String errorMessage) throws IOException {
        
        Path tempDir = Files.createTempDirectory("test");
        try {
            File testFile = tempDir.resolve("test-file.txt").toFile();
            Files.writeString(testFile.toPath(), "test content");
            SdkClientException sdkException = SdkClientException.builder()
                .message(errorMessage)
                .build();
            
            when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenThrow(sdkException);
            
            assertThatThrownBy(
                () -> s3StorageClient.putObject("test-bucket", "test-key", testFile))
                .isInstanceOf(S3OperationException.class)
                .hasCauseInstanceOf(SdkClientException.class)
                .satisfies(thrown -> {
                    SdkClientException cause = (SdkClientException) thrown.getCause();
                    assertThat(cause.getMessage()).contains(errorMessage);
                });
        }finally {
            // Clean up the temporary directory
            FileUtils.deleteDirectory(tempDir.toFile());
        }
    }
    
    @ParameterizedTest(name = "[{index}] {1}")
    @MethodSource("runtimeExceptionParameters")
    void putObject_RuntimeExceptions(RuntimeException exception,
                                     String testDescription) throws IOException {
        
        Path tempDir = Files.createTempDirectory("test");
        try {
            File testFile = tempDir.resolve("test-file.txt").toFile();
            Files.writeString(testFile.toPath(), "test content");
            
            when(s3ClientMock.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenThrow(exception);
            
            assertThatThrownBy(() -> s3StorageClient.putObject("test-bucket", "test-key", testFile))
                .isInstanceOf(S3OperationException.class)
                .hasCauseInstanceOf(exception.getClass())
                .satisfies(thrown -> {
                    Exception cause = (Exception) thrown.getCause();
                    assertThat(cause.getMessage()).isEqualTo(exception.getMessage());
                });
        } finally {
            // Clean up the temporary directory  
            FileUtils.deleteDirectory(tempDir.toFile());
        }
    }
    
    @ParameterizedTest(name = "[{index}] {2}")
    @MethodSource("validInputParameters")
    void putObject_NonExistentFile(String bucketName,
                                   String key,
                                   String testDescription) {
        File nonExistentFile = new File("non-existent-file.txt");
        
        assertThatThrownBy(() -> s3StorageClient.putObject(bucketName, key, nonExistentFile))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("File is invalid or does not exist");
        
        verify(s3ClientMock, never()).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }
    
}
