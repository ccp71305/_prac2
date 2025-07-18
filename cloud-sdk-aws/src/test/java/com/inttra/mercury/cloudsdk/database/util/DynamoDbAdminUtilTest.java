package com.inttra.mercury.cloudsdk.database.util;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition;
import software.amazon.awssdk.services.dynamodb.model.BillingMode;
import software.amazon.awssdk.services.dynamodb.model.CreateGlobalSecondaryIndexAction;
import software.amazon.awssdk.services.dynamodb.model.CreateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.CreateTableResponse;
import software.amazon.awssdk.services.dynamodb.model.DescribeTableRequest;
import software.amazon.awssdk.services.dynamodb.model.DescribeTableResponse;
import software.amazon.awssdk.services.dynamodb.model.DescribeTimeToLiveRequest;
import software.amazon.awssdk.services.dynamodb.model.DescribeTimeToLiveResponse;
import software.amazon.awssdk.services.dynamodb.model.GlobalSecondaryIndexDescription;
import software.amazon.awssdk.services.dynamodb.model.GlobalSecondaryIndexUpdate;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.Projection;
import software.amazon.awssdk.services.dynamodb.model.ProvisionedThroughput;
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;
import software.amazon.awssdk.services.dynamodb.model.StreamSpecification;
import software.amazon.awssdk.services.dynamodb.model.StreamViewType;
import software.amazon.awssdk.services.dynamodb.model.TableDescription;
import software.amazon.awssdk.services.dynamodb.model.TableStatus;
import software.amazon.awssdk.services.dynamodb.model.TimeToLiveDescription;
import software.amazon.awssdk.services.dynamodb.model.TimeToLiveStatus;
import software.amazon.awssdk.services.dynamodb.model.UpdateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateTableResponse;
import software.amazon.awssdk.services.dynamodb.model.UpdateTimeToLiveRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateTimeToLiveResponse;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/*
Step 3: Parameterized Tests for Variants
Use @ParameterizedTest and @MethodSource for different scenarios, such as:

    On-demand vs. provisioned tables
    With/without sort key
    Different projection types for GSIs

Step 4: Test All Public Methods and Edge Cases


    B. addGlobalSecondaryIndexIfNotExists
    GSI does not exist (should add)
    GSI already exists (should not add)
    With and without sort key
    Different projection types
    Null/invalid arguments (should throw)

    C. enableTimeToLive
    TTL already enabled (should not update)
    TTL not enabled (should update)
    Null/invalid arguments (should throw)
    
    D. enableStreams
    Stream already enabled with the correct type (should not update)
    Stream not enabled or wrong type (should update)
    Null/invalid arguments (should throw)
    
Step 5: Use AssertJ for Assertions
    Use assertThat, assertThatThrownBy, and assertThatCode for clear, expressive assertions.  
    
    Step 8: Test Exception Handling
For each method, test that passing null for required arguments throws IllegalArgumentException with the correct message.  
 */

class DynamoDbAdminUtilTest {
    
    private static final String TABLE_NAME = "TestTable";
    private static final List<KeySchemaElement> KEY_SCHEMA = Collections.singletonList(
        KeySchemaElement.builder().attributeName("id").keyType(KeyType.HASH).build()
    );
    private static final List<AttributeDefinition> ATTR_DEFS = Collections.singletonList(
        AttributeDefinition.builder().attributeName("id").attributeType(ScalarAttributeType.S).build()
    );
    private static final ProvisionedThroughput PROVISIONED = ProvisionedThroughput.builder()
        .readCapacityUnits(5L).writeCapacityUnits(5L).build();
    
    private static final String GSI_NAME = "TestGSI";
    private static final String PARTITION_KEY = "gsiPk";
    private static final String SORT_KEY = "gsiSk";
    private static final long READ_CAPACITY = 5L;
    private static final long WRITE_CAPACITY = 10L;
    
    @Nested
    class CreateTableTests {
        
        @Test
        @SuppressWarnings("unchecked")
        void shouldCreateTableIfNotExists_OnDemand() {
            // Arrange
            final DynamoDbClient client = mock(DynamoDbClient.class);
            
            when(client.describeTable(any(DescribeTableRequest.class)))
                .thenThrow(ResourceNotFoundException.builder().build());
            
            // Mock for the status check (with Consumer<Builder>)
            when(client.describeTable(any(Consumer.class)))
                .thenReturn(DescribeTableResponse.builder()
                    .table(TableDescription.builder()
                        .tableStatus(TableStatus.ACTIVE)
                        .build())
                    .build());
            
            
            when(client.createTable(any(CreateTableRequest.class)))
                .thenReturn(CreateTableResponse.builder().build());
            
            // Act
            final boolean created = DynamoDbAdminUtil.createTableIfNotExists(
                client, TABLE_NAME, KEY_SCHEMA, ATTR_DEFS, null, true);
            
            // Assert
            assertThat(created).isTrue();
            verify(client).createTable(argThat( (CreateTableRequest req) ->
                req.billingMode() == BillingMode.PAY_PER_REQUEST &&
                    req.tableName().equals(TABLE_NAME)
            ));
        }
        
        @Test
        @SuppressWarnings("unchecked")
        void shouldCreateTableIfNotExists_Provisioned() {
            // Arrange
            final DynamoDbClient client = mock(DynamoDbClient.class);
            
            when(client.describeTable(any(DescribeTableRequest.class)))
                .thenThrow(ResourceNotFoundException.builder().build());
            
            // Mock for the status check (with Consumer<Builder>)
            when(client.describeTable(any(Consumer.class)))
                .thenReturn(DescribeTableResponse.builder()
                    .table(TableDescription.builder()
                        .tableStatus(TableStatus.ACTIVE)
                        .build())
                    .build());
            
            // Act
            final boolean created = DynamoDbAdminUtil.createTableIfNotExists(
                client, TABLE_NAME, KEY_SCHEMA, ATTR_DEFS, PROVISIONED, false);
            
            // Assert
            assertThat(created).isTrue();
            verify(client).createTable(argThat((CreateTableRequest req) ->
                req.provisionedThroughput().readCapacityUnits() == 5L &&
                    req.provisionedThroughput().writeCapacityUnits() == 5L
            ));
        }
        
        @Test
        void shouldNotCreateTableIfAlreadyExists() {
            // Arrange
            final DynamoDbClient client = mock(DynamoDbClient.class);
            when(client.describeTable(any(DescribeTableRequest.class)))
                .thenReturn(DescribeTableResponse.builder().build());
            
            // Act
            final boolean created = DynamoDbAdminUtil.createTableIfNotExists(
                client, TABLE_NAME, KEY_SCHEMA, ATTR_DEFS, PROVISIONED, false);
            
            // Assert
            assertThat(created).isFalse();
            verify(client, never()).createTable(any(CreateTableRequest.class));
        }
        
        @Test
        void shouldThrowIfNullArguments() {
            // Arrange
            final DynamoDbClient client = mock(DynamoDbClient.class);
            
            // Act & Assert
            // Client is null
            assertThatThrownBy(() -> DynamoDbAdminUtil.createTableIfNotExists(
                null, TABLE_NAME, KEY_SCHEMA, ATTR_DEFS, PROVISIONED, false))
                .isInstanceOf(IllegalArgumentException.class);
            
            // table name is null
            assertThatThrownBy(() -> DynamoDbAdminUtil.createTableIfNotExists(
                client, null, KEY_SCHEMA, ATTR_DEFS, PROVISIONED, false))
                .isInstanceOf(IllegalArgumentException.class);
            
            // Key Schema null
            assertThatThrownBy(() -> DynamoDbAdminUtil.createTableIfNotExists(
                client, TABLE_NAME, null, ATTR_DEFS, PROVISIONED, false))
                .isInstanceOf(IllegalArgumentException.class);
            
            // Attribute Definition null
            assertThatThrownBy(() -> DynamoDbAdminUtil.createTableIfNotExists(
                client, TABLE_NAME, KEY_SCHEMA, null, PROVISIONED, false))
                .isInstanceOf(IllegalArgumentException.class);
        }
    }
    
    @Nested
    class GsiTests {
        static List<Object[]> gsiVariantsProjections() {
            return Arrays.asList(new Object[][] {
                {"ALL", null},
                {"KEYS_ONLY", null},
                {"INCLUDE", Arrays.asList("attr1", "attr2")}
            });
        }
        
        @ParameterizedTest
        @MethodSource("gsiVariantsProjections")
        @SuppressWarnings("unchecked")
        void shouldAddGsiWithVariousProjections(String projectionType, List<String> nonKeyAttrs) {
            // Arrange
            final DynamoDbClient client = mock(DynamoDbClient.class);
            
            DescribeTableResponse response = DescribeTableResponse.builder()
                .table(TableDescription.builder()
                    .globalSecondaryIndexes(Collections.emptyList())
                    .tableStatus(TableStatus.ACTIVE)
                    .build())
                .build();
            
            // Mock for DescribeTableRequest overload
            when(client.describeTable(any(DescribeTableRequest.class)))
                .thenReturn(response);
            
            // Mock for Consumer<Builder> overload
            when(client.describeTable(any(Consumer.class)))
                .thenReturn(response);
                        
            when(client.updateTable(any(UpdateTableRequest.class)))
                .thenReturn(UpdateTableResponse.builder().build());
            
            // Act
            DynamoDbAdminUtil.addGlobalSecondaryIndexIfNotExists(
                client, TABLE_NAME, "GSI", 
                "gsiPk", 
                ScalarAttributeType.S, 
                null, 
                null,
                projectionType, 
                nonKeyAttrs, 
                5L, 
                5L);
            
            // Assert
            verify(client).updateTable(any(UpdateTableRequest.class));
        }
        
        static Stream<Arguments> gsiVariants() {
            return Stream.of(
                Arguments.of("ALL", null, ScalarAttributeType.S, null, null),
                Arguments.of("KEYS_ONLY", null, ScalarAttributeType.S, null, null),
                Arguments.of("INCLUDE", Arrays.asList("attr1", "attr2"), ScalarAttributeType.S, ScalarAttributeType.N, SORT_KEY)
            );
        }
        
        @ParameterizedTest
        @MethodSource("gsiVariants")
        void shouldAddGsiWithVariousProjections(
            String projectionType,
            List<String> nonKeyAttrs,
            ScalarAttributeType pkType,
            ScalarAttributeType skType,
            String sortKey
        ) {
            // Arrange
            final DynamoDbClient client = mock(DynamoDbClient.class);
            
            // Simulate table with no GSIs
            TableDescription tableDescription = TableDescription.builder()
                .tableName(TABLE_NAME)
                .globalSecondaryIndexes(Collections.emptyList())
                .tableStatus(TableStatus.ACTIVE)  // Added for waitForTableActive
                .build();
                        
            DescribeTableResponse describeResponse = DescribeTableResponse.builder()
                .table(tableDescription)
                .build();
            
            // Mock for DescribeTableRequest version
            when(client.describeTable(any(DescribeTableRequest.class)))
                .thenReturn(describeResponse);
            
            // Mock for Consumer<Builder> version
            when(client.describeTable(any(Consumer.class)))
                .thenReturn(describeResponse);
            
            when(client.updateTable(any(UpdateTableRequest.class)))
                .thenReturn(UpdateTableResponse.builder().build());
            
            // Act
            DynamoDbAdminUtil.addGlobalSecondaryIndexIfNotExists(
                client,
                TABLE_NAME,
                GSI_NAME,
                PARTITION_KEY,
                pkType,
                sortKey,
                skType,
                projectionType,
                nonKeyAttrs,
                READ_CAPACITY,
                WRITE_CAPACITY
            );
            
            // Assert
            verify(client).updateTable(argThat((UpdateTableRequest req) -> {
                if (!TABLE_NAME.equals(req.tableName())) return false;
                List<GlobalSecondaryIndexUpdate> updates = req.globalSecondaryIndexUpdates();
                if (updates == null || updates.isEmpty()) return false;
                CreateGlobalSecondaryIndexAction gsi = updates.get(0).create();
                if (!GSI_NAME.equals(gsi.indexName())) return false;
                
                boolean hasPk = gsi.keySchema().stream()
                    .anyMatch(k -> PARTITION_KEY.equals(k.attributeName()) && k.keyType() == KeyType.HASH);
                boolean hasSk = (sortKey == null) || gsi.keySchema().stream()
                    .anyMatch(k -> sortKey.equals(k.attributeName()) && k.keyType() == KeyType.RANGE);
                
                Projection proj = gsi.projection();
                boolean projTypeOk = projectionType.equals(proj.projectionTypeAsString());
                boolean nonKeyOk = !"INCLUDE".equals(projectionType) ||
                    (nonKeyAttrs != null && proj.nonKeyAttributes().containsAll(nonKeyAttrs));
                
                return hasPk && hasSk && projTypeOk && nonKeyOk;
            }));
        }
        
        @Test
        void shouldNotAddGsiIfAlreadyExists() {
            // Arrange
            final DynamoDbClient client = mock(DynamoDbClient.class);
            
            GlobalSecondaryIndexDescription existingGsi = GlobalSecondaryIndexDescription.builder()
                .indexName(GSI_NAME).build();
            
            TableDescription tableDescription = TableDescription.builder()
                .tableName(TABLE_NAME)
                .globalSecondaryIndexes(Collections.singletonList(existingGsi))
                .build();
            
            DescribeTableResponse describeResponse = DescribeTableResponse.builder()
                .table(tableDescription)
                .build();
            
            // Mock for DescribeTableRequest version
            when(client.describeTable(any(DescribeTableRequest.class)))
                .thenReturn(describeResponse);
            
            // Mock for Consumer<Builder> version
            when(client.describeTable(any(Consumer.class)))
                .thenReturn(describeResponse);
            
            // Act
            DynamoDbAdminUtil.addGlobalSecondaryIndexIfNotExists(
                client,
                TABLE_NAME,
                GSI_NAME,
                PARTITION_KEY,
                ScalarAttributeType.S,
                null,
                null,
                "ALL",
                null,
                READ_CAPACITY,
                WRITE_CAPACITY
            );
            
            // Assert
            verify(client, never()).updateTable(any(UpdateTableRequest.class));
        }
        
        @Test
        void shouldThrowIfNullArguments() {
            // Arrange
            final DynamoDbClient client = mock(DynamoDbClient.class);
            
            // Act & Assert
            assertThatThrownBy(() -> DynamoDbAdminUtil.addGlobalSecondaryIndexIfNotExists(
                null, TABLE_NAME, GSI_NAME, PARTITION_KEY, ScalarAttributeType.S, null, null, "ALL", null, READ_CAPACITY, WRITE_CAPACITY))
                .isInstanceOf(IllegalArgumentException.class);
            
            assertThatThrownBy(() -> DynamoDbAdminUtil.addGlobalSecondaryIndexIfNotExists(
                client, null, GSI_NAME, PARTITION_KEY, ScalarAttributeType.S, null, null, "ALL", null, READ_CAPACITY, WRITE_CAPACITY))
                .isInstanceOf(IllegalArgumentException.class);
            
            assertThatThrownBy(() -> DynamoDbAdminUtil.addGlobalSecondaryIndexIfNotExists(
                client, TABLE_NAME, null, PARTITION_KEY, ScalarAttributeType.S, null, null, "ALL", null, READ_CAPACITY, WRITE_CAPACITY))
                .isInstanceOf(IllegalArgumentException.class);
            
            assertThatThrownBy(() -> DynamoDbAdminUtil.addGlobalSecondaryIndexIfNotExists(
                client, TABLE_NAME, GSI_NAME, null, ScalarAttributeType.S, null, null, "ALL", null, READ_CAPACITY, WRITE_CAPACITY))
                .isInstanceOf(IllegalArgumentException.class);
            
            assertThatThrownBy(() -> DynamoDbAdminUtil.addGlobalSecondaryIndexIfNotExists(
                client, TABLE_NAME, GSI_NAME, PARTITION_KEY, ScalarAttributeType.S, null, null, null, null, READ_CAPACITY, WRITE_CAPACITY))
                .isInstanceOf(IllegalArgumentException.class);
        }
    }
    
    @Nested
    class TtlTests {
        private static final String TABLE_NAME = "TestTable";
        private static final String TTL_ATTR = "expiry";
        
        @Test
        void shouldEnableTtlIfNotEnabled() {
            // Arrange
            final DynamoDbClient client = mock(DynamoDbClient.class);
            when(client.describeTimeToLive(any(DescribeTimeToLiveRequest.class)))
                .thenReturn(DescribeTimeToLiveResponse.builder()
                    .timeToLiveDescription(TimeToLiveDescription.builder()
                        .timeToLiveStatus(TimeToLiveStatus.DISABLED)
                        .build())
                    .build());
            when(client.updateTimeToLive(any(UpdateTimeToLiveRequest.class)))
                .thenReturn(UpdateTimeToLiveResponse.builder().build());
            
            // Act
            DynamoDbAdminUtil.enableTimeToLive(client, TABLE_NAME, TTL_ATTR);
            
            // Assert
            verify(client).updateTimeToLive(argThat((UpdateTimeToLiveRequest req) ->
                TABLE_NAME.equals(req.tableName()) &&
                    TTL_ATTR.equals(req.timeToLiveSpecification().attributeName()) &&
                    req.timeToLiveSpecification().enabled()
            ));
        }
        
        @Test
        void shouldNotEnableTtlIfAlreadyEnabled() {
            // Arrange
            final DynamoDbClient client = mock(DynamoDbClient.class);
            when(client.describeTimeToLive(any(DescribeTimeToLiveRequest.class)))
                .thenReturn(DescribeTimeToLiveResponse.builder()
                    .timeToLiveDescription(TimeToLiveDescription.builder()
                        .timeToLiveStatus(TimeToLiveStatus.ENABLED)
                        .build())
                    .build());
            
            // Act
            DynamoDbAdminUtil.enableTimeToLive(client, TABLE_NAME, TTL_ATTR);
            
            // Assert
            verify(client, never()).updateTimeToLive(any(UpdateTimeToLiveRequest.class));
        }
        
        @Test
        void shouldThrowIfNullArguments() {
            // Arrange
            final DynamoDbClient client = mock(DynamoDbClient.class);
            
            // Act & Assert
            assertThatThrownBy(() -> DynamoDbAdminUtil.enableTimeToLive(null, TABLE_NAME, TTL_ATTR))
                .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> DynamoDbAdminUtil.enableTimeToLive(client, null, TTL_ATTR))
                .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> DynamoDbAdminUtil.enableTimeToLive(client, TABLE_NAME, null))
                .isInstanceOf(IllegalArgumentException.class);
        }
    }
    
    @Nested
    class StreamTests {
        private static final String TABLE_NAME = "TestTable";
        
        @Test
        @SuppressWarnings("unchecked")
        void shouldEnableStreamsIfNotEnabled() {
            // Arrange
            final DynamoDbClient client = mock(DynamoDbClient.class);
            
            // Create a response with both stream specification and table status
            DescribeTableResponse response = DescribeTableResponse.builder()
                .table(TableDescription.builder()
                    .streamSpecification(StreamSpecification.builder()
                        .streamEnabled(false)
                        .build())
                    .tableStatus(TableStatus.ACTIVE)  // Required for waitForTableActive
                    .build())
                .build();
            
            // Mock both overloads of describeTable
            when(client.describeTable(any(DescribeTableRequest.class)))
                .thenReturn(response);
            
            when(client.describeTable(any(Consumer.class)))
                .thenReturn(response);
            
            // Act
            when(client.updateTable(any(UpdateTableRequest.class)))
                .thenReturn(UpdateTableResponse.builder().build());
            
            DynamoDbAdminUtil.enableStreams(client, TABLE_NAME, StreamViewType.NEW_IMAGE);
            
            // Assert
            verify(client).updateTable(argThat( (UpdateTableRequest req) ->
                TABLE_NAME.equals(req.tableName()) &&
                    req.streamSpecification().streamEnabled() &&
                    StreamViewType.NEW_IMAGE.equals(req.streamSpecification().streamViewType())
            ));
        }
        
        @Test
        void shouldNotEnableStreamsIfAlreadyEnabledWithSameType() {
            // Arrange
            final DynamoDbClient client = mock(DynamoDbClient.class);
            when(client.describeTable(any(DescribeTableRequest.class)))
                .thenReturn(DescribeTableResponse.builder()
                    .table(TableDescription.builder()
                        .streamSpecification(StreamSpecification.builder()
                            .streamEnabled(true)
                            .streamViewType(StreamViewType.NEW_IMAGE)
                            .build())
                        .build())
                    .build());
            
            // Act
            DynamoDbAdminUtil.enableStreams(client, TABLE_NAME, StreamViewType.NEW_IMAGE);
            
            // Assert
            verify(client, never()).updateTable(any(UpdateTableRequest.class));
        }
        
        @Test
        void shouldThrowIfNullArguments() {
            // Arrange
            final DynamoDbClient client = mock(DynamoDbClient.class);
            
            // Act & Assert
            assertThatThrownBy(() -> DynamoDbAdminUtil.enableStreams(null, TABLE_NAME, StreamViewType.NEW_IMAGE))
                .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> DynamoDbAdminUtil.enableStreams(client, null, StreamViewType.NEW_IMAGE))
                .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> DynamoDbAdminUtil.enableStreams(client, TABLE_NAME, null))
                .isInstanceOf(IllegalArgumentException.class);
        }
    }
    
    @Nested
    class WaitForTableActiveTests {
        
        private static final String TABLE_NAME = "TestTable";
        
        @Test
        void shouldReturnWhenTableBecomesActive() {
            // Arrange
            final DynamoDbClient client = mock(DynamoDbClient.class);
            // First call returns CREATING, second call returns ACTIVE
            when(client.describeTable(any(Consumer.class)))
                .thenReturn(
                    DescribeTableResponse.builder()
                        .table(TableDescription.builder().tableStatus(TableStatus.CREATING).build())
                        .build(),
                    DescribeTableResponse.builder()
                        .table(TableDescription.builder().tableStatus(TableStatus.ACTIVE).build())
                        .build()
                );
            
            // Act & Assert (should not throw)
            DynamoDbAdminUtil.waitForTableActive(client, TABLE_NAME, 100L, 1L);
            verify(client, atLeastOnce()).describeTable(any(Consumer.class));
        }
        
        @Test
        void shouldThrowIfTimeout() {
            // Arrange
            final DynamoDbClient client = mock(DynamoDbClient.class);
            when(client.describeTable(any(Consumer.class)))
                .thenReturn(DescribeTableResponse.builder()
                    .table(TableDescription.builder().tableStatus(TableStatus.CREATING).build())
                    .build());
            
            // Act & Assert
            assertThatThrownBy(() -> DynamoDbAdminUtil.waitForTableActive(client, TABLE_NAME, 10L, 1L))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Timeout waiting for table");
        }
    }
    
}