package com.inttra.mercury.messaging.config;

import com.amazonaws.ClientConfiguration;
import com.amazonaws.retry.PredefinedBackoffStrategies;
import com.amazonaws.retry.RetryPolicy;
import com.amazonaws.services.sns.AmazonSNS;
import com.amazonaws.services.sns.AmazonSNSClientBuilder;
import com.google.inject.AbstractModule;
import io.dropwizard.core.setup.Environment;
import jakarta.validation.constraints.NotNull;

import static com.inttra.mercury.util.AWSConstants.STANDARD_SNS_PUBLISH_CONFIGURATION;

public class SNSModule extends AbstractModule {

    private final Environment environment;
    private final AmazonSNS amazonSNS;

    public SNSModule(Environment environment) {
        this.environment = environment;
        // Standard Client builder
        this.amazonSNS = AmazonSNSClientBuilder
                .standard()
                .withClientConfiguration(STANDARD_SNS_PUBLISH_CONFIGURATION)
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