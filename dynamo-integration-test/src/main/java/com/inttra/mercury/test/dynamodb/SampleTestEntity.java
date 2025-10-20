package com.inttra.mercury.test.dynamodb;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

/**
 * Sample test entity for demonstrating DynamoDB integration tests.
 * This class shows the proper use of AWS SDK 2.x annotations for:
 * - Partition and sort keys
 * - GSI (Global Secondary Index) keys
 * - Standard attributes
 * 
 * <p>Usage example:
 * <pre>
 * {@code
 * SampleTestEntity entity = SampleTestEntity.builder()
 *     .pk("partition1")
 *     .sk("sort1")
 *     .attribute1("value1")
 *     .gsiPk("gsi-pk1")
 *     .gsiSk("gsi-sk1")
 *     .build();
 * }
 * </pre>
 *
 * @since 1.0.6-SNAPSHOT
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@DynamoDbBean
public class SampleTestEntity {

    /**
     * Primary partition key.
     */
    private String pk;

    /**
     * Primary sort key.
     */
    private String sk;

    /**
     * Regular attribute field.
     */
    private String attribute1;

    /**
     * Another regular attribute field.
     */
    private String attribute2;

    /**
     * GSI partition key for "test-gsi" index.
     */
    private String gsiPk;

    /**
     * GSI sort key for "test-gsi" index.
     */
    private String gsiSk;

    /**
     * Numeric attribute for testing different data types.
     */
    private Long numericValue;

    @DynamoDbPartitionKey
    public String getPk() {
        return pk;
    }

    @DynamoDbSortKey
    public String getSk() {
        return sk;
    }

    public String getAttribute1() {
        return attribute1;
    }

    public String getAttribute2() {
        return attribute2;
    }

    @DynamoDbSecondaryPartitionKey(indexNames = "test-gsi")
    public String getGsiPk() {
        return gsiPk;
    }

    @DynamoDbSecondarySortKey(indexNames = "test-gsi")
    public String getGsiSk() {
        return gsiSk;
    }

    public Long getNumericValue() {
        return numericValue;
    }
}
