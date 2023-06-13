package com.inttra.mercury.dynamo.respository.command;

import com.inttra.mercury.dynamo.respository.module.DynamoDbGsiConfig;

import java.io.Serializable;
import java.util.List;

public class DynamoDbTableCreationCommandConfig implements Serializable {

    private String tableName;
    private Long readThroughput;
    private Long writeThroughput;
    private List<DynamoDbGsiConfig> globalSecondaryIndexes;

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public Long getReadThroughput() {
        return readThroughput;
    }

    public void setReadThroughput(Long readThroughput) {
        this.readThroughput = readThroughput;
    }

    public Long getWriteThroughput() {
        return writeThroughput;
    }

    public void setWriteThroughput(Long writeThroughput) {
        this.writeThroughput = writeThroughput;
    }

    public List<DynamoDbGsiConfig> getGlobalSecondaryIndexes() {
        return globalSecondaryIndexes;
    }

    public void setGlobalSecondaryIndexes(List<DynamoDbGsiConfig> globalSecondaryIndexes) {
        this.globalSecondaryIndexes = globalSecondaryIndexes;
    }

}
