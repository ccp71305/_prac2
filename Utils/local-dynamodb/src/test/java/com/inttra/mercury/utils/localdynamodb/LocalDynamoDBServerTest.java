package com.inttra.mercury.utils.localdynamodb;

import lombok.extern.slf4j.Slf4j;
import org.junit.Test;

@Slf4j
public class LocalDynamoDBServerTest {
    @Test
    public void testLocalDynamoDBServer() throws Exception {
        LocalDynamoDBServer dynamoDBServer = new LocalDynamoDBServer();
        dynamoDBServer.start();
        log.info(dynamoDBServer.getServerURL());
    }
}