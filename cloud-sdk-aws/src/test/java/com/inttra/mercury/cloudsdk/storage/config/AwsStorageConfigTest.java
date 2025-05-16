package com.inttra.mercury.cloudsdk.storage.config;

import com.inttra.mercury.cloudsdk.storage.config.impl.AwsCredentialsProviderWrapper;
import com.inttra.mercury.cloudsdk.storage.config.impl.AwsRegionWrapper;
import com.inttra.mercury.cloudsdk.storage.config.impl.AwsHttpClientWrapper;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.http.async.SdkAsyncHttpClient;
import software.amazon.awssdk.http.crt.AwsCrtAsyncHttpClient;
import software.amazon.awssdk.http.crt.AwsCrtHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.http.nio.netty.NettyNioAsyncHttpClient;

import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.DefaultRetryStrategy;
import software.amazon.awssdk.retries.api.RetryStrategy;
import software.amazon.awssdk.retries.internal.DefaultStandardRetryStrategy;

import java.net.URI;
import java.time.Duration;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static com.inttra.mercury.cloudsdk.aws.config.BaseAwsConfig.CLIENT_EXECUTION_TIMEOUT_MUST_NOT_BE_NEGATIVE;
import static com.inttra.mercury.cloudsdk.aws.config.BaseAwsConfig.THREAD_POOL_SIZE_MUST_NOT_BE_NEGATIVE;
import static com.inttra.mercury.cloudsdk.storage.config.AwsStorageConfig.MULTIPART_UPLOAD_PART_SIZE_MUST_BE_GREATER_THAN_0;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AwsStorageConfigTest {
    
    private static final String ACCESS_KEY = "accessKey";
    private static final String SECRET_KEY = "secretKey";
    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(5);
    private static final int DEFAULT_MAX_CONNECTIONS = 50;
    private static final long MB = 1024 * 1024L;
    
    private static final AwsCredentialsProviderWrapper DEFAULT_CREDENTIALS = createCredentialsProvider(ACCESS_KEY, SECRET_KEY);
    private static final AwsRegionWrapper DEFAULT_REGION = new AwsRegionWrapper(Region.US_EAST_1);
    private static final RetryStrategy DEFAULT_RETRY_STRATEGY = DefaultRetryStrategy.standardStrategyBuilder().build();
    
    
    @Nested
    class ConfigurationValidationTests {
        
        @ParameterizedTest(name = "should accept valid credentials: {0}")
        @MethodSource("validCredentialsProvider")
        void shouldAcceptValidCredentials(AwsCredentialsProviderWrapper credentials) {
            AwsStorageConfig config = createValidBuilder()
                .credentialsProvider(credentials)
                .build();
            
            assertThat(config.getCredentialsProvider()).isEqualTo(credentials);
        }
        
        
        private static Stream<Arguments> validCredentialsProvider() {
            return Stream.of(
                Arguments.of(createCredentialsProvider("key1", "secret1")),
                Arguments.of(createCredentialsProvider("key2", "secret2"))
            );
        }
        
        
        @ParameterizedTest(name = "should accept valid region: {0}")
        @MethodSource("validRegionsProvider")
        void shouldAcceptValidRegion(AwsRegionWrapper region) {
            AwsStorageConfig config = createValidBuilder()
                .region(region)
                .build();
            
            assertThat(config.getRegion()).isEqualTo(region);
        }
        
        
        private static Stream<Arguments> validRegionsProvider() {
            return Stream.of(
                Arguments.of(new AwsRegionWrapper(Region.US_EAST_1)),
                Arguments.of(new AwsRegionWrapper(Region.US_WEST_1)),
                Arguments.of(new AwsRegionWrapper(Region.EU_WEST_1)),
                Arguments.of(new AwsRegionWrapper(Region.AP_NORTHEAST_1))
            );
        }
        
        @ParameterizedTest(name = "should configure retry with {0} attempts")
        @MethodSource("retryAttemptsProvider")
        void shouldConfigureRetryStrategy(int maxAttempts) {
            RetryStrategy strategy = createRetryStrategy(maxAttempts);
            
            AwsStorageConfig config = createValidBuilder()
                .retryStrategy(strategy)
                .build();
            
            assertThat(config.getRetryStrategy())
                .isInstanceOf(DefaultStandardRetryStrategy.class)
                .extracting(RetryStrategy::maxAttempts)
                .isEqualTo(maxAttempts);
        }
        
        
        private static Stream<Arguments> retryAttemptsProvider() {
            return Stream.of(3, 5, 10).map(Arguments::of);
        }
        
        @ParameterizedTest(name = "should accept valid multipart size: {0}MB")
        @MethodSource("validMultipartSizes")
        void shouldAcceptValidMultipartSize(long sizeInMB) {
            long sizeInBytes = sizeInMB * MB;
            AwsStorageConfig config = createValidBuilder()
                .multipartUploadPartSize(sizeInBytes)
                .build();
            
            assertThat(config.getMultipartUploadPartSize()).isEqualTo(sizeInBytes);
        }
        
        private static Stream<Arguments> validMultipartSizes() {
            return Stream.of(5L, 10L, 100L).map(Arguments::of);
        }
        
        @ParameterizedTest(name = "should accept valid thread pool size: {0}")
        @MethodSource("validThreadPoolSizes")
        void shouldAcceptValidThreadPoolSize(int size) {
            AwsStorageConfig config = createValidBuilder()
                .threadPoolSize(size)
                .build();
            
            assertThat(config.getThreadPoolSize()).isEqualTo(size);
        }
        
        private static Stream<Arguments> validThreadPoolSizes() {
            return Stream.of(1, 4, 8, 16, 32).map(Arguments::of);
        }
        
        @ParameterizedTest(name = "should accept valid execution timeout: {0}")
        @MethodSource("validExecutionTimeouts")
        void shouldAcceptValidExecutionTimeout(Duration timeout) {
            AwsStorageConfig config = createValidBuilder()
                .clientExecutionTimeout(timeout)
                .build();
            
            assertThat(config.getClientExecutionTimeout()).isEqualTo(timeout);
        }
        
        private static Stream<Arguments> validExecutionTimeouts() {
            return Stream.of(
                Duration.ofSeconds(30),
                Duration.ofMinutes(1),
                Duration.ofMinutes(5),
                Duration.ofHours(1)
            ).map(Arguments::of);
        }
        
        @ParameterizedTest(name = "should accept valid endpoint: {0}")
        @MethodSource("validEndpoints")
        void shouldAcceptValidEndpoint(URI endpoint) {
            AwsStorageConfig config = createValidBuilder()
                .endpointOverride(endpoint)
                .build();
            
            assertThat(config.getEndpointOverride()).isEqualTo(endpoint);
        }
        
        private static Stream<Arguments> validEndpoints() {
            return Stream.of(
                URI.create("https://s3.custom-domain.com"),
                URI.create("https://localhost:4566"),
                URI.create("http://s3.alternative-domain.com:8080")
            ).map(Arguments::of);
        }
        
        @ParameterizedTest(name = "should accept checksum validation: {0}")
        @MethodSource("validChecksumFlags")
        void shouldAcceptChecksumValidation(Boolean enabled) {
            AwsStorageConfig config = createValidBuilder()
                .checksumValidationEnabled(enabled)
                .build();
            
            assertThat(config.getChecksumValidationEnabled()).isEqualTo(enabled);
        }
        
        private static Stream<Arguments> validChecksumFlags() {
            return Stream.of(true, false).map(Arguments::of);
        }
    }
    
    @Nested
    class ValidationFailureTests {
        
        @Test
        void shouldRejectNullRequiredFields() {
            assertThatThrownBy(() -> createValidBuilder()
                .credentialsProvider(null)
                .build()
            ).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("CredentialsProvider must not be null");
            
            assertThatThrownBy(() -> createValidBuilder()
                .region(null)
                .build()
            ).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Region must not be null");
        }
        
        @ParameterizedTest(name = "should reject multipart upload size: {0}")
        @MethodSource("invalidMultipartSizes")
        void shouldRejectInvalidMultipartUploadSize(long size, String expectedMessage) {
            assertThatThrownBy(() -> createValidBuilder()
                .multipartUploadPartSize(size)
                .build()
            ).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(expectedMessage);
        }
        
        private static Stream<Arguments> invalidMultipartSizes() {
            return Stream.of(
                Arguments.of(-1L, MULTIPART_UPLOAD_PART_SIZE_MUST_BE_GREATER_THAN_0),
                Arguments.of(0L, "Multipart upload part size must be greater than 0")
            );
        }
        
        @ParameterizedTest(name = "should reject thread pool size: {0}")
        @MethodSource("invalidThreadPoolSizes")
        void shouldRejectInvalidThreadPoolSize(int size, String expectedMessage) {
            assertThatThrownBy(() -> createValidBuilder()
                .threadPoolSize(size)
                .build()
            ).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(expectedMessage);
        }
        
        private static Stream<Arguments> invalidThreadPoolSizes() {
            return Stream.of(
                Arguments.of(-1, THREAD_POOL_SIZE_MUST_NOT_BE_NEGATIVE),
                Arguments.of(-2, THREAD_POOL_SIZE_MUST_NOT_BE_NEGATIVE)
            );
        }
        
        @ParameterizedTest(name = "should reject client execution timeout: {0}")
        @MethodSource("invalidTimeouts")
        void shouldRejectInvalidClientExecutionTimeout(Duration timeout, String expectedMessage) {
            assertThatThrownBy(() -> createValidBuilder()
                .clientExecutionTimeout(timeout)
                .build()
            ).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(expectedMessage);
        }
        
        private static Stream<Arguments> invalidTimeouts() {
            return Stream.of(
                Arguments.of(Duration.ofSeconds(-2), CLIENT_EXECUTION_TIMEOUT_MUST_NOT_BE_NEGATIVE),
                Arguments.of(Duration.ofSeconds(-1), CLIENT_EXECUTION_TIMEOUT_MUST_NOT_BE_NEGATIVE)
            );
        }
        
        @ParameterizedTest(name = "should allow null for optional field: {0}")
        @MethodSource("optionalNullableFields")
        void shouldAllowNullForOptionalFields(String fieldName, FieldValidator validator) {
            AwsStorageConfig config = validator.buildConfig(createValidBuilder());
            validator.verify(config);
        }
        
        private static Stream<Arguments> optionalNullableFields() {
            return Stream.of(
                Arguments.of("retryStrategy", new FieldValidator(
                    builder -> builder.retryStrategy(null),
                    config -> assertThat(config.getRetryStrategy())
                        .isInstanceOf(DefaultStandardRetryStrategy.class)
                        .extracting(RetryStrategy::maxAttempts)
                        .isEqualTo(3) // retry stategy will be set to default if none is set
                )),
                Arguments.of("checksumValidation", new FieldValidator(
                    builder -> builder.checksumValidationEnabled(null),
                    config -> assertThat(config.getChecksumValidationEnabled()).isNull()
                )),
                Arguments.of("endpointOverride", new FieldValidator(
                    builder -> builder.endpointOverride(null),
                    config -> assertThat(config.getEndpointOverride()).isNull()
                ))
            );
        }
        
        private static class FieldValidator {
            private final Consumer<AwsStorageConfig.Builder> builderModifier;
            private final Consumer<AwsStorageConfig> validator;
            
            FieldValidator(Consumer<AwsStorageConfig.Builder> builderModifier,
                           Consumer<AwsStorageConfig> validator) {
                this.builderModifier = builderModifier;
                this.validator = validator;
            }
            
            AwsStorageConfig buildConfig(AwsStorageConfig.Builder builder) {
                builderModifier.accept(builder);
                return builder.build();
            }
            
            void verify(AwsStorageConfig config) {
                validator.accept(config);
            }
        }
    }
    
    @Nested
    class OtherValidationFailureTests {
    
    @ParameterizedTest
        @MethodSource("checksumArgs")
        void testChecksumValidation(boolean enabled) {
            AwsStorageConfig config = createValidBuilder()
                .checksumValidationEnabled(enabled)
                .build();
            
            assertThat(config.getChecksumValidationEnabled()).isEqualTo(enabled);
        }
        
        private static Stream<Arguments> checksumArgs() {
            return Stream.of(
                Arguments.of(true),
                Arguments.of(false)
            );
        }
        
        @ParameterizedTest
        @MethodSource("partSizeArgs")
        void testMultipartUploadSize(long partSize) {
            AwsStorageConfig config = createValidBuilder()
                .multipartUploadPartSize(partSize)
                .build();
            
            assertThat(config.getMultipartUploadPartSize()).isEqualTo(partSize);
        }
        
        private static Stream<Arguments> partSizeArgs() {
            return Stream.of(
                Arguments.of(5 * 1024 * 1024L),    // 5MB
                Arguments.of(10 * 1024 * 1024L),   // 10MB
                Arguments.of(100 * 1024 * 1024L)   // 100MB
            );
        }
        
        @ParameterizedTest
        @MethodSource("endpointArgs")
        void testEndpointOverride(URI endpoint) {
            AwsStorageConfig config = createValidBuilder()
                .endpointOverride(endpoint)
                .build();
            
            assertThat(config.getEndpointOverride()).isEqualTo(endpoint);
        }
        
        private static Stream<Arguments> endpointArgs() {
            return Stream.of(
                Arguments.of(URI.create("https://s3.custom-domain.com")),
                Arguments.of(URI.create("https://localhost:4566")),
                Arguments.of(URI.create("http://s3.alternative-domain.com:8080"))
            );
        }
        
        @ParameterizedTest
        @MethodSource("executionTimeoutArgs")
        void testClientExecutionTimeout(Duration timeout) {
            AwsStorageConfig config = createValidBuilder()
                .clientExecutionTimeout(timeout)
                .build();
            
            assertThat(config.getClientExecutionTimeout()).isEqualTo(timeout);
        }
        
        private static Stream<Arguments> executionTimeoutArgs() {
            return Stream.of(
                Arguments.of(Duration.ofSeconds(30)),
                Arguments.of(Duration.ofMinutes(1)),
                Arguments.of(Duration.ofMinutes(5))
            );
        }
        
        @ParameterizedTest
        @MethodSource("threadPoolArgs")
        void testThreadPoolSize(int poolSize) {
            AwsStorageConfig config = createValidBuilder()
                .threadPoolSize(poolSize)
                .build();
            
            assertThat(config.getThreadPoolSize()).isEqualTo(poolSize);
        }
        
        private static Stream<Arguments> threadPoolArgs() {
            return Stream.of(
                Arguments.of(1),
                Arguments.of(4),
                Arguments.of(10),
                Arguments.of(50)
            );
        }
        
        
    }
    
    @Nested
    class HttpClientConfigurationTests {
        
        @ParameterizedTest(name = "should configure {2} client")
        @MethodSource("httpClientConfigProvider")
        void shouldConfigureHttpClient(SdkHttpClient syncClient,
                                       SdkAsyncHttpClient asyncClient,
                                       Class<?> expectedClientType,
                                       boolean isAsync) {
            
            AwsStorageConfig config = buildConfigWithHttpClient(syncClient, asyncClient);
            
            if (isAsync) {
                assertThat(config.getAsyncHttpClientForTesting())
                    .isNotNull()
                    .isInstanceOf(expectedClientType);
            } else {
                assertThat(config.getHttpClientForTesting())
                    .isNotNull()
                    .isInstanceOf(expectedClientType);
            }
            
            
        }
        
        private static Stream<Arguments> httpClientConfigProvider() {
            return Stream.of(
                Arguments.of(createApacheHttpClient(), null, ApacheHttpClient.class, false),
                Arguments.of(createUrlConnectionHttpClient(), null, UrlConnectionHttpClient.class, false),
                Arguments.of(null, createNettyHttpClient(), NettyNioAsyncHttpClient.class, true),
                Arguments.of(createCrtHttpClient(), null, AwsCrtHttpClient.class, false),                
                Arguments.of(null, createCrtAsyncHttpClient(), AwsCrtAsyncHttpClient.class, true)
            
            );
        }
    }
        
        // Helper methods
    private static AwsCredentialsProviderWrapper createCredentialsProvider(String accessKey, String secretKey) {
        return new AwsCredentialsProviderWrapper(
            StaticCredentialsProvider.create(
                AwsBasicCredentials.create(accessKey, secretKey)
            ));
    }
    
    private static RetryStrategy createRetryStrategy(int maxAttempts) {
        return DefaultRetryStrategy.standardStrategyBuilder()
            .maxAttempts(maxAttempts)
            .build();
    }
    
    private static ApacheHttpClient createApacheHttpClient() {
        return (ApacheHttpClient) ApacheHttpClient.builder()
            .connectionTimeout(DEFAULT_TIMEOUT)
            .maxConnections(DEFAULT_MAX_CONNECTIONS)
            .build();
    }
    
    private static UrlConnectionHttpClient createUrlConnectionHttpClient() {
        return (UrlConnectionHttpClient) UrlConnectionHttpClient.builder()
            .connectionTimeout(DEFAULT_TIMEOUT)
            .build();
    }
    
    private static NettyNioAsyncHttpClient createNettyHttpClient() {
        return (NettyNioAsyncHttpClient) NettyNioAsyncHttpClient.builder()
            .connectionTimeout(DEFAULT_TIMEOUT)
            .maxConcurrency(DEFAULT_MAX_CONNECTIONS)
            .build();
    }
    
    private static SdkHttpClient createCrtHttpClient() {
        return AwsCrtHttpClient.builder()
            .connectionTimeout(Duration.ofSeconds(5))
            .maxConcurrency(50)
            .build();
    }
    
    
    private static SdkAsyncHttpClient createCrtAsyncHttpClient() {
        return AwsCrtAsyncHttpClient.builder()
            .connectionTimeout(Duration.ofSeconds(5))
            .maxConcurrency(50)
            .build();
    }
    
    private AwsStorageConfig buildConfigWithHttpClient(SdkHttpClient syncClient, SdkAsyncHttpClient asyncClient) {
        AwsStorageConfig.Builder builder = createValidBuilder();
        if (asyncClient != null) {
            builder.withAsyncClient()
                .httpClient(AwsHttpClientWrapper.ofAsync(asyncClient));
        } else if (syncClient != null) {
            builder.withSyncClient()
                .httpClient(AwsHttpClientWrapper.ofSync(syncClient));
        }
        return builder.build();
    }
    
    private AwsStorageConfig.Builder createValidBuilder() {
        return AwsStorageConfig.builder()
            .credentialsProvider(DEFAULT_CREDENTIALS)
            .region(DEFAULT_REGION)
            .retryStrategy(DEFAULT_RETRY_STRATEGY);
    }
} // EOF