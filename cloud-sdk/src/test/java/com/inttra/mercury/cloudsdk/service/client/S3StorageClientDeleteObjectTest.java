package com.inttra.mercury.cloudsdk.service.client;

import com.inttra.mercury.cloudsdk.storage.exception.S3OperationException;
import com.inttra.mercury.cloudsdk.storage.service.client.S3StorageClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.awscore.exception.AwsErrorDetails;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.util.ConcurrentModificationException;
import java.util.stream.Stream;

import static com.inttra.mercury.cloudsdk.storage.service.AbstractStorageObject.BUCKET_NAME_VALIDATION_MESSAGE;
import static com.inttra.mercury.cloudsdk.storage.service.AbstractStorageObject.KEY_VALIDATION_MESSAGE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class S3StorageClientDeleteObjectTest {

    @Mock
    private S3Client s3Client;
    @Mock
    private DeleteObjectResponse deleteObjectResponse;
    
    private S3StorageClient s3StorageClient;

    @BeforeEach
    void setUp() {
        
        s3StorageClient = new S3StorageClient(s3Client);
        
    }

    @ParameterizedTest(name = "Valid input: bucketName={0}, key={1}")
    @MethodSource("validInputs")
    void shouldDeleteObject(String bucketName, String key) {
        when(s3Client.deleteObject(any(DeleteObjectRequest.class))).thenReturn(deleteObjectResponse);

        assertThatCode(() -> s3StorageClient.deleteObject(bucketName, key))
            .doesNotThrowAnyException();
    }

    @ParameterizedTest(name = "Invalid input: bucketName={0}, key={1}")
    @MethodSource("invalidInputs")
    void shouldThrowOnInvalidInput(String bucketName, String key, String expectedMessage) {
        assertThatThrownBy(() -> s3StorageClient.deleteObject(bucketName, key))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(expectedMessage);
    }

    @ParameterizedTest(name = "S3Exception with status={0}, errorCode={1}")
    @MethodSource("s3Exceptions")
    void shouldHandleS3Exception(int statusCode, String errorCode, String errorMessage) {
        S3Exception s3Exception = (S3Exception) S3Exception.builder()
            .statusCode(statusCode)
            .awsErrorDetails(AwsErrorDetails.builder()
                .errorCode(errorCode)
                .errorMessage(errorMessage)
                .build())
            .build();
        when(s3Client.deleteObject(any(DeleteObjectRequest.class))).thenThrow(s3Exception);

        assertThatThrownBy(() -> s3StorageClient.deleteObject("validBucket", "validKey"))
            .isInstanceOf(S3OperationException.class)
            .hasCause(s3Exception)
            .hasMessageContaining(errorMessage);
    }

    @ParameterizedTest(name = "SDKClientException with message={0}")
    @MethodSource("sdkExceptions")
    void shouldHandleSdkException(String errorMessage, SdkClientException exception) {
        when(s3Client.deleteObject(any(DeleteObjectRequest.class))).thenThrow(exception);

        assertThatThrownBy(() -> s3StorageClient.deleteObject("validBucket", "validKey"))
            .isInstanceOf(S3OperationException.class)            
            .satisfies(
                throwable -> assertThat(throwable).hasCause(exception),
                throwable -> assertThat(throwable).hasMessage(exception.getMessage())
            );
    }

    @ParameterizedTest(name = "RuntimeException with message={0}")
    @MethodSource("runtimeExceptions")
    void shouldHandleRuntimeException(String errorMessage, RuntimeException exception) {
        when(s3Client.deleteObject(any(DeleteObjectRequest.class))).thenThrow(exception);

        assertThatThrownBy(() -> s3StorageClient.deleteObject("validBucket", "validKey"))
            .isInstanceOf(S3OperationException.class)
            .hasCause(exception)
            .hasMessageContaining(errorMessage);
    }

    private static Stream<Arguments> validInputs() {
        return Stream.of(
            Arguments.of("testBucket", "testKey"),
            Arguments.of("my-bucket", "folder/key.txt"),
            Arguments.of("bucket-123", "path/to/file.pdf")
        );
    }

    private static Stream<Arguments> invalidInputs() {
        return Stream.of(
            Arguments.of(null, "validKey", BUCKET_NAME_VALIDATION_MESSAGE),
            Arguments.of("", "validKey", BUCKET_NAME_VALIDATION_MESSAGE),
            Arguments.of("  ", "validKey", BUCKET_NAME_VALIDATION_MESSAGE),
            Arguments.of("validBucket", null, KEY_VALIDATION_MESSAGE),
            Arguments.of("validBucket", "", KEY_VALIDATION_MESSAGE),
            Arguments.of("validBucket", "  ", KEY_VALIDATION_MESSAGE),
            Arguments.of(null, null, BUCKET_NAME_VALIDATION_MESSAGE)
        );
    }

    private static Stream<Arguments> s3Exceptions() {
        return Stream.of(
            Arguments.of(400, "InvalidBucketName", "The specified bucket is not valid", false),
            Arguments.of(400, "BadRequest", "Invalid request parameters", false),
            Arguments.of(403, "AccessDenied", "Access Denied", false),
            Arguments.of(404, "NoSuchBucket", "The specified bucket does not exist", false),
            Arguments.of(404, "NoSuchKey", "The specified key does not exist", false),
            Arguments.of(500, "InternalError", "Internal Server Error", true),
            Arguments.of(503, "SlowDown", "Please reduce your request rate", true),
            Arguments.of(503, "ServiceUnavailable", "Service is currently unavailable", true)
        );
    }

    private static Stream<Arguments> sdkExceptions() {
        return Stream.of(
            Arguments.of("Connection timeout", SdkClientException.builder().message("Connection timeout").cause(new java.net.SocketTimeoutException("Connection timed out")).build(), "Connection timed out after 10000 milliseconds"),
            Arguments.of("Request timeout", SdkClientException.builder().message("Request timeout").cause(new java.net.SocketTimeoutException("Request timed out")).build(), "Request timed out after 30 seconds"),
            Arguments.of("Network error", SdkClientException.builder().message("Network error").cause(new java.io.IOException("Failed to connect")).build(), "Failed to connect to service endpoint"),
            Arguments.of("Socket exception", SdkClientException.builder().message("Socket exception").cause(new java.net.SocketException("Connection reset")).build(), "Socket closed during transmission"),
            Arguments.of("SSLHandshakeFailure", SdkClientException.builder().message("SSLHandshake failure").cause(new javax.net.ssl.SSLHandshakeException("PKIX path building failed: unable to find valid certification path to requested target")).build(), "SSL handshake failed during request"),
            Arguments.of("Connection reset", SdkClientException.builder().message("Connection reset").cause(new java.net.SocketException("Connection reset by peer")).build(), "Connection was reset"),
            Arguments.of("Unknown host", SdkClientException.builder().message("Unknown host").cause(new java.net.UnknownHostException("s3.amazonaws.com")).build(), "Failed to resolve host")
        );
    }
    
    private static Stream<Arguments> runtimeExceptions() {
        return Stream.of(
            
            Arguments.of("Internal error", new IllegalStateException("Internal error")),
            Arguments.of("Invalid state", new IllegalStateException("Invalid state")),
            Arguments.of("Invalid argument", new IllegalArgumentException("Invalid argument")),
            Arguments.of("Operation not supported", new UnsupportedOperationException("Operation not supported")),
            Arguments.of("Null value encountered", new NullPointerException("Null value encountered")),
            Arguments.of("Security violation", new SecurityException("Security violation")),
            Arguments.of("Concurrent Modification", new ConcurrentModificationException("Concurrent Modification"))
        );
    }
}