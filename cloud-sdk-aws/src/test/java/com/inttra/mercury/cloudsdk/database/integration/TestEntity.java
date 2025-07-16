package com.inttra.mercury.cloudsdk.database.integration;

import lombok.Getter;
import lombok.Setter;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

@Setter
@DynamoDbBean
public class TestEntity {
    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder("TestEntity{");
        sb.append("pk='").append(pk).append('\'');
        sb.append(", sk='").append(sk).append('\'');
        sb.append(", data='").append(data).append('\'');
        sb.append('}');
        return sb.toString();
    }
    
    private String pk;
    private String sk;
    @Getter
    private String data;
    
    @DynamoDbPartitionKey
    public String getPk() {
        if (pk == null) {
            throw new IllegalStateException("Partition key cannot be null");
        }
        return pk;
    }
    
    public void setPk(String pk) {
        if (pk == null) {
            throw new IllegalArgumentException("Partition key cannot be null");
        }
        this.pk = pk;
    }
    
    
    @DynamoDbSortKey
    public String getSk() { return sk; }
    
    public TestEntity() {}
    public TestEntity(String pk, String sk, String data) {
        setPk(pk);
        this.sk = sk;
        this.data = data;
    }
}