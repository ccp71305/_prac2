package com.inttra.mercury.cloudsdk.database.integration;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

@Slf4j
public abstract class BaseDynamoIntegrationTest {
    protected static LocalDynamoDBServer dynamoServer;
    protected static DynamoDbClient dynamoDbClient;
    
    @BeforeAll
    static void startDynamo() throws Exception {
        dynamoServer = new LocalDynamoDBServer(8000);
        dynamoServer.start();
        dynamoDbClient = dynamoServer.createClient();
    }
    
    @AfterAll
    static void stopDynamo() {
        if (dynamoServer != null) {
            log.info("Stopping DynamoDB server...");
            dynamoServer.stop();
        }
    }
}
