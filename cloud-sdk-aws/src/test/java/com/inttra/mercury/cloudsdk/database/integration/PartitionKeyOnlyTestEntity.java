package com.inttra.mercury.cloudsdk.database.integration;

import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

@DynamoDbBean
public class PartitionKeyOnlyTestEntity {
    
    private String pk;
    private String data;
    
    public PartitionKeyOnlyTestEntity() {}
    
    public PartitionKeyOnlyTestEntity(String pk, String data) {
        this.pk = pk;
        this.data = data;
    }
    
    @DynamoDbPartitionKey
    @DynamoDbAttribute("pk")
    public String getPk() {
        return pk;
    }
    
    public void setPk(String pk) {
        this.pk = pk;
    }
    
    @DynamoDbAttribute("data")
    public String getData() {
        return data;
    }
    
    public void setData(String data) {
        this.data = data;
    }
}