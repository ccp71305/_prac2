package com.inttra.mercury.cloudsdk.database.integration;

import lombok.Getter;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import java.io.File;
import java.io.IOException;
import java.net.URI;

public class LocalDynamoDBServer {
    private Process dynamoProcess;
    private final int port;
    @Getter
    private final String endpoint;
    
    public LocalDynamoDBServer(int port) {
        this.port = port;
        this.endpoint = "http://localhost:" + port;
    }
    
    public void start() throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(
            "java",
            "-Djava.library.path=./DynamoDBLocal_lib",
            "-jar", "DynamoDBLocal.jar",
            "-inMemory", "-sharedDb",
            "-port", String.valueOf(port)
        );
        pb.directory(new File("src/test/resources/dynamodb-local")); // Place DynamoDBLocal.jar and lib here
        pb.redirectErrorStream(true);
        dynamoProcess = pb.start();
        Thread.sleep(2000); // Wait for the server to be ready
    }
    
    public void stop() {
        if (dynamoProcess != null) {
            dynamoProcess.destroy();
        }
    }
    
    public DynamoDbClient createClient() {
        return DynamoDbClient.builder()
            .endpointOverride(URI.create(endpoint))
            .region(software.amazon.awssdk.regions.Region.US_EAST_1)
            .credentialsProvider(
                software.amazon.awssdk.auth.credentials.StaticCredentialsProvider.create(
                    software.amazon.awssdk.auth.credentials.AwsBasicCredentials.create("dummy", "dummy")
                )
            )
            .build();
    }
}
