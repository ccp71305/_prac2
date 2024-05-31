package com.inttra.mercury.utils.localelasticsearch;

import lombok.extern.slf4j.Slf4j;
import org.junit.Assert;
import org.junit.Test;

import java.io.IOException;

@Slf4j
public class LocalElasticSearchServerTest {

    @Test
    public void testLocalElasticSearchServerWithPortValues() throws InterruptedException, IOException {
        LocalElasticSearchServer elasticSearchServer = LocalElasticSearchServer.builder()
                .version("6.8.20")
                .clusterName("SampleTestServer")
                .httpPort(7135)
                .transportTcpPort(7136)
                .build();
        elasticSearchServer.start();

        Assert.assertEquals(7135, elasticSearchServer.getHttpPort());
        Assert.assertEquals(7136, elasticSearchServer.getTransportTcpPort());

        elasticSearchServer.stop();
    }

    @Test
    public void testLocalElasticSearchServerWithOutPortValues() throws InterruptedException, IOException {
        LocalElasticSearchServer elasticSearchServer = LocalElasticSearchServer.builder()
                .version("6.8.20")
                .clusterName("SampleTestServer")
                .build();
        elasticSearchServer.start();


        Assert.assertTrue(elasticSearchServer.getHttpPort() > 0);
        Assert.assertTrue(elasticSearchServer.getTransportTcpPort() > 0);

        log.info("Auto Assigned HttpPort: " + elasticSearchServer.getHttpPort());
        log.info("Auto Assigned TransportTcpPort: " + elasticSearchServer.getTransportTcpPort());

        elasticSearchServer.stop();
    }
}