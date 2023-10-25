package com.inttra.mercury.dynamo.respository.module;

import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.services.dynamodbv2.AmazonDynamoDB;
import com.amazonaws.services.dynamodbv2.AmazonDynamoDBClientBuilder;
import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBMapper;
import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBMapperConfig;
import com.amazonaws.services.dynamodbv2.document.DynamoDB;
import com.amazonaws.util.StringUtils;
import com.google.common.base.Strings;
import com.google.inject.AbstractModule;
import io.dropwizard.core.setup.Environment;


import static com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBMapperConfig.TableNameOverride.withTableNamePrefix;

public class DynamoDBModule extends AbstractModule {

    private final DynamoDbConfig config;
    private final Environment environment;

    public DynamoDBModule(DynamoDbConfig config, Environment environment) {
        this.config = config;
        this.environment = environment;
    }

    @Override
    protected void configure() {
        final AmazonDynamoDB dynamoDbClient = newClient();
        final String prefix = config.getEnvironment() + "_";
        final DynamoDBMapperConfig dynamoDBMapperConfig = DynamoDBMapperConfig.builder()
            .withTableNameOverride(withTableNamePrefix(prefix))
            .build();
        final DynamoDBMapper mapper = new DynamoDBMapper(dynamoDbClient, dynamoDBMapperConfig);

        bind(DynamoDBMapperConfig.class).toInstance(dynamoDBMapperConfig);
        bind(AmazonDynamoDB.class).toInstance(dynamoDbClient);
        bind(DynamoDB.class).toInstance(new DynamoDB(dynamoDbClient));
        bind(DynamoDBMapper.class).toInstance(mapper);

    }

    private  final AmazonDynamoDB newClient() {
        AmazonDynamoDB client;
        if (!Strings.isNullOrEmpty(config.getRegionEndpoint()) && !Strings.isNullOrEmpty(config.getSigningRegion())) {
            client = AmazonDynamoDBClientBuilder.standard()
                .withEndpointConfiguration(new AwsClientBuilder.EndpointConfiguration(config.getRegionEndpoint(),
                    config.getSigningRegion())).build();
        } else {
            client = AmazonDynamoDBClientBuilder.standard().build();
        }
        return client;
    }
}
