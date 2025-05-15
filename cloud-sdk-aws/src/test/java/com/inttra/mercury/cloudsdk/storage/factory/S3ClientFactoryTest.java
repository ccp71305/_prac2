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
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.http.async.SdkAsyncHttpClient;
import software.amazon.awssdk.http.crt.AwsCrtAsyncHttpClient;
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
        class RegionalClientTests extends BaseS3ClientTest {
            @ParameterizedTest(name = "should create client for region {0}")
            @ValueSource(strings = {"us-east-1", "eu-west-1"})
            void shouldCreateClientForValidRegion(String regionId) {
                S3Client client = S3ClientFactory.createDefaultS3Client(Region.of(regionId));
                assertValidS3Client(client);
                assertDefaultCredentialsProvider(client);
                assertRegion(regionId, client);
            }
            
            @ParameterizedTest
            @NullSource
            void shouldThrowExceptionForNullRegion(Region region) {
                assertThatThrownBy(() -> S3ClientFactory.createDefaultS3Client(region))
                    .isInstanceOf(IllegalArgumentException.class);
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
            
        // TODO - fix the HttpCLientTests 
        
            /*@Test
            void shouldReturnSyncHttpClientForTesting() {
                SdkHttpClient syncClient = ApacheHttpClient.builder().build();
                AwsHttpClientWrapper wrapper = AwsHttpClientWrapper.ofSync(syncClient);
                AwsStorageConfig config = AwsStorageConfig.builder()
                    .httpClient(wrapper)
                    .build();
                
                SdkHttpClient result = config.getHttpClientForTesting();
                
                assertThat(result)
                    .isNotNull()
                    .isSameAs(syncClient);
            }*/
            
            @Test
            void shouldThrowExceptionWhenGettingSyncClientForAsync() {
                SdkAsyncHttpClient asyncClient = AwsCrtAsyncHttpClient.builder().build();
                AwsHttpClientWrapper wrapper = AwsHttpClientWrapper.ofAsync(asyncClient);
                AwsStorageConfig config = AwsStorageConfig.builder()
                    .region(new AwsRegionWrapper(Region.US_EAST_1))
                    .credentialsProvider(new AwsCredentialsProviderWrapper(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(ACCESS_KEY, SECRET_KEY))))
                    .httpClient(wrapper)
                    .build();
                
                assertThatThrownBy(config::getHttpClientForTesting)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Cannot get sync client: configured client is async");
            }
            
            @Test
            void shouldReturnAsyncHttpClientForTesting() {
                SdkAsyncHttpClient asyncClient = AwsCrtAsyncHttpClient.builder().build();
                AwsHttpClientWrapper wrapper = AwsHttpClientWrapper.ofAsync(asyncClient);
                AwsStorageConfig config = AwsStorageConfig.builder()
                    .region(new AwsRegionWrapper(Region.US_EAST_1))
                    .credentialsProvider(new AwsCredentialsProviderWrapper(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(ACCESS_KEY, SECRET_KEY))))
                    .httpClient(wrapper)
                    .build();
                
                SdkAsyncHttpClient result = config.getAsyncHttpClientForTesting();
                
                assertThat(result)
                    .isNotNull()
                    .isSameAs(asyncClient);
            }
            
            @Test
            void shouldThrowExceptionWhenGettingAsyncClientForSync() {
                SdkHttpClient syncClient = ApacheHttpClient.builder().build();
                AwsHttpClientWrapper wrapper = AwsHttpClientWrapper.ofSync(syncClient);
                AwsStorageConfig config = AwsStorageConfig.builder()
                    .region(new AwsRegionWrapper(Region.US_EAST_1))
                    .credentialsProvider(new AwsCredentialsProviderWrapper(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(ACCESS_KEY, SECRET_KEY))))
                    .httpClient(wrapper)
                    .build();
                
                assertThatThrownBy(config::getAsyncHttpClientForTesting)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Cannot get async client: configured client is sync");
            }
            
            // TODO - fix this
            
            /*@ParameterizedTest
            @MethodSource("httpClientTestParams")
            void shouldHandleSyncHttpClient(AwsStorageConfig config, Duration expectedTimeout) {
                S3Client client = S3ClientFactory.createConfiguredClient(config);
                
                assertThat(client).isNotNull();
                assertThat(config.getHttpClientForTesting())
                    .isNotNull()
                    .isInstanceOf(ApacheHttpClient.class);
                
                ApacheHttpClient httpClient = (ApacheHttpClient) config.getHttpClientForTesting();
                // Additional assertions specific to the sync client if needed
            }*/
            
            // TODO - fix this 
            /*
            
            @ParameterizedTest
            @MethodSource("asyncHttpClientTestParams")
            void shouldHandleAsyncHttpClient(AwsStorageConfig config) {
                S3Client client = S3ClientFactory.createConfiguredClient(config);
                
                assertThat(client).isNotNull();
                SdkAsyncHttpClient asyncClient = config.getAsyncHttpClientForTesting();
                assertThat(asyncClient)
                    .isNotNull()
                    .isInstanceOf(AwsCrtAsyncHttpClient.class);
                
            }*/
            
            
            private static Stream<Arguments> httpClientTestParams() {
                return Stream.of(
                    Arguments.of(
                        createConfigWithHttpClient(Duration.ofSeconds(30)), false,
                        Duration.ofSeconds(30)
                    ),
                    Arguments.of(
                        createConfigWithHttpClient(Duration.ofSeconds(60)), false,
                        Duration.ofSeconds(60)
                    )
                );
            }
            
            @Test
            void shouldHandleNullHttpClient() {
                AwsStorageConfig config = AwsStorageConfig.builder()
                    .region(new AwsRegionWrapper(Region.US_EAST_1))
                    .credentialsProvider(new AwsCredentialsProviderWrapper(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(ACCESS_KEY, SECRET_KEY))))
                    .build();
                
                assertThat(config.getHttpClientForTesting()).isNull();
            }
            
            
            private static Stream<Arguments> asyncHttpClientTestParams() {
                return Stream.of(
                    Arguments.of(createConfigWithHttpClient(Duration.ofSeconds(30)), true)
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
            
            @Test
            void shouldHandleNullHttpClient() {
                AwsStorageConfig config = AwsStorageConfig.builder()
                    .region(new AwsRegionWrapper(Region.US_EAST_1))
                    .credentialsProvider(createDefaultCredentialsProvider())
                    .build();
                
                assertThat(config.getHttpClientForTesting()).isNull();
                assertThat(config.getAsyncHttpClientForTesting()).isNull();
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
                Object httpClient;
                if (isAsync) {
                    httpClient = AwsCrtAsyncHttpClient.builder()
                        .connectionTimeout(timeout)
                        .build();
                } else {
                    httpClient = ApacheHttpClient.builder()
                        .socketTimeout(timeout)
                        .build();
                }
                
                return AwsStorageConfig.builder()
                    .region(new AwsRegionWrapper(Region.US_EAST_1))
                    .credentialsProvider(createDefaultCredentialsProvider())
                    .httpClient(isAsync ?
                        AwsHttpClientWrapper.ofAsync((SdkAsyncHttpClient) httpClient) :
                        AwsHttpClientWrapper.ofSync((SdkHttpClient) httpClient))
                    .retryStrategy(createRetryStrategy(3))
                    .build();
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
            Object httpClient;
            if (isAsync) {
                httpClient = AwsCrtAsyncHttpClient.builder()
                    .connectionTimeout(timeout)
                    .build();
            } else {
                httpClient = ApacheHttpClient.builder()
                    .socketTimeout(timeout)
                    .build();
            }
            
            return AwsStorageConfig.builder()
                .region(new AwsRegionWrapper(Region.US_EAST_1))
                .credentialsProvider(new AwsCredentialsProviderWrapper(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(ACCESS_KEY, SECRET_KEY))))
                .httpClient(isAsync ?
                    AwsHttpClientWrapper.ofAsync((SdkAsyncHttpClient) httpClient) :
                    AwsHttpClientWrapper.ofSync((SdkHttpClient) httpClient))
                .retryStrategy(createRetryStrategy(3))
                .build();
        }
        
        private static RetryStrategy createRetryStrategy(int maxAttempts) {
            return DefaultRetryStrategy.standardStrategyBuilder()
                .maxAttempts(maxAttempts)
                .build();
        }
        
    }
    



