package com.inttra.mercury.cloudsdk.database.integration;

import com.inttra.mercury.cloudsdk.database.api.id.DefaultPartitionKey;
import com.inttra.mercury.cloudsdk.database.impl.EnhancedDynamoRepository;
import com.inttra.mercury.test.dynamodb.BaseDynamoDbIT;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for {@link EnhancedDynamoRepository} with a numeric (Long) partition key.
 * <p>
 * Verifies that {@code findById}, {@code save}, {@code delete}, and {@code findAll}
 * correctly handle DynamoDB Number-type primary keys (ScalarAttributeType.N).
 * This is a regression test for the key-type preservation fix in
 * {@code EnhancedDynamoRepository.convertToEnhancedKey}.
 * </p>
 *
 * @see NumericKeyTestEntity
 * @since 1.0.22-SNAPSHOT
 */
@Slf4j
@Tag("integration")
@DisplayName("EnhancedDynamoRepository Numeric Key Integration Tests")
class NumericKeyRepositoryIT extends BaseDynamoDbIT {

    private static final String TABLE_NAME = "NumericKeyTestTable";

    private EnhancedDynamoRepository<NumericKeyTestEntity, DefaultPartitionKey<Long>> repository;

    @BeforeEach
    void setupTableAndRepo() {
        createTable(TABLE_NAME, NumericKeyTestEntity.class);

        repository = new EnhancedDynamoRepository<>(
                dynamoDbClient,
                enhancedClient,
                TABLE_NAME,
                NumericKeyTestEntity.class,
                TestRepositoryConfig.create(NumericKeyTestEntity.class)
        );
        log.info("NumericKeyTestTable created and repository initialized");
    }

    private DefaultPartitionKey<Long> partitionKey(final Long pk) {
        return new DefaultPartitionKey<>(pk);
    }

    // ---- Save Operations ----

    @Nested
    @DisplayName("Save Operations")
    class SaveOperations {

        @Test
        @DisplayName("should save entity with numeric partition key")
        void shouldSaveEntity() {
            final NumericKeyTestEntity entity = new NumericKeyTestEntity(1001L, "data-1001");

            final NumericKeyTestEntity saved = repository.save(entity);

            assertThat(saved).isNotNull();
            assertThat(saved.getId()).isEqualTo(1001L);
            assertThat(saved.getData()).isEqualTo("data-1001");
        }

        @Test
        @DisplayName("should overwrite existing entity on save")
        void shouldOverwriteOnSave() {
            repository.save(new NumericKeyTestEntity(2001L, "original"));
            repository.save(new NumericKeyTestEntity(2001L, "updated"));

            final Optional<NumericKeyTestEntity> found = repository.findById(partitionKey(2001L));
            assertThat(found)
                    .isPresent()
                    .hasValueSatisfying(e -> assertThat(e.getData()).isEqualTo("updated"));
        }
    }

    // ---- FindById Operations ----

    @Nested
    @DisplayName("FindById Operations")
    class FindByIdOperations {

        @Test
        @DisplayName("should find existing entity by numeric ID")
        void shouldFindById() {
            repository.save(new NumericKeyTestEntity(3001L, "findme"));

            final Optional<NumericKeyTestEntity> found = repository.findById(partitionKey(3001L));

            assertThat(found)
                    .isPresent()
                    .hasValueSatisfying(e -> {
                        assertThat(e.getId()).isEqualTo(3001L);
                        assertThat(e.getData()).isEqualTo("findme");
                    });
        }

        @Test
        @DisplayName("should return empty for non-existent numeric ID")
        void shouldReturnEmptyForNonExistent() {
            final Optional<NumericKeyTestEntity> found = repository.findById(partitionKey(99999L));
            assertThat(found).isEmpty();
        }
    }

    // ---- FindAll Operations ----

    @Nested
    @DisplayName("FindAll Operations")
    class FindAllOperations {

        @Test
        @DisplayName("should find all entities with numeric keys")
        void shouldFindAll() {
            repository.save(new NumericKeyTestEntity(4001L, "a"));
            repository.save(new NumericKeyTestEntity(4002L, "b"));
            repository.save(new NumericKeyTestEntity(4003L, "c"));

            final List<NumericKeyTestEntity> all = repository.findAll();
            assertThat(all).hasSizeGreaterThanOrEqualTo(3);
            assertThat(all).extracting(NumericKeyTestEntity::getId)
                    .contains(4001L, 4002L, 4003L);
        }
    }

    // ---- Delete Operations ----

    @Nested
    @DisplayName("Delete Operations")
    class DeleteOperations {

        @Test
        @DisplayName("should delete entity and confirm removal via findById")
        void shouldDeleteAndConfirm() {
            final NumericKeyTestEntity entity = new NumericKeyTestEntity(5001L, "to-delete");
            repository.save(entity);

            repository.delete(entity);

            final Optional<NumericKeyTestEntity> found = repository.findById(partitionKey(5001L));
            assertThat(found).isEmpty();
        }

        @Test
        @DisplayName("should not affect other entities when deleting one")
        void shouldNotAffectOthers() {
            repository.save(new NumericKeyTestEntity(6001L, "keep"));
            final NumericKeyTestEntity toDelete = new NumericKeyTestEntity(6002L, "remove");
            repository.save(toDelete);

            repository.delete(toDelete);

            assertThat(repository.findById(partitionKey(6001L))).isPresent();
            assertThat(repository.findById(partitionKey(6002L))).isEmpty();
        }
    }

    // ---- SaveIfNotExist Operations ----

    @Nested
    @DisplayName("SaveIfNotExist Operations")
    class SaveIfNotExistOperations {

        @Test
        @DisplayName("should save when entity does not exist")
        void shouldSaveWhenNotExist() {
            final NumericKeyTestEntity entity = new NumericKeyTestEntity(7001L, "new");

            final Optional<NumericKeyTestEntity> saved = repository.saveIfNotExist(entity);

            assertThat(saved).isPresent();
            assertThat(repository.findById(partitionKey(7001L))).isPresent();
        }

        @Test
        @DisplayName("should return empty when entity already exists")
        void shouldReturnEmptyWhenExists() {
            repository.save(new NumericKeyTestEntity(7002L, "existing"));

            final Optional<NumericKeyTestEntity> duplicate = repository.saveIfNotExist(
                    new NumericKeyTestEntity(7002L, "duplicate"));

            assertThat(duplicate).isEmpty();
        }
    }
}
