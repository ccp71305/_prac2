package com.inttra.mercury.cloudsdk.database.util;

import com.inttra.mercury.cloudsdk.database.annotation.DynamoDBStream;
import com.inttra.mercury.cloudsdk.database.annotation.TTL;
import com.inttra.mercury.cloudsdk.database.annotation.Table;
import lombok.Setter;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;
import software.amazon.awssdk.services.dynamodb.model.StreamViewType;

import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EntityTableMetadataTest {
    
    @Nested
    class FromEntityClassTests {
        
        @Setter
        @Table(name = "TestTable", readCapacity = 10, writeCapacity = 20, onDemand = false)
        static class ValidEntity {
            private String id;
            private Long timestamp;
            @TTL
            private Long expiry;
            
            @DynamoDbPartitionKey
            public String getId() {
                return id;
            }
            
            @DynamoDbSortKey
            public Long getTimestamp() {
                return timestamp;
            }
            
        }
        
        @Table(name = "OnDemandTable", onDemand = true)
        static class OnDemandEntity {
            private String pk;
            
            @DynamoDbPartitionKey
            public String getPk() {
                return pk;
            }
            public void setId(String pk) {
                this.pk = pk;
            }
        }
        
        @Setter
        static class MissingTableAnnotationEntity {
            private String id;
            
            @DynamoDbSortKey
            public String getId() {
                return id;
            }
            
        }
        
        static Object[][] validEntities() {
            return new Object[][] {
                { ValidEntity.class, "TestTable", 2, 2, Optional.of(10L), Optional.of(20L), Optional.of("expiry") },
                { OnDemandEntity.class, "OnDemandTable", 1, 1, Optional.empty(), Optional.empty(), Optional.empty() }
            };
        }
        
        @ParameterizedTest
        @MethodSource("validEntities")
        void shouldExtractMetadataForValidEntities(
            Class<?> entityClass,
            String expectedTableName,
            int expectedKeySchemaSize,
            int expectedAttrDefSize,
            Optional<Long> expectedReadCapacity,
            Optional<Long> expectedWriteCapacity,
            Optional<String> expectedTtlAttr
        ) {
            // Arrange & Act
            EntityTableMetadata meta = EntityTableMetadata.fromEntityClass(entityClass);
            
            // Assert
            assertThat(meta.getTableName()).isEqualTo(expectedTableName);
            assertThat(meta.getKeySchema()).hasSize(expectedKeySchemaSize);
            assertThat(meta.getAttributeDefinitions()).hasSize(expectedAttrDefSize);
            
            if (expectedReadCapacity.isPresent() && expectedWriteCapacity.isPresent()) {
                assertThat(meta.getProvisionedThroughput()).isNotNull();
                assertThat(meta.getProvisionedThroughput().readCapacityUnits()).isEqualTo(expectedReadCapacity.get());
                assertThat(meta.getProvisionedThroughput().writeCapacityUnits()).isEqualTo(expectedWriteCapacity.get());
            } else {
                assertThat(meta.getProvisionedThroughput()).isNull();
            }
            
            assertThat(meta.getTtlAttributeName()).isEqualTo(expectedTtlAttr);
        }
        
        @Test
        void shouldThrowForMissingTableAnnotation() {
            // Arrange, Act & Assert
            assertThatThrownBy(() -> EntityTableMetadata.fromEntityClass(MissingTableAnnotationEntity.class))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Missing @Table annotation");
        }
        
        // Add more tests for edge cases (e.g., missing partition key, wrong TTL type, etc.)
    }
    
    @Nested
    class TableAnnotationTests {
        
        @Table(name = "BasicTable", readCapacity = 5, writeCapacity = 5, onDemand = false)
        static class BasicTableEntity {
            String id;
            @DynamoDbPartitionKey
            public String getId() { return id; }
        }
        
        @Table(name = "OnDemandTable", readCapacity = 0, writeCapacity = 0, onDemand = true)
        static class OnDemandTableEntity {
            String id;
            @DynamoDbPartitionKey
            public String getId() { return id; }
        }
        
        @Table(name = "CustomCapacityTable", readCapacity = 10, writeCapacity = 20, onDemand = false)
        static class CustomCapacityTableEntity {
            String id;
            @DynamoDbPartitionKey
            public String getId() { return id; }
        }
        
        @Table(name = "ZeroCapacityTable", readCapacity = 0, writeCapacity = 0, onDemand = false)
        static class ZeroCapacityTableEntity {
            String id;
            @DynamoDbPartitionKey
            public String getId() { return id; }
        }
        
        static Stream<Arguments> validTableConfigurations() {
            return Stream.of(
                Arguments.of(BasicTableEntity.class, "BasicTable", 5L, 5L, false, true),
                Arguments.of(OnDemandTableEntity.class, "OnDemandTable", 0L, 0L, true, false),
                Arguments.of(CustomCapacityTableEntity.class, "CustomCapacityTable", 10L, 20L, false, true),
                Arguments.of(ZeroCapacityTableEntity.class, "ZeroCapacityTable", 0L, 0L, false, true)
            );
        }
        
        @ParameterizedTest(name = "Table: {1}, RC: {2}, WC: {3}, OnDemand: {4}")
        @MethodSource("validTableConfigurations")
        void shouldHandleValidTableConfigurations(Class<?> entityClass, String tableName, long readCapacity,
                                                  long writeCapacity, boolean onDemand,
                                                  boolean hasProvisionedThroughput) {
            EntityTableMetadata metadata = EntityTableMetadata.fromEntityClass(entityClass);
            assertThat(metadata.getTableName()).isEqualTo(tableName);
            if (hasProvisionedThroughput) {
                assertThat(metadata.getProvisionedThroughput()).isNotNull();
                long expectedRead = readCapacity > 0 ? readCapacity : EntityTableMetadata.READ_CAPACITY_UNITS;
                long expectedWrite = writeCapacity > 0 ? writeCapacity : EntityTableMetadata.WRITE_CAPACITY_UNITS;
                assertThat(metadata.getProvisionedThroughput().readCapacityUnits()).isEqualTo(expectedRead);
                assertThat(metadata.getProvisionedThroughput().writeCapacityUnits()).isEqualTo(expectedWrite);
            } else {
                assertThat(metadata.getProvisionedThroughput()).isNull();
            }
        }
    }
    
    @Nested
    class KeySchemaTests {
        static Stream<Arguments> validKeyConfigurations() {
            return Stream.of(
                // description, entityClass, expectedPartitionKey, expectedSortKey
                Arguments.of("Field-based keys", FieldBasedKeys.class, "id", "sortKey"),
                Arguments.of("Method-based keys", MethodBasedKeys.class, "id", "timestamp"),
                Arguments.of("Mixed keys", MixedKeys.class, "id", "sortKey"),
                Arguments.of("Partition key only", PartitionKeyOnly.class, "id", null)
            );
        }
        
        @Setter
        @Table(name = "test")
        static class FieldBasedKeys {
            private String id;
            private String sortKey;
            @DynamoDbPartitionKey
            public String getId() {
                return id;
            }
            @DynamoDbSortKey
            public String getSortKey() { return sortKey; }
        }
        
        @Table(name = "test")
        static class MethodBasedKeys {
            private String id;
            private Long timestamp;
            
            @DynamoDbPartitionKey
            public String getId() { return id; }
            @DynamoDbSortKey
            public Long getTimestamp() { return timestamp; }
        }
        
        @Setter
        @Table(name = "test")
        static class MixedKeys {
            private String id;
            private String sortKey;
            @DynamoDbPartitionKey
            public String getId() {
                return id;
            }
            
            @DynamoDbSortKey
            public String getSortKey() { return sortKey; }
        }
        
        @Setter
        @Table(name = "test")
        static class PartitionKeyOnly {
            private String id;
            @DynamoDbPartitionKey
            public String getId() {
                return id;
            }
        }
        
        @ParameterizedTest(name = "{0}")
        @MethodSource("validKeyConfigurations")
        void shouldHandleValidKeyConfigurations(String description, Class<?> entityClass,
                                                String expectedPartitionKey, String expectedSortKey) {
            EntityTableMetadata metadata = EntityTableMetadata.fromEntityClass(entityClass);
            assertThat(metadata.getKeySchema())
                .anySatisfy(key -> {
                    assertThat(key.attributeName()).isEqualTo(expectedPartitionKey);
                    assertThat(key.keyType().toString()).isEqualTo("HASH");
                });
            
            if (expectedSortKey != null) {
                assertThat(metadata.getKeySchema())
                    .anySatisfy(key -> {
                        assertThat(key.attributeName()).isEqualTo(expectedSortKey);
                        assertThat(key.keyType().toString()).isEqualTo("RANGE");
                    });
            }
        }
    }
    
    @Nested
    class AttributeTypeTests {
        static Stream<Arguments> validAttributeTypes() {
            return Stream.of(
                // description, entityClass, attributeName, expectedType
                Arguments.of("String type", StringType.class, "id", ScalarAttributeType.S),
                Arguments.of("Number type", NumberType.class, "id", ScalarAttributeType.N),
                Arguments.of("Binary type", BinaryType.class, "id", ScalarAttributeType.B),
                Arguments.of("Primitive number", PrimitiveType.class, "id", ScalarAttributeType.N)
            );
        }
        
        @Table(name = "test")
        static class StringType {
            private String id;
            @DynamoDbPartitionKey
            public String getId() {
                return id;
            }
        }
        
        @Table(name = "test")
        static class NumberType {
            private Long id;
            @DynamoDbPartitionKey
            public Long getId() {
                return id;
            }
        }
        
        @Table(name = "test")
        static class BinaryType {
            private ByteBuffer id;
            @DynamoDbPartitionKey
            public ByteBuffer getId() {
                return id;
            }
        }
        
        @Table(name = "test")
        static class PrimitiveType {
            private long id;
            @DynamoDbPartitionKey
            public long getId() {
                return id;
            }
        }
        
        @ParameterizedTest(name = "{0}")
        @MethodSource("validAttributeTypes")
        void shouldMapAttributeTypesCorrectly(String description, Class<?> entityClass,
                                              String attributeName, ScalarAttributeType expectedType) {
            EntityTableMetadata metadata = EntityTableMetadata.fromEntityClass(entityClass);
            assertThat(metadata.getAttributeDefinitions())
                .anySatisfy(attr -> {
                    assertThat(attr.attributeName()).isEqualTo(attributeName);
                    assertThat(attr.attributeType()).isEqualTo(expectedType);
                });
        }
    }
    
    @Nested
    class GsiTests {
        
        static Stream<Arguments> validGsiConfigurations() {
            return Stream.of(
                Arguments.of("Basic GSI", BasicGsi.class, new String[]{"CategoryIndex"}, new String[]{"category"}, new String[]{null}),
                Arguments.of("GSI with sort key", GsiWithSort.class, new String[]{"CategoryIndex", "StatusIndex"}, new String[]{"category", "status"}, new String[]{null, "timestamp"}),
                Arguments.of("Multiple GSIs", MultipleGsi.class, new String[]{"CategoryIndex", "StatusIndex"}, new String[]{"category", "status"}, new String[]{null, "timestamp"})
            );
        }
        
        @Table(name = "test")
        static class BasicGsi {
            private String id;
            private String category;
            
            @DynamoDbPartitionKey
            public String getId() {
                return id;
            }
            
            @DynamoDbSecondaryPartitionKey(indexNames = {"CategoryIndex"})
            public String getCategory() {
                return category;
            }
        }
        
        @Table(name = "test")
        static class GsiWithSort {
            private String id;            
            private String category;
            private String status;           
            private Long timestamp;
            
            @DynamoDbPartitionKey
            public String getId() {
                return id;
            }
            
            @DynamoDbSecondaryPartitionKey(indexNames = {"CategoryIndex"})
            public String getCategory() {
                return category;
            }
            
            @DynamoDbSecondaryPartitionKey(indexNames = {"StatusIndex"})
            public String getStatus() {
                return status;
            }
            
            @DynamoDbSecondarySortKey(indexNames = {"StatusIndex"})
            public Long getTimestamp() {
                return timestamp;
            }
        }
        
        @Table(name = "test")
        static class MultipleGsi {
            private String id;
            @DynamoDbPartitionKey
            public String getId() {
                return id;
            }
            
            @Setter
            private String category;
            private String status;
            private Long timestamp;
            
            @DynamoDbSecondaryPartitionKey(indexNames = {"CategoryIndex"})
            public String getCategory() {
                return category;
            }            
            
            @DynamoDbSecondaryPartitionKey(indexNames = {"StatusIndex"})
            public String getStatus() {
                return status;
            }
            
            @DynamoDbSecondarySortKey(indexNames = {"StatusIndex"})
            public Long getTimestamp() {
                return timestamp;
            }            
        }
        
        @ParameterizedTest(name = "{0}")
        @MethodSource("validGsiConfigurations")
        void shouldHandleValidGsiConfigurations(String description, Class<?> entityClass,
                                                String[] expectedIndexNames, String[] expectedPks,
                                                String[] expectedSks) {
            
            EntityTableMetadata metadata = EntityTableMetadata.fromEntityClass(entityClass);
            
            assertThat(metadata.getGlobalSecondaryIndexes()).hasSize(expectedIndexNames.length);
            for (int i = 0; i < expectedIndexNames.length; i++) {
                final int idx = i;
                assertThat(metadata.getGlobalSecondaryIndexes())
                    .anySatisfy(gsi -> {
                        assertThat(gsi.getIndexName()).isEqualTo(expectedIndexNames[idx]);
                        assertThat(gsi.getPartitionKey()).isEqualTo(expectedPks[idx]);
                        if (expectedSks[idx] != null) {
                            assertThat(gsi.getSortKey()).isEqualTo(expectedSks[idx]);
                        } else {
                            assertThat(gsi.getSortKey()).isNull();
                        }
                    });
            }
        }
    }
    
    @Nested
    class TtlTests {
        static Stream<Arguments> validTtlConfigurations() {
            return Stream.of(
                // description, entityClass, expectedTtlField
                Arguments.of("Default field name", DefaultTtl.class, "expiry"),
                Arguments.of("Custom TTL name", CustomTtlName.class, "customExpiry"),
                Arguments.of("Date type TTL", DateTtl.class, "expiryDate"),
                Arguments.of("Instant type TTL", InstantTtl.class, "expiryInstant"),
                Arguments.of("OffsetDateTime type TTL", OffsetDateTimeTtl.class, "expiryDateTime"),
                Arguments.of("No TTL", NoTtl.class, null)
            );
        }
        
        @Table(name = "test")
        static class DefaultTtl {
            private String id;
            @DynamoDbPartitionKey
            public String getId() {
                return id;
            }
            @TTL
            private Long expiry;
        }
        
        @Table(name = "test")
        static class CustomTtlName {
            private String id;
            @TTL(name = "customExpiry")
            private Long expiryField;
            @DynamoDbPartitionKey
            public String getId() {
                return id;
            }
        }
        
        @Table(name = "test")
        static class DateTtl {
            private String id;
            @DynamoDbPartitionKey
            public String getId() {
                return id;
            }
            @TTL
            private java.util.Date expiryDate;
        }
        
        @Table(name = "test")
        static class InstantTtl {
            private String id;
            @DynamoDbPartitionKey
            public String getId() {
                return id;
            }
            @TTL
            private java.time.Instant expiryInstant;
        }
        
        @Table(name = "test")
        static class OffsetDateTimeTtl {
            private String id;
            @DynamoDbPartitionKey
            public String getId() {
                return id;
            }
            @TTL
            private java.time.OffsetDateTime expiryDateTime;
        }
        
        @Table(name = "test")
        static class NoTtl {
            private String id;
            @DynamoDbPartitionKey
            public String getId() {
                return id;
            }
        }
        
        @ParameterizedTest(name = "{0}")
        @MethodSource("validTtlConfigurations")
        void shouldHandleValidTtlConfigurations(String description, Class<?> entityClass,
                                                String expectedTtlField) {
            EntityTableMetadata metadata = EntityTableMetadata.fromEntityClass(entityClass);
            if (expectedTtlField != null) {
                assertThat(metadata.getTtlAttributeName()).hasValue(expectedTtlField);
            } else {
                assertThat(metadata.getTtlAttributeName()).isEmpty();
            }
        }
        
        @Test
        void shouldRejectInvalidTtlType() {
            @Table(name = "test")
            class InvalidTtlType {
                private String id;
                @TTL
                private String invalidType;
                @DynamoDbPartitionKey
                public String getId() {
                    return id;
                }
            }
            
            assertThatThrownBy(() -> EntityTableMetadata.fromEntityClass(InvalidTtlType.class))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must be Long, or temporal fields");
        }
        
        @Setter
        @Table(name = "InvalidTTLTable")
        static class InvalidTtlTypeEntity {
            @TTL
            private String invalidTtlField; // Should be Long, Date, Instant, or OffsetDateTime        
            private String id;
            
            @DynamoDbPartitionKey
            public String getId() { return id; }
        }
        
        @Test
        void shouldThrowForInvalidTtlFieldType() {
            assertThatThrownBy(() -> EntityTableMetadata.fromEntityClass(InvalidTtlTypeEntity.class))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must be Long, or temporal fields");
        }
        
        @Test
        void shouldRejectUnsupportedTtlTypes() {
            @Table(name = "test")
            class IntegerTtlType {
                private String id;
                @TTL
                private Integer invalidType;
                @DynamoDbPartitionKey
                public String getId() {
                    return id;
                }
            }
            
            assertThatThrownBy(() -> EntityTableMetadata.fromEntityClass(IntegerTtlType.class))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must be Long, or temporal fields");
        }
    }
    
    @Nested
    class StreamTests {
                
        @Table(name = "test")
        @DynamoDBStream(StreamViewType.NEW_IMAGE)
        static class StreamNewImageEntity {
            private String id;
            @DynamoDbPartitionKey
            public String getId() { return id; }
        }
        
        @Table(name = "test")
        @DynamoDBStream(StreamViewType.OLD_IMAGE)
        static class StreamOldImageEntity {
            private String id;
            @DynamoDbPartitionKey
            public String getId() { return id; }
        }
        
        @Table(name = "test")
        @DynamoDBStream(StreamViewType.NEW_AND_OLD_IMAGES)
        static class StreamNewAndOldImagesEntity {
            private String id;
            @DynamoDbPartitionKey
            public String getId() { return id; }
        }
        
        @Table(name = "test")
        @DynamoDBStream(StreamViewType.KEYS_ONLY)
        static class StreamKeysOnlyEntity {
            private String id;
            @DynamoDbPartitionKey
            public String getId() { return id; }
        }
        
        @Table(name = "test")
        static class NoStreamEntity {
            private String id;
            @DynamoDbPartitionKey
            public String getId() { return id; }
        }
        
        static Stream<Arguments> validStreamConfigurations() {
            return Stream.of(
                Arguments.of("NEW_IMAGE", StreamNewImageEntity.class, StreamViewType.NEW_IMAGE),
                Arguments.of("OLD_IMAGE", StreamOldImageEntity.class, StreamViewType.OLD_IMAGE),
                Arguments.of("NEW_AND_OLD_IMAGES", StreamNewAndOldImagesEntity.class, StreamViewType.NEW_AND_OLD_IMAGES),
                Arguments.of("KEYS_ONLY", StreamKeysOnlyEntity.class, StreamViewType.KEYS_ONLY),
                Arguments.of("No Stream", NoStreamEntity.class, null)
            );
        }
        
        @ParameterizedTest(name = "Stream type: {0}")
        @MethodSource("validStreamConfigurations")
        void shouldHandleValidStreamConfigurations(String description, Class<?> entityClass, StreamViewType expectedStreamViewType) {
            EntityTableMetadata metadata = EntityTableMetadata.fromEntityClass(entityClass);
            if (expectedStreamViewType != null) {
                assertThat(metadata.getStreamViewType()).hasValue(expectedStreamViewType);
            } else {
                assertThat(metadata.getStreamViewType()).isEmpty();
            }
        }
    }
    
    @Nested
    class ValidationTests {
        @Test
        void shouldRejectNullEntityClass() {
            assertThatThrownBy(() -> EntityTableMetadata.fromEntityClass(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("entityClass must not be null");
        }
        
        @Test
        void shouldRejectMissingTableAnnotation() {
            @Setter
            class NoTableAnnotation {
                private String id;
                
                @DynamoDbPartitionKey
                public String getId() { return id; }
            }
            
            assertThatThrownBy(() -> EntityTableMetadata.fromEntityClass(NoTableAnnotation.class))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Missing @Table annotation");
        }
        
        @Test
        void shouldRejectMissingPartitionKey() {
            @Table(name = "test")
            class NoPartitionKey {
                private String id;
            }
            
            assertThatThrownBy(() -> EntityTableMetadata.fromEntityClass(NoPartitionKey.class))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("No partition key found");
        }
        
        @Test
        void shouldRejectDuplicatePartitionKeys() {
            @Table(name = "test")
            class DuplicatePartitionKeys {
                private String id1;
                private String id2;
                
                @DynamoDbPartitionKey
                public String getId1() { return id1; }
                @DynamoDbPartitionKey
                public String getId2() { return id2; }
            }
            
            assertThatThrownBy(() -> EntityTableMetadata.fromEntityClass(DuplicatePartitionKeys.class))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Multiple partition keys found");
        }
        
        @Test
        void shouldRejectDuplicateSortKeys() {
            @Table(name = "test")
            class DuplicateSortKeys {
                private String id;
                private String sort1;
                private String sort2;
                
                @DynamoDbPartitionKey
                public String getId() { return id; }
                @DynamoDbSortKey
                public String getSort1() { return sort1; }
                @DynamoDbSortKey
                public String getSort2() { return sort2; }
            }
            
            assertThatThrownBy(() -> EntityTableMetadata.fromEntityClass(DuplicateSortKeys.class))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Multiple sort keys found");
        }
        
        @Table(name = "NoPartitionKeyTable")
        static class NoPartitionKeyEntity {
            private String id;
            @DynamoDbSortKey
            public String getId() { return id; }
        }
        
        @Test
        void shouldThrowForMissingPartitionKey() {
            assertThatThrownBy(() -> EntityTableMetadata.fromEntityClass(NoPartitionKeyEntity.class))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("No partition key found");
        }
    }
    
    @Nested
    class KeySchemaOrderingTests {
        
        @Table(name = "test")
        static class CompositeKeyEntity {
            private String hashKey;
            private String entityId;
            
            @DynamoDbPartitionKey
            public String getHashKey() { return hashKey; }
            
            @DynamoDbSortKey
            public String getEntityId() { return entityId; }
        }
        
        @Table(name = "test")
        static class ReversedMethodOrderEntity {
            private String sortKey;
            private String partitionKey;
            
            @DynamoDbSortKey
            public String getSortKey() { return sortKey; }
            
            @DynamoDbPartitionKey
            public String getPartitionKey() { return partitionKey; }
        }
        
        @Test
        void shouldAlwaysPlaceHashKeyFirstInKeySchema() {
            EntityTableMetadata metadata = EntityTableMetadata.fromEntityClass(CompositeKeyEntity.class);
            
            assertThat(metadata.getKeySchema()).hasSize(2);
            assertThat(metadata.getKeySchema().get(0).keyType().toString()).isEqualTo("HASH");
            assertThat(metadata.getKeySchema().get(0).attributeName()).isEqualTo("hashKey");
            assertThat(metadata.getKeySchema().get(1).keyType().toString()).isEqualTo("RANGE");
            assertThat(metadata.getKeySchema().get(1).attributeName()).isEqualTo("entityId");
        }
        
        @Test
        void shouldMaintainCorrectOrderRegardlessOfMethodDeclarationOrder() {
            EntityTableMetadata metadata = EntityTableMetadata.fromEntityClass(ReversedMethodOrderEntity.class);
            
            assertThat(metadata.getKeySchema()).hasSize(2);
            assertThat(metadata.getKeySchema().get(0).keyType().toString()).isEqualTo("HASH");
            assertThat(metadata.getKeySchema().get(0).attributeName()).isEqualTo("partitionKey");
            assertThat(metadata.getKeySchema().get(1).keyType().toString()).isEqualTo("RANGE");
            assertThat(metadata.getKeySchema().get(1).attributeName()).isEqualTo("sortKey");
        }
        
        @Test
        void shouldHandlePartitionKeyOnlyWithCorrectOrdering() {
            @Table(name = "test")
            class PartitionKeyOnlyEntity {
                private String id;
                
                @DynamoDbPartitionKey
                public String getId() { return id; }
            }
            
            EntityTableMetadata metadata = EntityTableMetadata.fromEntityClass(PartitionKeyOnlyEntity.class);
            
            assertThat(metadata.getKeySchema()).hasSize(1);
            assertThat(metadata.getKeySchema().get(0).keyType().toString()).isEqualTo("HASH");
            assertThat(metadata.getKeySchema().get(0).attributeName()).isEqualTo("id");
        }
    }
    
    @Nested
    class GsiAttributeDefinitionTests {
        
        @Table(name = "test")
        static class EntityWithGsiKeys {
            private String hashKey;
            private String principalId;
            private String category;
            private Long timestamp;
            
            @DynamoDbPartitionKey
            public String getHashKey() { return hashKey; }
            
            @DynamoDbSecondaryPartitionKey(indexNames = "PrincipalIdIndex")
            public String getPrincipalId() { return principalId; }
            
            @DynamoDbSecondaryPartitionKey(indexNames = "CategoryIndex")
            public String getCategory() { return category; }
            
            @DynamoDbSecondarySortKey(indexNames = "CategoryIndex")
            public Long getTimestamp() { return timestamp; }
        }
        
        @Table(name = "test")
        static class EntityWithSharedAttribute {
            private String id;
            private String sharedKey;
            
            @DynamoDbPartitionKey
            public String getId() { return id; }
            
            @DynamoDbSortKey
            @DynamoDbSecondaryPartitionKey(indexNames = "SharedIndex")
            public String getSharedKey() { return sharedKey; }
        }
        
        @Test
        void shouldIncludeGsiKeysInAttributeDefinitions() {
            EntityTableMetadata metadata = EntityTableMetadata.fromEntityClass(EntityWithGsiKeys.class);
            
            assertThat(metadata.getAttributeDefinitions()).hasSize(4);
            assertThat(metadata.getAttributeDefinitions())
                .anySatisfy(attr -> {
                    assertThat(attr.attributeName()).isEqualTo("hashKey");
                    assertThat(attr.attributeType()).isEqualTo(ScalarAttributeType.S);
                })
                .anySatisfy(attr -> {
                    assertThat(attr.attributeName()).isEqualTo("principalId");
                    assertThat(attr.attributeType()).isEqualTo(ScalarAttributeType.S);
                })
                .anySatisfy(attr -> {
                    assertThat(attr.attributeName()).isEqualTo("category");
                    assertThat(attr.attributeType()).isEqualTo(ScalarAttributeType.S);
                })
                .anySatisfy(attr -> {
                    assertThat(attr.attributeName()).isEqualTo("timestamp");
                    assertThat(attr.attributeType()).isEqualTo(ScalarAttributeType.N);
                });
        }
        
        @Test
        void shouldNotDuplicateAttributeDefinitionsForSharedKeys() {
            EntityTableMetadata metadata = EntityTableMetadata.fromEntityClass(EntityWithSharedAttribute.class);
            
            assertThat(metadata.getAttributeDefinitions()).hasSize(2);
            assertThat(metadata.getAttributeDefinitions())
                .anySatisfy(attr -> assertThat(attr.attributeName()).isEqualTo("id"))
                .anySatisfy(attr -> assertThat(attr.attributeName()).isEqualTo("sharedKey"));
        }
        
        @Test
        void shouldIncludeGsiSortKeyInAttributeDefinitions() {
            @Table(name = "test")
            class EntityWithGsiSortKey {
                private String id;
                private String gsiPk;
                private Long gsiSk;
                
                @DynamoDbPartitionKey
                public String getId() { return id; }
                
                @DynamoDbSecondaryPartitionKey(indexNames = "TestIndex")
                public String getGsiPk() { return gsiPk; }
                
                @DynamoDbSecondarySortKey(indexNames = "TestIndex")
                public Long getGsiSk() { return gsiSk; }
            }
            
            EntityTableMetadata metadata = EntityTableMetadata.fromEntityClass(EntityWithGsiSortKey.class);
            
            assertThat(metadata.getAttributeDefinitions()).hasSize(3);
            assertThat(metadata.getAttributeDefinitions())
                .anySatisfy(attr -> {
                    assertThat(attr.attributeName()).isEqualTo("gsiSk");
                    assertThat(attr.attributeType()).isEqualTo(ScalarAttributeType.N);
                });
        }
    }
    
    
}