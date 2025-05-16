package com.inttra.mercury.cloudsdk.storage.factory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inttra.mercury.cloudsdk.storage.config.AwsStorageConfig;
import com.inttra.mercury.cloudsdk.storage.config.impl.AwsCredentialsProviderWrapper;
import com.inttra.mercury.cloudsdk.storage.config.impl.AwsHttpClientWrapper;
import com.inttra.mercury.cloudsdk.storage.config.impl.AwsRegionWrapper;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.http.async.SdkAsyncHttpClient;
import software.amazon.awssdk.http.crt.AwsCrtAsyncHttpClient;
import software.amazon.awssdk.http.nio.netty.NettyNioAsyncHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.DefaultRetryStrategy;
import software.amazon.awssdk.retries.api.RetryStrategy;
import software.amazon.awssdk.retries.internal.DefaultStandardRetryStrategy;
import software.amazon.awssdk.services.s3.S3Client;

import java.net.URI;
import java.time.Duration;
import java.util.stream.Stream;

class S3ClientFactoryTest {
    
    private static final String EXPECTED_SERVICE_NAME = "s3";
    private static final String ACCESS_KEY = "testAccessKey";
    private static final String SECRET_KEY = "testSecretKey";
    
    abstract static class BaseS3ClientTest {
        
        protected void assertValidS3Client(S3Client client) {
            assertThat(client).isNotNull();
            assertThat(client.serviceName()).isEqualTo(EXPECTED_SERVICE_NAME);
        }
        
        protected void assertDefaultCredentialsProvider(S3Client client) {
            assertThat(client.serviceClientConfiguration().credentialsProvider())
                .isNotNull()
                .isInstanceOf(DefaultCredentialsProvider.class);
        }
        
        protected void assertDefaultRetryStrategy(S3Client client) {
            assertThat(client.serviceClientConfiguration().overrideConfiguration().retryStrategy())
                .isPresent()
                .hasValueSatisfying(strategy ->
                    assertThat(strategy).isInstanceOf(DefaultStandardRetryStrategy.class));
        }
        
        protected static void assertRegion(String regionId, S3Client client) {
            assertThat(client.serviceClientConfiguration().region()).isSameAs(Region.of(regionId));
        }
    }
        
        @Nested
        class DefaultClientTests extends BaseS3ClientTest {
            
            @Test
            void shouldCreateDefaultClientWithDefaultSettings() {
                S3Client client = S3ClientFactory.createDefaultS3Client();
                assertValidS3Client(client);
                assertDefaultCredentialsProvider(client);
                assertDefaultRetryStrategy(client);
            }
        }
        
        @Nested
        class RegionAndEndpointConfig {
            @ParameterizedTest
            @MethodSource("regionAndEndpointParams")
            void shouldConfigureRegionAndEndpoint(AwsStorageConfig config, Region expectedRegion, URI expectedEndpoint) {
                S3Client client = S3ClientFactory.createConfiguredClient(config);
                
                assertThat(client).isNotNull();
                assertThat(client.serviceClientConfiguration().region()).isEqualTo(expectedRegion);
                assertThat(client.serviceClientConfiguration().endpointOverride())
                    .isPresent()
                    .hasValue(expectedEndpoint);
                
            }
            
            private static Stream<Arguments> regionAndEndpointParams() {
                return Stream.of(
                    Arguments.of(
                        createConfig(Region.US_EAST_1, URI.create("https://s3.amazonaws.com")),
                        Region.US_EAST_1,
                        URI.create("https://s3.amazonaws.com")
                    ),
                    Arguments.of(
                        createConfig(Region.EU_WEST_1, URI.create("https://s3.eu-west-1.amazonaws.com")),
                        Region.EU_WEST_1,
                        URI.create("https://s3.eu-west-1.amazonaws.com")
                    )
                );
            }
        }
        
        @Nested
        class CredentialsConfig {
            @ParameterizedTest
            @MethodSource("credentialParams")
            void shouldConfigureCredentials(AwsStorageConfig config) {
                S3Client client = S3ClientFactory.createConfiguredClient(config);
                
                assertThat(client.serviceClientConfiguration().credentialsProvider())
                    .isInstanceOf(StaticCredentialsProvider.class);
            }
            
            private static Stream<Arguments> credentialParams() {
                return Stream.of(
                    Arguments.of(createConfigWithCredentials())
                );
            }
        }
        
        @Nested
        class HttpClientConfig {
            @ParameterizedTest
            @MethodSource("httpClientParams")
            void shouldConfigureHttpClient(AwsStorageConfig config, Duration expectedTimeout) {
                S3Client client = S3ClientFactory.createConfiguredClient(config);
                
                assertThat(client).isNotNull();
                assertThat(config.getHttpClientForTesting())
                    .isNotNull()
                    .isInstanceOf(ApacheHttpClient.class);
            }
            
            
            private static Stream<Arguments> httpClientParams() {
                return Stream.of(
                    Arguments.of(
                        createConfigWithHttpClient(Duration.ofSeconds(30)),
                        Duration.ofSeconds(30)
                    )
                );
            }
        }
        
        @Nested
        class HttpClientTests extends BaseS3ClientTest {
            
            @Test
            void shouldReturnSyncHttpClientForTesting() {
                SdkHttpClient syncClient = ApacheHttpClient.builder()
                    .socketTimeout(Duration.ofSeconds(30))
                    .connectionTimeout(Duration.ofSeconds(30))
                    .build();
                
                AwsStorageConfig config = AwsStorageConfig.builder()
                    .region(new AwsRegionWrapper(Region.US_EAST_1))
                    .credentialsProvider(new AwsCredentialsProviderWrapper(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(ACCESS_KEY, SECRET_KEY))))
                    .withSyncClient()
                    .httpClient(AwsHttpClientWrapper.ofSync(syncClient))
                    .build();
                
                SdkHttpClient result = config.getHttpClientForTesting();
                
                assertThat(result)
                    .isNotNull()
                    .isSameAs(syncClient);
                assertThat(result).isInstanceOf(ApacheHttpClient.class);
            }
            
            @Test
            void shouldThrowExceptionWhenGettingSyncClientForAsync() {
                AwsStorageConfig config = AwsStorageConfig.builder()
                    .region(new AwsRegionWrapper(Region.US_EAST_1))
                    .credentialsProvider(new AwsCredentialsProviderWrapper(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(ACCESS_KEY, SECRET_KEY))))
                    .withAsyncClient() // Set async mode first
                    .httpClient(AwsHttpClientWrapper.ofAsync(AwsCrtAsyncHttpClient.builder().build()))
                    .build();
                
                assertThatThrownBy(config::getHttpClientForTesting)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Cannot get sync client: configured client is async");
            }
            
            @Test
            void shouldReturnAsyncHttpClientForTesting() {
                SdkAsyncHttpClient asyncClient = AwsCrtAsyncHttpClient.builder().build();
                AwsStorageConfig config = AwsStorageConfig.builder()
                    .region(new AwsRegionWrapper(Region.US_EAST_1))
                    .credentialsProvider(new AwsCredentialsProviderWrapper(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(ACCESS_KEY, SECRET_KEY))))
                    .withAsyncClient() // Set async mode first
                    .httpClient(AwsHttpClientWrapper.ofAsync(asyncClient))
                    .build();
                
                SdkAsyncHttpClient result = config.getAsyncHttpClientForTesting();
                
                assertThat(result)
                    .isNotNull()
                    .isSameAs(asyncClient);
            }
            
            @Test
            void shouldThrowExceptionWhenGettingAsyncClientForSync() {
                SdkHttpClient syncClient = ApacheHttpClient.builder().build();
                AwsStorageConfig config = AwsStorageConfig.builder()
                    .region(new AwsRegionWrapper(Region.US_EAST_1))
                    .credentialsProvider(new AwsCredentialsProviderWrapper(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(ACCESS_KEY, SECRET_KEY))))
                    .withSyncClient() // Set sync mode first
                    .httpClient(AwsHttpClientWrapper.ofSync(syncClient))
                    .build();
                
                assertThatThrownBy(config::getAsyncHttpClientForTesting)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Cannot get async client: configured client is sync");
            }
            
            @ParameterizedTest
            @MethodSource("httpClientTestParams")
            void shouldHandleSyncHttpClient(AwsStorageConfig config, Duration expectedTimeout) {
                S3Client client = S3ClientFactory.createConfiguredClient(config);
                
                assertThat(client).isNotNull();
                assertThat(config.getHttpClientForTesting())
                    .isNotNull()
                    .isInstanceOf(ApacheHttpClient.class);
            }
            
            private static Stream<Arguments> httpClientTestParams() {
                return Stream.of(
                    Arguments.of(
                        createConfigWithHttpClient(Duration.ofSeconds(30)),
                        Duration.ofSeconds(30)
                    ),
                    Arguments.of(
                        createConfigWithHttpClient(Duration.ofSeconds(60)),
                        Duration.ofSeconds(60)
                    )
                );
            }
            
            @ParameterizedTest
            @MethodSource("asyncHttpClientTestParams")
            void shouldHandleAsyncHttpClient(AwsStorageConfig config) {
                SdkAsyncHttpClient expectedAsyncClient = config.getAsyncHttpClientForTesting();
                assertThat(expectedAsyncClient)
                    .isNotNull()
                    .isInstanceOf(AwsCrtAsyncHttpClient.class);
            }
                
             private static Stream<Arguments> asyncHttpClientTestParams() {
                return Stream.of(
                    Arguments.of(createConfigWithHttpClient(Duration.ofSeconds(30), true))
                );
            }
        }
        
        @Nested
        class HttpClientConfigurationTests {
            
            @ParameterizedTest
            @MethodSource("syncHttpClientParams")
            void shouldConfigureSyncHttpClient(Duration timeout) {
                AwsStorageConfig config = createConfigWithHttpClient(timeout, false);
                
                SdkHttpClient client = config.getHttpClientForTesting();
                
                assertThat(client)
                    .isNotNull()
                    .isInstanceOf(ApacheHttpClient.class);
            }
            
            @ParameterizedTest
            @MethodSource("asyncHttpClientParams")
            void shouldConfigureAsyncHttpClient(Duration timeout) {
                AwsStorageConfig config = createConfigWithHttpClient(timeout, true);
                
                SdkAsyncHttpClient client = config.getAsyncHttpClientForTesting();
                
                assertThat(client)
                    .isNotNull()
                    .isInstanceOf(AwsCrtAsyncHttpClient.class);
            }
            
            @ParameterizedTest
            @MethodSource("httpClientTypeProvider")
            void shouldHandleHttpClientTypes(boolean isAsync, Class<?> expectedClientType) {
                AwsStorageConfig.Builder configBuilder = AwsStorageConfig.builder()
                    .region(new AwsRegionWrapper(Region.US_EAST_1))
                    .credentialsProvider(createDefaultCredentialsProvider())
                    .httpClient(null); // explicitly set to null
                
                // Apply the appropriate client type
                if (isAsync) {
                    configBuilder.withAsyncClient();
                } else {
                    configBuilder.withSyncClient();
                }
                
                AwsStorageConfig config = configBuilder.build();
                
                // Only test one type of client per test case
                if (isAsync) {
                    assertThat(config.getAsyncHttpClientForTesting())
                        .isNotNull()
                        .isInstanceOf(NettyNioAsyncHttpClient.class); // Changed from AwsCrtAsyncHttpClient
                } else {
                    assertThat(config.getHttpClientForTesting())
                        .isNotNull()
                        .isInstanceOf(ApacheHttpClient.class);
                }
            }
            
            private static Stream<Arguments> httpClientTypeProvider() {
                return Stream.of(
                    Arguments.of(false, ApacheHttpClient.class),   // sync client
                    Arguments.of(true, AwsCrtAsyncHttpClient.class) // async client
                );
            }
            
            private static Stream<Arguments> syncHttpClientParams() {
                return Stream.of(
                    Arguments.of(Duration.ofSeconds(30)),
                    Arguments.of(Duration.ofSeconds(60))
                );
            }
            
            private static Stream<Arguments> asyncHttpClientParams() {
                return Stream.of(
                    Arguments.of(Duration.ofSeconds(30)),
                    Arguments.of(Duration.ofSeconds(60))
                );
            }
            
            private static AwsCredentialsProviderWrapper createDefaultCredentialsProvider() {
                return new AwsCredentialsProviderWrapper(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(ACCESS_KEY, SECRET_KEY)));
            }
            
            private static AwsStorageConfig createConfigWithHttpClient(Duration timeout, boolean isAsync) {
                AwsStorageConfig.Builder configBuilder = AwsStorageConfig.builder()
                    .region(new AwsRegionWrapper(Region.US_EAST_1))
                    .credentialsProvider(createDefaultCredentialsProvider());
                
                // Set sync/async mode first
                if (isAsync) {
                    configBuilder.withAsyncClient();
                } else {
                    configBuilder.withSyncClient();
                }
                
                // Create and set appropriate client
                if (isAsync) {
                    SdkAsyncHttpClient asyncClient = AwsCrtAsyncHttpClient.builder() // Changed from NettyNioAsyncHttpClient
                        .connectionTimeout(timeout)
                        .build();
                    configBuilder.httpClient(AwsHttpClientWrapper.ofAsync(asyncClient));
                } else {
                    SdkHttpClient syncClient = ApacheHttpClient.builder()
                        .socketTimeout(timeout)
                        .build();
                    configBuilder.httpClient(AwsHttpClientWrapper.ofSync(syncClient));
                }
                
                return configBuilder.build();
            }
        }
        
        
        private static AwsStorageConfig createConfig(Region region, URI endpoint) {
            return AwsStorageConfig.builder()
                .region(new AwsRegionWrapper(region))
                .endpointOverride(endpoint)
                .credentialsProvider(new AwsCredentialsProviderWrapper(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(ACCESS_KEY, SECRET_KEY))))
                .build();
        }
        
        private static AwsStorageConfig createConfigWithCredentials() {
            return AwsStorageConfig.builder()
                .region(new AwsRegionWrapper(Region.US_EAST_1))
                .credentialsProvider(new AwsCredentialsProviderWrapper(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(ACCESS_KEY, SECRET_KEY))))
                .build();
        }
        
        private static AwsStorageConfig createConfigWithHttpClient(Duration timeout) {
            ApacheHttpClient httpClient = (ApacheHttpClient) ApacheHttpClient.builder()
                .socketTimeout(timeout)
                .build();
            
            return AwsStorageConfig.builder()
                .region(new AwsRegionWrapper(Region.US_EAST_1))
                .credentialsProvider(new AwsCredentialsProviderWrapper(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(ACCESS_KEY, SECRET_KEY))))
                .httpClient(AwsHttpClientWrapper.ofSync(httpClient))
                .build();
        }
        
        // Add these helper methods to the main class
        private static AwsStorageConfig createConfigWithHttpClient(Duration timeout, boolean isAsync) {
            AwsStorageConfig.Builder builder = AwsStorageConfig.builder()
                .region(new AwsRegionWrapper(Region.US_EAST_1))
                .credentialsProvider(new AwsCredentialsProviderWrapper(
                    StaticCredentialsProvider.create(AwsBasicCredentials.create(ACCESS_KEY, SECRET_KEY)))
                );
            
            if (isAsync) {
                builder.withAsyncClient();
                SdkAsyncHttpClient asyncClient = AwsCrtAsyncHttpClient.builder()
                    .connectionTimeout(timeout)
                    .build();
                builder.httpClient(AwsHttpClientWrapper.ofAsync(asyncClient));
            } else {
                builder.withSyncClient();
                SdkHttpClient syncClient = ApacheHttpClient.builder()
                    .socketTimeout(timeout)
                    .build();
                builder.httpClient(AwsHttpClientWrapper.ofSync(syncClient));
            }
            
            return builder.build();
        }
        
        private static RetryStrategy createRetryStrategy(int maxAttempts) {
            return DefaultRetryStrategy.standardStrategyBuilder()
                .maxAttempts(maxAttempts)
                .build();
        }
        
    }
    



