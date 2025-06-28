package com.inttra.mercury.cloudsdk.aws.module;

import com.amazonaws.services.sqs.AmazonSQS;
import com.amazonaws.services.sqs.AmazonSQSClientBuilder;
import com.google.inject.AbstractModule;
import com.google.inject.name.Names;
import io.dropwizard.core.setup.Environment;
import jakarta.validation.constraints.NotNull;


public class SQSModule extends AbstractModule {

    private final Environment environment;
    private final AmazonSQS amazonSQSReader;
    private final AmazonSQS amazonSQSWriter;

    public SQSModule(Environment environment) {
        this.environment = environment;
        this.amazonSQSReader = AmazonSQSClientBuilder.standard().withClientConfiguration(AWSConstants.STANDARD_SQS_READER_CONFIGURATION).build();
        this.amazonSQSWriter = AmazonSQSClientBuilder.standard().withClientConfiguration(AWSConstants.STANDARD_SQS_WRITER_CONFIGURATION).build();
    }

    public SQSModule(Environment environment, @NotNull AmazonSQS amazonSQSReader, @NotNull AmazonSQS amazonSQSWriter) {
        this.environment = environment;
        this.amazonSQSReader = amazonSQSReader;
        this.amazonSQSWriter = amazonSQSWriter;
    }

    @Override
    protected void configure() {
        bind(AmazonSQS.class).annotatedWith(Names.named(SQSReader.READER_NAME))
                .toInstance(this.amazonSQSReader);
        bind(AmazonSQS.class).annotatedWith(Names.named(SQSWriter.WRITER_NAME))
                .toInstance(this.amazonSQSWriter);

    }
}