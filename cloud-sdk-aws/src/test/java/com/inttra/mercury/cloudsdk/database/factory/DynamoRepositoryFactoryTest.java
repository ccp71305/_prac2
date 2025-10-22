package com.inttra.mercury.cloudsdk.database.factory;

import com.inttra.mercury.cloudsdk.aws.config.AwsCredentialsProviderWrapper;
import com.inttra.mercury.cloudsdk.aws.config.AwsRegionWrapper;
import com.inttra.mercury.cloudsdk.database.annotation.Table;
import com.inttra.mercury.cloudsdk.database.api.DatabaseRepository;
import com.inttra.mercury.cloudsdk.database.api.id.EntityId;
import com.inttra.mercury.cloudsdk.database.config.DynamoDbClientConfig;
import com.inttra.mercury.cloudsdk.database.config.DynamoRepositoryConfig;
import com.inttra.mercury.cloudsdk.database.impl.EnhancedDynamoRepository;
import com.inttra.mercury.cloudsdk.database.impl.StandardDynamoRepository;
import com.inttra.mercury.cloudsdk.database.model.ReflectionEntityMapper;
import lombok.NoArgsConstructor;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.regions.Region;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests for {@link DynamoRepositoryFactory}.
 *
 * @since 1.0
 */
class DynamoRepositoryFactoryTest {
    
    /**
     * Dummy implementation for {@link EntityId}.
     */
    static final class TestId implements EntityId {
        @Override
        public boolean isValid() {
            return true;
        }
    }
    
    @DynamoDbBean
    @Table(name = "CustomTable")
    @NoArgsConstructor
    public static class TableAnnotatedEntity {
        @DynamoDbPartitionKey
        public String getPartitionKey() {
            return "pk";
        }
    }
    
    static class NoTableAnnotationEntity {
        @DynamoDbPartitionKey
        public String getPartitionKey() {
            return "pk";
        }
    }
    
    static class MultiplePartitionKeyEntity {
        @DynamoDbPartitionKey
        public String getPartitionKey1() {
            return "pk1";
        }
        
        @DynamoDbPartitionKey
        public String getPartitionKey2() {
            return "pk2";
        }
    }
    
    static class InheritedPartitionKeyEntity extends TableAnnotatedEntity {
    }
    
    static class InvalidEntity {
    }
    
    /**
     * Returns a valid {@link DynamoDbClientConfig} for tests.
     *
     * @return a valid config
     */
    private static DynamoDbClientConfig validConfig() {
        return DynamoDbClientConfig.builder()
            .region(AwsRegionWrapper.of(Region.US_EAST_1.id()))
            .credentialsProvider(AwsCredentialsProviderWrapper.of(
                StaticCredentialsProvider.create(AwsBasicCredentials.create("key", "secret"))))
            .getEnabledEnhancedClient(false)
            .build();
    }
    
    /**
     * Returns a valid {@link DynamoRepositoryConfig} for the given item class.
     *
     * @param itemClass the entity class
     * @return a valid repository config
     */
    private static DynamoRepositoryConfig validRepoConfig(final Class<?> itemClass) {
        return DynamoRepositoryConfig.builder().domainType(itemClass).build();
    }
    
    @Nested
    class NullArgumentTests {
        @ParameterizedTest
        @NullSource
        void shouldThrowOnNullConfig(final DynamoDbClientConfig config) {
            // Arrange
            final String tableName = "table";
            final Class<TableAnnotatedEntity> itemClass = TableAnnotatedEntity.class;
            final DynamoRepositoryConfig repoConfig = validRepoConfig(itemClass);
            
            // Act & Assert
            assertThatThrownBy(() -> DynamoRepositoryFactory.createRepository(config, tableName, itemClass, repoConfig))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("DynamoDbClientConfig must not be null");
        }
        
        @ParameterizedTest
        @NullSource
        void shouldThrowOnNullItemClass(final Class<?> itemClass) {
            // Act & Assert
            assertThatThrownBy(() -> DynamoRepositoryFactory.createDefaultStandardRepository(itemClass, "RegistrationDetail"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("itemClass must not be null");
        }
        
        @ParameterizedTest
        @NullSource
        void shouldThrowOnNullTableName(final String tableName) {
            // Act & Assert
            assertThatThrownBy(() -> DynamoRepositoryFactory.createDefaultStandardRepository(String.class, tableName))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("tableName must not be null");
        }
    }
    
    @Nested
    class TableNameExtractionTests {
        @Test
        void shouldExtractTableNameFromAnnotation() {
            // Act
            final String tableName = invokeExtractTableName(TableAnnotatedEntity.class);
            
            // Assert
            assertThat(tableName).isEqualTo("CustomTable");
        }
        
        @Test
        void shouldExtractTableNameFromClassNameIfNoAnnotation() {
            // Act
            final String tableName = invokeExtractTableName(NoTableAnnotationEntity.class);
            
            // Assert
            assertThat(tableName).isEqualTo("NoTableAnnotationEntity");
        }
        
        @Test
        void shouldThrowOnNullClass() {
            // Act & Assert
            assertThatThrownBy(() -> invokeExtractTableName(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("itemClass must not be null");
        }
        
        private String invokeExtractTableName(final Class<?> clazz) {
            try {
                final var method = DynamoRepositoryFactory.class.getDeclaredMethod("extractTableName", Class.class);
                method.setAccessible(true);
                return (String) method.invoke(null, clazz);
            } catch (Exception e) {
                // Unwrap InvocationTargetException to get the real cause
                Throwable cause = e.getCause();
                if (cause != null) {
                    if (cause instanceof RuntimeException) {
                        throw (RuntimeException) cause;
                    } else if (cause instanceof Error) {
                        throw (Error) cause;
                    } else {
                        throw new RuntimeException(cause);
                    }
                }
                throw new RuntimeException(e);
            }
        }
    }
    
    @Nested
    class RepositoryCreationTests {
        @Test
        void shouldCreateStandardRepository() {
            // Arrange
            final DynamoDbClientConfig config = validConfig();
            final String tableName = "table";
            final Class<TableAnnotatedEntity> itemClass = TableAnnotatedEntity.class;
            final DynamoRepositoryConfig repoConfig = validRepoConfig(itemClass);
            
            // Act
            final DatabaseRepository<TableAnnotatedEntity, TestId> repo =
                DynamoRepositoryFactory.createRepository(config, tableName, itemClass, repoConfig);
            
            // Assert
            assertThat(repo).isInstanceOf(StandardDynamoRepository.class);
        }
        
        @Test
        void shouldCreateEnhancedRepository() {
            // Arrange
            final DynamoDbClientConfig config = DynamoDbClientConfig.builder()
                .region(AwsRegionWrapper.of(Region.US_EAST_1.id()))
                .credentialsProvider(AwsCredentialsProviderWrapper.of(
                    StaticCredentialsProvider.create(AwsBasicCredentials.create("key", "secret"))))
                .getEnabledEnhancedClient(true)
                .build();
            
            final String tableName = "table";
            final Class<TableAnnotatedEntity> itemClass = TableAnnotatedEntity.class;
            final DynamoRepositoryConfig repoConfig = validRepoConfig(itemClass);
            
            // Act
            final DatabaseRepository<TableAnnotatedEntity, TestId> repo =
                DynamoRepositoryFactory.createRepository(config, tableName, itemClass, repoConfig);
            
            // Assert
            assertThat(repo).isInstanceOf(EnhancedDynamoRepository.class);
        }
    }
    
    @Nested
    class MapperCreationTests {
        @Test
        void shouldCreateMapperForValidEntity() {
            // Act
            final ReflectionEntityMapper<TableAnnotatedEntity, TestId> mapper =
                DynamoRepositoryFactory.createMapper(TableAnnotatedEntity.class);
            
            // Assert
            assertThat(mapper).isNotNull();
            assertThat(mapper.getPartitionKeyName()).isEqualTo("partitionKey");
        }
        
        @Test
        void shouldThrowForInvalidEntity() {
            // Act & Assert
            assertThatThrownBy(() -> DynamoRepositoryFactory.createMapper(InvalidEntity.class))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("No partition key defined");
        }
    }
    
    @Nested
    class ClientConfigValidationTests {
        @Test
        void shouldThrowIfRegionIsNull() {
            // Arrange & Act & Assert
            assertThatThrownBy(() -> DynamoDbClientConfig.builder()
                .region(null)
                .credentialsProvider(AwsCredentialsProviderWrapper.of(
                    StaticCredentialsProvider.create(AwsBasicCredentials.create("key", "secret"))))
                .getEnabledEnhancedClient(false)
                .build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Region must not be null");
            
        }
        
        @Test
        void shouldThrowIfCredentialsProviderIsNull() {
            // Arrange & Act & Assert
            assertThatThrownBy(() -> DynamoDbClientConfig.builder()
                .region(AwsRegionWrapper.of(Region.US_EAST_1.id()))
                .credentialsProvider(null)
                .getEnabledEnhancedClient(false)
                .build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("CredentialsProvider must not be null");
            
        }
    }
    
    @Nested
    class EndpointValidationTests {
        @Test
        void shouldThrowIfEndpointIsNotAbsolute() {
            // Arrange & Act & Assert
            assertThatThrownBy(() -> DynamoDbClientConfig.builder()
                .region(AwsRegionWrapper.of(Region.US_EAST_1.id()))
                .credentialsProvider(AwsCredentialsProviderWrapper.of(
                    StaticCredentialsProvider.create(AwsBasicCredentials.create("key", "secret"))))
                .getEnabledEnhancedClient(false)
                .endpointOverride(URI.create("relative/path"))
                .build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Endpoint override must be an absolute URI if provided");
        }
        
        @Test
        void shouldAcceptValidAbsoluteEndpoint() {
            // Arrange
            final DynamoDbClientConfig config = DynamoDbClientConfig.builder()
                .region(AwsRegionWrapper.of(Region.US_EAST_1.id()))
                .credentialsProvider(AwsCredentialsProviderWrapper.of(
                    StaticCredentialsProvider.create(AwsBasicCredentials.create("key", "secret"))))
                .getEnabledEnhancedClient(false)
                .endpointOverride(URI.create("https://localhost:8000"))
                .build();
            
            // Act
            final DatabaseRepository<TableAnnotatedEntity, TestId> repo =
                DynamoRepositoryFactory.createRepository(config, "table", TableAnnotatedEntity.class, validRepoConfig(TableAnnotatedEntity.class));
            
            // Assert
            assertThat(repo).isInstanceOf(StandardDynamoRepository.class);
        }
    }
    
    @Nested
    class EdgeCaseTests {
        @Test
        void shouldExtractPartitionKeyFromInheritedClass() {
            // Act
            final ReflectionEntityMapper<InheritedPartitionKeyEntity, TestId> mapper =
                DynamoRepositoryFactory.createMapper(InheritedPartitionKeyEntity.class);
            
            // Assert
            assertThat(mapper.getPartitionKeyName()).isEqualTo("partitionKey");
        }
        
        @Test
        void shouldPickFirstPartitionKeyIfMultiplePresent() {
            // Act
            final ReflectionEntityMapper<MultiplePartitionKeyEntity, TestId> mapper =
                DynamoRepositoryFactory.createMapper(MultiplePartitionKeyEntity.class);
            
            // Assert
            assertThat(mapper.getPartitionKeyName()).isIn("partitionKey1", "partitionKey2");
        }
    }
}