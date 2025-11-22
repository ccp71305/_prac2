package com.inttra.mercury.cloudsdk.database.integration;

import com.inttra.mercury.cloudsdk.database.api.QuerySpec;
import com.inttra.mercury.cloudsdk.database.api.id.CompositeKey;
import com.inttra.mercury.cloudsdk.database.api.id.DefaultCompositeKey;
import com.inttra.mercury.cloudsdk.database.impl.DefaultQuerySpec;
import com.inttra.mercury.cloudsdk.database.impl.EnhancedDynamoRepository;
import com.inttra.mercury.cloudsdk.database.model.CloudAttributeValue;
import com.inttra.mercury.test.dynamodb.BaseDynamoDbIT;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@Slf4j
@Tag("integration")
class EnhancedDynamoRepositoryIT extends BaseDynamoDbIT {
    
    private static final String TEST_TABLE_NAME = "TestTable";
    
    private EnhancedDynamoRepository<TestEntity, CompositeKey<String, String>> repository;
    
    @BeforeEach
    void setupTableAndRepo() {
        createTable(TEST_TABLE_NAME, TestEntity.class);
        log.info("Table created: {}", TEST_TABLE_NAME);
        
        repository = createRepository(enhancedClient);
        log.info("Repository initialized successfully");
    }
    
    @AfterEach
    void cleanupTestData() {
        // Clean up data after each test
        try {
            List<TestEntity> allItems = repository.findAll();
            for (TestEntity item : allItems) {
                repository.delete(item);
            }
        } catch (Exception e) {
            log.warn("Error cleaning up test data", e);
        }
        
        // Delete the test table is handled by base class @AfterEach
    }
    
    private EnhancedDynamoRepository<TestEntity, CompositeKey<String, String>> createRepository(
            software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient enhancedClient) {
        
        return new EnhancedDynamoRepository<>(
            dynamoDbClient,
            enhancedClient,
            TEST_TABLE_NAME,
            TestEntity.class,
            TestRepositoryConfig.create(TestEntity.class)
        );
    }
    
    private CompositeKey<String, String> buildKey(final String partitionKey, final String sortKey) {
        return new DefaultCompositeKey<>(partitionKey, sortKey);
    }
    
    @Nested
    class CrudOperationTests {
        
        @Test
        void testSaveAndFindById() {
            TestEntity entity = new TestEntity("test-pk", "test-sk", "test-data");
            repository.save(entity);
            
            Optional<TestEntity> found = repository.findById(buildKey(entity.getPartitionKey(), entity.getSortKey()));
            
            assertThat(found)
                .isPresent()
                .hasValueSatisfying(e -> {
                    assertThat(e.getPartitionKey()).isEqualTo(entity.getPartitionKey());
                    assertThat(e.getSortKey()).isEqualTo(entity.getSortKey());
                    assertThat(e.getData()).isEqualTo(entity.getData());
                });
        }
        
        @Test
        void testDelete() {
            TestEntity entity = new TestEntity("delete-pk", "delete-sk", "delete-data");
            repository.save(entity);
            
            repository.delete(entity);
            
            Optional<TestEntity> found = repository.findById(buildKey(entity.getPartitionKey(), entity.getSortKey()));
            assertThat(found).isEmpty();
        }
        
        @Test
        void testFindAll() {
            // Create test data
            List<TestEntity> testEntities = IntStream.range(0, 5)
                .mapToObj(i -> new TestEntity("pk" + i, "sk" + i, "data" + i))
                .toList();
            
            testEntities.forEach(repository::save);
            
            List<TestEntity> allItems = repository.findAll();
            assertThat(allItems).hasSizeGreaterThanOrEqualTo(testEntities.size()); // TODO why this assertion ?
        }
        
        @Test
        void testBatchSaveAndFind() {
            log.info("Preparing test entities...");
            List<TestEntity> items = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                items.add(new TestEntity("pk" + i, "sk" + i, "data" + i));
            }
            log.info("Saving batch of {} entities...", items.size());
            List<TestEntity> unprocessed = repository.batchSave(items, false, true);
            log.info("Unprocessed items count: {}", unprocessed.size());
            
            if (!unprocessed.isEmpty()) {
                log.warn("Unprocessed items: {}", unprocessed);
            }
            
            assertThat(unprocessed).isEmpty();
            
            for (TestEntity e : items) {
                assertThat(repository.findById(buildKey(e.getPartitionKey(), e.getSortKey())))
                    .as("Entity with pk=%s, sk=%s should be present", e.getPartitionKey(), e.getSortKey())
                    .isPresent();
            }
        }
        
        @Test
        void testBatchSaveWithRetry() {
            List<TestEntity> items = IntStream.range(0, 30) // More than batch size
                .mapToObj(i -> new TestEntity("retry-pk" + i, "retry-sk" + i, "retry-data" + i))
                .collect(Collectors.toList());
            
            List<TestEntity> unprocessed = repository.batchSave(items, false, true);
            assertThat(unprocessed).isEmpty();
            
            // Verify all items were saved
            items.forEach(item -> {
                assertThat(repository.findById(buildKey(item.getPartitionKey(), item.getSortKey())))
                    .as("Item with pk=%s should be present", item.getPartitionKey())
                    .isPresent();
            });
        }
        
        @Test
        void testBatchSaveDuplicateHandling() {
            TestEntity original = new TestEntity("pk-dup", "sk-dup", "data1");
            TestEntity duplicate = new TestEntity("pk-dup", "sk-dup", "data2");
            
            // Save the first item
            repository.save(original);
            
            // Test with ignoreDuplicates=true - should still update the existing item
            List<TestEntity> unprocessedIgnored = repository.batchSave(
                List.of(duplicate),
                true,
                true
            );
            assertThat(unprocessedIgnored).isEmpty();
            
            // Verify data was overwritten since it's an update operation
            Optional<TestEntity> saved = repository.findById(
                buildKey("pk-dup", "sk-dup")
            );
            
            assertThat(saved)
                .isPresent()
                .hasValueSatisfying(entity ->
                    assertThat(entity.getData()).isEqualTo("data2")
                );
            
            // Clean up
            repository.delete(original);
            
            // Test with ignoreDuplicates=false - should fail for duplicates in same batch
            List<TestEntity> itemsWithDuplicate = Arrays.asList(
                new TestEntity("pk1", "sk1", "data1"),
                new TestEntity("pk1", "sk1", "data2")
            );
            
            assertThatThrownBy(() -> repository.batchSave(itemsWithDuplicate, false, true))
                .isInstanceOf(DynamoDbException.class)
                .hasMessageContaining("Provided list of item keys contains duplicates");
        }
        
        @Test
        void testNullInputValidation() {
            assertThatThrownBy(() -> repository.save((TestEntity) null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("item cannot be null");
            
            assertThatThrownBy(() -> repository.findById(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("partitionKey cannot be null");
        }
        
        @Test
        void shouldDeleteAllEntitiesInIterable() {
            // Arrange
            final List<TestEntity> entities = List.of(
                new TestEntity("pk1", "sk1", "data1"),
                new TestEntity("pk2", "sk2", "data2")
            );
            entities.forEach(repository::save);
            
            // Act
            repository.delete(entities);
            
            // Assert
            entities.forEach(entity ->
                assertThat(repository.findById(buildKey(entity.getPartitionKey(), entity.getSortKey())))
                    .isEmpty());
        }
    }
    
    @Nested
    class QuerySpecIntegrationTests {
        
        @Test
        void shouldQueryByPartitionKey() {
            // Arrange
            TestEntity entity1 = new TestEntity("pk1", "sk1", "data1");
            TestEntity entity2 = new TestEntity("pk1", "sk2", "data2");
            TestEntity entity3 = new TestEntity("pk2", "sk1", "data3");
            repository.save(entity1);
            repository.save(entity2);
            repository.save(entity3);
            
            QuerySpec querySpec = DefaultQuerySpec.builder()
                .tableName(TEST_TABLE_NAME)
                .partitionKeyName("pk")
                .partitionKeyValue(CloudAttributeValue.ofString("pk1"))
                .build();
            
            // Act
            List<TestEntity> result = repository.query(querySpec);
            
            // Assert
            assertThat(result)
                .hasSize(2)
                .extracting(TestEntity::getSortKey)
                .containsExactlyInAnyOrder("sk1", "sk2");
        }
        
        @Test
        void shouldQueryByPartitionAndSortKey() {
            // Arrange
            TestEntity entity1 = new TestEntity("pk1", "sk1", "data1");
            TestEntity entity2 = new TestEntity("pk1", "sk2", "data2");
            repository.save(entity1);
            repository.save(entity2);
            
            QuerySpec querySpec = DefaultQuerySpec.builder()
                .tableName(TEST_TABLE_NAME)
                .partitionKeyName("pk")
                .partitionKeyValue(CloudAttributeValue.ofString("pk1"))
                .sortKeyName("sk")
                .sortKeyCondition("=")
                .sortKeyValue(CloudAttributeValue.ofString("sk2"))
                .build();
            
            // Act
            List<TestEntity> result = repository.query(querySpec);
            
            // Assert
            assertThat(result)
                .hasSize(1)
                .first()
                .extracting(TestEntity::getSortKey)
                .isEqualTo("sk2");
        }
        
        @Test
        void shouldReturnEmptyListForNoMatch() {
            // Arrange
            TestEntity entity = new TestEntity("pk1", "sk1", "data1");
            repository.save(entity);
            
            QuerySpec querySpec = DefaultQuerySpec.builder()
                .tableName(TEST_TABLE_NAME)
                .partitionKeyName("pk")
                .partitionKeyValue(CloudAttributeValue.ofString("nonexistent"))
                .build();
            
            // Act
            List<TestEntity> result = repository.query(querySpec);
            
            // Assert
            assertThat(result).isEmpty();
        }
    }
    
    @Nested
    class BatchGetByIdsIntegrationTests {
        
        @Test
        void shouldReturnEntitiesForMatchingPartitionAndSortKeys() {
            // Arrange
            TestEntity entity1 = new TestEntity("pk-batch-1", "sk-batch-1", "data1");
            TestEntity entity2 = new TestEntity("pk-batch-2", "sk-batch-2", "data2");
            TestEntity entity3 = new TestEntity("pk-batch-3", "sk-batch-3", "data3");
            repository.save(entity1);
            repository.save(entity2);
            repository.save(entity3);
            
            List<String> partitionKeys = List.of("pk-batch-1", "pk-batch-2");
            List<String> sortKeys = List.of("sk-batch-1", "sk-batch-2");
            
            // Act
            List<CompositeKey<String, String>> keys = IntStream.range(0, partitionKeys.size())
                .mapToObj(i -> buildKey(partitionKeys.get(i), sortKeys.get(i)))
                .toList();
            
            List<TestEntity> result = repository.batchGetByIds(keys);
            
            // Assert
            assertThat(result)
                .hasSize(2)
                .extracting(TestEntity::getPartitionKey, TestEntity::getSortKey)
                .containsExactlyInAnyOrder(
                    tuple("pk-batch-1", "sk-batch-1"),
                    tuple("pk-batch-2", "sk-batch-2")
                );
        }
        
        @Test
        void shouldReturnEmptyListForNonExistentKeys() {
            // Arrange
            TestEntity entity = new TestEntity("pk-batch-x", "sk-batch-x", "dataX");
            repository.save(entity);
            
            List<String> partitionKeys = List.of("does-not-exist-1", "does-not-exist-2");
            List<String> sortKeys = List.of("sk1", "sk2");
            
            // Act
            List<CompositeKey<String, String>> keys = IntStream.range(0, partitionKeys.size())
                .mapToObj(i -> buildKey(partitionKeys.get(i), sortKeys.get(i)))
                .toList();
            List<TestEntity> result = repository.batchGetByIds(keys);
            
            // Assert
            assertThat(result).isEmpty();
        }
        
        @Test
        void shouldThrowIfPartitionAndSortKeysSizeMismatch() {
            // Arrange
            List<String> partitionKeys = List.of("pk1");
            List<String> sortKeys = List.of("sk1", "sk2");
            
            // Act & Assert
            final List<CompositeKey<String, String>> keys = IntStream.range(0, sortKeys.size())
                .mapToObj(i -> buildKey(
                    i < partitionKeys.size() ? partitionKeys.get(i) : null,
                    i < sortKeys.size() ? sortKeys.get(i) : null
                ))
                .collect(Collectors.toList());
            
            assertThatThrownBy(() -> repository.batchGetByIds(keys))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("partitionKey cannot be null");
        }
        
        @Test
        void shouldThrowIfPartitionKeysIsNull() {
            // Arrange
            List<CompositeKey<String, String>> keys = List.of(
                buildKey(null, "sk1")
            );
            
            // Act & Assert
            assertThatThrownBy(() -> repository.batchGetByIds(keys))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("partitionKey cannot be null");
        }
        
        @Test
        void shouldThrowIfSortKeysIsNull() {
            // Arrange
            List<CompositeKey<String, String>> keys = List.of(
                buildKey("pk1", null)
            );
            
            // Act & Assert
            assertThatThrownBy(() -> repository.batchGetByIds(keys))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("partitionKey cannot be null");
        }
        
        @Test
        void shouldReturnEmptyListForEmptyInput() {
            
            // Act
            List<CompositeKey<String, String>> keys = Collections.emptyList();
            List<TestEntity> result = repository.batchGetByIds(keys);
            // Assert
            assertThat(result).isEmpty();
        }

        @Test
        void shouldHandleBatchGetByIdsWithMoreThanOneHundredItems() {
            // Arrange
            final int total = 230; // > 100 to force chunking
            List<TestEntity> items = IntStream.range(0, total)
                .mapToObj(i -> new TestEntity("big-pk-" + i, "big-sk-" + i, "data" + i))
                .collect(Collectors.toList());

            // Save all items (use batchSave to handle large save)
            List<TestEntity> unprocessed = repository.batchSave(items, false, true);
            assertThat(unprocessed).isEmpty();

            // Build keys to request
            List<CompositeKey<String, String>> keys = items.stream()
                .map(e -> buildKey(e.getPartitionKey(), e.getSortKey()))
                .collect(Collectors.toList());

            // Act
            List<TestEntity> result = repository.batchGetByIds(keys);

            // Assert
            assertThat(result).hasSize(total);

            final var expectedSet = items.stream()
                .map(e -> e.getPartitionKey() + "|" + e.getSortKey())
                .collect(Collectors.toSet());

            final var actualSet = result.stream()
                .map(e -> e.getPartitionKey() + "|" + e.getSortKey())
                .collect(Collectors.toSet());

            assertThat(actualSet).isEqualTo(expectedSet);
        }
    }

    @Nested
    class FindAllIterableLargeBatchTests {

        @Test
        void shouldHandleFindAllIterableWithMoreThanOneHundredItems() {
            // Arrange
            final int total = 150; // > 100 to force chunking
            List<TestEntity> items = IntStream.range(0, total)
                .mapToObj(i -> new TestEntity("fa-pk-" + i, "fa-sk-" + i, "data" + i))
                .collect(Collectors.toList());

            // Save items
            List<TestEntity> unprocessed = repository.batchSave(items, false, true);
            assertThat(unprocessed).isEmpty();

            // Prepare iterable of keys
            List<CompositeKey<String, String>> keys = items.stream()
                .map(e -> buildKey(e.getPartitionKey(), e.getSortKey()))
                .collect(Collectors.toList());

            // Act
            List<TestEntity> result = repository.findAll(keys);

            // Assert
            assertThat(result).hasSize(total);

            final var expectedSet = items.stream()
                .map(e -> e.getPartitionKey() + "|" + e.getSortKey())
                .collect(Collectors.toSet());

            final var actualSet = result.stream()
                .map(e -> e.getPartitionKey() + "|" + e.getSortKey())
                .collect(Collectors.toSet());

            assertThat(actualSet).isEqualTo(expectedSet);
        }
    }
    
    @Nested
    class BatchDeleteIntegrationTests {
        
        @Test
        void shouldDeleteAllGivenItems() {
            // Arrange
            List<TestEntity> items = List.of(
                new TestEntity("pk-del-1", "sk-del-1", "data1"),
                new TestEntity("pk-del-2", "sk-del-2", "data2"),
                new TestEntity("pk-del-3", "sk-del-3", "data3")
            );
            items.forEach(repository::save);
            
            // Act
            repository.batchDelete(items);
            
            // Assert
            for (TestEntity item : items) {
                final Optional<TestEntity> found = repository.findById(
                    buildKey(item.getPartitionKey(), item.getSortKey())
                );
                assertThat(found)
                    .as("Item with pk=%s, sk=%s should be deleted", item.getPartitionKey(), item.getSortKey())
                    .isEmpty();
            }
        }
        
        @Test
        void shouldHandleEmptyInputGracefully() {
            // Arrange
            List<TestEntity> items = List.of();
            
            // Act & Assert (should not throw)
            repository.batchDelete(items);
        }
        
        @Test
        void shouldThrowIfInputIsNull() {
            // Act & Assert
            assertThatThrownBy(() -> repository.batchDelete(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("items cannot be null");
        }
        
        @Test
        void shouldThrowIfInputContainsNullElement() {
            // Arrange
            List<TestEntity> items = new ArrayList<>();
            items.add(new TestEntity("pk-del-x", "sk-del-x", "dataX"));
            items.add(null);
            
            // Act & Assert
            assertThatThrownBy(() -> repository.batchDelete(items))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("items cannot contain null elements");
        }
        
        @Test
        void shouldDeleteLargeBatchInChunks() {
            // Arrange
            int total = 30; // More than DynamoDB batch size (25)
            final List<TestEntity> items = IntStream.range(0, total)
                .mapToObj(i -> new TestEntity("pk-del-batch", "sk-del-" + i, "data" + i))
                .collect(Collectors.toList());
            items.forEach(repository::save);
            
            // Act
            repository.batchDelete(items);
            
            // Assert
            for (final TestEntity item : items) {
                final Optional<TestEntity> found = repository.findById(
                    buildKey(item.getPartitionKey(), item.getSortKey())
                );
                assertThat(found)
                    .as("Item with pk=%s, sk=%s should be deleted", item.getPartitionKey(), item.getSortKey())
                    .isEmpty();
            }
        }
    }

    @Nested
    class DateFieldIntegrationTests {
        @Test
        void shouldSaveAndLoadDateField() {
            // Arrange
            final Date now = new Date();
            final TestEntity entity = new TestEntity();
            entity.setPk("pk-date");
            entity.setSk("sk-date");
            entity.setData("with-date");
            entity.setCreatedAt(now);

            // Act
            repository.save(entity);
            final Optional<TestEntity> loaded = repository.findById(
                buildKey(entity.getPartitionKey(), entity.getSortKey())
            );

            // Assert
            assertThat(loaded).isPresent();
            assertThat(loaded.get().getCreatedAt()).isNotNull();
            assertThat(loaded.get().getCreatedAt().getTime() / 1000)
                    .isEqualTo(now.getTime() / 1000);
        }
        static List<Date> dateProvider() {
            return Arrays.asList(
                new Date(0), // Epoch (past)
                new Date(System.currentTimeMillis()), // Now
                new Date(System.currentTimeMillis() + 86400_000L), // Future (1 day ahead)
                null // Null case
            );
        }
        
        @ParameterizedTest
        @MethodSource("dateProvider")
        void shouldSaveAndLoadVariousDateValues(Date testDate) {
            // Arrange
            final TestEntity entity = new TestEntity();
            entity.setPk("pk-date-param");
            entity.setSk("sk-date-param-" + (testDate == null ? "null" : testDate.getTime()));
            entity.setData("with-date");
            entity.setCreatedAt(testDate);
            
            // Act
            repository.save(entity);
            final Optional<TestEntity> loaded = repository.findById(buildKey(entity.getPartitionKey(), entity.getSortKey()));
            
            // Assert
            assertThat(loaded).isPresent();
            if (testDate == null) {
                assertThat(loaded.get().getCreatedAt()).isNull();
            } else {
                assertThat(loaded.get().getCreatedAt().getTime() / 1000)
                    .isEqualTo(testDate.getTime() / 1000);
            }
        }
    }
    
    @Test
    void shouldPreserveDateFieldOnRoundTrip() {
        // Arrange
        final Date now = new Date();
        final TestEntity entity = new TestEntity("pk-roundtrip", "sk-roundtrip", "data-roundtrip");
        entity.setCreatedAt(now);
        
        // Act
        repository.save(entity);
        final Optional<TestEntity> loaded = repository.findById(buildKey(entity.getPartitionKey(), entity.getSortKey()));
        
        // Assert
        assertThat(loaded).isPresent();
        assertThat(loaded.get().getCreatedAt()).isNotNull();
        assertThat(loaded.get().getCreatedAt().getTime() / 1000)
            .isEqualTo(now.getTime() / 1000);
    }
    
    @Nested
    class OffsetDateTimeFieldIntegrationTests {
        
        static Stream<OffsetDateTime> offsetDateTimeProvider() {
            return Stream.of(
                OffsetDateTime.parse("2025-07-16T12:34:56+02:00"),
                OffsetDateTime.parse("2000-01-01T00:00:00Z"),
                OffsetDateTime.now(),
                null
            );
        }
        
        @ParameterizedTest
        @MethodSource("offsetDateTimeProvider")
        void shouldSaveAndLoadVariousOffsetDateTimeValues(OffsetDateTime testValue) {
            // Arrange
            final TestEntity entity = new TestEntity();
            entity.setPk("pk-odt");
            entity.setSk("sk-odt-" + (testValue == null ? "null" : testValue.toString()));
            entity.setData("with-odt");
            entity.setOffsetDateTime(testValue);
            
            // Act
            repository.save(entity);
            final Optional<TestEntity> loaded = repository.findById(buildKey(entity.getPartitionKey(), entity.getSortKey()));
            
            // Assert
            assertThat(loaded).isPresent();
            if (testValue == null) {
                assertThat(loaded.get().getOffsetDateTime()).isNull();
            } else {
                assertThat(loaded.get().getOffsetDateTime()).isEqualTo(testValue);
            }
        }
        
        @ParameterizedTest
        @MethodSource("offsetDateTimeProvider")
        void shouldPreserveOffsetDateTimeOnRoundTrip(OffsetDateTime testValue) {
            // Arrange
            final TestEntity entity = new TestEntity("pk-odt-rt", "sk-odt-rt-" + (testValue == null ? "null" : testValue.toString()), "data-odt-rt");
            entity.setOffsetDateTime(testValue);
            
            // Act
            repository.save(entity);
            final Optional<TestEntity> loaded = repository.findById(
                buildKey(entity.getPartitionKey(), entity.getSortKey())
            );
            
            // Assert
            assertThat(loaded).isPresent();
            if (testValue == null) {
                assertThat(loaded.get().getOffsetDateTime()).isNull();
            } else {
                assertThat(loaded.get().getOffsetDateTime()).isEqualTo(testValue);
            }
        }
    }
    
    @Nested
    class UpdateOperationTests {
        
        @Test
        void shouldUpdateExistingItemWithNullSkipping() {
            // Arrange - save initial entity
            final TestEntity originalEntity = new TestEntity("update-pk", "update-sk", "original-data");
            originalEntity.setGsiPk("gsi-original");
            originalEntity.setCreatedAt(new Date());
            repository.save(originalEntity);
            
            // Act - update with null data field (should skip null)
            final TestEntity updateEntity = new TestEntity("update-pk", "update-sk", null);
            updateEntity.setGsiPk("gsi-updated");
            repository.update(updateEntity);
            
            // Assert - data should remain, gsiPk should be updated
            final Optional<TestEntity> result = repository.findById(buildKey("update-pk", "update-sk"));
            assertThat(result).isPresent()
                .hasValueSatisfying(e -> {
                    assertThat(e.getData()).isEqualTo("original-data"); // Preserved
                    assertThat(e.getGsiPk()).isEqualTo("gsi-updated"); // Updated
                    assertThat(e.getCreatedAt()).isNotNull(); // Preserved
                });
        }
        
        @Test
        void shouldUpdateNonNullAttributesOnly() {
            // Arrange
            final TestEntity original = new TestEntity("upd-pk-2", "upd-sk-2", "initial");
            original.setGsiPk("gsi-initial");
            original.setOffsetDateTime(OffsetDateTime.now());
            repository.save(original);
            
            // Act - update only gsiPk
            final TestEntity partial = new TestEntity("upd-pk-2", "upd-sk-2", null);
            partial.setGsiPk("gsi-modified");
            repository.update(partial);
            
            // Assert
            final Optional<TestEntity> result = repository.findById(buildKey("upd-pk-2", "upd-sk-2"));
            assertThat(result).isPresent()
                .hasValueSatisfying(e -> {
                    assertThat(e.getData()).isEqualTo("initial"); // Preserved
                    assertThat(e.getGsiPk()).isEqualTo("gsi-modified"); // Updated
                    assertThat(e.getOffsetDateTime()).isNotNull(); // Preserved
                });
        }
        
        @Test
        void shouldCreateItemIfNotExistsOnUpdate() {
            // Arrange - no existing item
            final TestEntity newEntity = new TestEntity("new-pk", "new-sk", "new-data");
            newEntity.setGsiPk("new-gsi");
            
            // Act - update (upsert semantics)
            repository.update(newEntity);
            
            // Assert - item should be created
            final Optional<TestEntity> result = repository.findById(buildKey("new-pk", "new-sk"));
            assertThat(result).isPresent()
                .hasValueSatisfying(e -> {
                    assertThat(e.getData()).isEqualTo("new-data");
                    assertThat(e.getGsiPk()).isEqualTo("new-gsi");
                });
        }
    }
    
    @Nested
    class SaveVsUpdateSemanticTests {
        
        @Test
        void shouldOverwriteAllAttributesOnSave() {
            // Arrange
            final TestEntity original = new TestEntity("sem-pk", "sem-sk", "original");
            original.setGsiPk("gsi-original");
            repository.save(original);
            
            // Act - save new version without gsiPk
            final TestEntity newVersion = new TestEntity("sem-pk", "sem-sk", "updated");
            repository.save(newVersion);
            
            // Assert - gsiPk should be null (overwritten)
            final Optional<TestEntity> result = repository.findById(buildKey("sem-pk", "sem-sk"));
            assertThat(result).isPresent()
                .hasValueSatisfying(e -> {
                    assertThat(e.getData()).isEqualTo("updated");
                    assertThat(e.getGsiPk()).isNull(); // Overwritten
                });
        }
        
        @Test
        void shouldPreserveNullAttributesOnUpdate() {
            // Arrange
            final TestEntity original = new TestEntity("pres-pk", "pres-sk", "original");
            original.setGsiPk("gsi-preserved");
            repository.save(original);
            
            // Act - update without gsiPk (null)
            final TestEntity partial = new TestEntity("pres-pk", "pres-sk", "updated");
            repository.update(partial);
            
            // Assert - gsiPk should be preserved
            final Optional<TestEntity> result = repository.findById(buildKey("pres-pk", "pres-sk"));
            assertThat(result).isPresent()
                .hasValueSatisfying(e -> {
                    assertThat(e.getData()).isEqualTo("updated");
                    assertThat(e.getGsiPk()).isEqualTo("gsi-preserved"); // Preserved
                });
        }
        
        @Test
        void shouldPreserveNullListOnUpdate() {
            // Arrange - save entity with List
            final TestEntity original = new TestEntity("list-pk", "list-sk", "data");
            original.setTags(List.of("tag1", "tag2", "tag3"));
            original.setGsiPk("gsi-value");
            repository.save(original);
            
            // Act - update with null List (should preserve due to @DynamoDbIgnoreNulls)
            final TestEntity update = new TestEntity("list-pk", "list-sk", "updated-data");
            update.setGsiPk("gsi-updated");
            // tags is null
            repository.update(update);
            
            // Assert - List should be preserved due to @DynamoDbIgnoreNulls annotation
            final Optional<TestEntity> result = repository.findById(buildKey("list-pk", "list-sk"));
            assertThat(result).isPresent()
                .hasValueSatisfying(e -> {
                    assertThat(e.getData()).isEqualTo("updated-data");
                    assertThat(e.getGsiPk()).isEqualTo("gsi-updated");
                    assertThat(e.getTags()).isNotNull()
                        .containsExactly("tag1", "tag2", "tag3"); // Preserved
                });
        }
        
        @Test
        void shouldPreserveNullMapOnUpdate() {
            // Arrange - save entity with Map
            final TestEntity original = new TestEntity("map-pk", "map-sk", "data");
            final Map<String, String> attrs = new HashMap<>();
            attrs.put("key1", "value1");
            attrs.put("key2", "value2");
            original.setAttributes(attrs);
            original.setGsiPk("gsi-value");
            repository.save(original);
            
            // Act - update with null Map (should preserve due to @DynamoDbIgnoreNulls)
            final TestEntity update = new TestEntity("map-pk", "map-sk", "updated-data");
            update.setGsiPk("gsi-updated");
            // attributes is null
            repository.update(update);
            
            // Assert - Map should be preserved due to @DynamoDbIgnoreNulls annotation
            final Optional<TestEntity> result = repository.findById(buildKey("map-pk", "map-sk"));
            assertThat(result).isPresent()
                .hasValueSatisfying(e -> {
                    assertThat(e.getData()).isEqualTo("updated-data");
                    assertThat(e.getGsiPk()).isEqualTo("gsi-updated");
                    assertThat(e.getAttributes()).isNotNull()
                        .hasSize(2)
                        .containsEntry("key1", "value1")
                        .containsEntry("key2", "value2"); // Preserved
                });
        }
        
        @Test
        void shouldPreserveBothListAndMapOnUpdate() {
            // Arrange - save entity with both List and Map
            final TestEntity original = new TestEntity("complex-pk", "complex-sk", "original");
            original.setTags(List.of("alpha", "beta"));
            final Map<String, String> attrs = new HashMap<>();
            attrs.put("color", "blue");
            attrs.put("size", "large");
            original.setAttributes(attrs);
            repository.save(original);
            
            // Act - update only data field, null List and Map
            final TestEntity update = new TestEntity("complex-pk", "complex-sk", "modified");
            repository.update(update);
            
            // Assert - both List and Map should be preserved due to @DynamoDbIgnoreNulls
            final Optional<TestEntity> result = repository.findById(buildKey("complex-pk", "complex-sk"));
            assertThat(result).isPresent()
                .hasValueSatisfying(e -> {
                    assertThat(e.getData()).isEqualTo("modified");
                    assertThat(e.getTags()).isNotNull()
                        .containsExactly("alpha", "beta"); // Preserved
                    assertThat(e.getAttributes()).isNotNull()
                        .containsEntry("color", "blue")
                        .containsEntry("size", "large"); // Preserved
                });
        }
        
        @Test
        void shouldOverwriteListAndMapOnSave() {
            // Arrange - save entity with List and Map
            final TestEntity original = new TestEntity("ovr-pk", "ovr-sk", "original");
            original.setTags(List.of("old1", "old2"));
            original.setAttributes(Map.of("old", "value"));
            repository.save(original);
            
            // Act - save (not update) with null List and Map
            final TestEntity newVersion = new TestEntity("ovr-pk", "ovr-sk", "new");
            repository.save(newVersion);
            
            // Assert - List and Map should be null (overwritten by save)
            final Optional<TestEntity> result = repository.findById(buildKey("ovr-pk", "ovr-sk"));
            assertThat(result).isPresent()
                .hasValueSatisfying(e -> {
                    assertThat(e.getData()).isEqualTo("new");
                    assertThat(e.getTags()).isNull(); // Overwritten
                    assertThat(e.getAttributes()).isNull(); // Overwritten
                });
        }
    }

    @Nested
    class PaginationIntegrationTests {

        @Test
        void shouldReturnNullLastEvaluatedKeyWhenNoMorePages() {
            // Arrange - create a small number of items less than the limit
            List<TestEntity> items = IntStream.range(0, 3)
                .mapToObj(i -> new TestEntity("pg-pk-" + i, "pg-sk-" + i, "data" + i))
                .collect(Collectors.toList());
            items.forEach(repository::save);

            // Act - request a page with limit larger than total items so there are no more pages
            EnhancedDynamoRepository.ScanResult<TestEntity> result = repository.findAll(10, null, null);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.getItems()).hasSize(items.size());
            assertThat(result.getLastEvaluatedKey()).isNull();
        }

        @Test
        void shouldReturnRemainingItemsWhenUsingExclusiveStartKeyAndThenNullLastEvaluatedKey() {
            // Arrange - create 4 items
            List<TestEntity> items = IntStream.range(0, 4)
                .mapToObj(i -> new TestEntity("pg2-pk-" + i, "pg2-sk-" + i, "data" + i))
                .collect(Collectors.toList());
            items.forEach(repository::save);

            // Act - first call with limit=3 should return 3 items and a non-null lastEvaluatedKey
            EnhancedDynamoRepository.ScanResult<TestEntity> first = repository.findAll(3, null, null);

            // Assert first page
            assertThat(first).isNotNull();
            assertThat(first.getItems()).hasSize(3);
            assertThat(first.getLastEvaluatedKey()).isNotNull();

            // Act - second call using exclusiveStartKey from first page and a larger limit
            Map<String, AttributeValue> exclusiveStartKey = first.getLastEvaluatedKey();
            EnhancedDynamoRepository.ScanResult<TestEntity> second = repository.findAll(10, exclusiveStartKey, null);

            // Assert second page returns remaining items (< limit) and lastEvaluatedKey is null
            assertThat(second).isNotNull();
            assertThat(second.getItems()).hasSize(items.size() - 3);
            assertThat(second.getLastEvaluatedKey()).isNull();
        }
    }
    
}