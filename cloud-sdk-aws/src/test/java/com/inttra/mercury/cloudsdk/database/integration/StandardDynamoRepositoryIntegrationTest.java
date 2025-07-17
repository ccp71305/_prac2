package com.inttra.mercury.cloudsdk.database.integration;

import com.inttra.mercury.cloudsdk.database.api.QuerySpec;
import com.inttra.mercury.cloudsdk.database.impl.DefaultQuerySpec;
import com.inttra.mercury.cloudsdk.database.impl.StandardDynamoRepository;
import com.inttra.mercury.cloudsdk.database.model.CloudAttributeValue;
import com.inttra.mercury.cloudsdk.database.model.ReflectionEntityMapper;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition;
import software.amazon.awssdk.services.dynamodb.model.CreateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.ProvisionedThroughput;
import software.amazon.awssdk.services.dynamodb.model.ResourceInUseException;
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@Slf4j
class StandardDynamoRepositoryIntegrationTest extends BaseDynamoIntegrationTest {
    
    private static StandardDynamoRepository<TestEntity> repository;
    
    private static final String TEST_TABLE_NAME = "TestTable";
    
    @BeforeAll
    static void setupTableAndRepo() {
        createTableIfNotExists();
        
        log.info("Waiting for table to become ACTIVE...");
        while (true) {
            final String status = dynamoDbClient.describeTable(r -> r.tableName(TEST_TABLE_NAME))
                .table().tableStatusAsString();
            log.debug("Current table status: {}", status);
            if ("ACTIVE".equals(status)) break;
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                log.error("Interrupted while waiting for table to become ACTIVE", e);
                Thread.currentThread().interrupt();
                throw new RuntimeException("Interrupted during table setup", e);
            }
        }
        log.info("Table is ACTIVE.");
        
        repository = createRepository(TestEntity.class, TEST_TABLE_NAME, "pk", "sk");
        log.info("StandardDynamoRepository initialized.");
    }
    
    /**
     * Utility method to create a StandardDynamoRepository with the correct key names.
     *
     * @param entityClass the entity class
     * @param tableName the DynamoDB table name
     * @param partitionKeyName the partition key attribute name
     * @param sortKeyName the sort key attribute name (nullable)
     * @param <E> the entity type
     * @return a StandardDynamoRepository instance
     */
    private static <E> StandardDynamoRepository<E> createRepository(
        final Class<E> entityClass,
        final String tableName,
        final String partitionKeyName,
        final String sortKeyName) {
        
        final ReflectionEntityMapper<E> mapper = new ReflectionEntityMapper<>(entityClass, partitionKeyName, sortKeyName);
        return new StandardDynamoRepository<>(
            dynamoDbClient,
            tableName,
            mapper,
            TestRepositoryConfig.create(entityClass)
        );
    }
    
    @AfterAll
    static void cleanupTable() {
        try {
            dynamoDbClient.deleteTable(r -> r.tableName(TEST_TABLE_NAME));
            log.info("Test table deleted successfully");
        } catch (Exception e) {
            log.warn("Error cleaning up test table", e);
        }
    }
    
    @AfterEach
    void cleanupTestData() {
        try {
            List<TestEntity> allItems = repository.findAll();
            if (allItems != null) {
                for (TestEntity item : allItems) {
                    if (item != null && item.getPk() != null) {
                        try {
                            repository.delete(item);
                        } catch (Exception e) {
                            log.warn("Failed to delete item: {}", item, e);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Error cleaning up test data", e);
        }
    }
    
    @Test
    void testSaveAndFindById() {
        // Arrange
        TestEntity entity = new TestEntity("test-pk", "test-sk", "test-data");
        repository.save(entity);
        
        // Act
        Optional<TestEntity> found = repository.findById(entity.getPk(), entity.getSk());
        
        // Assert
        assertThat(found)
            .isPresent()
            .hasValueSatisfying(e -> {
                assertThat(e.getPk()).isEqualTo(entity.getPk());
                assertThat(e.getSk()).isEqualTo(entity.getSk());
                assertThat(e.getData()).isEqualTo(entity.getData());
            });
    }
    
    @Test
    void testDelete() {
        // Arrange
        TestEntity entity = new TestEntity("delete-pk", "delete-sk", "delete-data");
        repository.save(entity);
        
        // Act
        repository.delete(entity);
        
        // Assert
        Optional<TestEntity> found = repository.findById(entity.getPk(), entity.getSk());
        assertThat(found).isEmpty();
    }
    
    @Test
    void testFindAll() {
        // Arrange
        List<TestEntity> testEntities = IntStream.range(0, 5)
            .mapToObj(i -> new TestEntity("pk" + i, "sk" + i, "data" + i))
            .toList();
        testEntities.forEach(repository::save);
        
        // Act
        List<TestEntity> allItems = repository.findAll();
        
        // Assert
        assertThat(allItems).hasSizeGreaterThanOrEqualTo(testEntities.size());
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
            List<TestEntity> result = repository.batchGetByIds(partitionKeys, sortKeys);
            
            // Assert
            assertThat(result)
                .hasSize(2)
                .extracting(TestEntity::getPk, TestEntity::getSk)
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
            List<TestEntity> result = repository.batchGetByIds(partitionKeys, sortKeys);
            
            // Assert
            assertThat(result).isEmpty();
        }
        
        @Test
        void shouldThrowIfPartitionAndSortKeysSizeMismatch() {
            // Arrange
            List<String> partitionKeys = List.of("pk1");
            List<String> sortKeys = List.of("sk1", "sk2");
            
            // Act & Assert
            assertThatThrownBy(() -> repository.batchGetByIds(partitionKeys, sortKeys))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("same size");
        }
        
        @Test
        void shouldThrowIfPartitionKeysIsNull() {
            // Arrange
            List<String> sortKeys = List.of("sk1");
            
            // Act & Assert
            assertThatThrownBy(() -> repository.batchGetByIds(null, sortKeys))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("partitionKeys must not be null");
        }
        
        @Test
        void shouldThrowIfSortKeysIsNull() {
            // Arrange
            List<String> partitionKeys = List.of("pk1");
            
            // Act & Assert
            assertThatThrownBy(() -> repository.batchGetByIds(partitionKeys, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("sortKeys must not be null");
        }
        
        @Test
        void shouldReturnEmptyListForEmptyInput() {
            // Arrange
            List<String> partitionKeys = List.of();
            List<String> sortKeys = List.of();
            
            // Act
            List<TestEntity> result = repository.batchGetByIds(partitionKeys, sortKeys);
            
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
                assertThat(repository.findById(item.getPk(), item.getSk()))
                    .as("Item with pk=%s, sk=%s should be deleted", item.getPk(), item.getSk())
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
            int total = 30;
            List<TestEntity> items = new ArrayList<>();
            for (int i = 0; i < total; i++) {
                items.add(new TestEntity("pk-del-batch", "sk-del-" + i, "data" + i));
            }
            items.forEach(repository::save);
            
            // Act
            repository.batchDelete(items);
            
            // Assert
            for (TestEntity item : items) {
                assertThat(repository.findById(item.getPk(), item.getSk()))
                    .isEmpty();
            }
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
                .extracting(TestEntity::getSk)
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
                .extracting(TestEntity::getSk)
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
    class DateFieldIntegrationTests {
        
        /**
         * Provides a variety of Date values for parameterized tests.
         *
         * @return list of Date values including past, present, future, and null
         */
        static List<Date> dateProvider() {
            return Arrays.asList(
                new Date(0), // Epoch (past)
                new Date(System.currentTimeMillis()), // Now
                new Date(System.currentTimeMillis() + 86400_000L), // Future (1 day ahead)
                null // Null case
            );
        }
        
        /**
         * Verifies that Date fields are persisted and loaded correctly, including null handling.
         *
         * @param testDate the Date value to test
         */
        @ParameterizedTest
        @MethodSource("dateProvider")
        void shouldSaveAndLoadVariousDateValues(Date testDate) {
            // Arrange
            final TestEntity entity = new TestEntity("pk-date", "sk-date-" + (testDate == null ? "null" : testDate.getTime()), "with-date");
            entity.setCreatedAt(testDate);
            
            // Act
            repository.save(entity);
            final Optional<TestEntity> loaded = repository.findById(entity.getPk(), entity.getSk());
            
            // Assert
            assertThat(loaded).isPresent();
            if (testDate == null) {
                assertThat(loaded.get().getCreatedAt()).isNull();
            } else {
                assertThat(loaded.get().getCreatedAt().getTime() / 1000)
                    .isEqualTo(testDate.getTime() / 1000);
            }
        }
        
        /**
         * Verifies round-trip consistency for Date fields.
         */
        @Test
        void shouldPreserveDateFieldOnRoundTrip() {
            // Arrange
            final Date now = new Date();
            final TestEntity entity = new TestEntity("pk-roundtrip", "sk-roundtrip", "data-roundtrip");
            entity.setCreatedAt(now);
            
            // Act
            repository.save(entity);
            final Optional<TestEntity> loaded = repository.findById(entity.getPk(), entity.getSk());
            
            // Assert
            assertThat(loaded).isPresent();
            assertThat(loaded.get().getCreatedAt()).isNotNull();
            assertThat(loaded.get().getCreatedAt().getTime() / 1000)
                .isEqualTo(now.getTime() / 1000);
        }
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
            final java.util.Optional<TestEntity> loaded = repository.findById(entity.getPk(), entity.getSk());
            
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
            final java.util.Optional<TestEntity> loaded = repository.findById(entity.getPk(), entity.getSk());
            
            // Assert
            assertThat(loaded).isPresent();
            if (testValue == null) {
                assertThat(loaded.get().getOffsetDateTime()).isNull();
            } else {
                assertThat(loaded.get().getOffsetDateTime()).isEqualTo(testValue);
            }
        }
    }
    
    private static void createTableIfNotExists() {
        try {
            dynamoDbClient.describeTable(r -> r.tableName(StandardDynamoRepositoryIntegrationTest.TEST_TABLE_NAME));
            log.info("Table {} already exists", StandardDynamoRepositoryIntegrationTest.TEST_TABLE_NAME);
        } catch (ResourceNotFoundException e) {
            try {
                dynamoDbClient.createTable(CreateTableRequest.builder()
                    .tableName(StandardDynamoRepositoryIntegrationTest.TEST_TABLE_NAME)
                    .keySchema(
                        KeySchemaElement.builder().attributeName("pk").keyType(KeyType.HASH).build(),
                        KeySchemaElement.builder().attributeName("sk").keyType(KeyType.RANGE).build())
                    .attributeDefinitions(
                        AttributeDefinition.builder().attributeName("pk").attributeType(ScalarAttributeType.S).build(),
                        AttributeDefinition.builder().attributeName("sk").attributeType(ScalarAttributeType.S).build())
                    .provisionedThroughput(
                        ProvisionedThroughput.builder().readCapacityUnits(5L).writeCapacityUnits(5L).build())
                    .build());
                
                log.info("Table {} created successfully", StandardDynamoRepositoryIntegrationTest.TEST_TABLE_NAME);
            } catch (ResourceInUseException ignored) {
                log.info("Table {} is being created by another thread", StandardDynamoRepositoryIntegrationTest.TEST_TABLE_NAME);
            }
        }
    }
}
