package com.inttra.mercury.cloudsdk.database.integration;

import com.inttra.mercury.cloudsdk.database.api.id.DefaultPartitionKey;
import com.inttra.mercury.cloudsdk.database.impl.StandardDynamoRepository;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition;
import software.amazon.awssdk.services.dynamodb.model.CreateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.ProvisionedThroughput;
import software.amazon.awssdk.services.dynamodb.model.ResourceInUseException;
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Slf4j
@Tag("integration")
class PartitionKeyOnlyRepositoryIT extends BaseDynamoIT {
    
    private static final String TEST_TABLE_NAME = "PartitionKeyOnlyTestTable";
    
    private static StandardDynamoRepository<PartitionKeyOnlyTestEntity, DefaultPartitionKey<String>> repository;
    
    public static DefaultPartitionKey<String> partitionKey(String pk) {
        return new DefaultPartitionKey<>(pk);
    }
    
    @BeforeAll
    static void setupTableAndRepo() {
        createTableIfNotExists();
        // Create table with only a partition key "pk"
        final TableSchema<PartitionKeyOnlyTestEntity> schema = TableSchema.fromBean(PartitionKeyOnlyTestEntity.class);
        
        repository = new StandardDynamoRepository<>(
            dynamoDbClient,
            TEST_TABLE_NAME,
            schema,
            TestRepositoryConfig.create(PartitionKeyOnlyTestEntity.class)
        );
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
    
    private static void createTableIfNotExists() {
        try {
            dynamoDbClient.describeTable(r -> r.tableName(TEST_TABLE_NAME));
            log.info("Table {} already exists", TEST_TABLE_NAME);
        } catch (ResourceNotFoundException e) {
            try {
                dynamoDbClient.createTable(CreateTableRequest.builder()
                    .tableName(TEST_TABLE_NAME)
                    .keySchema(
                        KeySchemaElement.builder()
                            .attributeName("pk")
                            .keyType(KeyType.HASH)
                            .build()
                    )
                    .attributeDefinitions(
                        AttributeDefinition.builder()
                            .attributeName("pk")
                            .attributeType(ScalarAttributeType.S)
                            .build()
                    )
                    .provisionedThroughput(
                        ProvisionedThroughput.builder()
                            .readCapacityUnits(5L)
                            .writeCapacityUnits(5L)
                            .build()
                    )
                    .build());
                log.info("Table {} created successfully", TEST_TABLE_NAME);
            } catch (ResourceInUseException ignored) {
                log.info("Table {} is being created by another thread", TEST_TABLE_NAME);
            }
        }
    }
}
