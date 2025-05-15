package com.inttra.mercury.cloudsdk.storage.factory;

import com.inttra.mercury.cloudsdk.storage.api.StorageClient;
import com.inttra.mercury.cloudsdk.storage.api.StorageObjectTransferManager;
import com.inttra.mercury.cloudsdk.storage.config.AwsStorageConfig;
import com.inttra.mercury.cloudsdk.storage.impl.S3StorageClient;
import com.inttra.mercury.cloudsdk.storage.config.impl.AwsCredentialsProviderWrapper;
import com.inttra.mercury.cloudsdk.storage.config.impl.AwsRegionWrapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.DefaultRetryStrategy;

import java.util.stream.Stream;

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
    
    @ParameterizedTest
    @MethodSource("provideValidRegions")
    void createDefaultS3ClientForRegion_ShouldReturnStorageClient_WhenValidRegion(Region region) {
        StorageClient result = StorageClientFactory.createDefaultS3ClientForRegion(region);
        
        assertThat(result)
            .isNotNull()
            .isInstanceOf(S3StorageClient.class);
    }
    
    
    @Test
    void createDefaultS3Client_ShouldReturnStorageClient() {
        StorageClient result = StorageClientFactory.createDefaultS3Client();
        
        assertThat(result)
            .isNotNull()
            .isInstanceOf(S3StorageClient.class);
    }
    
    @Test
    void createDefaultS3ClientForRetryStrategy_ShouldReturnStorageClient_WhenValidConfig() {
        AwsStorageConfig config = AwsStorageConfig.builder()
            .region(new AwsRegionWrapper(Region.US_EAST_1))
            .credentialsProvider(createTestCredentials())
            .build();
        
        StorageClient result = StorageClientFactory.createDefaultS3ClientForRetryStrategy(config);
        
        assertThat(result)
            .isNotNull()
            .isInstanceOf(S3StorageClient.class);
    }
        
    
    @ParameterizedTest
    @NullSource
    void createDefaultS3ClientForRetryStrategy_ShouldThrowIllegalArgumentException_WhenConfigIsNull(AwsStorageConfig config) {
        assertThatThrownBy(() -> StorageClientFactory.createDefaultS3ClientForRetryStrategy(config))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("AwsStorageConfig must not be null");
    }
    
    @Test
    void createS3TransferManager_ShouldReturnTransferManager_WhenValidConfig() {
        AwsStorageConfig config = AwsStorageConfig.builder()
            .region(new AwsRegionWrapper(Region.US_EAST_1))
            .credentialsProvider(createTestCredentials())
            .build();
        
        StorageObjectTransferManager result = StorageClientFactory.createS3TransferManager(config);
        
        assertThat(result).isNotNull();
    }
    
    
    @Test
    void createS3TransferManager_ShouldThrowIllegalArgumentException_WhenConfigIsNull() {
        assertThatThrownBy(() -> StorageClientFactory.createS3TransferManager(null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("AwsStorageConfig must not be null");
    }
    
    @ParameterizedTest
    @MethodSource("provideConfigsWithDifferentRegions")
    void createS3Client_ShouldReturnStorageClient_WhenValidConfigWithDifferentRegions(AwsStorageConfig config) {
        StorageClient result = StorageClientFactory.createS3Client(config);
        
        assertThat(result)
            .isNotNull()
            .isInstanceOf(S3StorageClient.class);
    }
    
    private static Stream<Arguments> provideValidRegions() {
        return Stream.of(
            Arguments.of(Region.US_EAST_1),
            Arguments.of(Region.EU_WEST_1),
            Arguments.of(Region.AP_SOUTHEAST_1),
            Arguments.of(Region.SA_EAST_1),
            Arguments.of(Region.AP_NORTHEAST_1)
        );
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

