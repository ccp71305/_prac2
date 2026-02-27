package com.inttra.mercury.cloudsdk.database.integration;

import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

/**
 * Test entity with a numeric (Long) partition key.
 * Used to verify that repository operations correctly handle
 * DynamoDB Number-type primary keys (ScalarAttributeType.N).
 */
@DynamoDbBean
public class NumericKeyTestEntity {

    private Long id;
    private String data;

    public NumericKeyTestEntity() {}

    public NumericKeyTestEntity(Long id, String data) {
        this.id = id;
        this.data = data;
    }

    @DynamoDbPartitionKey
    @DynamoDbAttribute("id")
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    @DynamoDbAttribute("data")
    public String getData() {
        return data;
    }

    public void setData(String data) {
        this.data = data;
    }
}
