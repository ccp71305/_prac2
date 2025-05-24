package com.inttra.mercury.cloudsdk.paramstore.config;

import com.inttra.mercury.cloudsdk.aws.config.AwsCredentialsProviderWrapper;
import com.inttra.mercury.cloudsdk.aws.config.AwsRegionWrapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;

import java.net.URI;
import java.time.Duration;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.*;

class AwsCloudParameterStoreConfigTest {
    
    private static final AwsCredentialsProviderWrapper VALID_CREDENTIALS =
        new AwsCredentialsProviderWrapper(StaticCredentialsProvider.create(AwsBasicCredentials.create("key", "secret")));
    private static final AwsRegionWrapper VALID_REGION = new AwsRegionWrapper(Region.US_EAST_1);
    private static final URI VALID_ENDPOINT = URI.create("https://ssm.us-east-1.amazonaws.com");
    private static final Duration VALID_TIMEOUT = Duration.ofSeconds(10);
    
    @Test
    @DisplayName("Should build config with all valid parameters")
    void build_withValidParameters_shouldSucceed() {
        AwsParameterStoreConfig config = AwsParameterStoreConfig.builder()
            .region(VALID_REGION)
            .credentialsProvider(VALID_CREDENTIALS)
            .endpointOverride(VALID_ENDPOINT)
            .clientExecutionTimeout(VALID_TIMEOUT)
            .build();
        
        assertThat(config.getRegion()).isEqualTo(VALID_REGION);
        assertThat(config.getCredentialsProvider()).isEqualTo(VALID_CREDENTIALS);
        assertThat(config.getEndpointOverride()).isEqualTo(VALID_ENDPOINT);
        assertThat(config.getClientExecutionTimeout()).isEqualTo(VALID_TIMEOUT);
    }
    
    @ParameterizedTest
    @NullSource
    @DisplayName("Should fail if region is null")
    void build_withNullRegion_shouldFail(AwsRegionWrapper region) {
        assertThatThrownBy(() -> AwsParameterStoreConfig.builder()
            .region(region)
            .credentialsProvider(VALID_CREDENTIALS)
            .clientExecutionTimeout(VALID_TIMEOUT)
            .build())
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Region");
    }
    
    @ParameterizedTest
    @NullSource
    @DisplayName("Should fail if credentialsProvider is null")
    void build_withNullCredentialsProvider_shouldFail(AwsCredentialsProviderWrapper credentials) {
        assertThatThrownBy(() -> AwsParameterStoreConfig.builder()
            .region(VALID_REGION)
            .credentialsProvider(credentials)
            .clientExecutionTimeout(VALID_TIMEOUT)
            .build())
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("CredentialsProvider");
    }
    
    @Test
    @DisplayName("Should use default clientExecutionTimeout when not set")
    void build_withoutTimeout_shouldUseDefault() {
        AwsParameterStoreConfig config = AwsParameterStoreConfig.builder()
            .region(VALID_REGION)
            .credentialsProvider(VALID_CREDENTIALS)
            .build();
        
        assertThat(config.getClientExecutionTimeout()).isEqualTo(Duration.ofSeconds(10));
    }
    
    @Test
    @DisplayName("Should use provided clientExecutionTimeout when set")
    void build_withCustomTimeout_shouldUseProvided() {
        Duration customTimeout = Duration.ofSeconds(30);
        AwsParameterStoreConfig config = AwsParameterStoreConfig.builder()
            .region(VALID_REGION)
            .credentialsProvider(VALID_CREDENTIALS)
            .clientExecutionTimeout(customTimeout)
            .build();
        
        assertThat(config.getClientExecutionTimeout()).isEqualTo(customTimeout);
    }
    
    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    @DisplayName("Should fail if clientExecutionTimeout is zero or negative")
    void build_withInvalidTimeout_shouldFail(long seconds) {
        assertThatThrownBy(() -> AwsParameterStoreConfig.builder()
            .region(VALID_REGION)
            .credentialsProvider(VALID_CREDENTIALS)
            .clientExecutionTimeout(Duration.ofSeconds(seconds))
            .build())
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Client execution timeout must be a positive duration");
    }
    
    
    @Test
    @DisplayName("Should use default values for optional fields")
    void build_withDefaults_shouldSetDefaults() {
        AwsParameterStoreConfig config = AwsParameterStoreConfig.builder()
            .region(VALID_REGION)
            .credentialsProvider(VALID_CREDENTIALS)
            .clientExecutionTimeout(VALID_TIMEOUT)
            .build();
        
        assertThat(config.getEndpointOverride()).isNull();
        assertThat(config.getHttpClient()).isNotNull();
        assertThat(config.getThreadPoolSize()).isGreaterThan(0);
        assertThat(config.getRetryStrategy()).isNotNull();
    }
    
    @Test
    @DisplayName("Should fail if threadPoolSize is negative")
    void build_withNegativeThreadPoolSize_shouldFail() {
        assertThatThrownBy(() -> AwsParameterStoreConfig.builder()
            .region(VALID_REGION)
            .credentialsProvider(VALID_CREDENTIALS)
            .clientExecutionTimeout(VALID_TIMEOUT)
            .threadPoolSize(-5)
            .build())
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Thread pool size");
    }
}