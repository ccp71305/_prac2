package com.inttra.mercury.cloudsdk.notification.factory;

import com.inttra.mercury.cloudsdk.aws.config.AwsCredentialsProviderWrapper;
import com.inttra.mercury.cloudsdk.aws.config.AwsHttpClientWrapper;
import com.inttra.mercury.cloudsdk.aws.config.AwsRegionWrapper;
import com.inttra.mercury.cloudsdk.notification.api.NotificationService;
import com.inttra.mercury.cloudsdk.notification.config.NotificationClientConfig;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.DefaultRetryStrategy;

import java.net.URI;
import java.time.Duration;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NotificationClientFactoryTest {

    @Nested
    class CreateConfiguredClient {

        @Test
        void shouldCreateMinimalClient() {
            NotificationClientConfig config = NotificationClientConfig.builder()
                    .region(AwsRegionWrapper.of(Region.US_EAST_1.id()))
                    .credentialsProvider(AwsCredentialsProviderWrapper.of(DefaultCredentialsProvider.create()))
                    .build();

            NotificationService service = NotificationClientFactory.createConfiguredClient(config);

            assertThat(service).isNotNull();
        }

        @ParameterizedTest
        @MethodSource("validConfigs")
        void shouldCreateWithValidConfig(String scenario, NotificationClientConfig config) {
            NotificationService service = NotificationClientFactory.createConfiguredClient(config);
            assertThat(service).isNotNull();
        }

        private static Stream<Arguments> validConfigs() {
            return Stream.of(
                    Arguments.of("with endpoint override",
                            createBaseConfig()
                                    .endpointOverride(URI.create("https://sns.us-east-1.amazonaws.com"))
                                    .build()),

                    Arguments.of("with apache http client",
                            createBaseConfig()
                                    .httpClient(AwsHttpClientWrapper.ofSync(ApacheHttpClient.builder().build()))
                                    .build()),

                    Arguments.of("with timeouts",
                            createBaseConfig()
                                    .clientExecutionTimeout(Duration.ofSeconds(5))
                                    .requestTimeout(Duration.ofSeconds(2))
                                    .build()),

                    Arguments.of("with retry strategy",
                            createBaseConfig()
                                    .retryStrategy(DefaultRetryStrategy.standardStrategyBuilder().build())
                                    .build()),

                    Arguments.of("with all options",
                            createBaseConfig()
                                    .endpointOverride(URI.create("https://sns.us-east-1.amazonaws.com"))
                                    .httpClient(AwsHttpClientWrapper.ofSync(ApacheHttpClient.builder().build()))
                                    .clientExecutionTimeout(Duration.ofSeconds(5))
                                    .requestTimeout(Duration.ofSeconds(2))
                                    .retryStrategy(DefaultRetryStrategy.standardStrategyBuilder().build())
                                    .build()));
        }

        @ParameterizedTest
        @MethodSource("invalidConfigs")
        void shouldRejectInvalidConfig(String scenario,
                Supplier<NotificationClientConfig> configSupplier,
                Class<? extends Exception> exceptionClass,
                String errorMessage) {
            assertThatThrownBy(() -> NotificationClientFactory.createConfiguredClient(configSupplier.get()))
                    .isInstanceOf(exceptionClass)
                    .hasMessageContaining(errorMessage);
        }

        private static Stream<Arguments> invalidConfigs() {
            return Stream.of(
                    Arguments.of("null config",
                            (Supplier<NotificationClientConfig>) () -> null,
                            IllegalArgumentException.class,
                            "NotificationClientConfig must not be null"),

                    Arguments.of("null region",
                            (Supplier<NotificationClientConfig>) () -> NotificationClientConfig.builder()
                                    .credentialsProvider(
                                            AwsCredentialsProviderWrapper.of(DefaultCredentialsProvider.create()))
                                    .build(),
                            IllegalArgumentException.class,
                            "Region must not be null"),

                    Arguments.of("null credentials",
                            (Supplier<NotificationClientConfig>) () -> NotificationClientConfig.builder()
                                    .region(AwsRegionWrapper.of(String.valueOf(Region.US_EAST_1)))
                                    .build(),
                            IllegalArgumentException.class,
                            "CredentialsProvider must not be null"),

                    Arguments.of("invalid endpoint",
                            (Supplier<NotificationClientConfig>) () -> createBaseConfig()
                                    .endpointOverride(URI.create("relative/path"))
                                    .build(),
                            IllegalArgumentException.class,
                            "Endpoint override must be an absolute URI"),

                    Arguments.of("negative client timeout",
                            (Supplier<NotificationClientConfig>) () -> createBaseConfig()
                                    .clientExecutionTimeout(Duration.ofSeconds(-1))
                                    .build(),
                            IllegalArgumentException.class,
                            "Client execution timeout must be a positive duration"),

                    Arguments.of("zero request timeout",
                            (Supplier<NotificationClientConfig>) () -> createBaseConfig()
                                    .requestTimeout(Duration.ZERO)
                                    .build(),
                            IllegalArgumentException.class,
                            "Request timeout must be a positive duration"));
        }
    }

    @Nested
    class CreateDefaultClient {
        @Test
        void shouldCreateDefaultClient() {
            String topicArn = "arn:aws:sns:us-east-1:123456789012:MyTopic";
            NotificationService service = NotificationClientFactory.createDefaultClient(topicArn);
            assertThat(service).isNotNull();
        }

        @Test
        void shouldThrowExceptionForNullTopicArn() {
            assertThatThrownBy(() -> NotificationClientFactory.createDefaultClient(null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Topic ARN must not be null");
        }

        @ParameterizedTest
        @ValueSource(strings = { "", " " })
        void shouldThrowExceptionForEmptyTopicArn(String emptyArn) {
            assertThatThrownBy(() -> NotificationClientFactory.createDefaultClient(emptyArn))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Topic ARN must not be empty");
        }
    }

    @Test
    void shouldUseDefaultConstants() {
        assertThat(NotificationClientFactory.DEFAULT_REGION).isEqualTo(Region.US_EAST_1);
        assertThat(NotificationClientFactory.DEFAULT_MAX_CONNECTIONS).isEqualTo(50);
        assertThat(NotificationClientFactory.DEFAULT_CONNECTION_TIMEOUT_MILLIS).isEqualTo(5000);
        assertThat(NotificationClientFactory.DEFAULT_SOCKET_TIMEOUT_SECONDS).isEqualTo(30);
        assertThat(NotificationClientFactory.DEFAULT_CONNECTION_ACQUISITION_TIMEOUT_MILLIS).isEqualTo(10000);
    }

    @Nested
    class HttpClientConfiguration {

        @Test
        void shouldConfigureCustomHttpClientWithMaxConnections() {
            NotificationClientConfig config = createBaseConfig()
                    .httpClient(AwsHttpClientWrapper.ofSync(
                            ApacheHttpClient.builder()
                                    .maxConnections(100)
                                    .build()))
                    .build();

            NotificationService service = NotificationClientFactory.createConfiguredClient(config);
            assertThat(service).isNotNull();
        }

        @Test
        void shouldConfigureCustomHttpClientWithTimeouts() {
            NotificationClientConfig config = createBaseConfig()
                    .httpClient(AwsHttpClientWrapper.ofSync(
                            ApacheHttpClient.builder()
                                    .connectionTimeout(Duration.ofSeconds(10))
                                    .socketTimeout(Duration.ofSeconds(20))
                                    .connectionAcquisitionTimeout(Duration.ofSeconds(15))
                                    .build()))
                    .build();

            NotificationService service = NotificationClientFactory.createConfiguredClient(config);
            assertThat(service).isNotNull();
        

        @Test
        void shouldUseDefaultHttpClientWhenNotProvided() {
            NotificationClientConfig config = createBaseConfig()
                    .httpClient(null)
                    .build();

            NotificationService service = NotificationClientFactory.createConfiguredClient(config);

            assertThat(service).isNotNull();
        }
    }

    private static NotificationClientConfig.Builder createBaseConfig() {
        return NotificationClientConfig.builder()
                .region(AwsRegionWrapper.of(Region.US_EAST_1.id()))
                .credentialsProvider(AwsCredentialsProviderWrapper.of(DefaultCredentialsProvider.create()));
    }

}