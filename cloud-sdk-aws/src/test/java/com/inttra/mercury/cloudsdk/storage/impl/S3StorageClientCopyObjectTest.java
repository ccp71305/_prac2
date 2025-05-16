package com.inttra.mercury.cloudsdk.storage.impl;

import com.inttra.mercury.cloudsdk.storage.exception.S3OperationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import software.amazon.awssdk.awscore.exception.AwsErrorDetails;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CopyObjectRequest;
import software.amazon.awssdk.services.s3.model.CopyObjectResponse;
import software.amazon.awssdk.services.s3.model.CopyObjectResult;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.util.ConcurrentModificationException;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class S3StorageClientCopyObjectTest {
    
    private static final String TEST_BUCKET_NAME = "sdk-bucket";
    private static final String SOURCE_BUCKET = "source-bucket";
    private static final String SOURCE_FILE = "source-file.txt";
    private static final String DESTINATION_BUCKET = "destination-bucket";
    private static final String DESTINATION_FILE = "destination-file.txt";
    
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
    /**
     * Provides a stream of arguments representing valid parameters for copy operations.
     * Each argument set includes a source bucket name, source file name, destination bucket name, 
     * and destination file name.
     *
     * @return a Stream of Arguments containing valid copy operation parameters
     */
    private static Stream<Arguments> validCopyParameters() {
        return Stream.of(
            Arguments.of("source-bucket", "source-file.txt", "dest-bucket", "dest-file.txt","Copy text file from source-bucket to dest-bucket"),
            Arguments.of("bucket1", "file1.pdf", "bucket2", "file2.pdf","Copy PDF file from bucket1 to bucket2"),
            Arguments.of("test-bucket", "path/to/file.txt", "backup-bucket", "archived/file.txt", "Copy text file from test-bucket to backup-bucket in the archived directory")
        );
    }
    
    /**
     * Provides a stream of invalid parameters for copying files, including 
     * cases where required values (e.g., source bucket, source file name, destination 
     * bucket, or destination file name) are null, blank, or empty. Each argument set 
     * includes the invalid parameters and the corresponding error message explaining 
     * why the parameters are invalid.
     *
     * @return a stream of {@code Arguments} containing invalid parameter combinations
     *         and associated error messages.
     */
    private static Stream<Arguments> invalidCopyParameters() {
        return Stream.of(
            Arguments.of(null, "file.txt", "dest-bucket", "dest.txt", "Source bucket must not be null or blank"),
            Arguments.of("source-bucket", null, "dest-bucket", "dest.txt", "Source file name must not be null or blank"),
            Arguments.of("source-bucket", "file.txt", null, "dest.txt", "Destination bucket must not be null or blank"),
            Arguments.of("source-bucket", "file.txt", "dest-bucket", null, "Destination file name must not be null or blank"),
            Arguments.of("", "file.txt", "dest-bucket", "dest.txt", "Source bucket must not be null or blank"),
            Arguments.of("source-bucket", "", "dest-bucket", "dest.txt", "Source file name must not be null or blank"),
            Arguments.of("source-bucket", "file.txt", "", "dest.txt", "Destination bucket must not be null or blank"),
            Arguments.of("source-bucket", "file.txt", "dest-bucket", "", "Destination file name must not be null or blank"),
            Arguments.of("source-bucket", "file.txt", "dest-bucket", "   ", "Destination file name must not be null or blank")
        );
    }
    
    /**
     * Tests the {@code copyObject} method to ensure that it successfully copies an object when valid parameters are provided.
     *
     * @param srcBucket the name of the source bucket where the object is located
     * @param srcFileName the key (name) of the file in the source bucket to be copied
     * @param dstBucket the name of the destination bucket where the object will be copied to
     * @param dstFileName the key (name) of the file in the destination bucket to be created
     */
    @ParameterizedTest(name = "[{index}] {4}")
    @MethodSource("validCopyParameters")
    void copyObject_ValidParameters_SuccessfulCopy_ReturnsTrue(String srcBucket,
                                                               String srcFileName,
                                                               String dstBucket,
                                                               String dstFileName,
                                                               String testDescription) {
        
        CopyObjectResponse mockResponse = CopyObjectResponse.builder()
            .copyObjectResult(CopyObjectResult.builder()
                .eTag("test-etag")
                .build())
            .build();
        when(s3ClientMock.copyObject(any(CopyObjectRequest.class))).thenReturn(mockResponse);
        
        
        boolean result = s3StorageClient.copyObject(srcBucket, srcFileName, dstBucket, dstFileName);
        
        // Then
        assertThat(result).isTrue();
        verify(s3ClientMock).copyObject( argThat((CopyObjectRequest request) ->
            request.sourceBucket().equals(srcBucket) &&
                request.sourceKey().equals(srcFileName) &&
                request.destinationBucket().equals(dstBucket) &&
                request.destinationKey().equals(dstFileName)
        ));
    }
    
    /**
     * Tests the behavior of the method {@code copyObject} when called with invalid parameters.
     * Verifies that an {@link IllegalArgumentException} is thrown with the expected message
     * and no copy operation is performed on the S3 client.
     *
     * @param srcBucket        the source bucket name, expected to be non-null and non-empty
     * @param srcFileName      the source file name within the source bucket, expected to be non-null and non-empty
     * @param dstBucket        the destination bucket name, expected to be non-null and non-empty
     * @param dstFileName      the destination file name within the destination bucket, expected to be non-null and non-empty
     * @param expectedMessage  the expected exception message when invalid parameters are passed
     */
    @ParameterizedTest(name = "[{index}] {4}")
    @MethodSource("invalidCopyParameters")
    void copyObject_InvalidParameters_ThrowsIllegalArgumentException(String srcBucket,
                                                                     String srcFileName,
                                                                     String dstBucket,
                                                                     String dstFileName,
                                                                     String expectedMessage) {
        
        assertThatThrownBy(() ->
            s3StorageClient.copyObject(srcBucket, srcFileName, dstBucket, dstFileName))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(expectedMessage);
        
        verify(s3ClientMock, never()).copyObject(any(CopyObjectRequest.class));
    }
    
    /**
     * Tests the behavior of the copyObject operation in scenarios where S3 exceptions occur
     * and ensures that they are properly handled.
     *
     * @param statusCode the HTTP status code associated with the S3 exception
     * @param errorCode the error code returned by S3 for the exception
     * @param errorMessage the error message returned by S3 for the exception
     * @param isRetryable a flag indicating whether the exception should result in a 
     *                    thrown {@code S3OperationException} or simply cause the copy operation to fail
     */
    @ParameterizedTest(name = "[{index}] {1}")
    @MethodSource("s3ExceptionParameters")
    void copyObject_S3Exceptions_HandledAppropriately(int statusCode,
                                                      String errorCode,
                                                      String errorMessage,
                                                      boolean isRetryable) {
        
        S3Exception s3Exception = (S3Exception) S3Exception.builder()
            .statusCode(statusCode)
            .message(errorMessage)
            .awsErrorDetails(AwsErrorDetails.builder()
                .errorCode(errorCode)
                .errorMessage(errorMessage)
                .build())
            .build();
        
        when(s3ClientMock.copyObject(any(CopyObjectRequest.class))).thenThrow(s3Exception);
        
        if (isRetryable) {
            
            assertThatThrownBy(() ->
                s3StorageClient.copyObject(SOURCE_BUCKET, SOURCE_FILE,
                    DESTINATION_BUCKET, DESTINATION_FILE))
                .isInstanceOf(S3OperationException.class)
                .hasCause(s3Exception)
                .hasMessage(errorMessage)
                .satisfies(thrown -> {
                    S3Exception cause = (S3Exception) thrown.getCause();
                    assertThat(cause.statusCode()).isEqualTo(statusCode);
                    assertThat(cause.awsErrorDetails().errorCode()).isEqualTo(errorCode);
                    assertThat(cause.awsErrorDetails().errorMessage()).isEqualTo(errorMessage);
                });
        } else {
            boolean result = s3StorageClient.copyObject(SOURCE_BUCKET, SOURCE_FILE,
                DESTINATION_BUCKET, DESTINATION_FILE);
            assertThat(result).isFalse();
        }
        
        verify(s3ClientMock).copyObject(any(CopyObjectRequest.class));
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
    
    /**
     * Tests the behavior of the copyObject method in case of an SdkClientException.
     * Ensures that the SdkClientException is correctly wrapped and re-thrown as an S3OperationException.
     *
     * @param exceptionMessage the message of the SdkClientException to be simulated and tested.
     */
    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("sdkClientExceptionParameters")
    void copyObject_SdkClientException_ThrowsS3OperationException(String exceptionMessage) {
        
        SdkClientException sdkException = SdkClientException.builder()
            .message(exceptionMessage)
            .build();
        when(s3ClientMock.copyObject(any(CopyObjectRequest.class))).thenThrow(sdkException);
        
        assertThatThrownBy(() ->
            s3StorageClient.copyObject(SOURCE_BUCKET, SOURCE_FILE,
                DESTINATION_BUCKET, DESTINATION_FILE))
            .isInstanceOf(S3OperationException.class)
            .hasCause(sdkException)
            .satisfies(thrown -> {
                SdkClientException cause = (SdkClientException) thrown.getCause();
                assertThat(cause.getMessage()).isEqualTo(exceptionMessage);
            });
        
        verify(s3ClientMock).copyObject(any(CopyObjectRequest.class));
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
    
    
    /**
     * Verifies that the `copyObject` method of the `s3StorageClient` throws an `S3OperationException`
     * when the `s3ClientMock`'s `copyObject` method encounters a `RuntimeException`.
     *
     * @param exception the runtime exception that the `s3ClientMock`'s `copyObject` method is expected to throw
     * @param exceptionMessage the expected message of the runtime exception
     */
    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("runtimeExceptionParameters")
    void copyObject_RuntimeException_ThrowsS3OperationException(RuntimeException exception,
                                                                String exceptionMessage) {
        
        when(s3ClientMock.copyObject(any(CopyObjectRequest.class))).thenThrow(exception);
        
        assertThatThrownBy(() ->
            s3StorageClient.copyObject(SOURCE_BUCKET, SOURCE_FILE,
                DESTINATION_BUCKET, DESTINATION_FILE))
            .isInstanceOf(S3OperationException.class)
            .hasCause(exception)
            .satisfies(thrown -> {
                RuntimeException cause = (RuntimeException) thrown.getCause();
                assertThat(cause.getMessage()).isEqualTo(exceptionMessage);
                assertThat(cause).isExactlyInstanceOf(exception.getClass());
            });
        
        verify(s3ClientMock).copyObject(any(CopyObjectRequest.class));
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
