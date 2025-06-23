// File: src/test/java/com/inttra/mercury/cloudsdk/email/factory/EmailClientFactoryTest.java
package com.inttra.mercury.cloudsdk.email.factory;

import com.inttra.mercury.cloudsdk.aws.config.AwsCredentialsProviderWrapper;
import com.inttra.mercury.cloudsdk.aws.config.AwsRegionWrapper;
import com.inttra.mercury.cloudsdk.email.api.EmailService;
import com.inttra.mercury.cloudsdk.email.config.AwsSesEmailConfig;
import com.inttra.mercury.cloudsdk.email.impl.SesEmailServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;

import java.net.URI;
import java.time.Duration;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.*;

class EmailClientFactoryTest {
    
    static Stream<AwsSesEmailConfig> validConfigs() {
        return Stream.of(
            AwsSesEmailConfig.builder()
                .region(AwsRegionWrapper.of(Region.US_EAST_1.id()))
                .credentialsProvider(AwsCredentialsProviderWrapper.of(DefaultCredentialsProvider.create()))
                .clientExecutionTimeout(Duration.ofSeconds(10))
                .build(),
            AwsSesEmailConfig.builder()
                .region(AwsRegionWrapper.of(Region.EU_WEST_1.id()))
                .credentialsProvider(AwsCredentialsProviderWrapper.of(DefaultCredentialsProvider.create()))
                .endpointOverride(URI.create("https://email.eu-west-1.amazonaws.com"))
                .clientExecutionTimeout(Duration.ofSeconds(20))
                .build()
        );
    }
    
    @ParameterizedTest
    @MethodSource("validConfigs")
    @DisplayName("createSesClient returns SesEmailServiceImpl for valid configs")
    void createSesClient_withValidConfig_returnsEmailService(AwsSesEmailConfig config) {
        EmailService service = EmailClientFactory.createSesClient(config);
        assertThat(service).isNotNull().isInstanceOf(SesEmailServiceImpl.class);
    }
    
    @Test
    @DisplayName("createDefaultSesClient returns SesEmailServiceImpl")
    void createDefaultSesClient_returnsEmailService() {
        EmailService service = EmailClientFactory.createDefaultSesClient();
        assertThat(service).isNotNull().isInstanceOf(SesEmailServiceImpl.class);
    }
    
    static Stream<AwsSesEmailConfig> invalidConfigs() {
        // Explicitly return a stream with a single null element for the null config test case
        return Stream.of((AwsSesEmailConfig) null);
    }
    
    @ParameterizedTest
    @MethodSource("invalidConfigs")
    @DisplayName("createSesClient throws IllegalArgumentException for null config")
    void createSesClient_withNullConfig_throwsException(AwsSesEmailConfig config) {
        assertThatThrownBy(() -> EmailClientFactory.createSesClient(config))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("AwsSesConfig must not be null");
    }
}