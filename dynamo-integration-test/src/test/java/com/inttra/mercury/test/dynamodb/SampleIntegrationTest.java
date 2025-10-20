package com.inttra.mercury.test.dynamodb;

import org.junit.jupiter.api.Test;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.model.Page;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.core.pagination.sync.SdkIterable;
import software.amazon.awssdk.services.dynamodb.model.GlobalSecondaryIndex;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Example integration test demonstrating usage of the DynamoDB integration test framework.
 * This test shows various patterns for testing DynamoDB operations.
 *
 * @since 1.0.6-SNAPSHOT
 */
class SampleIntegrationTest extends BaseDynamoDbIT {

    @Test
    void shouldSaveAndRetrieveEntityWithPartitionKey() {
        // Given: Create table and entity
        final DynamoDbTable<SampleTestEntity> table = createTable("sample-table", SampleTestEntity.class);
        
        final SampleTestEntity entity = SampleTestEntity.builder()
                .pk("partition-1")
                .sk("sort-1")
                .attribute1("test-value-1")
                .attribute2("test-value-2")
                .numericValue(100L)
                .build();

        // When: Save entity
        table.putItem(entity);

        // Then: Retrieve and verify
        final Key key = buildCompositeKey("partition-1", "sort-1");
        final SampleTestEntity retrieved = table.getItem(key);

        assertThat(retrieved).isNotNull();
        assertThat(retrieved.getPk()).isEqualTo("partition-1");
        assertThat(retrieved.getSk()).isEqualTo("sort-1");
        assertThat(retrieved.getAttribute1()).isEqualTo("test-value-1");
        assertThat(retrieved.getNumericValue()).isEqualTo(100L);
    }

    @Test
    void shouldQueryEntitiesByPartitionKey() {
        // Given: Create table and multiple entities with same partition key
        final DynamoDbTable<SampleTestEntity> table = createTable("query-table", SampleTestEntity.class);

        for (int i = 1; i <= 5; i++) {
            table.putItem(SampleTestEntity.builder()
                    .pk("partition-1")
                    .sk("sort-" + i)
                    .attribute1("value-" + i)
                    .build());
        }

        // When: Query by partition key
        final QueryConditional queryConditional = QueryConditional.keyEqualTo(
                Key.builder().partitionValue("partition-1").build()
        );
        final SdkIterable<Page<SampleTestEntity>> results = table.query(queryConditional);
        final List<SampleTestEntity> items = results.stream()
                .flatMap(page -> page.items().stream())
                .collect(Collectors.toList());

        // Then: Verify all items returned
        assertThat(items).hasSize(5);
        assertThat(items).allMatch(item -> item.getPk().equals("partition-1"));
    }

    @Test
    void shouldQueryUsingGlobalSecondaryIndex() {
        // Given: Create table with GSI
        final String tableName = "gsi-table";
        final GlobalSecondaryIndex gsi = createGsi("test-gsi", "gsiPk", "gsiSk");

        createTableWithGsi(
                tableName,
                "pk", ScalarAttributeType.S,
                "sk", ScalarAttributeType.S,
                List.of(gsi)
        );

        final DynamoDbTable<SampleTestEntity> table = enhancedClient.table(
                tableName,
                software.amazon.awssdk.enhanced.dynamodb.TableSchema.fromBean(SampleTestEntity.class)
        );

        // Insert entities with GSI attributes
        table.putItem(SampleTestEntity.builder()
                .pk("pk-1")
                .sk("sk-1")
                .gsiPk("gsi-partition-1")
                .gsiSk("gsi-sort-1")
                .attribute1("value-1")
                .build());

        table.putItem(SampleTestEntity.builder()
                .pk("pk-2")
                .sk("sk-2")
                .gsiPk("gsi-partition-1")
                .gsiSk("gsi-sort-2")
                .attribute1("value-2")
                .build());

        // When: Query using GSI
        final QueryConditional gsiQuery = QueryConditional.keyEqualTo(
                Key.builder()
                        .partitionValue("gsi-partition-1")
                        .sortValue("gsi-sort-1")
                        .build()
        );

        final SdkIterable<Page<SampleTestEntity>> gsiResults = table.index("test-gsi").query(gsiQuery);
        final List<SampleTestEntity> gsiItems = gsiResults.stream()
                .flatMap(page -> page.items().stream())
                .collect(Collectors.toList());

        // Then: Verify GSI query results
        assertThat(gsiItems).hasSize(1);
        assertThat(gsiItems.get(0).getPk()).isEqualTo("pk-1");
        assertThat(gsiItems.get(0).getGsiPk()).isEqualTo("gsi-partition-1");
        assertThat(gsiItems.get(0).getGsiSk()).isEqualTo("gsi-sort-1");
    }

    @Test
    void shouldUpdateExistingEntity() {
        // Given: Create table and save entity
        final DynamoDbTable<SampleTestEntity> table = createTable("update-table", SampleTestEntity.class);

        final SampleTestEntity originalEntity = SampleTestEntity.builder()
                .pk("partition-1")
                .sk("sort-1")
                .attribute1("original-value")
                .numericValue(100L)
                .build();

        table.putItem(originalEntity);

        // When: Update entity
        final SampleTestEntity updatedEntity = SampleTestEntity.builder()
                .pk("partition-1")
                .sk("sort-1")
                .attribute1("updated-value")
                .numericValue(200L)
                .build();

        table.updateItem(updatedEntity);

        // Then: Verify update
        final Key key = buildCompositeKey("partition-1", "sort-1");
        final SampleTestEntity retrieved = table.getItem(key);

        assertThat(retrieved).isNotNull();
        assertThat(retrieved.getAttribute1()).isEqualTo("updated-value");
        assertThat(retrieved.getNumericValue()).isEqualTo(200L);
    }

    @Test
    void shouldDeleteEntity() {
        // Given: Create table and save entity
        final DynamoDbTable<SampleTestEntity> table = createTable("delete-table", SampleTestEntity.class);

        final SampleTestEntity entity = SampleTestEntity.builder()
                .pk("partition-1")
                .sk("sort-1")
                .attribute1("to-be-deleted")
                .build();

        table.putItem(entity);

        // When: Delete entity
        final Key key = buildCompositeKey("partition-1", "sort-1");
        table.deleteItem(key);

        // Then: Verify deletion
        final SampleTestEntity retrieved = table.getItem(key);
        assertThat(retrieved).isNull();
    }

    @Test
    void shouldScanAllItemsInTable() {
        // Given: Create table with multiple entities
        final DynamoDbTable<SampleTestEntity> table = createTable("scan-table", SampleTestEntity.class);

        for (int i = 1; i <= 10; i++) {
            table.putItem(SampleTestEntity.builder()
                    .pk("partition-" + i)
                    .sk("sort-" + i)
                    .attribute1("value-" + i)
                    .build());
        }

        // When: Scan table
        final SdkIterable<Page<SampleTestEntity>> scanResults = table.scan();
        final List<SampleTestEntity> allItems = scanResults.stream()
                .flatMap(page -> page.items().stream())
                .collect(Collectors.toList());

        // Then: Verify all items returned
        assertThat(allItems).hasSize(10);
    }
}
