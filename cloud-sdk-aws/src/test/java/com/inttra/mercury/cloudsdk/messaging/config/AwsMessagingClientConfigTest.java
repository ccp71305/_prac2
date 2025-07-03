package com.inttra.mercury.cloudsdk.messaging.config;

import com.inttra.mercury.cloudsdk.aws.config.AwsCredentialsProviderWrapper;
import com.inttra.mercury.cloudsdk.aws.config.AwsRegionWrapper;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import software.amazon.awssdk.auth.credentials.AnonymousCredentialsProvider;

import java.net.URI;
import java.time.Duration;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AwsMessagingClientConfigTest {
    
    private static final String VALID_QUEUE_URL = "https://sqs.us-east-1.amazonaws.com/123456789012/my-queue";
    private static final int VALID_MAX_MESSAGES = 10;
    private static final int VALID_WAIT_TIME = 10;
    private static final int VALID_VISIBILITY_TIMEOUT = 30;
    private static final int VALID_MAX_CONNECTIONS = 20;
    private static final Duration VALID_TIMEOUT = Duration.ofSeconds(15);
    private static final URI VALID_ENDPOINT = URI.create("https://sqs.us-east-1.amazonaws.com");
    
    private static final AwsRegionWrapper REGION = AwsRegionWrapper.of("us-east-1");
    
    private static final AwsCredentialsProviderWrapper CREDS =
        AwsCredentialsProviderWrapper.of(AnonymousCredentialsProvider.create());
    
    @Nested
    class BuilderValidationTests {
        
        @ParameterizedTest
        @MethodSource("com.inttra.mercury.cloudsdk.messaging.config.AwsMessagingClientConfigTest#invalidQueueUrls")
        void shouldThrowForInvalidQueueUrl(String queueUrl) {
            // Arrange
            AwsMessagingClientConfig.Builder builder = AwsMessagingClientConfig.builder()
                .region(REGION)
                .credentialsProvider(CREDS)
                .queueUrl(queueUrl)
                .maxMessages(VALID_MAX_MESSAGES)
                .waitTimeSeconds(VALID_WAIT_TIME)
                .visibilityTimeout(VALID_VISIBILITY_TIMEOUT)
                .maxConnections(VALID_MAX_CONNECTIONS);
            
            // Act & Assert
            assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Queue URL must not be null or empty.");
        }
        
        @ParameterizedTest
        @MethodSource("com.inttra.mercury.cloudsdk.messaging.config.AwsMessagingClientConfigTest#invalidMaxMessages")
        void shouldThrowForInvalidMaxMessages(int maxMessages) {
            // Arrange
            AwsMessagingClientConfig.Builder builder = AwsMessagingClientConfig.builder()
                .region(REGION)
                .credentialsProvider(CREDS)
                .queueUrl(VALID_QUEUE_URL)
                .maxMessages(maxMessages)
                .waitTimeSeconds(VALID_WAIT_TIME)
                .visibilityTimeout(VALID_VISIBILITY_TIMEOUT)
                .maxConnections(VALID_MAX_CONNECTIONS);
            
            // Act & Assert
            assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Max messages must be between 1 and 10.");
        }
        
        @ParameterizedTest
        @MethodSource("com.inttra.mercury.cloudsdk.messaging.config.AwsMessagingClientConfigTest#invalidWaitTimes")
        void shouldThrowForInvalidWaitTimeSeconds(int waitTime) {
            // Arrange
            AwsMessagingClientConfig.Builder builder = AwsMessagingClientConfig.builder()
                .region(REGION)
                .credentialsProvider(CREDS)
                .queueUrl(VALID_QUEUE_URL)
                .maxMessages(VALID_MAX_MESSAGES)
                .waitTimeSeconds(waitTime)
                .visibilityTimeout(VALID_VISIBILITY_TIMEOUT)
                .maxConnections(VALID_MAX_CONNECTIONS);
            
            // Act & Assert
            assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Wait time seconds must be between 0 and 20.");
        }
        
        @Test
        void shouldThrowForNegativeVisibilityTimeout() {
            // Arrange
            AwsMessagingClientConfig.Builder builder = AwsMessagingClientConfig.builder()
                .region(REGION)
                .credentialsProvider(CREDS)
                .queueUrl(VALID_QUEUE_URL)
                .maxMessages(VALID_MAX_MESSAGES)
                .waitTimeSeconds(VALID_WAIT_TIME)
                .visibilityTimeout(-5)
                .maxConnections(VALID_MAX_CONNECTIONS);
            
            // Act & Assert
            assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Visibility timeout must be non-negative.");
        }
        
        @Test
        void shouldThrowForZeroOrNegativeMaxConnections() {
            // Arrange
            AwsMessagingClientConfig.Builder builder = AwsMessagingClientConfig.builder()
                .region(REGION)
                .credentialsProvider(CREDS)
                .queueUrl(VALID_QUEUE_URL)
                .maxMessages(VALID_MAX_MESSAGES)
                .waitTimeSeconds(VALID_WAIT_TIME)
                .visibilityTimeout(VALID_VISIBILITY_TIMEOUT)
                .maxConnections(0);
            
            // Act & Assert
            assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Max connections must be greater than zero");
        }
        
        @Test
        void shouldThrowForNonAbsoluteEndpointOverride() {
            // Arrange
            AwsMessagingClientConfig.Builder builder = AwsMessagingClientConfig.builder()
                .region(REGION)
                .credentialsProvider(CREDS)
                .queueUrl(VALID_QUEUE_URL)
                .maxMessages(VALID_MAX_MESSAGES)
                .waitTimeSeconds(VALID_WAIT_TIME)
                .visibilityTimeout(VALID_VISIBILITY_TIMEOUT)
                .maxConnections(VALID_MAX_CONNECTIONS)
                .endpointOverride(URI.create("/relative/uri"));
            
            // Act & Assert
            assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Endpoint override must be an absolute URI");
        }
        
        @ParameterizedTest
        @MethodSource("com.inttra.mercury.cloudsdk.messaging.config.AwsMessagingClientConfigTest#invalidDurations")
        void shouldThrowForInvalidDurations(Duration duration, String expectedMessage) {
            // Arrange
            AwsMessagingClientConfig.Builder builder = AwsMessagingClientConfig.builder()
                .region(REGION)
                .credentialsProvider(CREDS)
                .queueUrl(VALID_QUEUE_URL)
                .maxMessages(VALID_MAX_MESSAGES)
                .waitTimeSeconds(VALID_WAIT_TIME)
                .visibilityTimeout(VALID_VISIBILITY_TIMEOUT)
                .maxConnections(VALID_MAX_CONNECTIONS)
                .clientExecutionTimeout(duration);
            
            // Act & Assert
            assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(expectedMessage);
        }
    }
    
    static Stream<String> invalidQueueUrls() {
        return Stream.of(null, "");
    }
    
    static Stream<Arguments> invalidDurations() {
        return Stream.of(
            Arguments.of(Duration.ZERO, "Client execution timeout must be a positive duration."),
            Arguments.of(Duration.ofSeconds(-1), "Client execution timeout must be a positive duration.")
        );
    }
    
    static Stream<Integer> invalidWaitTimes() {
        return Stream.of(-1, 21, 100);
    }
    
    static Stream<Integer> invalidMaxMessages() {
        return Stream.of(0, -1, 11, 100);
    }
    
    @Nested
    class BuilderSuccessTests {
        @Test
        void shouldBuildWithValidConfig() {
            // Arrange
            AwsMessagingClientConfig config = AwsMessagingClientConfig.builder()
                .region(REGION)
                .credentialsProvider(CREDS)
                .queueUrl(VALID_QUEUE_URL)
                .maxMessages(VALID_MAX_MESSAGES)
                .waitTimeSeconds(VALID_WAIT_TIME)
                .visibilityTimeout(VALID_VISIBILITY_TIMEOUT)
                .clientExecutionTimeout(VALID_TIMEOUT)
                .maxConnections(VALID_MAX_CONNECTIONS)
                .endpointOverride(VALID_ENDPOINT)
                .requestTimeout(VALID_TIMEOUT)
                .apiCallTimeout(VALID_TIMEOUT)
                .apiCallAttemptTimeout(VALID_TIMEOUT)
                .build();
            
            // Assert
            assertThat(config.getQueueUrl()).isEqualTo(VALID_QUEUE_URL);
            assertThat(config.getMaxMessages()).isEqualTo(VALID_MAX_MESSAGES);
            assertThat(config.getWaitTimeSeconds()).isEqualTo(VALID_WAIT_TIME);
            assertThat(config.getVisibilityTimeout()).isEqualTo(VALID_VISIBILITY_TIMEOUT);
            assertThat(config.getClientExecutionTimeout()).isEqualTo(VALID_TIMEOUT);
            assertThat(config.getMaxConnections()).isEqualTo(VALID_MAX_CONNECTIONS);
            assertThat(config.getEndpointOverride()).isEqualTo(VALID_ENDPOINT);
            assertThat(config.getRequestTimeout()).isEqualTo(VALID_TIMEOUT);
            assertThat(config.getApiCallTimeout()).isEqualTo(VALID_TIMEOUT);
        }
    }
}