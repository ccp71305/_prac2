package com.inttra.mercury.cloudsdk.database.integration;

import com.inttra.mercury.cloudsdk.database.api.id.CompositeKey;
import com.inttra.mercury.cloudsdk.database.api.id.DefaultCompositeKey;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

@Slf4j
@Tag("integration")
public abstract class BaseDynamoIT {
    protected static LocalDynamoDBServer dynamoServer;
    protected static DynamoDbClient dynamoDbClient;
    
    @BeforeAll
    static void startDynamo() throws Exception {
        int maxRetries = 3;
        int currentTry = 0;
        boolean started = false;
        LocalDynamoDBServer tempServer = null;
        DynamoDbClient tempClient = null;
        
        while (!started && currentTry < maxRetries) {
            try {
                int port = 8000 + currentTry; // Try different ports if first one fails
                log.info("Attempting to start DynamoDB server on port {}", port);
                tempServer = new LocalDynamoDBServer(port);
                tempServer.start();
                
                // Wait for server to be ready
                Thread.sleep(2000);
                
                tempClient = tempServer.createClient();
                // Verify connection by making a simple API call
                tempClient.listTables();
                
                // If we get here, everything worked
                started = true;
                dynamoServer = tempServer;
                dynamoDbClient = tempClient;
                log.info("Successfully started DynamoDB server on port {}", port);
                
            } catch (Exception e) {
                log.warn("Failed to start DynamoDB server on attempt {}: {}", currentTry + 1, e.getMessage());
                currentTry++;
                if (currentTry >= maxRetries) {
                    throw new RuntimeException("Failed to start DynamoDB server after " + maxRetries + " attempts", e);
                }
                Thread.sleep(1000); // Wait before retry
            } finally {
                if (!started) {
                    // Clean up resources if startup failed
                    if (tempClient != null) {
                        try {
                            tempClient.close();
                        } catch (Exception e) {
                            log.warn("Error closing DynamoDB client", e);
                        }
                    }
                    if (tempServer != null) {
                        try {
                            tempServer.stop();
                        } catch (Exception e) {
                            log.warn("Error stopping DynamoDB server", e);
                        }
                    }
                }
            }
        }
    }
    
    @AfterAll
    static void stopDynamo() {
        if (dynamoDbClient != null) {
            try {
                dynamoDbClient.close();
            } catch (Exception e) {
                log.error("Error closing DynamoDB client", e);
            } finally {
                dynamoDbClient = null;
            }
        }
        
        if (dynamoServer != null) {
            try {
                log.info("Stopping DynamoDB server...");
                dynamoServer.stop();
                log.info("DynamoDB server stopped successfully");
            } catch (Exception e) {
                log.error("Error stopping DynamoDB server", e);
            } finally {
                dynamoServer = null;
            }
        }        
    }
    
    public static CompositeKey<String, String> buildCompositeKey(String pk, String sk) {
        return new DefaultCompositeKey<>(pk, sk);
    }
}
