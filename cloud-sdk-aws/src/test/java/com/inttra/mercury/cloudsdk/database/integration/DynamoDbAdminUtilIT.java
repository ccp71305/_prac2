package com.inttra.mercury.cloudsdk.database.integration;

import com.inttra.mercury.cloudsdk.database.util.DynamoDbAdminUtil;
import com.inttra.mercury.test.dynamodb.BaseDynamoDbIT;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition;
import software.amazon.awssdk.services.dynamodb.model.DeleteTableRequest;
import software.amazon.awssdk.services.dynamodb.model.DescribeTableResponse;
import software.amazon.awssdk.services.dynamodb.model.DescribeTimeToLiveRequest;
import software.amazon.awssdk.services.dynamodb.model.DescribeTimeToLiveResponse;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;
import software.amazon.awssdk.services.dynamodb.model.TableStatus;
import software.amazon.awssdk.services.dynamodb.model.TimeToLiveStatus;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Slf4j
@Tag("integration")
class DynamoDbAdminUtilIT extends BaseDynamoDbIT {
    
    private static final String TABLE_NAME = "IntegrationTestTable";
    
    @Override
    @AfterEach
    public void teardownDynamoDb() {
        // Custom cleanup for tables created via DynamoDbAdminUtil
        try {
            dynamoDbClient.deleteTable(DeleteTableRequest.builder().tableName(TABLE_NAME).build());
            log.info("Table {} deleted", TABLE_NAME);
        } catch (ResourceNotFoundException ignored) {
            log.debug("Table {} not found, not deleting", TABLE_NAME);
        } catch (Exception e) {
            log.error("Error deleting table {}", TABLE_NAME, e);
        }
        
        // Call parent cleanup for any tables created via createTable()
        super.teardownDynamoDb();
    }
    
    
    @Test
    void shouldCreateTableIfNotExists_OnDemand() {
        // Arrange
        List<KeySchemaElement> keySchema = Collections.singletonList(
            KeySchemaElement.builder().attributeName("id").keyType(KeyType.HASH).build()
        );
        List<AttributeDefinition> attrDefs = Collections.singletonList(
            AttributeDefinition.builder().attributeName("id").attributeType(ScalarAttributeType.S).build()
        );
        
        // Act
        boolean created = DynamoDbAdminUtil.createTableIfNotExists(
            dynamoDbClient, TABLE_NAME, keySchema, attrDefs, null, true);
        
        // Assert
        assertThat(created).isTrue();
        DescribeTableResponse describe = dynamoDbClient.describeTable(b -> b.tableName(TABLE_NAME));
        assertThat(describe.table().tableStatus()).isEqualTo(TableStatus.ACTIVE);
    }
    
    @Test
    void shouldEnableTtl() {
        // Arrange
        final String ttlAttr = "expiry";
        final List<KeySchemaElement> keySchema = Collections.singletonList(
            KeySchemaElement.builder().attributeName("id").keyType(KeyType.HASH).build()
        );
        
        final List<AttributeDefinition> attrDefs = Collections.singletonList(
            AttributeDefinition.builder().attributeName("id").attributeType(ScalarAttributeType.S).build()
        );
        
        // Defensive: delete and wait for table to be gone
        try {
            dynamoDbClient.deleteTable(DeleteTableRequest.builder().tableName(TABLE_NAME).build());
            waitForTableDeleted(TABLE_NAME);
        } catch (ResourceNotFoundException ignored) {
            // Table did not exist, that's fine
        }
        
        // Create table with only key schema attributes
        DynamoDbAdminUtil.createTableIfNotExists(
            dynamoDbClient, TABLE_NAME, keySchema, attrDefs, null, true);
        
        // Act
        DynamoDbAdminUtil.enableTimeToLive(dynamoDbClient, TABLE_NAME, ttlAttr);
        
        // Assert
        DescribeTimeToLiveResponse ttlResponse = dynamoDbClient.describeTimeToLive(
            DescribeTimeToLiveRequest.builder().tableName(TABLE_NAME).build());
        
        assertThat(ttlResponse.timeToLiveDescription().timeToLiveStatus())
            .isIn(TimeToLiveStatus.ENABLED, TimeToLiveStatus.ENABLING);
    }
    
    
    /**
     * Waits until the table is deleted.
     */
    private void waitForTableDeleted(final String tableName) {
        for (int i = 0; i < 30; i++) {
            try {
                dynamoDbClient.describeTable(b -> b.tableName(tableName));
                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            } catch (ResourceNotFoundException e) {
                return;
            }
        }
        throw new IllegalStateException("Table " + tableName + " was not deleted in time");
    }
    
    @Test
    void shouldAddGlobalSecondaryIndex() {
        // Arrange
        shouldCreateTableIfNotExists_OnDemand();
        final String gsiName = "TestGSI";
        final String gsiPk = "gsiPk";
        
        // Add GSI
        DynamoDbAdminUtil.addGlobalSecondaryIndexIfNotExists(
            dynamoDbClient,
            TABLE_NAME,
            gsiName,
            gsiPk,
            ScalarAttributeType.S,
            null,
            null,
            "ALL",
            null,
            5L,
            5L
        );
        
        // Assert
        DescribeTableResponse describe = dynamoDbClient.describeTable(b -> b.tableName(TABLE_NAME));
        boolean gsiExists = describe.table().globalSecondaryIndexes().stream()
            .anyMatch(gsi -> gsi.indexName().equals(gsiName));
        assertThat(gsiExists).isTrue();
    }
    
    @Test
    void shouldEnableStreams() {
        // Arrange
        shouldCreateTableIfNotExists_OnDemand();
        
        // Act
        DynamoDbAdminUtil.enableStreams(dynamoDbClient, TABLE_NAME, software.amazon.awssdk.services.dynamodb.model.StreamViewType.NEW_IMAGE);
        
        // Assert
        DescribeTableResponse describe = dynamoDbClient.describeTable(b -> b.tableName(TABLE_NAME));
        assertThat(describe.table().streamSpecification().streamEnabled()).isTrue();
        assertThat(describe.table().streamSpecification().streamViewType())
            .isEqualTo(software.amazon.awssdk.services.dynamodb.model.StreamViewType.NEW_IMAGE);
    }
}
