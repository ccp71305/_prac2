package com.inttra.mercury.utils.localdynamodb;

import com.amazonaws.services.dynamodbv2.local.main.ServerRunner;
import com.amazonaws.services.dynamodbv2.local.server.DynamoDBProxyServer;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import java.net.ServerSocket;

@Slf4j
public class LocalDynamoDBServer {
    private DynamoDBProxyServer dynamoDBProxyServer;

    @Getter
    private int port;

    public String getServerURL() {
        return "http://localhost:"+ String.valueOf(this.port);
    }

    public LocalDynamoDBServer(int portNumber)  {
        this.port  =  portNumber;
    }

    public LocalDynamoDBServer()  {
        this(getAvailablePort());
    }

    public void start() throws Exception {
        final String[] localArgs = {"-inMemory", "-port",  String.valueOf(this.port),  "-disableTelemetry"};
        dynamoDBProxyServer = ServerRunner.createServerFromCommandLineArgs(localArgs);
        dynamoDBProxyServer.start();
    }

    private static int getAvailablePort() {
        try (final ServerSocket serverSocket = new ServerSocket(0)) {
            return serverSocket.getLocalPort();
        }
        catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void stop() throws Exception {
        if (dynamoDBProxyServer != null) {
            dynamoDBProxyServer.stop();
        }
    }
}
