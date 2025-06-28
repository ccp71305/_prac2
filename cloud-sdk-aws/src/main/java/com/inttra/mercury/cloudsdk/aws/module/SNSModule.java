package com.inttra.mercury.cloudsdk.aws.module;

import com.amazonaws.services.sns.AmazonSNS;
import com.amazonaws.services.sns.AmazonSNSClientBuilder;
import com.google.inject.AbstractModule;
import io.dropwizard.core.setup.Environment;
import jakarta.validation.constraints.NotNull;

public class SNSModule extends AbstractModule {

    private final Environment environment;
    private final AmazonSNS amazonSNS;

    public SNSModule(Environment environment) {
        this.environment = environment;
        // Standard Client builder
        this.amazonSNS = AmazonSNSClientBuilder
                .standard()
                .withClientConfiguration(AWSConstants.STANDARD_SNS_PUBLISH_CONFIGURATION)
                .build();
    }

    public SNSModule(Environment environment, @NotNull AmazonSNS amazonSNSClient) {
        this.environment = environment;
        this.amazonSNS = amazonSNSClient;
    }

    @Override
    protected void configure() {
        bind(AmazonSNS.class).toInstance(this.amazonSNS);
    }
}