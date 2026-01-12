package com.inttra.mercury.cloudsdk.database.config;

import com.inttra.mercury.cloudsdk.aws.config.AwsCredentialsProviderWrapper;
import com.inttra.mercury.cloudsdk.aws.config.AwsRegionWrapper;
import com.inttra.mercury.cloudsdk.database.model.BillingMode;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.core.retry.RetryMode;

import java.net.URI;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DynamoDbClientConfigTest {
    
    public static final String US_EAST_1 = "us-east-1";
    private static final AwsRegionWrapper REGION = AwsRegionWrapper.of(US_EAST_1);    
    private static final AwsCredentialsProviderWrapper CREDS =
        AwsCredentialsProviderWrapper.of(DefaultCredentialsProvider.create());
    
    @Nested
    class BuilderValidationTests {
        
        @Test
        void shouldBuildWithMinimalValidConfig() {
            // Arrange & Act
            DynamoDbClientConfig config = getBuilderWithRegionAndCredentials().build();
            
            // Assert
            assertThat(config).isNotNull();
            assertThat(config.getClientExecutionTimeout()).isEqualTo(Duration.ofSeconds(30));
            assertThat(config.getMaxConnections()).isEqualTo(100);
        }
        
        @Test
        void shouldBuildWithAllPropertiesSet() {
            // Arrange
            Duration timeout = Duration.ofSeconds(10);
            URI endpoint = URI.create("https://dynamodb.us-east-1.amazonaws.com");
            SecondaryIndexConfig index = SecondaryIndexConfig.builder().indexName("GSI1").keyAttributes(List.of("pk")).build();
            TableEncryptionConfig encryption = TableEncryptionConfig.builder()
                .encryptionType(TableEncryptionConfig.EncryptionType.AWS_MANAGED)
                .build();
            
            // Act
            DynamoDbClientConfig config = getBuilderWithRegionAndCredentials()
                .clientExecutionTimeout(Duration.ofSeconds(60))
                .maxConnections(200)
                .endpointOverride(endpoint)
                .requestTimeout(timeout)
                .apiCallTimeout(timeout)
                .apiCallAttemptTimeout(timeout)
                .consistentRead(true)
                .tablePrefix("inttra2_prod_")
                .endpointDiscoveryEnabled(true)
                .billingMode(BillingMode.PROVISIONED)
                .cacheTtl(Duration.ofMinutes(5))
                .maxCacheSize(1000L)
                .enableRequestMetrics(true)
                .enableXRayTracing(true)
                .secondaryIndexes(Collections.singletonList(index))
                .tableEncryptionConfig(encryption)
                .readCapacityUnits(10L)
                .writeCapacityUnits(5L)
                .retryMode(RetryMode.ADAPTIVE) // TODO fix deprecated 
                .build();
            
            // Assert
            assertThat(config).isNotNull()
                .extracting("region", "credentialsProvider")
                .containsExactly(REGION, CREDS);
            assertThat(config.getClientExecutionTimeout()).isEqualTo(Duration.ofSeconds(60));
            assertThat(config.getMaxConnections()).isEqualTo(200);
            assertThat(config.getEndpointOverride()).isEqualTo(endpoint);
            assertThat(config.getRequestTimeout()).isEqualTo(timeout);
            assertThat(config.getApiCallTimeout()).isEqualTo(timeout);
            assertThat(config.getApiCallAttemptTimeout()).isEqualTo(timeout);
            assertThat(config.getConsistentRead()).isTrue();
            assertThat(config.getTablePrefix()).isEqualTo("inttra2_prod_");
            assertThat(config.getEndpointDiscoveryEnabled()).isTrue();
            assertThat(config.getBillingMode()).isEqualTo(BillingMode.PROVISIONED);
            assertThat(config.getCacheTtl()).isEqualTo(Duration.ofMinutes(5));
            assertThat(config.getMaxCacheSize()).isEqualTo(1000L);
            assertThat(config.getEnableRequestMetrics()).isTrue();
            assertThat(config.getEnableXRayTracing()).isTrue();
            assertThat(config.getSecondaryIndexes()).containsExactly(index);
            assertThat(config.getTableEncryptionConfig()).isEqualTo(encryption);
            assertThat(config.getReadCapacityUnits()).isEqualTo(10L);
            assertThat(config.getWriteCapacityUnits()).isEqualTo(5L);
            assertThat(config.getRetryMode()).isEqualTo(RetryMode.ADAPTIVE); // TODO fix deprecated
        }
        
        @ParameterizedTest
        @MethodSource("invalidTablePrefixes")
        void shouldThrowIfTablePrefixIsInvalid(String prefix, boolean shouldThrow, String expectedMsg) {
            DynamoDbClientConfig.Builder builder = getBuilderWithRegionAndCredentials().tablePrefix(prefix);
            
            if (shouldThrow) {
                assertThatThrownBy(builder::build)
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining(expectedMsg);
            } else {
                assertThatCode(builder::build).doesNotThrowAnyException();
            }
        }
        
        private static Stream<Arguments> invalidTablePrefixes() {
            return Stream.of(
                Arguments.of("_dev_", true, "Table prefix must be one of"),  // Invalid prefix
                Arguments.of("", true, "Table prefix cannot be empty if provided."),       // Empty string
                Arguments.of("   ", true, "Table prefix must be one of"),    // Whitespace
                Arguments.of("inttra2_prod_", false, ""),  // valid
                Arguments.of("inttra2_qa_", false, ""),    // valid
                Arguments.of("inttra_int_", false, ""),   // valid
                Arguments.of("inttra2_cvt_", false, ""),   // valid
                Arguments.of("inttra2_test_", false, ""), // valid
                Arguments.of("inttra2_test_registration_", false, ""), // valid
                Arguments.of("inttra2_pr_network_service_", false, ""), // valid
                Arguments.of("inttra2_pr_", false, ""), // valid
                Arguments.of("inttra2_pr_network_service_subscriptions", false, ""), // valid
                Arguments.of("inttra2_pr", true, "Table prefix must be one of") // valid
            );
        }
        
        
        
        
        @ParameterizedTest
        @MethodSource("invalidCacheConfig")
        void shouldThrowIfCacheTtlAndMaxCacheSizeNotSetTogether(Duration ttl, Long maxSize) {
            DynamoDbClientConfig.Builder builder = getBuilderWithRegionAndCredentials()
                .cacheTtl(ttl)
                .maxCacheSize(maxSize);
            
            assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Both cacheTtl and maxCacheSize must be either set or unset together");
        }
        
        private static Stream<Arguments> invalidCacheConfig() {
            return Stream.of(
                Arguments.of(Duration.ofMinutes(5), null),
                Arguments.of(null, 100L)
            );
        }
        
        @ParameterizedTest
        @MethodSource("invalidCacheTtlOrSize")
        void shouldThrowIfCacheTtlOrMaxCacheSizeIsZero(Duration ttl, Long maxSize, String expectedMsg) {
            DynamoDbClientConfig.Builder builder = getBuilderWithRegionAndCredentials()
                .cacheTtl(ttl)
                .maxCacheSize(maxSize);
            
            assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(expectedMsg);
        }
        
        private static Stream<Arguments> invalidCacheTtlOrSize() {
            return Stream.of(
                Arguments.of(Duration.ZERO, 10L, "Cache TTL must be a positive duration"),
                Arguments.of(Duration.ofMinutes(1), 0L, "Maximum cache size must be greater than zero")
            );
        }
        
        @ParameterizedTest
        @MethodSource("validTimeoutCombinations")
        void shouldNotThrowForValidTimeoutHierarchy(Duration clientExec, Duration apiCall, Duration attempt) {
            DynamoDbClientConfig.Builder builder = getBuilderWithRegionAndCredentials()
                .clientExecutionTimeout(clientExec)
                .apiCallTimeout(apiCall)
                .apiCallAttemptTimeout(attempt);
            
            assertThatCode(builder::build).doesNotThrowAnyException();
        }
        
        private static Stream<Arguments> validTimeoutCombinations() {
            return Stream.of(
                Arguments.of(Duration.ofSeconds(30), Duration.ofSeconds(20), Duration.ofSeconds(10)),
                Arguments.of(Duration.ofSeconds(60), Duration.ofSeconds(30), Duration.ofSeconds(5))
            );
        }
        
        @Test
        void shouldThrowIfTimeoutHierarchyIsInvalid() {
            // Arrange
            DynamoDbClientConfig.Builder builder = getBuilderWithRegionAndCredentials()
                .clientExecutionTimeout(Duration.ofSeconds(10))
                .apiCallTimeout(Duration.ofSeconds(20));
            
            // Act & Assert
            assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("API call timeout must not exceed client execution timeout.");
        }
        
        @Test
        void shouldThrowIfCapacityUnitsInvalidForProvisioned() {
            // Arrange
            DynamoDbClientConfig.Builder builder = getBuilderWithRegionAndCredentials()
                .billingMode(BillingMode.PROVISIONED);
            
            // Act & Assert
            assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Read and write capacity units must be set for PROVISIONED billing mode.");
        }
        
        @Test
        void shouldThrowIfCapacityUnitsSetForPayPerRequest() {
            // Arrange
            DynamoDbClientConfig.Builder builder = getBuilderWithRegionAndCredentials()
                .billingMode(BillingMode.PAY_PER_REQUEST)
                .readCapacityUnits(1L)
                .writeCapacityUnits(1L);
            
            // Act & Assert
            assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Read and write capacity units must not be set for PAY_PER_REQUEST billing mode.");
        }
        
        @ParameterizedTest
        @MethodSource("invalidTimeoutCombinations")
        void shouldThrowIfTimeoutHierarchyIsViolated(Duration clientExec, Duration apiCall, Duration attempt) {
            DynamoDbClientConfig.Builder builder = getBuilderWithRegionAndCredentials()
                .clientExecutionTimeout(clientExec)
                .apiCallTimeout(apiCall)
                .apiCallAttemptTimeout(attempt);
            
            assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("timeout");
        }
        
        private static Stream<Arguments> invalidTimeoutCombinations() {
            return Stream.of(
                Arguments.of(Duration.ofSeconds(10), Duration.ofSeconds(20), Duration.ofSeconds(5)),
                Arguments.of(Duration.ofSeconds(20), Duration.ofSeconds(10), Duration.ofSeconds(30))
            );
        }
        
        @Test
        void shouldThrowIfEndpointOverrideIsNotAbsolute() {
            URI relativeUri = URI.create("/relative");
            DynamoDbClientConfig.Builder builder = getBuilderWithRegionAndCredentials()
                .endpointOverride(relativeUri);
            
            assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("absolute URI");
        }
        
        @Test
        void shouldSetAndGetConsistentReadAndEndpointDiscovery() {
            DynamoDbClientConfig config = getBuilderWithRegionAndCredentials()
                .consistentRead(true)
                .endpointDiscoveryEnabled(true)
                .build();
            
            assertThat(config.getConsistentRead()).isTrue();
            assertThat(config.getEndpointDiscoveryEnabled()).isTrue();
        }
        
        @Test
        void shouldThrowIfSecondaryIndexNameIsNull() {
            SecondaryIndexConfig index = SecondaryIndexConfig.builder().indexName(null).keyAttributes(List.of("pk")).build();
            DynamoDbClientConfig.Builder builder = getBuilderWithRegionAndCredentials()
                .secondaryIndexes(Collections.singletonList(index));
            assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Index name must not be null or empty");
        }
        
        @ParameterizedTest
        @MethodSource("endpointUris")
        void shouldValidateEndpointOverride(URI uri, boolean shouldThrow) {
            DynamoDbClientConfig.Builder builder = getBuilderWithRegionAndCredentials().endpointOverride(uri);
            
            if (shouldThrow) {
                assertThatThrownBy(builder::build)
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("absolute URI");
            } else {
                assertThatCode(builder::build).doesNotThrowAnyException();
            }
        }
        
        private static Stream<Arguments> endpointUris() {
            return Stream.of(
                Arguments.of(URI.create("/relative"), true),
                Arguments.of(URI.create("https://dynamodb.us-east-1.amazonaws.com"), false),
                Arguments.of(null, false) // if null is allowed
            );
        }
        
        @ParameterizedTest
        @MethodSource("booleanValues")
        void shouldSetAndGetConsistentRead(Boolean value) {
            DynamoDbClientConfig config = getBuilderWithRegionAndCredentials().consistentRead(value).build();
            assertThat(config.getConsistentRead()).isEqualTo(value);
        }
        
        private static Stream<Boolean> booleanValues() {
            return Stream.of(true, false, null);
        }
        
        @Test
        void shouldHaveExpectedDefaults() {
            DynamoDbClientConfig config = getBuilderWithRegionAndCredentials().build();
            assertThat(config.getClientExecutionTimeout()).isEqualTo(Duration.ofSeconds(30));
            assertThat(config.getMaxConnections()).isEqualTo(100);
            assertThat(config.getConsistentRead()).isNull();
            assertThat(config.getTablePrefix()).isNull();
            assertThat(config.getEndpointDiscoveryEnabled()).isNull();
            assertThat(config.getBillingMode()).isNull();
            assertThat(config.getCacheTtl()).isNull();
            assertThat(config.getMaxCacheSize()).isNull();
            assertThat(config.getEnableRequestMetrics()).isNull();
            assertThat(config.getEnableXRayTracing()).isNull();
            assertThat(config.getSecondaryIndexes()).isNull();
            assertThat(config.getTableEncryptionConfig()).isNull();
            assertThat(config.getReadCapacityUnits()).isNull();
            assertThat(config.getWriteCapacityUnits()).isNull();
            assertThat(config.getRetryMode()).isNull();
        }
        
        @ParameterizedTest
        @MethodSource("invalidCapacityUnits")
        void shouldThrowIfCapacityUnitsAreNonPositive(Long read, Long write) {
            DynamoDbClientConfig.Builder builder = getBuilderWithRegionAndCredentials()
                .billingMode(BillingMode.PROVISIONED)
                .readCapacityUnits(read)
                .writeCapacityUnits(write);
            assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("capacity units must be positive");
        }
        
        private static Stream<Arguments> invalidCapacityUnits() {
            return Stream.of(
                Arguments.of(0L, 5L),
                Arguments.of(5L, 0L),
                Arguments.of(-1L, 5L),
                Arguments.of(5L, -1L)
            );
        }
    }
    
    @Nested
    class RequestMetricsAndXRayTests {
        
        @Test
        void shouldEnableRequestMetrics() {
            // Arrange & Act
            DynamoDbClientConfig config = getBuilderWithRegionAndCredentials()
                .enableRequestMetrics(true)
                .build();
            
            // Assert
            assertThat(config.getEnableRequestMetrics()).isTrue();
        }
        
        @Test
        void shouldDisableRequestMetricsByDefault() {
            // Arrange & Act
            DynamoDbClientConfig config = getBuilderWithRegionAndCredentials().build();
            
            // Assert
            assertThat(config.getEnableRequestMetrics()).isNull();
        }
        
        @Test
        void shouldEnableXRayTracing() {
            // Arrange & Act
            DynamoDbClientConfig config = getBuilderWithRegionAndCredentials()
                .enableXRayTracing(true)
                .build();
            
            // Assert
            assertThat(config.getEnableXRayTracing()).isTrue();
        }
        
        @Test
        void shouldDisableXRayTracingByDefault() {
            // Arrange & Act
            DynamoDbClientConfig config = getBuilderWithRegionAndCredentials().build();
            
            // Assert
            assertThat(config.getEnableXRayTracing()).isNull();
        }
    }
    
    @Nested
    class TableEncryptionAndSecondaryIndexTests {
        
        @Test
        void shouldSetAndGetTableEncryptionConfig() {
            // Arrange
            TableEncryptionConfig encryption = TableEncryptionConfig.builder()
                .encryptionType(TableEncryptionConfig.EncryptionType.CUSTOMER_MANAGED)
                .kmsKeyArn("arn:aws:kms:us-east-1:123456789012:key/abcd-1234")
                .build();
            
            // Act
            DynamoDbClientConfig config = getBuilderWithRegionAndCredentials()
                .tableEncryptionConfig(encryption)
                .build();
            
            // Assert
            assertThat(config.getTableEncryptionConfig()).isEqualTo(encryption);
        }
        
        @Test
        void shouldThrowIfCustomerManagedEncryptionWithoutKmsArn() {
            // Arrange
            TableEncryptionConfig encryption = TableEncryptionConfig.builder()
                .encryptionType(TableEncryptionConfig.EncryptionType.CUSTOMER_MANAGED)
                .build();
            
            DynamoDbClientConfig.Builder builder = getBuilderWithRegionAndCredentials()
                .tableEncryptionConfig(encryption);
            
            // Act & Assert
            assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("KMS Key ARN must be set for CUSTOMER_MANAGED encryption");
        }
        
        @Test
        void shouldSetAndGetSecondaryIndexes() {
            // Arrange
            SecondaryIndexConfig index1 = SecondaryIndexConfig.builder()
                .indexName("GSI1")
                .keyAttributes(List.of("pk"))
                .build();
            SecondaryIndexConfig index2 = SecondaryIndexConfig.builder()
                .indexName("GSI2")
                .keyAttributes(List.of("pk2"))
                .build();
            
            // Act
            DynamoDbClientConfig config = getBuilderWithRegionAndCredentials()
                .secondaryIndexes(List.of(index1, index2))
                .build();
            
            // Assert
            assertThat(config.getSecondaryIndexes()).containsExactly(index1, index2);
        }
        
        @ParameterizedTest
        @MethodSource("invalidSecondaryIndexes")
        void shouldThrowIfSecondaryIndexInvalid(SecondaryIndexConfig index, String expectedMsg) {
            DynamoDbClientConfig.Builder builder = getBuilderWithRegionAndCredentials()
                .secondaryIndexes(List.of(index));
            assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(expectedMsg);
        }
        
        private static Stream<Arguments> invalidSecondaryIndexes() {
            return Stream.of(
                Arguments.of(
                    SecondaryIndexConfig.builder().indexName(null).keyAttributes(List.of("pk")).build(),
                    "Index name must not be null or empty"
                ),
                Arguments.of(
                    SecondaryIndexConfig.builder().indexName("GSI1").keyAttributes(null).build(),
                    "Key attributes must not be null or empty"
                ),
                Arguments.of(
                    SecondaryIndexConfig.builder().indexName("GSI2").keyAttributes(Collections.emptyList()).build(),
                    "Key attributes must not be null or empty"
                )
            );
        }
    }
    
    private static DynamoDbClientConfig.Builder getBuilderWithRegionAndCredentials() {
        return DynamoDbClientConfig.builder()
            .region(REGION)
            .credentialsProvider(CREDS);
    }
}