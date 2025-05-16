package com.inttra.mercury.cloudsdk.storage.impl;

import com.inttra.mercury.cloudsdk.storage.exception.S3OperationException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import software.amazon.awssdk.awscore.exception.AwsErrorDetails;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.util.ConcurrentModificationException;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static com.inttra.mercury.cloudsdk.storage.impl.S3StorageClient.BUCKET_NAME_VALIDATION_MESSAGE;
import static com.inttra.mercury.cloudsdk.storage.impl.S3StorageClient.KEY_VALIDATION_MESSAGE;

@ExtendWith(MockitoExtension.class)
public class S3StorageClientObjectExistsTest {
    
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
    @MethodSource("validInputsForExists")
    void objectExistsReturnsTrue(String bucketName, String key) {
        when(s3Client.headObject(any(HeadObjectRequest.class))).thenReturn(HeadObjectResponse.builder().build());
        assertThat(s3StorageClient.objectExists(bucketName, key)).isTrue();
    }
    
    private static Stream<Arguments> validInputsForExists() {
        return Stream.of(
            Arguments.of("testBucket", "testKey"),
            Arguments.of("my-bucket", "folder/key.txt"),
            Arguments.of("bucket-123", "path/to/file.pdf")
        );
    }
    
    @ParameterizedTest(name = "Invalid input: bucketName={0}, key={1}")
    @MethodSource("invalidInputs")
    void objectExistsThrowsOnInvalidInput(String bucketName, String key, String expectedMessage) {
        assertThatThrownBy(() -> s3StorageClient.objectExists(bucketName, key))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(expectedMessage);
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
    
    @Test
    void objectExistsReturnsFalseWhenKeyDoesNotExist() {
        when(s3Client.headObject(any(HeadObjectRequest.class))).thenThrow(NoSuchKeyException.builder().build());
        assertThat(s3StorageClient.objectExists("validBucket", "nonexistentKey")).isFalse();
    }
    
    @Test
    void objectExistsReturnsFalseOnGeneric404() {
        S3Exception s3Exception = (S3Exception) S3Exception.builder().statusCode(404).build();
        when(s3Client.headObject(any(HeadObjectRequest.class))).thenThrow(s3Exception);
        assertThat(s3StorageClient.objectExists("validBucket", "nonexistentKey")).isFalse();
    }
    
    @ParameterizedTest(name = "S3Exception with status={0}, errorCode={1}")
    @MethodSource("s3Exceptions")
    void objectExistsHandlesS3Exception(int statusCode, String errorCode, String errorMessage) {
        if (statusCode != 404) {
            S3Exception s3Exception = (S3Exception) S3Exception.builder()
                .statusCode(statusCode)
                .awsErrorDetails(AwsErrorDetails.builder()
                    .errorCode(errorCode)
                    .errorMessage(errorMessage)
                    .build())
                .build();
            when(s3Client.headObject(any(HeadObjectRequest.class))).thenThrow(s3Exception);
            
            assertThatThrownBy(() -> s3StorageClient.objectExists("validBucket", "validKey"))
                .isInstanceOf(S3OperationException.class)
                .hasCause(s3Exception)
                .hasMessageContaining(errorMessage);
        }
    }
    
    private static Stream<Arguments> s3Exceptions() {
        return Stream.of(
            Arguments.of(400, "InvalidBucketName", "The specified bucket is not valid"),
            Arguments.of(400, "BadRequest", "Invalid request parameters"),
            Arguments.of(403, "AccessDenied", "Access Denied"),
            Arguments.of(404, "NoSuchBucket", "The specified bucket does not exist"),
            Arguments.of(404, "NoSuchKey", "The specified key does not exist"),
            Arguments.of(500, "InternalError", "Internal Server Error"),
            Arguments.of(503, "SlowDown", "Please reduce your request rate"),
            Arguments.of(503, "ServiceUnavailable", "Service is currently unavailable")
        );
    }
    
    @ParameterizedTest(name = "SDKClientException with message={0}")
    @MethodSource("sdkExceptions")
    void objectExistsHandlesSdkException(String errorMessage, SdkClientException exception) {
        when(s3Client.headObject(any(HeadObjectRequest.class))).thenThrow(exception);
        
        assertThatThrownBy(() -> s3StorageClient.objectExists("validBucket", "validKey"))
            .isInstanceOf(S3OperationException.class)
            .satisfies(
                throwable -> assertThat(throwable).hasCause(exception),
                throwable -> assertThat(throwable).hasMessage(exception.getMessage())
            );
    }
    
    private static Stream<Arguments> sdkExceptions() {
        return Stream.of(
            Arguments.of("Connection timeout", SdkClientException.builder()
                .message("Connection timeout")
                .cause(new java.net.SocketTimeoutException("Connection timed out"))
                .build()),
            Arguments.of("Request timeout", SdkClientException.builder()
                .message("Request timeout")
                .cause(new java.net.SocketTimeoutException("Request timed out"))
                .build()),
            Arguments.of("Network error", SdkClientException.builder()
                .message("Network error")
                .cause(new java.io.IOException("Failed to connect"))
                .build()),
            Arguments.of("Connection reset", SdkClientException.builder()
                .message("Connection reset")
                .cause(new java.net.SocketException("Connection reset by peer"))
                .build()),
            Arguments.of("Unknown host", SdkClientException.builder()
                .message("Unknown host")
                .cause(new java.net.UnknownHostException("s3.amazonaws.com"))
                .build())
        );
    }
    
    @ParameterizedTest(name = "RuntimeException with message={0}")
    @MethodSource("runtimeExceptions")
    void objectExistsHandlesRuntimeException(String errorMessage, RuntimeException exception) {
        when(s3Client.headObject(any(HeadObjectRequest.class))).thenThrow(exception);
        
        assertThatThrownBy(() -> s3StorageClient.objectExists("validBucket", "validKey"))
            .isInstanceOf(S3OperationException.class)
            .hasCause(exception)
            .hasMessageContaining(errorMessage);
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
