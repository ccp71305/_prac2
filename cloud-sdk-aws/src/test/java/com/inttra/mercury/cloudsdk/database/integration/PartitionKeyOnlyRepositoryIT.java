package com.inttra.mercury.cloudsdk.database.integration;

import com.inttra.mercury.cloudsdk.database.api.id.DefaultPartitionKey;
import com.inttra.mercury.cloudsdk.database.impl.StandardDynamoRepository;
import com.inttra.mercury.test.dynamodb.BaseDynamoDbIT;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Slf4j
@Tag("integration")
class PartitionKeyOnlyRepositoryIT extends BaseDynamoDbIT {
    
    private static final String TEST_TABLE_NAME = "PartitionKeyOnlyTestTable";
    
    private StandardDynamoRepository<PartitionKeyOnlyTestEntity, DefaultPartitionKey<String>> repository;
    
    private DefaultPartitionKey<String> partitionKey(final String pk) {
        return new DefaultPartitionKey<>(pk);
    }
    
    @BeforeEach
    void setupTableAndRepo() {
        createTable(TEST_TABLE_NAME, PartitionKeyOnlyTestEntity.class);
        log.info("Table created: {}", TEST_TABLE_NAME);
        
        final TableSchema<PartitionKeyOnlyTestEntity> schema = TableSchema.fromBean(PartitionKeyOnlyTestEntity.class);
        
        repository = new StandardDynamoRepository<>(
            dynamoDbClient,
            TEST_TABLE_NAME,
            schema,
            TestRepositoryConfig.create(PartitionKeyOnlyTestEntity.class)
        );
        log.info("Repository initialized successfully");
    }
    
    @AfterEach
    void cleanupTestData() {
        try {
            // Clean up any test data
            repository.findAll().forEach(entity -> {
                try {
                    repository.delete(entity);
                } catch (Exception e) {
                    log.warn("Failed to delete entity: {}", entity, e);
                }
            });
        } catch (Exception e) {
            log.warn("Error cleaning up test data", e);
        }
    }
    
    @Test
    void shouldReturnEntityForExistingPartitionKey() {
        // Arrange
        PartitionKeyOnlyTestEntity entity = new PartitionKeyOnlyTestEntity("pk-only", "data");
        repository.save(entity);
        
        // Act
        Optional<PartitionKeyOnlyTestEntity> found = repository.findById(partitionKey("pk-only"));
        
        // Assert
        assertThat(found)
            .isPresent()
            .hasValueSatisfying(e -> assertThat(e.getPk()).isEqualTo(entity.getPk()));
    }
    
    @Test
    void shouldReturnEmptyForNonExistingPartitionKey() {
        // Act
        Optional<PartitionKeyOnlyTestEntity> found = repository.findById(partitionKey("does-not-exist"));
        
        // Assert
        assertThat(found).isEmpty();
    }
    
    @Test
    void shouldThrowExceptionForNullPartitionKey() {
        // Act & Assert
        assertThatThrownBy(() -> repository.findById(null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("partitionKey cannot be null");
    }
    
    @Test
    void shouldReturnEntityPostEntitySave() {
        // Arrange
        final PartitionKeyOnlyTestEntity entity = new PartitionKeyOnlyTestEntity("pk-only", "data");
        
        // Act
        final PartitionKeyOnlyTestEntity saved = repository.save(entity);
        
        final Optional<PartitionKeyOnlyTestEntity> found = repository.findById(partitionKey(saved.getPk()));
        
        // Assert
        assertThat(found)
            .isPresent()
            .hasValueSatisfying(e -> {
                assertThat(e.getPk()).isEqualTo(saved.getPk());
                assertThat(e.getData()).isEqualTo(saved.getData());
            });
    }
    
    @Nested
    class SaveIfNotExistIntegrationTests {
        
        @Test
        void shouldSavePartitionOnlyEntityIfNotExist() {
            // Arrange
            final PartitionKeyOnlyTestEntity entity = new PartitionKeyOnlyTestEntity("pk-saveifnotexist", "data-saveifnotexist");
            final DefaultPartitionKey<String> id = partitionKey(entity.getPk());
            // Ensure clean state
            repository.deleteById(id);
            // Act
            final Optional<PartitionKeyOnlyTestEntity> before = repository.findById(id);
            final java.util.Optional<PartitionKeyOnlyTestEntity> saved = repository.saveIfNotExist(entity);
            final Optional<PartitionKeyOnlyTestEntity> after = repository.findById(id);
            // Assert
            assertThat(before).isEmpty();
            assertThat(saved).isPresent();
            assertThat(saved.get())
                .extracting(PartitionKeyOnlyTestEntity::getPk, PartitionKeyOnlyTestEntity::getData)
                .containsExactly(entity.getPk(), entity.getData());
            assertThat(after)
                .isPresent()
                .hasValueSatisfying(e -> {
                    assertThat(e.getPk()).isEqualTo(entity.getPk());
                    assertThat(e.getData()).isEqualTo(entity.getData());
                });
        }
    }
}
