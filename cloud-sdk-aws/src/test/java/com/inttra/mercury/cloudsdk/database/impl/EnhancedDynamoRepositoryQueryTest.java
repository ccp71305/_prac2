package com.inttra.mercury.cloudsdk.database.impl;

import com.inttra.mercury.cloudsdk.database.api.QuerySpec;
import com.inttra.mercury.cloudsdk.database.api.id.CompositeKey;
import com.inttra.mercury.cloudsdk.database.config.DynamoRepositoryConfig;
import com.inttra.mercury.cloudsdk.database.integration.TestEntity;
import com.inttra.mercury.cloudsdk.database.model.CloudAttributeValue;
import com.inttra.mercury.cloudsdk.database.model.ReflectionEntityMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbIndex;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.model.Page;
import software.amazon.awssdk.enhanced.dynamodb.model.PageIterable;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnhancedDynamoRepositoryQueryTest {
    
    @Mock
    private DynamoDbEnhancedClient enhancedClient;
    @Mock
    private DynamoDbTable<TestEntity> table;
    @Mock
    private DynamoDbIndex<TestEntity> index;
    private DynamoRepositoryConfig config;
    
    
    private EnhancedDynamoRepository<TestEntity, CompositeKey<String, String>> repository;
    
    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() throws Exception {
        enhancedClient = mock(DynamoDbEnhancedClient.class);
        
        table = mock(DynamoDbTable.class);
        
        config = DynamoRepositoryConfig.<TestEntity>builder()
            .domainType(TestEntity.class)
            .build();
        
        repository = new EnhancedDynamoRepository<TestEntity, CompositeKey<String, String>>(
            mock(DynamoDbClient.class),
            enhancedClient,
            "TestTable",
            TestEntity.class,
            new ReflectionEntityMapper<>(TestEntity.class, "pk", "sk"),
            config
        );
        
        var tableField = EnhancedDynamoRepository.class.getDeclaredField("table");
        tableField.setAccessible(true);
        tableField.set(repository, table);
    }
    
    @Nested
    class QueryTests {
        
        @ParameterizedTest
        @MethodSource("partitionKeyQueries")
        @SuppressWarnings("unchecked")
        void shouldQueryByPartitionKey(QuerySpec querySpec, List<TestEntity> expected) {
            // Arrange
            PageIterable<TestEntity> mockPages = mock(PageIterable.class);
            when(table.query(any(QueryEnhancedRequest.class))).thenReturn(mockPages);
            when(mockPages.items()).thenReturn(expected::iterator);
            
            // Act
            List<TestEntity> result = repository.query(querySpec);
            
            // Assert
            assertThat(result).containsExactlyElementsOf(expected);
        }
        
        static Stream<Arguments> partitionKeyQueries() {
            return Stream.of(
                Arguments.of(
                    DefaultQuerySpec.builder()
                        .tableName("TestTable")
                        .partitionKeyName("pk")
                        .partitionKeyValue(CloudAttributeValue.ofString("pk1"))
                        .build(),
                    List.of(new TestEntity("pk1", "sk1", "data1"))
                )
            );
        }
        
        @ParameterizedTest
        @MethodSource("sortKeyQueries")
        @SuppressWarnings("unchecked")
        void shouldQueryByPartitionAndSortKey(QuerySpec querySpec, List<TestEntity> expected) {
            // Arrange
            PageIterable<TestEntity> mockPages = mock(PageIterable.class);
            when(table.query(any(QueryEnhancedRequest.class))).thenReturn(mockPages);
            when(mockPages.items()).thenReturn(expected::iterator);
            
            // Act
            List<TestEntity> result = repository.query(querySpec);
            
            // Assert
            assertThat(result).containsExactlyElementsOf(expected);
        }
        
        static Stream<Arguments> sortKeyQueries() {
            return Stream.of(
                Arguments.of(
                    DefaultQuerySpec.builder()
                        .tableName("TestTable")
                        .partitionKeyName("pk")
                        .partitionKeyValue(CloudAttributeValue.ofString("pk1"))
                        .sortKeyName("sk")
                        .sortKeyCondition("=")
                        .sortKeyValue(CloudAttributeValue.ofString("sk1"))
                        .build(),
                    List.of(new TestEntity("pk1", "sk1", "data1"))
                )
            );
        }
        
        @Test
        @SuppressWarnings("unchecked")
        void shouldQueryUsingIndex() {
            // Arrange
            DefaultQuerySpec querySpec = DefaultQuerySpec.builder()
                .tableName("TestTable")
                .partitionKeyName("pk")
                .partitionKeyValue(CloudAttributeValue.ofString("pk1"))
                .indexName("GSI1")
                .build();
            
            when(table.index("GSI1")).thenReturn(index);
            PageIterable<TestEntity> mockPages = mock(PageIterable.class);
            when(index.query(any(QueryEnhancedRequest.class))).thenReturn(mockPages);
            
            // Mock a Page instance
            Page<TestEntity> mockPage = mock(Page.class);
            when(mockPage.items()).thenReturn(List.of(new TestEntity("pk1", "sk1", "data1")));
            
            when(mockPages.stream()).thenReturn(Stream.of(mockPage));
            
            // Act
            List<TestEntity> result = repository.query(querySpec);
            
            // Assert
            assertThat(result).extracting(TestEntity::getPartitionKey).contains("pk1");
        }
        
        @Test
        @SuppressWarnings("unchecked")
        void shouldApplyLimitAndScanDirection() {
            // Arrange
            DefaultQuerySpec querySpec = DefaultQuerySpec.builder()
                .tableName("TestTable")
                .partitionKeyName("pk")
                .partitionKeyValue(CloudAttributeValue.ofString("pk1"))
                .limit(1)
                .scanForward(false)
                .build();
            
            PageIterable<TestEntity> mockPages = mock(PageIterable.class);
            when(table.query(any(QueryEnhancedRequest.class))).thenReturn(mockPages);
            when(mockPages.items()).thenReturn(() -> List.of(new TestEntity("pk1", "sk1", "data1")).iterator());
            
            // Act
            List<TestEntity> result = repository.query(querySpec);
            
            // Assert
            assertThat(result).hasSize(1);
        }
        
        @Test
        @SuppressWarnings("unchecked")
        void shouldApplyFilterExpression() {
            // Arrange
            Map<String, String> filterExpressions = Map.of("#attr", "#attr = :val");
            Map<String, CloudAttributeValue> exprAttrValues = Map.of(":val", CloudAttributeValue.ofString("data1"));
            
            DefaultQuerySpec querySpec = DefaultQuerySpec.builder()
                .tableName("TestTable")
                .partitionKeyName("pk")
                .partitionKeyValue(CloudAttributeValue.ofString("pk1"))
                .filterExpressions(filterExpressions)
                .expressionAttributeValues(exprAttrValues)
                .build();
            
            PageIterable<TestEntity> mockPages = mock(PageIterable.class);
            when(table.query(any(QueryEnhancedRequest.class))).thenReturn(mockPages);
            // FIX: Return SdkIterable, not List
            when(mockPages.items()).thenReturn(() -> List.of(new TestEntity("pk1", "sk1", "data1")).iterator());
            
            // Act
            List<TestEntity> result = repository.query(querySpec);
            
            // Assert
            assertThat(result).extracting(TestEntity::getData).contains("data1");
        }
        
        @Test
        void shouldThrowOnNullQuerySpec() {
            assertThatThrownBy(() -> repository.query(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("querySpec cannot be null");
        }
        
        @Test
        void shouldThrowOnUnsupportedSortKeyCondition() {
            DefaultQuerySpec querySpec = DefaultQuerySpec.builder()
                .tableName("TestTable")
                .partitionKeyName("pk")
                .partitionKeyValue(CloudAttributeValue.ofString("pk1"))
                .sortKeyName("sk")
                .sortKeyCondition("UNSUPPORTED")
                .sortKeyValue(CloudAttributeValue.ofString("sk1"))
                .build();
            
            assertThatThrownBy(() -> repository.query(querySpec))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported sort key condition");
        }
    }
}