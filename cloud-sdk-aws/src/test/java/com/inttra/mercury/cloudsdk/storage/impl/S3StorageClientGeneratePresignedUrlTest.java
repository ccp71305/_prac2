package com.inttra.mercury.cloudsdk.storage.impl;

import com.inttra.mercury.cloudsdk.storage.exception.S3OperationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.net.MalformedURLException;
import java.net.URL;
import java.time.Duration;
import java.util.Optional;
import java.util.stream.Stream;

import static com.inttra.mercury.cloudsdk.storage.impl.AbstractStorageObject.BUCKET_NAME_VALIDATION_MESSAGE;
import static com.inttra.mercury.cloudsdk.storage.impl.AbstractStorageObject.KEY_VALIDATION_MESSAGE;
import static com.inttra.mercury.cloudsdk.storage.impl.AbstractStorageObject.PRESIGNED_URL_EXPIRATION_VALIDATION_MESSAGE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class S3StorageClientGeneratePresignedUrlTest {
    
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
     * Tests the successful generation of a presigned URL using the S3Presigner class.
     * <p>
     * This method verifies that the `generatePresignedUrl` function of the `s3StorageClient` correctly 
     * interacts with the Amazon S3 Presigner API to produce a valid presigned URL for the given 
     * bucket name, object key, and expiration duration.
     * <p>
     * The test case validates the following:
     * - The generated presigned URL matches the expected URL.
     * - The `S3Presigner` instance is created and properly utilized.
     * - The `presigner.presignGetObject` method is invoked with the appropriate parameters.
     * - The `S3Presigner` instance is closed after use.
     *
     */
    @Test
    void testGeneratePresignedUrl_Success() throws MalformedURLException {
        // Arrange
        String bucketName = "test-bucket";
        String key = "test-key";
        Duration expiration = Duration.ofHours(1);
        
        URL expectedUrl = new URL("https://s3.amazonaws.com/test-bucket/test-key?presigned-params");
        
        PresignedGetObjectRequest presignedRequest = mock(PresignedGetObjectRequest.class);
        when(presignedRequest.url()).thenReturn(expectedUrl);
        
        S3Presigner presigner = mock(S3Presigner.class);
        when(presigner.presignGetObject(any(GetObjectPresignRequest.class)))
            .thenReturn(presignedRequest);
        
        // Mock the static create() method
        try (MockedStatic<S3Presigner> presignerStatic = Mockito.mockStatic(S3Presigner.class)) {
            presignerStatic.when(S3Presigner::create).thenReturn(presigner);
            
            String result = s3StorageClient.generatePresignedUrl(bucketName, key, expiration, "test-filename.txt");
            
            // Assert
            assertThat(result).isEqualTo(expectedUrl.toString());
            
            // Verify the presigner was created and used
            presignerStatic.verify(S3Presigner::create);
            verify(presigner).presignGetObject(any(GetObjectPresignRequest.class));
            verify(presigner).close();
        }
    }
    
    /**
     * Represents a test case for generating a URL with specific parameters.
     * This record encapsulates the details necessary to test URL generation functionality.
     *
     * @param testName        The name or description of the test case.
     * @param bucketName      The name of the bucket used in the URL.
     * @param key             The key or path associated with the object within the bucket.
     * @param expiration      The duration after which the generated URL will expire.
     * @param expectedMessage The expected result or message for the test case, used for validation.
     */
    private record GenerateUrlTestCase(
        String testName,
        String bucketName,
        String key,
        Duration expiration,
        String expectedMessage
    ) {}
    
    /**
     * Generates a stream of test cases for testing the generation of presigned URLs.
     * <p>
     * The method creates several instances of GenerateUrlTestCase with various combinations 
     * of input parameters, including bucket name, key, expiration duration, and expected validation messages. 
     * These test cases are used to validate different scenarios such as null values, empty strings, 
     * and invalid durations.
     *
     * @return a stream of GenerateUrlTestCase objects representing different test cases for presigned URL generation
     */
    private static Stream<GenerateUrlTestCase> generatePresignedUrlTestCases() {
        return Stream.of(
            new GenerateUrlTestCase(
                "Null bucket name",
                null,
                "test-key",
                Duration.ofHours(1),
                BUCKET_NAME_VALIDATION_MESSAGE
            ),
            new GenerateUrlTestCase(
                "Empty bucket name",
                "",
                "test-key",
                Duration.ofHours(1),
                BUCKET_NAME_VALIDATION_MESSAGE
            ),
            new GenerateUrlTestCase(
                "Null key",
                "test-bucket",
                null,
                Duration.ofHours(1),
                KEY_VALIDATION_MESSAGE
            ),
            new GenerateUrlTestCase(
                "Empty key",
                "test-bucket",
                "",
                Duration.ofHours(1),
                KEY_VALIDATION_MESSAGE
            ),
            new GenerateUrlTestCase(
                "Null expiration",
                "test-bucket",
                "test-key",
                null,
                PRESIGNED_URL_EXPIRATION_VALIDATION_MESSAGE
            ),
            new GenerateUrlTestCase(
                "Negative expiration",
                "test-bucket",
                "test-key",
                Duration.ofHours(-1),
                PRESIGNED_URL_EXPIRATION_VALIDATION_MESSAGE
            ),
            new GenerateUrlTestCase(
                "Zero expiration",
                "test-bucket",
                "test-key",
                Duration.ZERO,
                PRESIGNED_URL_EXPIRATION_VALIDATION_MESSAGE
            )
        );
    }
    
    /**
     * Tests the generation of presigned URLs with invalid inputs, ensuring that the method
     * throws an {@code IllegalArgumentException} with the expected error message.
     *
     * @param testCase the test case object containing bucket name, key, expiration, 
     *                 and expected exception message for the invalid input scenarios
     */
    @ParameterizedTest(name = "Generate presigned URL - {0}")
    @MethodSource("generatePresignedUrlTestCases")
    void testGeneratePresignedUrlInvalidInputs(GenerateUrlTestCase testCase) {
        assertThatThrownBy(() ->
            s3StorageClient.generatePresignedUrl(
                testCase.bucketName(),
                testCase.key(),
                testCase.expiration(),
                "test-filename.txt"
            ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(testCase.expectedMessage());
    }
    
    /**
     * Tests the handling of `S3Exception` when generating a presigned URL for an S3 object.
     * <p>
     * This method verifies the behavior of the `generatePresignedUrl` functionality in cases
     * where the S3 SDK fails to generate a presigned URL and throws an `S3Exception`.
     * <p>
     * It ensures that the correct exception (`S3OperationException`) is thrown by the method
     * under test and that this exception properly wraps the underlying `S3Exception`. Additionally,
     * it checks that resources, such as the `S3Presigner` instance, are properly closed.
     * <p>
     * The test is considered successful if:
     * - An `S3OperationException` is thrown.
     * - The thrown exception has an `S3Exception` as its cause.
     * - The `S3Exception` contains the appropriate error message.
     * - The `S3Presigner` instance is properly closed after use.
     */
    @Test
    void testGeneratePresignedUrl_S3Exception() {
        
        String bucketName = "test-bucket";
        String key = "test-key";
        Duration expiration = Duration.ofHours(1);
        
        S3Presigner presigner = mock(S3Presigner.class);
        when(presigner.presignGetObject(any(GetObjectPresignRequest.class)))
            .thenThrow(S3Exception.builder().message("Failed to generate presigned URL").build());
        
        try (MockedStatic<S3Presigner> presignerStatic = Mockito.mockStatic(S3Presigner.class)) {
            presignerStatic.when(S3Presigner::create).thenReturn(presigner);
            
            assertThatThrownBy(() ->
                s3StorageClient.generatePresignedUrl(bucketName, key, expiration, "test-filename.txt"))
                .isInstanceOf(S3OperationException.class)
                .hasCauseInstanceOf(S3Exception.class)
                .hasMessage("Failed to generate presigned URL");
            
            verify(presigner).close();
        }
    }
    
    /**
     * Unit test for the method `generatePresignedUrl` in the `s3StorageClient` class.
     * This test validates the behavior when a `RuntimeException` is thrown during 
     * the presigned URL generation process.
     * <p>
     * The test:
     * - Mocks the `S3Presigner` class to simulate a presigned URL generation.
     * - Configures the mocked `S3Presigner` to throw a `RuntimeException` with a specific
     *   error message ("Connection time out") when attempting to presign the object request.
     * - Verifies that the `generatePresignedUrl` method in the `s3StorageClient` correctly
     *   throws an `S3OperationException` when a `RuntimeException` occurs.
     * - Ensures that the thrown `S3OperationException` contains the expected cause
     *   and error message details.
     * <p>
     * Exception handling and the integration of the presigned URL generation logic
     * are tested under failure conditions.
     *
     * @throws MalformedURLException if there is an error constructing a URL.
     */
    @Test
    void testGeneratePresignedUrl_RuntimeException() throws MalformedURLException {
        // Arrange
        String bucketName = "test-bucket";
        String key = "test-key";
        Duration expiration = Duration.ofHours(1);
        
        URL expectedUrl = new URL("https://s3.amazonaws.com/test-bucket/test-key");
        PresignedGetObjectRequest presignedRequest = mock(PresignedGetObjectRequest.class);
        when(presignedRequest.url()).thenReturn(expectedUrl);
        
        S3Presigner presigner = mock(S3Presigner.class);
        when(presigner.presignGetObject(any(GetObjectPresignRequest.class)))
            .thenThrow(new RuntimeException("Connection time out"));
        
        try (MockedStatic<S3Presigner> presignerStatic = Mockito.mockStatic(S3Presigner.class)) {
            presignerStatic.when(S3Presigner::create).thenReturn(presigner);
            
            assertThatThrownBy(() ->
                s3StorageClient.generatePresignedUrl(bucketName, key, expiration, "test-filename.txt"))
                .isInstanceOf(S3OperationException.class)
                .hasCauseInstanceOf(RuntimeException.class)
                .hasMessage("Connection time out");
        }
    }
    
    @Nested
    class ContentDispositionHeaderTests {
        
        private static Stream<Arguments> fileNameCases() {
            return Stream.of(
                Arguments.of("file.txt", true, "attachment; filename=\"file.txt\""),
                Arguments.of("my file.pdf", true, "attachment; filename=\"my file.pdf\""),
                Arguments.of("", false, null),
                Arguments.of(null, false, null),
                Arguments.of("üñîçødë.txt", true, "attachment; filename=\"üñîçødë.txt\"")
            );
        }
        
        @ParameterizedTest(name = "fileName: \"{0}\" should{1} include content-disposition")
        @MethodSource("fileNameCases")
        void shouldHandleContentDispositionHeader(String fileName, boolean expectHeader, String expectedHeaderValue) throws Exception {
            // Arrange
            final String bucketName = "bucket";
            final String key = "key";
            final Duration expiration = Duration.ofMinutes(5);
            
            S3Presigner presigner = mock(S3Presigner.class);
            PresignedGetObjectRequest presignedRequest = mock(PresignedGetObjectRequest.class);
            when(presignedRequest.url()).thenReturn(new URL("https://example.com"));
            when(presigner.presignGetObject(any(GetObjectPresignRequest.class))).thenAnswer(invocation -> {
                GetObjectPresignRequest req = invocation.getArgument(0);
                String header = req.getObjectRequest().overrideConfiguration()
                    .map(cfg -> cfg.headers().get("response-content-disposition"))
                    .flatMap(list -> list != null && !list.isEmpty() ? Optional.of(list.get(0)) : Optional.empty())
                    .orElse(null);
                if (expectHeader) {
                    assertThat(header).isEqualTo(expectedHeaderValue);
                } else {
                    assertThat(header).isNull();
                }
                return presignedRequest;
            });
            
            try (MockedStatic<S3Presigner> presignerStatic = Mockito.mockStatic(S3Presigner.class)) {
                presignerStatic.when(S3Presigner::create).thenReturn(presigner);
                
                // Act
                s3StorageClient.generatePresignedUrl(bucketName, key, expiration, fileName);
                
                // Assert: done in the mock above
            }
        }
    }
}
