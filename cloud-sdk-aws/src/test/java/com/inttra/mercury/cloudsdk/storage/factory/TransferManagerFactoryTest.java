package com.inttra.mercury.cloudsdk.storage.factory;

import com.inttra.mercury.cloudsdk.storage.config.AwsStorageConfig;
import com.inttra.mercury.cloudsdk.storage.config.impl.AwsHttpClientWrapper;
import com.inttra.mercury.cloudsdk.storage.config.impl.AwsRegionWrapper;
import com.inttra.mercury.cloudsdk.storage.config.impl.AwsCredentialsProviderWrapper;
import com.inttra.mercury.cloudsdk.storage.exception.StorageClientInitializationException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.http.async.SdkAsyncHttpClient;
import software.amazon.awssdk.http.nio.netty.NettyNioAsyncHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.transfer.s3.S3TransferManager;

import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import java.net.URI;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.*;

class TransferManagerFactoryTest {
    
    private SdkAsyncHttpClient asyncClient;
    private SdkHttpClient syncClient;
    private ExecutorService executorService;
    
    @BeforeEach
    void setup() {
        executorService = Executors.newFixedThreadPool(1);
    }
    
    @AfterEach
    void cleanup() {
        if (asyncClient != null) {
            asyncClient.close();
        }
        if (syncClient != null) {
            syncClient.close();
        }
        if (executorService != null) {
            executorService.shutdown();
        }
    }
    
    @ParameterizedTest
    @MethodSource("validAsyncConfigProvider")
    void create_ShouldInitialize_WhenValidAsyncConfig(Region region, String endpointOverride, int threadPoolSize) {
        asyncClient = NettyNioAsyncHttpClient.builder().build();
        AwsStorageConfig config = AwsStorageConfig.builder()
            .region(new AwsRegionWrapper(region))
            .credentialsProvider(createTestCredentials())
            .httpClient(AwsHttpClientWrapper.ofAsync(asyncClient))
            .withAsyncClient()
            .endpointOverride(endpointOverride != null ? URI.create(endpointOverride) : null)
            .threadPoolSize(threadPoolSize)
            .build();
        
        S3TransferManager result = TransferManagerFactory.create(config, executorService);
        
        assertThat(result)
            .isNotNull()
            .isInstanceOf(S3TransferManager.class);
    }
    
    private static Stream<Arguments> validAsyncConfigProvider() {
        return Stream.of(
            Arguments.of(Region.US_EAST_1, null, 0),
            Arguments.of(Region.EU_WEST_1, "http://localhost:4566", 10),
            Arguments.of(Region.AP_SOUTHEAST_1, "http://s3.test:4566", 5),
            Arguments.of(Region.CA_CENTRAL_1, null, 1)
        );
    }
    
    @ParameterizedTest
    @MethodSource("noHttpClientConfigProvider")
    void create_ShouldInitialize_WhenNoHttpClientProvided(Region region, String endpointOverride, int threadPoolSize) {
        AwsStorageConfig config = AwsStorageConfig.builder()
            .region(new AwsRegionWrapper(region))
            .credentialsProvider(createTestCredentials())
            .withAsyncClient()
            .endpointOverride(endpointOverride != null ? URI.create(endpointOverride) : null)
            .threadPoolSize(threadPoolSize)
            .build();
        
        SdkAsyncHttpClient httpClient = TransferManagerFactory.resolveAsyncHttpClient(config);
        S3TransferManager result = TransferManagerFactory.create(config, executorService);
        
        assertThat(result)
            .isNotNull()
            .isInstanceOf(S3TransferManager.class);
        
        assertThat(httpClient)
            .isNotNull()
            .isInstanceOf(NettyNioAsyncHttpClient.class);
    }
    
    private static Stream<Arguments> noHttpClientConfigProvider() {
        return Stream.of(
            Arguments.of(Region.US_EAST_1, null, 0),
            Arguments.of(Region.EU_WEST_1, "http://localhost:4566", 10),
            Arguments.of(Region.AP_SOUTHEAST_1, "http://s3.test:4566", 5),
            Arguments.of(Region.CA_CENTRAL_1, null, 1)
        );
    }
    
    @ParameterizedTest
    @MethodSource("syncClientConfigProvider")
    void create_ShouldThrow_WhenSyncClientProvided(Region region, String endpointOverride, int threadPoolSize) {
        syncClient = ApacheHttpClient.builder().build();
        AwsStorageConfig config = AwsStorageConfig.builder()
            .region(new AwsRegionWrapper(region))
            .credentialsProvider(createTestCredentials())
            .httpClient(AwsHttpClientWrapper.ofSync(syncClient))
            .withSyncClient()
            .endpointOverride(endpointOverride != null ? URI.create(endpointOverride) : null)
            .threadPoolSize(threadPoolSize)
            .build();
        
        assertThatThrownBy(() -> TransferManagerFactory.create(config, executorService))
            .satisfies(thrown -> {
                assertThat(thrown)
                    .isInstanceOf(StorageClientInitializationException.class)
                    .hasMessage("Failed to initialize S3TransferManager");
                assertThat(thrown.getCause())
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("S3TransferManager requires async HTTP client configuration. Use withAsyncClient() in the config builder.");
            });
    }
    
    private static Stream<Arguments> syncClientConfigProvider() {
        return Stream.of(
            Arguments.of(Region.US_EAST_1, null, 0),
            Arguments.of(Region.EU_WEST_1, "http://localhost:4566", 10),
            Arguments.of(Region.AP_SOUTHEAST_1, "http://s3.test:4566", 5),
            Arguments.of(Region.CA_CENTRAL_1, null, 1)
        );
    }
    
    
    
    private static AwsCredentialsProviderWrapper createTestCredentials() {
        return new AwsCredentialsProviderWrapper(
            StaticCredentialsProvider.create(
                AwsBasicCredentials.create("test-key", "test-secret")
            )
        );
    }
    
    @ParameterizedTest
    @MethodSource("configProvider")
    void createS3AsyncClient_ShouldCreate_WhenValidConfig(Region region, String endpointOverride, int threadPoolSize) {
        AwsStorageConfig config = AwsStorageConfig.builder()
            .region(new AwsRegionWrapper(region))
            .credentialsProvider(createTestCredentials())
            .withAsyncClient()
            .endpointOverride(endpointOverride != null ? URI.create(endpointOverride) : null)
            .threadPoolSize(threadPoolSize)
            .build();
        
        S3TransferManager result = TransferManagerFactory.create(config, executorService);
        
        assertThat(result).isNotNull();
        SdkAsyncHttpClient httpClient = TransferManagerFactory.resolveAsyncHttpClient(config);
        assertThat(httpClient)
            .isNotNull()
            .isInstanceOf(NettyNioAsyncHttpClient.class);
    }
    
    private static Stream<Arguments> configProvider() {
        return Stream.of(
            Arguments.of(Region.US_EAST_1, null, 0),
            Arguments.of(Region.EU_WEST_1, "http://localhost:4566", 10),
            Arguments.of(Region.AP_SOUTHEAST_1, null, 5),
            Arguments.of(Region.CA_CENTRAL_1, "http://s3.localhost:4566", 1)
        );
    }
}