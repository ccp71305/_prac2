package com.inttra.mercury.cloudsdk.storage.factory;

import com.inttra.mercury.cloudsdk.storage.api.StorageClient;
import com.inttra.mercury.cloudsdk.storage.api.StorageObjectTransferManager;
import com.inttra.mercury.cloudsdk.storage.config.AwsStorageConfig;
import com.inttra.mercury.cloudsdk.storage.impl.S3StorageClient;
import com.inttra.mercury.cloudsdk.storage.config.impl.AwsCredentialsProviderWrapper;
import com.inttra.mercury.cloudsdk.storage.config.impl.AwsRegionWrapper;
import com.inttra.mercury.cloudsdk.storage.impl.S3TransferManagerUploader;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.DefaultRetryStrategy;
import software.amazon.awssdk.transfer.s3.S3TransferManager;

import java.net.URI;
import java.util.stream.Stream;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

import static com.inttra.mercury.cloudsdk.storage.util.StorageConfigConstants.AWS_STORAGE_CONFIG_MUST_NOT_BE_NULL;
import static org.assertj.core.api.Assertions.*;

class StorageClientFactoryTest {
    
    @Test
    void createS3Client_ShouldReturnStorageClient_WhenValidConfig() {
        AwsStorageConfig config = AwsStorageConfig.builder()
            .region(new AwsRegionWrapper(Region.US_EAST_1))
            .credentialsProvider(createTestCredentials())
            .retryStrategy(DefaultRetryStrategy.standardStrategyBuilder().build())
            .build();
        
        StorageClient result = StorageClientFactory.createS3Client(config);
        
        assertThat(result)
            .isNotNull()
            .isInstanceOf(S3StorageClient.class);
    }
    
    private static AwsCredentialsProviderWrapper createTestCredentials() {
        return new AwsCredentialsProviderWrapper(
            StaticCredentialsProvider.create(
                AwsBasicCredentials.create("test-key", "test-secret")
            )
        );
    }
    
    
    
    @Test
    void createS3Client_ShouldThrowIllegalArgumentException_WhenConfigIsNull() {
        assertThatThrownBy(() -> StorageClientFactory.createS3Client(null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("AwsStorageConfig must not be null");
    }
    
    
    @Test
    void createDefaultS3Client_ShouldReturnStorageClient() {
        StorageClient result = StorageClientFactory.createDefaultS3Client();
        
        assertThat(result)
            .isNotNull()
            .isInstanceOf(S3StorageClient.class);
    }
    
    @ParameterizedTest
    @MethodSource("validAsyncConfigProvider")
    void create_ShouldInitialize_WhenValidAsyncConfig(Region region, String endpointOverride, int threadPoolSize) {
        // Build the config without explicitly creating asyncClient
        AwsStorageConfig config = AwsStorageConfig.builder()
            .region(new AwsRegionWrapper(region))
            .credentialsProvider(createTestCredentials())
            .withAsyncClient()  // Enable async client
            .endpointOverride(endpointOverride != null ? URI.create(endpointOverride) : null)
            .threadPoolSize(threadPoolSize)
            .build();
        
        ExecutorService executorService = Executors.newFixedThreadPool(1);
        
        S3TransferManager result = TransferManagerFactory.create(config, executorService);
        
        assertThat(result)
            .isNotNull()
            .isInstanceOf(S3TransferManager.class);
        
        executorService.shutdown();
    }
    
    private static Stream<Arguments> validAsyncConfigProvider() {
        return Stream.of(
            Arguments.of(Region.US_EAST_1, null, 0),
            Arguments.of(Region.EU_WEST_1, "http://localhost:4566", 10),
            Arguments.of(Region.AP_SOUTHEAST_1, "http://s3.test:4566", 5),
            Arguments.of(Region.CA_CENTRAL_1, null, 1)
        );
    }

    @Nested
    class StorageObjectTransferManagerTests{
        
        @Test
        void createS3TransferManager_ShouldCreateValidTransferManager_WhenValidConfig() {
            
            AwsStorageConfig config = AwsStorageConfig.builder()
                .region(new AwsRegionWrapper(Region.US_EAST_1))
                .credentialsProvider(createTestCredentials())
                .threadPoolSize(4)
                .multipartUploadPartSize(10 * 1024 * 1024) // 10MB
                .withAsyncClient()
                .build();
            
            StorageObjectTransferManager result = StorageClientFactory.createS3TransferManager(config);
                        
            assertThat(result)
                .isNotNull()
                .isInstanceOf(S3TransferManagerUploader.class);
        }
        
        @Test
        void createS3TransferManager_ShouldUseDefaultValues_WhenNotSpecifiedInConfig() {
            
            AwsStorageConfig config = AwsStorageConfig.builder()
                .region(new AwsRegionWrapper(Region.US_EAST_1))
                .credentialsProvider(createTestCredentials())
                .withAsyncClient()
                .build();
            
            StorageObjectTransferManager result = StorageClientFactory.createS3TransferManager(config);
            
            assertThat(result)
                .isNotNull()
                .isInstanceOf(S3TransferManagerUploader.class);
        }
        
        @Test
        void createS3TransferManager_ShouldThrowIllegalArgumentException_WhenConfigIsNull() {
            
            assertThatThrownBy(() -> StorageClientFactory.createS3TransferManager(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(AWS_STORAGE_CONFIG_MUST_NOT_BE_NULL);
        }
        
        @ParameterizedTest
        @MethodSource("provideThreadPoolSizes")
        void createS3TransferManager_ShouldHandleVariousThreadPoolSizes(int threadPoolSize) {
            
            AwsStorageConfig config = AwsStorageConfig.builder()
                .region(new AwsRegionWrapper(Region.US_EAST_1))
                .credentialsProvider(createTestCredentials())
                .threadPoolSize(threadPoolSize)
                .withAsyncClient()
                .build();
            
            StorageObjectTransferManager result = StorageClientFactory.createS3TransferManager(config);
            
            assertThat(result)
                .isNotNull()
                .isInstanceOf(S3TransferManagerUploader.class);
        }
        
        @ParameterizedTest
        @MethodSource("providePartSizes")
        void createS3TransferManager_ShouldHandleVariousPartSizes(long partSize) {
            
            AwsStorageConfig config = AwsStorageConfig.builder()
                .region(new AwsRegionWrapper(Region.US_EAST_1))
                .credentialsProvider(createTestCredentials())
                .multipartUploadPartSize(partSize)
                .withAsyncClient()
                .build();
            
            StorageObjectTransferManager result = StorageClientFactory.createS3TransferManager(config);
            
            assertThat(result)
                .isNotNull()
                .isInstanceOf(S3TransferManagerUploader.class);
        }
        
        @Test
        void createS3TransferManager_ShouldThrowException_WhenPartSizeIsZero() {
            assertThatThrownBy(() ->
                AwsStorageConfig.builder()
                    .region(new AwsRegionWrapper(Region.US_EAST_1))
                    .credentialsProvider(createTestCredentials())
                    .withAsyncClient()
                    .multipartUploadPartSize(0)
                    .build()
            )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(AwsStorageConfig.MULTIPART_UPLOAD_PART_SIZE_MUST_BE_GREATER_THAN_0);
        }
        
        @Test
        void createS3TransferManager_ShouldThrowException_WhenPartSizeIsNegative() {
            assertThatThrownBy(() ->
                AwsStorageConfig.builder()
                    .region(new AwsRegionWrapper(Region.US_EAST_1))
                    .credentialsProvider(createTestCredentials())
                    .withAsyncClient()
                    .multipartUploadPartSize(-1)
                    .build()
            )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Multipart upload part size must be greater than 0");
        }
        
        private static Stream<Arguments> providePartSizes() {
            return Stream.of(                
                Arguments.of(5 * 1024 * 1024L),     // 5MB
                Arguments.of(10 * 1024 * 1024L)     // 10MB
            );
        }
        
        private static Stream<Arguments> provideThreadPoolSizes() {
            return Stream.of(
                Arguments.of(0),  // Should use default
                Arguments.of(1),  // Minimum
                Arguments.of(4),  // Typical
                Arguments.of(16)  // Large
            );
        }
        
        private static AwsCredentialsProviderWrapper createTestCredentials() {
            return new AwsCredentialsProviderWrapper(
                StaticCredentialsProvider.create(
                    AwsBasicCredentials.create("test-key", "test-secret")
                )
            );
        }
    }
    
    @ParameterizedTest
    @MethodSource("provideConfigsWithDifferentRegions")
    void createS3Client_ShouldReturnStorageClient_WhenValidConfigWithDifferentRegions(AwsStorageConfig config) {
        StorageClient result = StorageClientFactory.createS3Client(config);
        
        assertThat(result)
            .isNotNull()
            .isInstanceOf(S3StorageClient.class);
    }    
    
    private static Stream<Arguments> provideConfigsWithDifferentRegions() {
        return Stream.of(
            Arguments.of(AwsStorageConfig.builder()
                .region(new AwsRegionWrapper(Region.US_EAST_1))
                .credentialsProvider(createTestCredentials())
                .retryStrategy(DefaultRetryStrategy.standardStrategyBuilder().build())
                .build()),
            Arguments.of(AwsStorageConfig.builder()
                .region(new AwsRegionWrapper(Region.EU_WEST_1))
                .credentialsProvider(createTestCredentials())
                .retryStrategy(DefaultRetryStrategy.adaptiveStrategyBuilder().build())
                .build()),
            Arguments.of(AwsStorageConfig.builder()
                .region(new AwsRegionWrapper(Region.AP_SOUTHEAST_1))
                .credentialsProvider(createTestCredentials())
                .retryStrategy(DefaultRetryStrategy.legacyStrategyBuilder().build())
                .build())
        );
    }
}

