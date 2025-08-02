package com.inttra.mercury.cloudsdk.database.integration;

import com.inttra.mercury.cloudsdk.database.api.QuerySpec;
import com.inttra.mercury.cloudsdk.database.api.id.CompositeKey;
import com.inttra.mercury.cloudsdk.database.impl.DefaultQuerySpec;
import com.inttra.mercury.cloudsdk.database.impl.EnhancedDynamoRepository;
import com.inttra.mercury.cloudsdk.database.model.CloudAttributeValue;
import com.inttra.mercury.cloudsdk.database.model.ReflectionEntityMapper;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition;
import software.amazon.awssdk.services.dynamodb.model.CreateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.ProvisionedThroughput;
import software.amazon.awssdk.services.dynamodb.model.ResourceInUseException;
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@Slf4j
@Tag("integration")
class EnhancedDynamoRepositoryIT extends BaseDynamoIT {
    
    private static final String TEST_TABLE_NAME = "TestTable";
    
    private static EnhancedDynamoRepository<TestEntity, CompositeKey<String, String>> repository;
    
    @BeforeAll
    static void setupTableAndRepo() {
        
        createTableIfNotExists();
        
        log.info("Waiting for table to become ACTIVE...");
        while (true) {
            var status = dynamoDbClient.describeTable(r -> r.tableName("TestTable"))
                .table().tableStatusAsString();
            log.debug("Current table status: {}", status);
            if ("ACTIVE".equals(status)) break;
            try {
                waitFor500ms();
            } catch (InterruptedException e) {
                log.error("Interrupted while waiting for table to become ACTIVE", e);
                Thread.currentThread().interrupt();
                throw new RuntimeException("Interrupted during table setup", e);
            }
        }
        log.info("Table is ACTIVE.");
        
        DynamoDbEnhancedClient enhancedClient = DynamoDbEnhancedClient.builder()
            .dynamoDbClient(dynamoDbClient)
            .build();
        
        repository = createRepository(enhancedClient);
        log.info("Repository initialized.");
    }
    
    private static void waitFor500ms() throws InterruptedException {
        Thread.sleep(500);
    }
    
    @AfterAll
    static void cleanupTable() {
        // Delete the test table after all tests complete
        try {
            dynamoDbClient.deleteTable(r -> r.tableName("TestTable"));
            log.info("Test table deleted successfully");
        } catch (Exception e) {
            log.warn("Error cleaning up test table", e);
        }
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
    }
    
    private static void createTableIfNotExists() {
        try {
            dynamoDbClient.describeTable(r -> r.tableName(EnhancedDynamoRepositoryIT.TEST_TABLE_NAME));
            log.info("Table {} already exists", EnhancedDynamoRepositoryIT.TEST_TABLE_NAME);
        } catch (ResourceNotFoundException e) {
            try {
                dynamoDbClient.createTable(CreateTableRequest.builder()
                    .tableName(EnhancedDynamoRepositoryIT.TEST_TABLE_NAME)
                    .keySchema(
                        KeySchemaElement.builder().attributeName("pk").keyType(KeyType.HASH).build(),
                        KeySchemaElement.builder().attributeName("sk").keyType(KeyType.RANGE).build())
                    .attributeDefinitions(
                        AttributeDefinition.builder().attributeName("pk").attributeType(ScalarAttributeType.S).build(),
                        AttributeDefinition.builder().attributeName("sk").attributeType(ScalarAttributeType.S).build())
                    .provisionedThroughput(
                        ProvisionedThroughput.builder().readCapacityUnits(5L).writeCapacityUnits(5L).build())
                    .build());
                
                log.info("Table {} created successfully", EnhancedDynamoRepositoryIT.TEST_TABLE_NAME);
            } catch (ResourceInUseException ignored) {
                log.info("Table {} is being created by another thread", EnhancedDynamoRepositoryIT.TEST_TABLE_NAME);
            }
        }
    }
    
    private static EnhancedDynamoRepository<TestEntity, CompositeKey<String, String>> createRepository(DynamoDbEnhancedClient enhancedClient) {
        
        final ReflectionEntityMapper<TestEntity, CompositeKey<String, String>> mapper =
            new ReflectionEntityMapper<>(TestEntity.class, "pk", "sk");
        
        return new EnhancedDynamoRepository<>(
            dynamoDbClient,
            enhancedClient,
            TEST_TABLE_NAME,
            TestEntity.class,
            mapper,
            TestRepositoryConfig.create(TestEntity.class)
        );
    }
    
    @Nested
    class CrudOperationTests {
        
        @Test
        void testSaveAndFindById() {
            TestEntity entity = new TestEntity("test-pk", "test-sk", "test-data");
            repository.save(entity);
            
            Optional<TestEntity> found = repository.findById(buildCompositeKey(entity.getPartitionKey(), entity.getSortKey()));
            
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
            
            Optional<TestEntity> found = repository.findById(buildCompositeKey(entity.getPartitionKey(), entity.getSortKey()));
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
                assertThat(repository.findById(buildCompositeKey(e.getPartitionKey(), e.getSortKey())))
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
                assertThat(repository.findById(buildCompositeKey(item.getPartitionKey(), item.getSortKey())))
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
                buildCompositeKey("pk-dup", "sk-dup")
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
                assertThat(repository.findById(buildCompositeKey(entity.getPartitionKey(), entity.getSortKey())))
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
                .mapToObj(i -> buildCompositeKey(partitionKeys.get(i), sortKeys.get(i)))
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
                .mapToObj(i -> buildCompositeKey(partitionKeys.get(i), sortKeys.get(i)))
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
                .mapToObj(i -> buildCompositeKey(
                    i < partitionKeys.size() ? partitionKeys.get(i) : null,
                    i < sortKeys.size() ? sortKeys.get(i) : null
                ))
                .collect(Collectors.toList());
            
            assertThatThrownBy(() -> repository.batchGetByIds(keys))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("partitionKeys must not be null");
        }
        
        @Test
        void shouldThrowIfPartitionKeysIsNull() {
            // Arrange
            List<CompositeKey<String, String>> keys = List.of(
                buildCompositeKey(null, "sk1")
            );
            
            // Act & Assert
            assertThatThrownBy(() -> repository.batchGetByIds(keys))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("partitionKeys must not be null");
        }
        
        @Test
        void shouldThrowIfSortKeysIsNull() {
            // Arrange
            List<CompositeKey<String, String>> keys = List.of(
                buildCompositeKey("pk1", null)
            );
            
            // Act & Assert
            assertThatThrownBy(() -> repository.batchGetByIds(keys))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("partitionKeys must not be null");
        }
        
        @Test
        void shouldReturnEmptyListForEmptyInput() {
            
            // Act
            List<CompositeKey<String, String>> keys = Collections.emptyList();
            List<TestEntity> result = repository.batchGetByIds(keys);
            // Assert
            assertThat(result).isEmpty();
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
                    buildCompositeKey(item.getPartitionKey(), item.getSortKey())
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
                    buildCompositeKey(item.getPartitionKey(), item.getSortKey())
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
                buildCompositeKey(entity.getPartitionKey(), entity.getSortKey())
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
            final Optional<TestEntity> loaded = repository.findById(buildCompositeKey(entity.getPartitionKey(), entity.getSortKey()));
            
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
        final Optional<TestEntity> loaded = repository.findById(buildCompositeKey(entity.getPartitionKey(), entity.getSortKey()));
        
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
            final Optional<TestEntity> loaded = repository.findById(buildCompositeKey(entity.getPartitionKey(), entity.getSortKey()));
            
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
                buildCompositeKey(entity.getPartitionKey(), entity.getSortKey())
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
    
}
