package com.inttra.mercury.cloudsdk.database.impl;

import com.inttra.mercury.cloudsdk.database.api.id.DefaultCompositeKey;
import com.inttra.mercury.cloudsdk.database.integration.BaseDynamoIT;
import com.inttra.mercury.cloudsdk.database.integration.TestEntity;
import com.inttra.mercury.cloudsdk.database.integration.TestRepositoryConfig;
import com.inttra.mercury.cloudsdk.database.model.CloudAttributeValue;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.model.Page;
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition;
import software.amazon.awssdk.services.dynamodb.model.CreateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.GlobalSecondaryIndex;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.Projection;
import software.amazon.awssdk.services.dynamodb.model.ProvisionedThroughput;
import software.amazon.awssdk.services.dynamodb.model.ResourceInUseException;
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Slf4j
@Tag("integration")
class RepositoryQueryIT extends BaseDynamoIT {
    
    private static EnhancedDynamoRepository<TestEntity, DefaultCompositeKey<String, String>> enhancedRepo;
    private static StandardDynamoRepository<TestEntity, DefaultCompositeKey<String, String>> standardRepo;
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
        
        final TableSchema<TestEntity> schema = TableSchema.fromBean(TestEntity.class);
        
        enhancedRepo = new EnhancedDynamoRepository<>(
            dynamoDbClient,
            DynamoDbEnhancedClient.builder().dynamoDbClient(dynamoDbClient).build(),
            "TestTable",
            TestEntity.class,
            TestRepositoryConfig.create(TestEntity.class)
        );
        standardRepo = new StandardDynamoRepository<>(
            dynamoDbClient,
            "TestTable",
            schema,
            TestRepositoryConfig.create(TestEntity.class)
        );
    }
    
    @AfterEach
    void cleanupTestData() {
        enhancedRepo.findAll().forEach(enhancedRepo::delete);
        standardRepo.findAll().forEach(standardRepo::delete);
    }
    
    @Nested
    class QueryWithConsistentReadTests {
        
        @ParameterizedTest
        @CsvSource({
            "true, pk1, sk1, data1",
            "false, pk2, sk2, data2"
        })
        void shouldQueryWithConsistentReadFlag(final boolean consistentRead, final String pk, final String sk, final String data) {
            // Arrange
            final TestEntity entity = new TestEntity(pk, sk, data);
            enhancedRepo.save(entity);
            standardRepo.save(entity);
            
            final DefaultQuerySpec spec = DefaultQuerySpec.builder()
                .tableName("TestTable")
                .partitionKeyName("pk")
                .partitionKeyValue(CloudAttributeValue.ofString(pk))
                .sortKeyName("sk")
                .sortKeyCondition("=")
                .sortKeyValue(CloudAttributeValue.ofString(sk))
                .consistentRead(consistentRead)
                .build();
            
            // Act
            final List<TestEntity> enhancedResults = enhancedRepo.query(spec);
            final List<TestEntity> standardResults = standardRepo.query(spec);
            
            // Assert
            assertThat(enhancedResults)
                .hasSize(1)
                .first()
                .extracting(TestEntity::getPartitionKey, TestEntity::getSortKey, TestEntity::getData)
                .containsExactly(pk, sk, data);
            
            assertThat(standardResults)
                .hasSize(1)
                .first()
                .extracting(TestEntity::getPartitionKey, TestEntity::getSortKey, TestEntity::getData)
                .containsExactly(pk, sk, data);
        }
    }
    
    @Nested
    class QueryWithRawExpressionTests {
        
        @ParameterizedTest
        @CsvSource({
            "pk1, sk1, #partitionKey = :pk and #sortKey = :sk",
            "pk2, sk2, #partitionKey = :pk and #sortKey = :sk"
        })
        void shouldQueryWithRawExpression(String pk, String sk, String queryExpression) {
            // Arrange 
            final TestEntity entity = new TestEntity(pk, sk, "data");
            standardRepo.save(entity);
            
            final Map<String, String> attributeNames = new HashMap<>();
            attributeNames.put("#partitionKey", "pk");
            attributeNames.put("#sortKey", "sk");
            
            final Map<String, CloudAttributeValue> attributeValues = new HashMap<>();
            attributeValues.put(":pk", CloudAttributeValue.ofString(pk));
            attributeValues.put(":sk", CloudAttributeValue.ofString(sk));
            
            final DefaultQuerySpec spec = DefaultQuerySpec.builder()
                .tableName("TestTable")
                .partitionKeyName("pk")
                .partitionKeyValue(CloudAttributeValue.ofString(pk))
                .sortKeyName("sk")
                .sortKeyCondition("=")
                .sortKeyValue(CloudAttributeValue.ofString(sk))
                .queryExpression(queryExpression)
                .filterExpressions(attributeNames)
                .expressionAttributeValues(attributeValues)
                .build();
            
            // Act
            List<TestEntity> standardResults = standardRepo.query(spec);
            
            // Assert
            assertThat(standardResults)
                .extracting(TestEntity::getPartitionKey)
                .contains(pk);
        }        
        
        
        @ParameterizedTest
        @CsvSource({
            "pk1, sk1, data1, #pk = :pk and #sk = :sk",
            "pk2, sk2, data2, #pk = :pk and #sk = :sk"
        })
        void shouldQueryWithRawExpression(final String pk, final String sk, final String data, final String queryExpression) {
            // Arrange
            final TestEntity entity = new TestEntity(pk, sk, data);
            standardRepo.save(entity);
            
            final Map<String, String> attributeNames = new HashMap<>();
            attributeNames.put("#pk", "pk");
            attributeNames.put("#sk", "sk");
            
            final Map<String, CloudAttributeValue> attributeValues = new HashMap<>();
            attributeValues.put(":pk", CloudAttributeValue.ofString(pk));
            attributeValues.put(":sk", CloudAttributeValue.ofString(sk));
            
            final DefaultQuerySpec spec = DefaultQuerySpec.builder()
                .tableName("TestTable")
                .partitionKeyName("pk")
                .partitionKeyValue(CloudAttributeValue.ofString(pk))
                .sortKeyName("sk")
                .sortKeyCondition("=")
                .sortKeyValue(CloudAttributeValue.ofString(sk))
                .queryExpression(queryExpression)
                .filterExpressions(attributeNames)
                .expressionAttributeValues(attributeValues)
                .build();
            
            // Act
            final List<TestEntity> standardResults = standardRepo.query(spec);
            
            // Assert
            assertThat(standardResults)
                .hasSize(1)
                .first()
                .extracting(TestEntity::getPartitionKey, TestEntity::getSortKey, TestEntity::getData)
                .containsExactly(pk, sk, data);
        }
    }
    
    @Nested
    class QueryWithIndexTests {
        
        @ParameterizedTest
        @CsvSource({
            "gpk1, gsk1, data1, GSI1",
            "gpk2, gsk2, data2, GSI1"
        })
        void shouldQueryUsingIndex(final String gsiPk, final String gsiSk, final String data, final String indexName) {
            // Arrange
            final TestEntity entity = new TestEntity("pk_dummy", "sk_dummy", data);
            entity.setGsiPk(gsiPk); 
            entity.setGsiSk(gsiSk);
            System.out.println("Saving entity: " + entity);
            standardRepo.save(entity);
            
            List<TestEntity> allEntities = standardRepo.findAll();
            System.out.println(allEntities);
            
            final DefaultQuerySpec spec = DefaultQuerySpec.builder()
                .tableName("TestTable")
                .partitionKeyName("gsi_pk")
                .partitionKeyValue(CloudAttributeValue.ofString(gsiPk))
                .sortKeyName("gsi_sk")
                .sortKeyCondition("=")
                .sortKeyValue(CloudAttributeValue.ofString(gsiSk))
                .indexName(indexName)
                .build();
            
            // Act
            final List<TestEntity> results = standardRepo.query(spec);
            
            // Assert
            assertThat(results)
                .hasSize(1)
                .first()
                .extracting(TestEntity::getGsiPk, TestEntity::getGsiSk, TestEntity::getData)
                .containsExactly(gsiPk, gsiSk, data);
        }
    }
    
    @Nested
    class QueryWithLimitTests {
        
        @ParameterizedTest
        @CsvSource({
            "pk1, sk1, data1",
            "pk1, sk2, data2",
            "pk1, sk3, data3"
        })
        void shouldRespectLimit(final String pk, final String sk, final String data) {
            // Arrange
            standardRepo.save(new TestEntity(pk, "sk1", "data1"));
            standardRepo.save(new TestEntity(pk, "sk2", "data2"));
            standardRepo.save(new TestEntity(pk, "sk3", "data3"));
            
            final DefaultQuerySpec spec = DefaultQuerySpec.builder()
                .tableName("TestTable")
                .partitionKeyName("pk")
                .partitionKeyValue(CloudAttributeValue.ofString(pk))
                .limit(2)
                .build();
            
            // Act
            final List<TestEntity> results = standardRepo.query(spec);
            
            // Assert
            assertThat(results).hasSize(2);
            assertThat(results).extracting(TestEntity::getPartitionKey).containsOnly(pk);
        }
    }
    
    @Nested
    class QueryWithScanDirectionTests {
        
        @ParameterizedTest
        @CsvSource({
            "true",
            "false"
        })
        void shouldRespectScanDirection(final boolean scanForward) {
            // Arrange
            standardRepo.save(new TestEntity("pk1", "sk1", "data1"));
            standardRepo.save(new TestEntity("pk1", "sk2", "data2"));
            
            final DefaultQuerySpec spec = DefaultQuerySpec.builder()
                .tableName("TestTable")
                .partitionKeyName("pk")
                .partitionKeyValue(CloudAttributeValue.ofString("pk1"))
                .scanForward(scanForward)
                .build();
            
            // Act
            final List<TestEntity> results = standardRepo.query(spec);
            
            // Assert
            assertThat(results).isNotEmpty();
        }
    }
    
    @Nested
    class QueryWithFilterExpressionTests {
        
        @ParameterizedTest
        @CsvSource({
            "pk1, sk1, data1, #data = :data",
            "pk1, sk2, data2, #data = :data"
        })
        void shouldApplyFilterExpression(final String pk, final String sk, final String data, final String filterExpression) {
            // Arrange
            standardRepo.save(new TestEntity(pk, sk, data));
            standardRepo.save(new TestEntity(pk, "sk3", "other"));
            
            final Map<String, String> attributeNames = new HashMap<>();
            attributeNames.put("#data", "data");
            
            final Map<String, CloudAttributeValue> attributeValues = new HashMap<>();
            attributeValues.put(":data", CloudAttributeValue.ofString(data));
            
            final DefaultQuerySpec spec = DefaultQuerySpec.builder()
                .tableName("TestTable")
                .partitionKeyName("pk")
                .partitionKeyValue(CloudAttributeValue.ofString(pk))
                .filterExpressions(attributeNames)
                .expressionAttributeValues(attributeValues)
                .filterExpression(filterExpression)
                .build();
            
            // Act
            final List<TestEntity> results = standardRepo.query(spec);
            
            // Assert
            assertThat(results)
                .hasSize(1)
                .first()
                .extracting(TestEntity::getData)
                .isEqualTo(data);
        }
    }
    
    
    @Nested
    class QueryEdgeCaseTests {
        
        @ParameterizedTest
        @CsvSource({
            ", sk1, data1", // null partition key
            "pk1, , data2", // null sort key
            "pk1, sk1, "    // null data
        })
        void shouldHandleNullOrMissingAttributes(final String pk, final String sk, final String data) {
            // Arrange & Act & Assert
            if (pk == null || sk == null) {
                final TestEntity entity = new TestEntity(pk, sk, data);
                // When pk or sk is null, saving will fail with IllegalStateException or DynamoDbException
                assertThatThrownBy(() -> standardRepo.save(entity))
                    .satisfies(ex -> {
                        assertThat(ex)
                            .isInstanceOfAny(
                                IllegalStateException.class, 
                                IllegalArgumentException.class,
                                software.amazon.awssdk.services.dynamodb.model.DynamoDbException.class
                            );
                    });
            } else {
                // When pk and sk are present, null data should be fine
                final TestEntity entity = new TestEntity(pk, sk, data);
                standardRepo.save(entity);
                final DefaultQuerySpec spec = DefaultQuerySpec.builder()
                    .tableName("TestTable")
                    .partitionKeyName("pk")
                    .partitionKeyValue(CloudAttributeValue.ofString(pk))
                    .sortKeyName("sk")
                    .sortKeyValue(CloudAttributeValue.ofString(sk))
                    .build();
                
                final List<TestEntity> results = standardRepo.query(spec);
                assertThat(results).isNotEmpty();
            }
        }
    }
    
    @Nested
    class QueryWithIndexPartitionOnlyTests {
        
        @ParameterizedTest
        @CsvSource({
            "gpk1, data1, GSI1",
            "gpk2, data2, GSI1"
        })
        void shouldQueryUsingIndexPartitionOnly(final String gsiPk, final String data, final String indexName) {
            // Arrange
            final TestEntity entity = new TestEntity("pk_dummy", "sk_dummy", data);
            entity.setGsiPk(gsiPk);
            entity.setGsiSk("gsk_any");
            standardRepo.save(entity);
            
            final DefaultQuerySpec spec = DefaultQuerySpec.builder()
                .tableName("TestTable")
                .partitionKeyName("gsi_pk")
                .partitionKeyValue(CloudAttributeValue.ofString(gsiPk))
                .indexName(indexName)
                .build();
            
            // Act
            final List<TestEntity> results = standardRepo.query(spec);
            
            // Assert
            assertThat(results)
                .isNotEmpty()
                .extracting(TestEntity::getGsiPk)
                .contains(gsiPk);
        }
    }
    
    @Nested
    class QueryWithNonExistentGsiTests {
        
        @ParameterizedTest
        @CsvSource({
            "gpk_missing, GSI1"
        })
        void shouldReturnEmptyForNonExistentGsi(final String gsiPk, final String indexName) {
            // Arrange: No entity saved with this GSI PK
            
            final DefaultQuerySpec spec = DefaultQuerySpec.builder()
                .tableName("TestTable")
                .partitionKeyName("gsi_pk")
                .partitionKeyValue(CloudAttributeValue.ofString(gsiPk))
                .indexName(indexName)
                .build();
            
            // Act
            final List<TestEntity> results = standardRepo.query(spec);
            
            // Assert
            assertThat(results).isEmpty();
        }
    }
    
    @Nested
    class QueryWithComplexFilterTests {
        
        @ParameterizedTest
        @MethodSource("complexFilterExpressions")
        void shouldApplyComplexFilterExpression(final String pk, final String sk, final String data, final String filterExpression) {
            // Arrange
            standardRepo.save(new TestEntity(pk, sk, data));
            standardRepo.save(new TestEntity(pk, "sk3", "other"));
            
            final Map<String, String> attributeNames = new HashMap<>();
            attributeNames.put("#data", "data");
            attributeNames.put("#pk", "pk");
            
            final Map<String, CloudAttributeValue> attributeValues = new HashMap<>();
            attributeValues.put(":pkval", CloudAttributeValue.ofString(pk));
            if (filterExpression.contains(":data")) {
                attributeValues.put(":data", CloudAttributeValue.ofString("other"));
            }
            if (filterExpression.contains(":prefix")) {
                attributeValues.put(":prefix", CloudAttributeValue.ofString("data"));
            }
            System.out.println("filterExpression: [" + filterExpression + "]");
            
            final DefaultQuerySpec spec = DefaultQuerySpec.builder()
                .tableName("TestTable")
                .partitionKeyName("pk")
                .partitionKeyValue(CloudAttributeValue.ofString(pk))
                .filterExpressions(attributeNames)
                .expressionAttributeValues(attributeValues)
                .filterExpression(filterExpression)
                .queryExpression("#pk = :pkval")
                .build();
            
            // Act
            final List<TestEntity> results = standardRepo.query(spec);
            
            // Assert
            assertThat(results).isNotEmpty();
        }
        
        private static Stream<Arguments> complexFilterExpressions() {
            return Stream.of(
                Arguments.of("pk1", "sk1", "data1", "#data <> :data"),
                Arguments.of("pk1", "sk1", "data1", "begins_with(#data, :prefix)")
            );
        }       
        
    }
    
    @Nested
    class EnhancedRepoQueryWithFilterExpressionTests {
        
        @ParameterizedTest
        @CsvSource({
            "pk1, sk1, data1, #data = :data",
            "pk1, sk2, data2, #data = :data"
        })
        void shouldApplyFilterExpression(final String pk, final String sk, final String data, final String filterExpression) {
            // Arrange
            enhancedRepo.save(new TestEntity(pk, sk, data));
            enhancedRepo.save(new TestEntity(pk, "sk3", "other"));
            
            final Map<String, String> attributeNames = new HashMap<>();
            attributeNames.put("#data", "data"); // Only non-key attribute
            
            final Map<String, CloudAttributeValue> attributeValues = new HashMap<>();
            attributeValues.put(":data", CloudAttributeValue.ofString(data));
                       
            System.out.println("filterExpression: [" + filterExpression + "]");
            
            final DefaultQuerySpec spec = DefaultQuerySpec.builder()
                .tableName("TestTable")
                .partitionKeyName("pk")
                .partitionKeyValue(CloudAttributeValue.ofString(pk))
                .filterExpressions(attributeNames)
                .expressionAttributeValues(attributeValues)
                .filterExpression(filterExpression) 
                .build();
            
            // Act
            final List<TestEntity> results = enhancedRepo.query(spec);
            
            // Assert
            assertThat(results)
                .hasSize(1)
                .first()
                .extracting(TestEntity::getData)
                .isEqualTo(data);
        }
    }
    
    @Nested
    class EnhancedRepoQueryByPartitionAndSortKeyTests {
        @ParameterizedTest
        @CsvSource({
            "pk1, sk1, data1",
            "pk1, sk2, data2"
        })
        void shouldQueryByPartitionKey(final String pk, final String sk, final String data) {
            // Arrange
            enhancedRepo.save(new TestEntity(pk, sk, data));
            enhancedRepo.save(new TestEntity(pk, "sk3", "other"));
            
            final DefaultQuerySpec spec = DefaultQuerySpec.builder()
                .tableName("TestTable")
                .partitionKeyName("pk")
                .partitionKeyValue(CloudAttributeValue.ofString(pk))
                .build();
            
            // Act
            final List<TestEntity> results = enhancedRepo.query(spec);
            
            // Assert
            assertThat(results)
                .extracting(TestEntity::getPartitionKey)
                .contains(pk);
        }
        
        @ParameterizedTest
        @CsvSource({
            "pk1, sk1, data1",
            "pk2, sk2, data2"
        })
        void shouldQueryByPartitionAndSortKey(final String pk, final String sk, final String data) {
            // Arrange
            enhancedRepo.save(new TestEntity(pk, sk, data));
            
            final DefaultQuerySpec spec = DefaultQuerySpec.builder()
                .tableName("TestTable")
                .partitionKeyName("pk")
                .partitionKeyValue(CloudAttributeValue.ofString(pk))
                .sortKeyName("sk")
                .sortKeyCondition("=")
                .sortKeyValue(CloudAttributeValue.ofString(sk))
                .build();
            
            // Act
            final List<TestEntity> results = enhancedRepo.query(spec);
            
            // Assert
            assertThat(results)
                .hasSize(1)
                .first()
                .extracting(TestEntity::getPartitionKey, TestEntity::getSortKey, TestEntity::getData)
                .containsExactly(pk, sk, data);
        }
    }
    
    @Nested
    class EnhancedQueryWithLimitTests {
        @ParameterizedTest
        @CsvSource({
            "pk1, sk1, data1",
            "pk1, sk2, data2",
            "pk1, sk3, data3"
        })
        void shouldRespectLimit(final String pk, final String sk, final String data) {
            // Arrange
            enhancedRepo.save(new TestEntity(pk, "sk1", "data1"));
            enhancedRepo.save(new TestEntity(pk, "sk2", "data2"));
            enhancedRepo.save(new TestEntity(pk, "sk3", "data3"));
            
            final DefaultQuerySpec spec = DefaultQuerySpec.builder()
                .tableName("TestTable")
                .partitionKeyName("pk")
                .partitionKeyValue(CloudAttributeValue.ofString(pk))
                .limit(2)
                .build();
            
            // Act: fetch only the first page to respect the limit
            final List<TestEntity> firstPageResults =
                StreamSupport.stream(enhancedRepo.queryPages(spec).spliterator(), false)
                    .findFirst()
                    .map(Page::items)
                    .orElse(List.of());
            
            // Assert
            assertThat(firstPageResults).hasSize(2);
            assertThat(firstPageResults).extracting(TestEntity::getPartitionKey).containsOnly(pk);
        }
    }
    
    @Nested
    class EnhancedQueryWithScanDirectionTests {
        @ParameterizedTest
        @CsvSource({
            "true",
            "false"
        })
        void shouldRespectScanDirection(final boolean scanForward) {
            // Arrange
            enhancedRepo.save(new TestEntity("pk1", "sk1", "data1"));
            enhancedRepo.save(new TestEntity("pk1", "sk2", "data2"));
            
            final DefaultQuerySpec spec = DefaultQuerySpec.builder()
                .tableName("TestTable")
                .partitionKeyName("pk")
                .partitionKeyValue(CloudAttributeValue.ofString("pk1"))
                .scanForward(scanForward)
                .build();
            
            // Act
            final List<TestEntity> results = enhancedRepo.query(spec);
            
            // Assert
            assertThat(results).isNotEmpty();
        }
    }
    
    @Nested
    class EnhancedQueryWithNonExistentKeyTests {
        @ParameterizedTest
        @CsvSource({
            "nonexistent_pk"
        })
        void shouldReturnEmptyForNonExistentKey(final String pk) {
            // Arrange: No entity saved with this PK
            
            final DefaultQuerySpec spec = DefaultQuerySpec.builder()
                .tableName("TestTable")
                .partitionKeyName("pk")
                .partitionKeyValue(CloudAttributeValue.ofString(pk))
                .build();
            
            // Act
            final List<TestEntity> results = enhancedRepo.query(spec);
            
            // Assert
            assertThat(results).isEmpty();
        }
    }
    
    @Nested
    class EnhancedQueryWithIndexTests {
        @ParameterizedTest
        @CsvSource({
            "gpk1, gsk1, data1, GSI1",
            "gpk2, gsk2, data2, GSI1"
        })
        void shouldQueryUsingIndex(final String gsiPk, final String gsiSk, final String data, final String indexName) {
            // Arrange
            final TestEntity entity = new TestEntity("pk_dummy", "sk_dummy", data);
            entity.setGsiPk(gsiPk);
            entity.setGsiSk(gsiSk);
            enhancedRepo.save(entity);
            
            final DefaultQuerySpec spec = DefaultQuerySpec.builder()
                .tableName("TestTable")
                .partitionKeyName("gsiPk") // <-- Java property name!
                .partitionKeyValue(CloudAttributeValue.ofString(gsiPk))
                .sortKeyName("gsiSk") // <-- Java property name!
                .sortKeyCondition("=")
                .sortKeyValue(CloudAttributeValue.ofString(gsiSk))
                .indexName(indexName)
                .build();
            
            // Act
            final List<TestEntity> results = enhancedRepo.query(spec);
            
            // Assert
            assertThat(results)
                .hasSize(1)
                .first()
                .extracting(TestEntity::getGsiPk, TestEntity::getGsiSk, TestEntity::getData)
                .containsExactly(gsiPk, gsiSk, data);
        }
    }
    
    private static void createTableIfNotExists() {
        try {
            dynamoDbClient.describeTable(r -> r.tableName(TEST_TABLE_NAME));
            log.info("Table {} already exists", TEST_TABLE_NAME);
        } catch (ResourceNotFoundException e) {
            try {
                dynamoDbClient.createTable(CreateTableRequest.builder()
                    .tableName(TEST_TABLE_NAME)
                    .keySchema(
                        KeySchemaElement.builder().attributeName("pk").keyType(KeyType.HASH).build(),
                        KeySchemaElement.builder().attributeName("sk").keyType(KeyType.RANGE).build())
                    .attributeDefinitions(
                        AttributeDefinition.builder().attributeName("pk").attributeType(ScalarAttributeType.S).build(),
                        AttributeDefinition.builder().attributeName("sk").attributeType(ScalarAttributeType.S).build(),
                        AttributeDefinition.builder().attributeName("gsi_pk").attributeType(ScalarAttributeType.S).build(),
                        AttributeDefinition.builder().attributeName("gsi_sk").attributeType(ScalarAttributeType.S).build())
                    .globalSecondaryIndexes(
                        GlobalSecondaryIndex.builder()
                            .indexName("GSI1")
                            .keySchema(
                                KeySchemaElement.builder().attributeName("gsi_pk").keyType(KeyType.HASH).build(),
                                KeySchemaElement.builder().attributeName("gsi_sk").keyType(KeyType.RANGE).build()
                            )
                            .projection(Projection.builder()
                                .projectionType("ALL")
                                .build())
                            .provisionedThroughput(
                                ProvisionedThroughput.builder().readCapacityUnits(5L).writeCapacityUnits(5L).build()
                            )
                            .build()
                    )
                    .provisionedThroughput(
                        ProvisionedThroughput.builder().readCapacityUnits(5L).writeCapacityUnits(5L).build())
                    .build());
                
                log.info("Table {} created successfully", TEST_TABLE_NAME);
            } catch (ResourceInUseException ignored) {
                log.info("Table {} is being created by another thread", TEST_TABLE_NAME);
            }
        }
    }
}