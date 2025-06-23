package com.inttra.mercury.cloudsdk.email.config;

import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.services.sesv2.model.MessageTag;

import com.inttra.mercury.cloudsdk.aws.config.AwsRegionWrapper;
import com.inttra.mercury.cloudsdk.aws.config.AwsCredentialsProviderWrapper;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.net.URI;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.DisplayName;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AwsSesEmailConfigTest {
    
    // Add at the top of the class
    private static final AwsRegionWrapper VALID_REGION = new AwsRegionWrapper(Region.of("us-east-1"));
    private static final AwsCredentialsProviderWrapper VALID_CREDENTIALS =
        new AwsCredentialsProviderWrapper(StaticCredentialsProvider.create(AwsBasicCredentials.create("key", "secret")));
    
    @Test
    void shouldBuildWithDefaultValues() {
        AwsSesEmailConfig config = AwsSesEmailConfig.builder()
            .region(VALID_REGION)
            .credentialsProvider(VALID_CREDENTIALS)
            .build();
        
        assertThat(config.getRegion()).isEqualTo(VALID_REGION);
        assertThat(config.getClientExecutionTimeout()).isEqualTo(Duration.ofSeconds(10));
    }
    
    @Test
    void shouldBuildWithCustomTimeout() {
        Duration customTimeout = Duration.ofSeconds(20);
        AwsSesEmailConfig config = AwsSesEmailConfig.builder()
            .region(new AwsRegionWrapper(Region.of("us-east-1")))
            .credentialsProvider(new AwsCredentialsProviderWrapper(
                StaticCredentialsProvider.create(AwsBasicCredentials.create("key", "secret"))))
            .clientExecutionTimeout(customTimeout)
            .build();
        
        assertThat(config.getClientExecutionTimeout()).isEqualTo(customTimeout);
    }
    
    @Test
    void shouldThrowExceptionForInvalidTimeout() {
        assertThatThrownBy(() -> AwsSesEmailConfig.builder()
            .region(new AwsRegionWrapper(Region.of("us-east-1")))
            .credentialsProvider(new AwsCredentialsProviderWrapper(
                StaticCredentialsProvider.create(AwsBasicCredentials.create("key", "secret"))))
            .clientExecutionTimeout(Duration.ZERO)
            .build())
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(AwsSesEmailConfig.CLIENT_EXECUTION_TIMEOUT_MUST_BE_A_POSITIVE_DURATION);
        
        assertThatThrownBy(() -> AwsSesEmailConfig.builder()
            .region(new AwsRegionWrapper(Region.of("us-east-1")))
            .credentialsProvider(new AwsCredentialsProviderWrapper(
                StaticCredentialsProvider.create(AwsBasicCredentials.create("key", "secret"))))
            .clientExecutionTimeout(Duration.ofSeconds(-5))
            .build())
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(AwsSesEmailConfig.CLIENT_EXECUTION_TIMEOUT_MUST_BE_A_POSITIVE_DURATION);
    }
    
    @Test
    void shouldThrowExceptionForMissingRegion() {
        assertThatThrownBy(() -> AwsSesEmailConfig.builder()
            .credentialsProvider(new AwsCredentialsProviderWrapper(
                StaticCredentialsProvider.create(AwsBasicCredentials.create("key", "secret"))
            ))
            .build())
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Region must not be null");
    }
    
    @ParameterizedTest
    @ValueSource(strings = {""})
    void shouldThrowForEmptyConfigurationSetName(String name) {
        assertThatThrownBy(() -> AwsSesEmailConfig.builder()
            .region(VALID_REGION)
            .credentialsProvider(VALID_CREDENTIALS)
            .configurationSetName(name)
            .build())
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Configuration set name must not be empty if provided.");
    }
    
    @ParameterizedTest
    @ValueSource(doubles = {0.0, -1.0})
    void shouldThrowForInvalidSendingRateLimit(double rate) {
        assertThatThrownBy(() -> AwsSesEmailConfig.builder()
            .region(VALID_REGION)
            .credentialsProvider(VALID_CREDENTIALS)
            .sendingRateLimit(rate)
            .build())
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Sending rate limit must be greater than zero if provided.");
    }
    
    @ParameterizedTest
    @ValueSource(ints = {0, -5})
    void shouldThrowForInvalidMaxConnections(int max) {
        assertThatThrownBy(() -> AwsSesEmailConfig.builder()
            .region(VALID_REGION)
            .credentialsProvider(VALID_CREDENTIALS)
            .maxConnections(max)
            .build())
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Max connections must be greater than zero if provided.");
    }
    
    @ParameterizedTest
    @ValueSource(strings = {"relative/uri"})
    void shouldThrowForInvalidEndpointOverride(String uri) {
        assertThatThrownBy(() -> AwsSesEmailConfig.builder()
            .region(VALID_REGION)
            .credentialsProvider(VALID_CREDENTIALS)
            .endpointOverride(URI.create(uri))
            .build())
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Endpoint override must be an absolute URI if provided.");
    }
    
    @Test
    @DisplayName("shouldBuildWithAllParameters")
    void shouldBuildWithAllParameters() {
        Duration timeout = Duration.ofSeconds(30);
        String configSet = "ConfigSet";
        List<MessageTag> tags = List.of(MessageTag.builder().name("tag").value("val").build());
        String feedback = "feedback@example.com";
        Double rateLimit = 42.0;
        Integer maxConn = 10;
        URI endpoint = URI.create("https://example.com");
        Duration reqTimeout = Duration.ofSeconds(5);
        List<String> suppression = List.of("a@example.com", "b@example.com");
        boolean tls = true;
        boolean audit = true;
        
        AwsSesEmailConfig config = AwsSesEmailConfig.builder()
            .region(VALID_REGION)
            .credentialsProvider(VALID_CREDENTIALS)
            .clientExecutionTimeout(timeout)
            .configurationSetName(configSet)
            .defaultTags(tags)
            .feedbackForwardingEmailAddress(feedback)
            .sendingRateLimit(rateLimit)
            .maxConnections(maxConn)
            .endpointOverride(endpoint)
            .requestTimeout(reqTimeout)
            .suppressionListOverride(suppression)
            .enableTls(tls)
            .auditLoggingEnabled(audit)
            .build();
        
        assertThat(config.getClientExecutionTimeout()).isEqualTo(timeout);
        assertThat(config.getConfigurationSetName()).isEqualTo(configSet);
        assertThat(config.getDefaultTags()).isEqualTo(tags);
        assertThat(config.getFeedbackForwardingEmailAddress()).isEqualTo(feedback);
        assertThat(config.getSendingRateLimit()).isEqualTo(rateLimit);
        assertThat(config.getMaxConnections()).isEqualTo(maxConn);
        assertThat(config.getEndpointOverride()).isEqualTo(endpoint);
        assertThat(config.getRequestTimeout()).isEqualTo(reqTimeout);
        assertThat(config.getSuppressionListOverride()).isEqualTo(suppression);
        assertThat(config.isEnableTls()).isEqualTo(tls);
        assertThat(config.isAuditLoggingEnabled()).isEqualTo(audit);
    }
}