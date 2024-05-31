package com.inttra.mercury.utils.localelasticsearch;

import jakarta.validation.constraints.NotEmpty;
import lombok.Builder;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import pl.allegro.tech.embeddedelasticsearch.EmbeddedElastic;
import pl.allegro.tech.embeddedelasticsearch.PopularProperties;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.concurrent.TimeUnit;


@Slf4j
public class LocalElasticSearchServer {

    @NotEmpty
    private  String version;

    @Getter
    private int httpPort;

    @Getter
    private int transportTcpPort;

    @NotEmpty
    private String clusterName;

    private EmbeddedElastic embeddedElasticServer;

    @Builder
    public LocalElasticSearchServer(@NotEmpty  String version, int httpPort, int transportTcpPort, @NotEmpty String clusterName) {
        this.version = version;
        this.httpPort  = httpPort > 0 ? httpPort : getAvailablePort();
        this.transportTcpPort = transportTcpPort > 0 ? transportTcpPort : getAvailablePort();
        this.clusterName = clusterName;

        init();
    }


    private void init() {
        embeddedElasticServer = EmbeddedElastic.builder()
                .withElasticVersion(version)
                .withSetting(PopularProperties.HTTP_PORT, httpPort)
                .withSetting(PopularProperties.TRANSPORT_TCP_PORT, transportTcpPort)
                .withSetting(PopularProperties.CLUSTER_NAME, clusterName)
                .withEsJavaOpts("-Xms128m -Xmx512m -XX:+IgnoreUnrecognizedVMOptions")
                .withStartTimeout(1, TimeUnit.MINUTES)
                .build();
    }

    public void start() throws IOException, InterruptedException {
        this.embeddedElasticServer.start();
    }

    public void stop() {
        if(this.embeddedElasticServer != null) {
            this.embeddedElasticServer.stop();
        }
    }

    private static int getAvailablePort() {
        try (final ServerSocket serverSocket = new ServerSocket(0)) {
            return serverSocket.getLocalPort();
        }
        catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

}
