package com.inttra.mercury.dynamo.respository.module;

import lombok.Getter;
import lombok.Setter;

/**
 *
 *
 */
@Getter
@Setter
public class DynamoDbGsiConfig {

    private String hashKey;
    private String indexName;
    private String sortKey;
    private String projectionType;
    private Long readThroughput;
    private Long writeThroughput;

}
