package com.inttra.mercury.cloudsdk.notification.config;

import com.inttra.mercury.cloudsdk.aws.config.AwsCredentialsProviderWrapper;
import com.inttra.mercury.cloudsdk.aws.config.AwsHttpClientWrapper;
import com.inttra.mercury.cloudsdk.aws.config.AwsRegionWrapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import software.amazon.awssdk.auth.credentials.AnonymousCredentialsProvider;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.retries.StandardRetryStrategy;
import software.amazon.awssdk.retries.api.RetryStrategy;

import java.net.URI;
import java.time.Duration;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NotificationClientConfigTest {
    
    private static final AwsRegionWrapper REGION = AwsRegionWrapper.of("us-east-1");
    
    private static final AwsCredentialsProviderWrapper CREDS =
        AwsCredentialsProviderWrapper.of(AnonymousCredentialsProvider.create());
    
    private static final AwsHttpClientWrapper HTTP_CLIENT =
        AwsHttpClientWrapper.ofSync(ApacheHttpClient.builder().build());
    
    private static final URI VALID_ENDPOINT = URI.create("https://sns.us-east-1.amazonaws.com");
    
    @Nested
    @DisplayName("Builder Validation Tests")
    class BuilderValidationTests {
        
        @ParameterizedTest(name = "Duration validation - value: {0}, expectedMessage: {1}")
        @MethodSource("durationValidationArguments")
        void shouldValidateDurations(Duration duration, String expectedMessage) {
            assertThatThrownBy(() -> NotificationClientConfig.builder()
                .region(REGION)
                .credentialsProvider(CREDS)
                .clientExecutionTimeout(duration)
                .build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(expectedMessage);
        }
        
        private static Stream<Arguments> durationValidationArguments() {
            return Stream.of(
                Arguments.of(Duration.ZERO, "Client execution timeout must be a positive duration"),
                Arguments.of(Duration.ofSeconds(-1), "Client execution timeout must be a positive duration"),
                Arguments.of(Duration.ofNanos(-1), "Client execution timeout must be a positive duration")
            );
        }
        
        @ParameterizedTest(name = "Connection validation - value: {0}, expectedMessage: {1}")
        @MethodSource("connectionValidationArguments")
        void shouldValidateConnections(Integer connections, String expectedMessage) {
            assertThatThrownBy(() -> NotificationClientConfig.builder()
                .region(REGION)
                .credentialsProvider(CREDS)
                .maxConnections(connections)
                .build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(expectedMessage);
        }
        
        private static Stream<Arguments> connectionValidationArguments() {
            return Stream.of(
                Arguments.of(0, "Max connections must be greater than zero if provided"),
                Arguments.of(-1, "Max connections must be greater than zero if provided"),
                Arguments.of(-100, "Max connections must be greater than zero if provided")
            );
        }
        
        @ParameterizedTest(name = "URI validation - value: {0}, expectedMessage: {1}")
        @MethodSource("uriValidationArguments")
        void shouldValidateEndpointURIs(URI uri, String expectedMessage) {
            assertThatThrownBy(() -> NotificationClientConfig.builder()
                .region(REGION)
                .credentialsProvider(CREDS)
                .endpointOverride(uri)
                .build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(expectedMessage);
        }
        
        private static Stream<Arguments> uriValidationArguments() {
            return Stream.of(
                Arguments.of(URI.create("relative/path"), "Endpoint override must be an absolute URI if provided"),
                Arguments.of(URI.create("/another/relative"), "Endpoint override must be an absolute URI if provided")
            );
        }
    }
    
    @Nested
    @DisplayName("Builder Configuration Tests")
    class BuilderConfigurationTests {
        
        @ParameterizedTest(name = "Timeout Configuration - execution: {0}, request: {1}")
        @MethodSource("timeoutConfigurationArguments")
        void shouldConfigureTimeouts(Duration executionTimeout, Duration requestTimeout) {
            NotificationClientConfig config = NotificationClientConfig.builder()
                .region(REGION)
                .credentialsProvider(CREDS)
                .clientExecutionTimeout(executionTimeout)
                .requestTimeout(requestTimeout)
                .build();
            
            assertThat(config)
                .satisfies(c -> {
                    assertThat(c.getClientExecutionTimeout()).isEqualTo(executionTimeout);
                    assertThat(c.getRequestTimeout()).isEqualTo(requestTimeout);
                });
        }
        
        private static Stream<Arguments> timeoutConfigurationArguments() {
            return Stream.of(
                Arguments.of(Duration.ofSeconds(5), Duration.ofSeconds(2)),
                Arguments.of(Duration.ofMinutes(1), Duration.ofSeconds(30)),
                Arguments.of(Duration.ofSeconds(10), Duration.ofSeconds(5))
            );
        }
        
        @ParameterizedTest(name = "Retry Configuration")
        @MethodSource("retryConfigurationArguments")
        void shouldConfigureRetryStrategy(RetryStrategy retryStrategy) {
            NotificationClientConfig config = NotificationClientConfig.builder()
                .region(REGION)
                .credentialsProvider(CREDS)
                .retryStrategy(retryStrategy)
                .build();
            
            assertThat(config.getRetryStrategy()).isEqualTo(retryStrategy);
        }
        
        private static Stream<Arguments> retryConfigurationArguments() {
            return Stream.of(
                Arguments.of(StandardRetryStrategy.builder()
                    .maxAttempts(3)
                    .build()),
                Arguments.of(StandardRetryStrategy.builder()
                    .maxAttempts(5)
                    .build()),
                Arguments.of(StandardRetryStrategy.builder()
                    .maxAttempts(1) // equivalent to no retries
                    .build())
            );
        }
        
        @ParameterizedTest(name = "Full config: execTimeout={0}, maxConn={1}, endpoint={2}, auditLog={3}, " +
            "reqTimeout={4}, retry={5}, threadPool={6}")
        @DisplayName("Should build with all attributes")
        @MethodSource("fullConfigArguments")
        void shouldBuildWithAllAttributes(
            Duration clientExecutionTimeout,
            Integer maxConnections,
            URI endpointOverride,
            Duration requestTimeout,
            RetryStrategy retryStrategy,
            Integer threadPoolSize
        ) {
            NotificationClientConfig config = NotificationClientConfig.builder()
                .region(REGION)
                .credentialsProvider(CREDS)
                .clientExecutionTimeout(clientExecutionTimeout)
                .maxConnections(maxConnections)
                .endpointOverride(endpointOverride)
                .requestTimeout(requestTimeout)
                .retryStrategy(retryStrategy)
                .threadPoolSize(threadPoolSize)
                .build();
            
            assertThat(config.getClientExecutionTimeout()).isEqualTo(clientExecutionTimeout);
            assertThat(config.getMaxConnections()).isEqualTo(maxConnections);
            assertThat(config.getEndpointOverride()).isEqualTo(endpointOverride);
            assertThat(config.getRequestTimeout()).isEqualTo(requestTimeout);
            assertThat(config.getRetryStrategy()).isEqualTo(retryStrategy);
            assertThat(config.getThreadPoolSize()).isEqualTo(threadPoolSize);
        }
        
        private static Stream<Arguments> fullConfigArguments() {
            return Stream.of(
                Arguments.of(Duration.ofSeconds(5), 10, URI.create("https://sns.us-east-1.amazonaws.com"), 
                    Duration.ofSeconds(2), StandardRetryStrategy.builder().maxAttempts(3).build(), 20),
                
                Arguments.of(Duration.ofSeconds(10), 50, URI.create("https://sns.us-west-2.amazonaws.com"), 
                    Duration.ofSeconds(5), StandardRetryStrategy.builder().maxAttempts(5).build(), 10)
            );
        }
        
        @ParameterizedTest(name = "Minimal config: region={0}, creds={1}")
        @MethodSource("minimalConfigArguments")
        void shouldBuildWithMinimalConfiguration(AwsRegionWrapper region, AwsCredentialsProviderWrapper creds) {
            NotificationClientConfig config = NotificationClientConfig.builder()
                .region(region)
                .credentialsProvider(creds)
                .build();
            
            assertThat(config.getRegion()).isEqualTo(region);
            assertThat(config.getCredentialsProvider()).isEqualTo(creds);
            assertThat(config.getHttpClient()).isNotNull();
            assertThat(config.getClientExecutionTimeout()).isNotNull();
            assertThat(config.getMaxConnections()).isNull();
            assertThat(config.getEndpointOverride()).isNull();
        }
        
        private static Stream<Arguments> minimalConfigArguments() {
            return Stream.of(
                Arguments.of(REGION, CREDS)
            );
        }
    }
    
    @ParameterizedTest(name = "Invalid maxConnections: {0}")
    @MethodSource("invalidConnections")
    void shouldValidateMaxConnections(Integer maxConnections) {
        assertThatThrownBy(() -> NotificationClientConfig.builder()
            .region(REGION)
            .credentialsProvider(CREDS)
            .maxConnections(maxConnections)
            .build())
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Max connections must be greater than zero if provided");
    }
    
    private static Stream<Arguments> invalidConnections() {
        return Stream.of(
            Arguments.of(0),
            Arguments.of(-1),
            Arguments.of(-100)
        );
    }
    
    @ParameterizedTest(name = "Invalid endpointOverride: {0}")
    @MethodSource("invalidUris")
    void shouldValidateEndpointOverride(URI uri) {
        assertThatThrownBy(() -> NotificationClientConfig.builder()
            .region(REGION)
            .credentialsProvider(CREDS)
            .endpointOverride(uri)
            .build())
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Endpoint override must be an absolute URI if provided");
    }
    
    private static Stream<Arguments> invalidUris() {
        return Stream.of(
            Arguments.of(URI.create("relative/path")),
            Arguments.of(URI.create("/another/relative"))
        );
    }
    
    @ParameterizedTest(name = "Invalid apiCallTimeout: {0}")
    @MethodSource("invalidDurations")
    void shouldValidateApiCallTimeout(Duration timeout) {
        assertThatThrownBy(() -> NotificationClientConfig.builder()
            .region(REGION)
            .credentialsProvider(CREDS)
            .apiCallTimeout(timeout)
            .build())
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("API call timeout must be a positive duration");
    }
    
    @ParameterizedTest(name = "Invalid apiCallAttemptTimeout: {0}")
    @MethodSource("invalidDurations")
    void shouldValidateApiCallAttemptTimeout(Duration timeout) {
        assertThatThrownBy(() -> NotificationClientConfig.builder()
            .region(REGION)
            .credentialsProvider(CREDS)
            .apiCallAttemptTimeout(timeout)
            .build())
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("API call attempt timeout must be a positive duration");
    }
    
    private static Stream<Arguments> invalidDurations() {
        return Stream.of(
            Arguments.of(Duration.ZERO),
            Arguments.of(Duration.ofSeconds(-1)),
            Arguments.of(Duration.ofNanos(-1))
        );
    }
}