package com.inttra.mercury.test.dynamodb.extension;

import com.amazonaws.services.dynamodbv2.local.main.ServerRunner;
import com.amazonaws.services.dynamodbv2.local.server.DynamoDBProxyServer;
import com.inttra.mercury.test.dynamodb.config.DynamoDbTestConfig;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import java.net.ServerSocket;
import java.net.URI;

/**
 * JUnit 5 extension that manages the lifecycle of DynamoDB Local embedded server.
 * This extension starts an embedded DynamoDB Local instance before all tests
 * and stops it after all tests are completed.
 * 
 * <p>No Docker required - DynamoDB Local runs as an embedded server in the test process.
 * 
 * <p>It also provides parameter resolution for DynamoDB clients in test methods.
 *
 * @since 1.0.6-SNAPSHOT
 */
@Slf4j
public class DynamoDbExtension implements BeforeAllCallback, AfterAllCallback, ParameterResolver {

    private static final String DYNAMODB_CLIENT_KEY = "dynamoDbClient";
    private static final String ENHANCED_CLIENT_KEY = "enhancedClient";
    private static final String TEST_CONFIG_KEY = "testConfig";
    private static final String DYNAMODB_SERVER_KEY = "dynamoDbServer";
    private static final String REGION = "us-east-1";
    private static final String ACCESS_KEY = "AKIAIOSFODNN7EXAMPLE";
    private static final String SECRET_KEY = "wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY";

    @Override
    public void beforeAll(final ExtensionContext context) throws Exception {
        log.info("Starting DynamoDB Local embedded server...");
        
        // Find an available port
        final int port = findAvailablePort();
        
        // Configure and start DynamoDB Local
        System.setProperty("sqlite4java.library.path", "target/native-libs");
        
        final String[] localArgs = {"-inMemory", "-port", String.valueOf(port)};
        final DynamoDBProxyServer server = ServerRunner.createServerFromCommandLineArgs(localArgs);
        server.start();
        
        final String endpoint = "http://localhost:" + port;
        log.info("DynamoDB Local started at: {}", endpoint);
        
        // Create DynamoDB client with configuration for local testing
        final DynamoDbClient dynamoDbClient = DynamoDbClient.builder()
                .endpointOverride(URI.create(endpoint))
                .region(Region.of(REGION))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(ACCESS_KEY, SECRET_KEY)))
                .overrideConfiguration(builder -> builder
                        .putHeader("Accept-Encoding", "identity"))
                .build();
        
        // Create Enhanced client
        final DynamoDbEnhancedClient enhancedClient = DynamoDbEnhancedClient.builder()
                .dynamoDbClient(dynamoDbClient)
                .build();
        
        // Create test config
        final DynamoDbTestConfig testConfig = DynamoDbTestConfig.builder()
                .endpointUrl(endpoint)
                .region(REGION)
                .accessKey(ACCESS_KEY)
                .secretKey(SECRET_KEY)
                .build();
        
        // Store in context
        getStore(context).put(DYNAMODB_SERVER_KEY, server);
        getStore(context).put(DYNAMODB_CLIENT_KEY, dynamoDbClient);
        getStore(context).put(ENHANCED_CLIENT_KEY, enhancedClient);
        getStore(context).put(TEST_CONFIG_KEY, testConfig);
        
        log.info("DynamoDB clients initialized successfully");
    }

    @Override
    public void afterAll(final ExtensionContext context) throws Exception {
        log.info("Stopping DynamoDB Local embedded server...");
        
        // Close clients
        final DynamoDbClient dynamoDbClient = getStore(context).get(DYNAMODB_CLIENT_KEY, DynamoDbClient.class);
        if (dynamoDbClient != null) {
            dynamoDbClient.close();
        }
        
        // Stop server
        final DynamoDBProxyServer server = getStore(context).get(DYNAMODB_SERVER_KEY, DynamoDBProxyServer.class);
        if (server != null) {
            try {
                server.stop();
            } catch (final Exception e) {
                log.warn("Error stopping DynamoDB Local server", e);
            }
        }
        
        log.info("DynamoDB Local embedded server stopped");
    }

    @Override
    public boolean supportsParameter(
            final ParameterContext parameterContext,
            final ExtensionContext extensionContext) {
        
        final Class<?> type = parameterContext.getParameter().getType();
        return type == DynamoDbClient.class
                || type == DynamoDbEnhancedClient.class
                || type == DynamoDbTestConfig.class;
    }

    @Override
    public Object resolveParameter(
            final ParameterContext parameterContext,
            final ExtensionContext extensionContext) {
        
        final Class<?> type = parameterContext.getParameter().getType();
        
        if (type == DynamoDbClient.class) {
            return getStore(extensionContext).get(DYNAMODB_CLIENT_KEY, DynamoDbClient.class);
        } else if (type == DynamoDbEnhancedClient.class) {
            return getStore(extensionContext).get(ENHANCED_CLIENT_KEY, DynamoDbEnhancedClient.class);
        } else if (type == DynamoDbTestConfig.class) {
            return getStore(extensionContext).get(TEST_CONFIG_KEY, DynamoDbTestConfig.class);
        }
        
        return null;
    }

    private ExtensionContext.Store getStore(final ExtensionContext context) {
        return context.getStore(ExtensionContext.Namespace.create(getClass()));
    }

    /**
     * Finds an available port for DynamoDB Local to bind to.
     *
     * @return an available port number
     * @throws RuntimeException if no port is available
     */
    private int findAvailablePort() {
        try (final ServerSocket socket = new ServerSocket(0)) {
            socket.setReuseAddress(true);
            return socket.getLocalPort();
        } catch (final Exception e) {
            throw new RuntimeException("Failed to find available port", e);
        }
    }
}
