package com.inttra.mercury.cloudsdk.storage.impl;

import com.inttra.mercury.cloudsdk.storage.exception.S3OperationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentMatchers;
import software.amazon.awssdk.awscore.exception.AwsErrorDetails;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ConcurrentModificationException;
import java.util.stream.Stream;

import static com.inttra.mercury.cloudsdk.storage.impl.AbstractStorageObject.FILE_NAME_MUST_NOT_BE_NULL_OR_EMPTY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

public class S3StorageClientGetContentTest {
    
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
    
    @ParameterizedTest(name = "[{index}] bucket={0}, fileName={1}, charset={2}")
    @MethodSource("provideValidParameters")
    void shouldRetrieveContentSuccessfully(String bucket, String fileName, Charset charset, String expectedContent) {
        
        @SuppressWarnings("unchecked")
        ResponseBytes<GetObjectResponse> response = mock(ResponseBytes.class);
        
        when(response.asString(charset)).thenReturn(expectedContent);
        
        when(s3ClientMock.getObject(
            any(GetObjectRequest.class),
            ArgumentMatchers.<ResponseTransformer<GetObjectResponse, Object>>any()
        )).thenReturn(response);
        
        String actualContent = s3StorageClient.getContent(bucket, fileName, charset);
        
        assertThat(actualContent)
            .isNotNull()
            .isEqualTo(expectedContent);
    }
    
    @ParameterizedTest(name = "[{index}] bucket={0}, fileName={1}, charset={2}")
    @MethodSource("provideInvalidParameters")
    void shouldThrowIllegalArgumentExceptionForInvalidParameters(
        String bucket, String fileName, Charset charset, String expectedMessage) {
        assertThatThrownBy(() -> s3StorageClient.getContent(bucket, fileName, charset))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(expectedMessage);
    }
    
    @ParameterizedTest(name = "[{index}] statusCode={0}, errorCode={1}, errorMessage={2}")
    @MethodSource("s3ExceptionParameters")
    void shouldThrowS3OperationExceptionForS3Errors(
        int statusCode, String errorCode, String errorMessage) {
        S3Exception s3Exception = (S3Exception) S3Exception.builder()
            .statusCode(statusCode)
            .awsErrorDetails(AwsErrorDetails.builder()
                .errorCode(errorCode)
                .errorMessage(errorMessage)
                .serviceName("S3")
                .build())
            .message(errorMessage)
            .requestId("test-request-id")
            .statusCode(statusCode)
            .build();
        
        when(s3ClientMock.getObject(
            any(GetObjectRequest.class),
            ArgumentMatchers.<ResponseTransformer<GetObjectResponse, Object>>any()
        )).thenThrow(s3Exception);
        
        assertThatThrownBy(() -> s3StorageClient.getContent("bucket", "file.txt", StandardCharsets.UTF_8))
            .isInstanceOf(S3OperationException.class)
            .hasMessage(errorMessage)
            .hasCauseInstanceOf(S3Exception.class)
            .satisfies(thrown -> {
                S3Exception exception = (S3Exception) thrown.getCause();
                assertThat(exception.statusCode()).isEqualTo(statusCode);
                assertThat(exception.awsErrorDetails().errorCode()).isEqualTo(errorCode);
                assertThat(exception.awsErrorDetails().errorMessage()).isEqualTo(errorMessage);
            });
    }
    
    @ParameterizedTest(name = "[{index}] errorMessage={0}")
    @MethodSource("sdkClientExceptionParameters")
    void shouldThrowS3OperationExceptionForSdkClientErrors(String errorMessage) {
        SdkClientException sdkException = SdkClientException.builder()
            .message(errorMessage)
            .build();
        
        when(s3ClientMock.getObject(
            any(GetObjectRequest.class),
            ArgumentMatchers.<ResponseTransformer<GetObjectResponse, Object>>any()
        )).thenThrow(sdkException);
        
        assertThatThrownBy(() -> s3StorageClient.getContent("bucket", "file.txt", StandardCharsets.UTF_8))
            .isInstanceOf(S3OperationException.class)
            .hasMessage(errorMessage)
            .hasCauseInstanceOf(SdkClientException.class);
    }
    
    @ParameterizedTest(name = "[{index}] errorMessage={1}")
    @MethodSource("runtimeExceptionParameters")
    void shouldThrowS3OperationExceptionForRuntimeErrors(RuntimeException exception,
                                                         String errorMessage) {
        
        when(s3ClientMock.getObject(
            any(GetObjectRequest.class),
            ArgumentMatchers.<ResponseTransformer<GetObjectResponse, Object>>any()
        )).thenThrow(exception);
        
        assertThatThrownBy(() -> s3StorageClient.getContent("bucket", "file.txt", StandardCharsets.UTF_8))
            .isInstanceOf(S3OperationException.class)
            .hasMessage(errorMessage)
            .hasCauseInstanceOf(RuntimeException.class);
    }
    
    private static Stream<Arguments> provideValidParameters() {
        return Stream.of(
            Arguments.of("test-bucket", "test.txt", StandardCharsets.UTF_8, "Hello World"),
            Arguments.of("my-bucket", "data.json", StandardCharsets.UTF_8, "{}"),
            Arguments.of("logs", "app.log", StandardCharsets.UTF_8, "2024-03-21 INFO Starting application")
        );
    }
    
    private static Stream<Arguments> provideInvalidParameters() {
        return Stream.of(
            Arguments.of(null, "file.txt", StandardCharsets.UTF_8, "Bucket name must not be null or empty"),
            Arguments.of("", "file.txt", StandardCharsets.UTF_8, "Bucket name must not be null or empty"),
            Arguments.of("bucket", null, StandardCharsets.UTF_8, FILE_NAME_MUST_NOT_BE_NULL_OR_EMPTY),
            Arguments.of("bucket", "", StandardCharsets.UTF_8, FILE_NAME_MUST_NOT_BE_NULL_OR_EMPTY),
            Arguments.of("bucket", "file.txt", null, "Charset must not be null")
        );
    }
    
    @Test
    void shouldThrowS3OperationExceptionForNoSuchKey() {
        NoSuchKeyException noSuchKeyException = NoSuchKeyException.builder()
            .statusCode(404)
            .awsErrorDetails(AwsErrorDetails.builder()
                .errorCode("NoSuchKey")
                .errorMessage("The specified key does not exist")
                .serviceName("S3")
                .build())
            .message("The specified key does not exist")
            .requestId("test-request-id")
            .build();
        
        when(s3ClientMock.getObject(
            any(GetObjectRequest.class),
            ArgumentMatchers.<ResponseTransformer<GetObjectResponse, Object>>any()
        )).thenThrow(noSuchKeyException);
        
        assertThatThrownBy(() -> s3StorageClient.getContent("bucket", "nonexistent.txt", StandardCharsets.UTF_8))
            .isInstanceOf(S3OperationException.class)
            .hasMessageContaining("The specified key does not exist")
            .hasCauseInstanceOf(NoSuchKeyException.class);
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
    
    
    
}
