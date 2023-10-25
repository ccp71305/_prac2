package com.inttra.mercury.dynamo.respository.command;

import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.services.dynamodbv2.AmazonDynamoDB;
import com.amazonaws.services.dynamodbv2.AmazonDynamoDBClientBuilder;
import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBMapper;
import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBMapperConfig;
import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBMapperTableModel;
import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBTableMapper;
import com.amazonaws.services.dynamodbv2.model.AttributeDefinition;
import com.amazonaws.services.dynamodbv2.model.CreateGlobalSecondaryIndexAction;
import com.amazonaws.services.dynamodbv2.model.CreateTableRequest;
import com.amazonaws.services.dynamodbv2.model.DescribeTableResult;
import com.amazonaws.services.dynamodbv2.model.DescribeTimeToLiveRequest;
import com.amazonaws.services.dynamodbv2.model.DescribeTimeToLiveResult;
import com.amazonaws.services.dynamodbv2.model.GlobalSecondaryIndex;
import com.amazonaws.services.dynamodbv2.model.GlobalSecondaryIndexDescription;
import com.amazonaws.services.dynamodbv2.model.GlobalSecondaryIndexUpdate;
import com.amazonaws.services.dynamodbv2.model.KeySchemaElement;
import com.amazonaws.services.dynamodbv2.model.KeyType;
import com.amazonaws.services.dynamodbv2.model.Projection;
import com.amazonaws.services.dynamodbv2.model.ProjectionType;
import com.amazonaws.services.dynamodbv2.model.ProvisionedThroughput;
import com.amazonaws.services.dynamodbv2.model.SSESpecification;
import com.amazonaws.services.dynamodbv2.model.ScalarAttributeType;
import com.amazonaws.services.dynamodbv2.model.StreamSpecification;
import com.amazonaws.services.dynamodbv2.model.TableDescription;
import com.amazonaws.services.dynamodbv2.model.TimeToLiveSpecification;
import com.amazonaws.services.dynamodbv2.model.UpdateTableRequest;
import com.amazonaws.services.dynamodbv2.model.UpdateTableResult;
import com.amazonaws.services.dynamodbv2.model.UpdateTimeToLiveRequest;
import com.amazonaws.services.dynamodbv2.util.TableUtils;
import com.amazonaws.util.StringUtils;
import com.google.common.base.Strings;
import com.google.common.util.concurrent.Uninterruptibles;
import com.inttra.mercury.dynamo.annotation.DynamoDBStream;
import com.inttra.mercury.dynamo.respository.module.DynamoDbConfig;
import com.inttra.mercury.dynamo.respository.module.DynamoDbGsiConfig;
import io.dropwizard.core.Configuration;
import io.dropwizard.core.cli.ConfiguredCommand;
import jakarta.validation.constraints.NotNull;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBMapperConfig.TableNameOverride.withTableNamePrefix;

@Slf4j
public abstract class AbstractDynamoCommand<T extends Configuration> extends ConfiguredCommand<T> {

    private static final Logger logger = LoggerFactory.getLogger(AbstractDynamoCommand.class);
    public AbstractDynamoCommand() {
        super("dynamo-create", "Create dynamo tables.");
    }

    protected void execute(Command command, DynamoDbConfig dynamoDbConfig) throws InterruptedException {
        if (StringUtils.isNullOrEmpty(dynamoDbConfig.getEnvironment())) {
            throw new IllegalArgumentException("Prefix can not be empty");
        }
        final AmazonDynamoDB client = newClient(dynamoDbConfig.getRegionEndpoint(),dynamoDbConfig.getSigningRegion());
        final String prefix = dynamoDbConfig.getEnvironment() + "_";
        final DynamoDBMapperConfig dynamoDBMapperConfig = DynamoDBMapperConfig.builder()
                .withTableNameOverride(withTableNamePrefix(prefix))
                .withTableNameResolver(DynamoDBMapperConfig.DefaultTableNameResolver.INSTANCE)
                .build();
        final DynamoDBMapper dynamoDBMapper = new DynamoDBMapper(client, dynamoDBMapperConfig);

        command.run(client, dynamoDBMapper);
    }

    protected void execute(CommandWithDynamoDBConfig command, DynamoDbConfig dynamoDbConfig) throws InterruptedException {
        if (StringUtils.isNullOrEmpty(dynamoDbConfig.getEnvironment())) {
            throw new IllegalArgumentException("Prefix can not be empty");
        }
        final AmazonDynamoDB client = newClient(dynamoDbConfig.getRegionEndpoint(),dynamoDbConfig.getSigningRegion());
        final String prefix = dynamoDbConfig.getEnvironment() + "_";
        final DynamoDBMapperConfig dynamoDBMapperConfig = DynamoDBMapperConfig.builder()
                .withTableNameOverride(withTableNamePrefix(prefix))
                .withTableNameResolver(DynamoDBMapperConfig.DefaultTableNameResolver.INSTANCE)
                .build();
        final DynamoDBMapper dynamoDBMapper = new DynamoDBMapper(client, dynamoDBMapperConfig);

        command.run(client, dynamoDBMapper, dynamoDBMapperConfig);
    }

    private  final AmazonDynamoDB newClient(String regionEndpoint, String signingRegion) {
        AmazonDynamoDB client;
    if (!Strings.isNullOrEmpty(regionEndpoint) && !Strings.isNullOrEmpty(signingRegion)) {
            client = AmazonDynamoDBClientBuilder.standard()
                .withEndpointConfiguration(new AwsClientBuilder.EndpointConfiguration(regionEndpoint,
                    signingRegion)).build();
            logger.info(String.format("Created client with region endpoint %s and signing region %s", regionEndpoint, signingRegion));
        } else {
            client = AmazonDynamoDBClientBuilder.standard().build();
        }
        return client;
    }

    protected void createTableAndWaitUntilActive(
            AmazonDynamoDB client,
            DynamoDBMapper dynamoDBMapper,
            Class clazz) throws InterruptedException {

        final ProvisionedThroughput throughput = new ProvisionedThroughput(100L, 100L);
        final CreateTableRequest createTableRequest = dynamoDBMapper.generateCreateTableRequest(clazz)
                .withProvisionedThroughput(throughput);
        
        if (createTableRequest.getGlobalSecondaryIndexes() != null) {
            createTableRequest.getGlobalSecondaryIndexes().forEach(gsi -> gsi.setProvisionedThroughput(throughput));
        }
            
        final boolean created = TableUtils.createTableIfNotExists(client, createTableRequest);
        if (created) {
            TableUtils.waitUntilActive(client, createTableRequest.getTableName());
        } else {
            log.info("Table already exists for {} ", clazz.getName());
        }
        log.info("Processed resources: {}", createTableRequest);
    }


    protected void createTableAndWaitUntilActive(
            AmazonDynamoDB client,
            DynamoDBMapper dynamoDBMapper,
            Class clazz,
            Long readThroughput,
            Long writeThroughput) throws InterruptedException {
        createTableAndWaitUntilActive(client, dynamoDBMapper,  clazz, readThroughput, writeThroughput, new HashMap<>());
    }


    protected void createTableAndWaitUntilActive(
            AmazonDynamoDB client,
            DynamoDBMapper dynamoDBMapper,
            Class clazz,
            Long readThroughput,
            Long writeThroughput,
            Map<String, Projection> gsiProjections) throws InterruptedException {

        final ProvisionedThroughput throughput = new ProvisionedThroughput(readThroughput, writeThroughput);
        final CreateTableRequest createTableRequest = dynamoDBMapper.generateCreateTableRequest(clazz)
                .withProvisionedThroughput(throughput);

        if (createTableRequest.getGlobalSecondaryIndexes() != null) {
            for (GlobalSecondaryIndex gsi : createTableRequest.getGlobalSecondaryIndexes()) {
                if(gsiProjections != null && gsiProjections.containsKey(gsi.getIndexName())) {
                    Projection projection = gsiProjections.getOrDefault(gsi.getIndexName(), gsi.getProjection());
                    gsi.setProjection(projection);
                }
                gsi.setProvisionedThroughput(throughput);
            }
        }

        final boolean created = TableUtils.createTableIfNotExists(client, createTableRequest);
        if (created) {
            TableUtils.waitUntilActive(client, createTableRequest.getTableName());
        } else {
            log.info("Table already exists for {} ", clazz.getName());
        }
        log.info("Processed resources: {}", createTableRequest);
    }

    protected void createTableAndWaitUntilActive(
            AmazonDynamoDB client,
            DynamoDBMapper dynamoDBMapper,
            Class clazz, boolean sseEnabled) throws InterruptedException {

        final ProvisionedThroughput throughput = new ProvisionedThroughput(100L, 100L);
        final CreateTableRequest createTableRequest = dynamoDBMapper.generateCreateTableRequest(clazz)
                .withProvisionedThroughput(throughput).withSSESpecification(new SSESpecification().withEnabled(sseEnabled));

        if (createTableRequest.getGlobalSecondaryIndexes() != null) {
            createTableRequest.getGlobalSecondaryIndexes().forEach(gsi -> gsi.setProvisionedThroughput(throughput));
        }

        final boolean created = TableUtils.createTableIfNotExists(client, createTableRequest);
        if (created) {
            TableUtils.waitUntilActive(client, createTableRequest.getTableName());
        } else {
            log.info("Table already exists for {} ", clazz.getName());
        }
        log.info("Processed resources: {}", createTableRequest);
    }

    protected void createTableAndWaitUntilActive(
            AmazonDynamoDB client,
            DynamoDBMapper dynamoDBMapper,
            Class clazz,
            Long readThroughput,
            Long writeThroughput,
            boolean sseEnabled) throws InterruptedException {

        final ProvisionedThroughput throughput = new ProvisionedThroughput(readThroughput, writeThroughput);

        CreateTableRequest createTableRequest = dynamoDBMapper.generateCreateTableRequest(clazz)
                .withProvisionedThroughput(throughput).withSSESpecification(new SSESpecification().withEnabled(sseEnabled));

        if (createTableRequest.getGlobalSecondaryIndexes() != null) {
            createTableRequest.getGlobalSecondaryIndexes().forEach(gsi -> gsi.setProvisionedThroughput(throughput));
        }

        final boolean created = TableUtils.createTableIfNotExists(client, createTableRequest);
        if (created) {
            TableUtils.waitUntilActive(client, createTableRequest.getTableName());
        } else {
            log.info("Table already exists for {} ", clazz.getName());
        }
        log.info("Processed resources: {}", createTableRequest);
    }

    protected void createTableAndWaitUntilActive(
            AmazonDynamoDB client,
            DynamoDBMapper dynamoDBMapper,
            Class clazz,
            Long readThroughput,
            Long writeThroughput,
            List<DynamoDbGsiConfig> gsiConfigs) throws InterruptedException {

        if (clazz == null) {
            throw new InterruptedException("Class cannot be null");
        }
        final ProvisionedThroughput throughput = new ProvisionedThroughput(readThroughput, writeThroughput);

        List<GlobalSecondaryIndex> globalSecondaryIndexes = resolveGlobalSecondaryIndexes(gsiConfigs);

        CreateTableRequest createTableRequest = dynamoDBMapper.generateCreateTableRequest(clazz)
                .withProvisionedThroughput(throughput);
        if (!globalSecondaryIndexes.isEmpty()) {
            createTableRequest = createTableRequest.withGlobalSecondaryIndexes(globalSecondaryIndexes);
        }

        final boolean created = TableUtils.createTableIfNotExists(client, createTableRequest);
        if (created) {
            TableUtils.waitUntilActive(client, createTableRequest.getTableName());
        } else {
            log.info("Table already exists for {} ", clazz.getName());
        }
        log.info("Processed resources: {}", createTableRequest);
    }

    private List<GlobalSecondaryIndex> resolveGlobalSecondaryIndexes(List<DynamoDbGsiConfig> gsiConfigs) {
        List<GlobalSecondaryIndex> globalSecondaryIndexes = new ArrayList<>();
        if (gsiConfigs != null) {
            gsiConfigs.forEach((DynamoDbGsiConfig gsiConfig) -> {
                KeySchemaElement hashKeyType = new KeySchemaElement().withAttributeName(gsiConfig.getHashKey()).withKeyType(KeyType.HASH);
                Projection projectionType = new Projection().withProjectionType(gsiConfig.getProjectionType());

                final ProvisionedThroughput throughput = new ProvisionedThroughput(gsiConfig.getReadThroughput(), gsiConfig.getWriteThroughput());
                GlobalSecondaryIndex globalSecondaryIndex = new GlobalSecondaryIndex().withIndexName(gsiConfig.getIndexName())
                        .withProvisionedThroughput(throughput);

                String sortKey = gsiConfig.getSortKey();
                if (sortKey == null) {
                    globalSecondaryIndex = globalSecondaryIndex.withKeySchema(hashKeyType);
                } else {
                    KeySchemaElement sortKeyType = new KeySchemaElement().withAttributeName(sortKey).withKeyType(KeyType.RANGE);
                    globalSecondaryIndex = globalSecondaryIndex.withKeySchema(hashKeyType, sortKeyType);
                }
                globalSecondaryIndexes.add(globalSecondaryIndex.withProjection(projectionType));
            });
        }
        return globalSecondaryIndexes;
    }

    protected void createGlobalSecondaryIndexesIfNotExist(List<DynamoDbGsiConfig> dynamoDbGsiConfigs, AmazonDynamoDB client, DynamoDBMapper dynamoDBMapper, Class clazz) {
        String tableName = getTableNameWithEnvironmentalPrefix(dynamoDBMapper, clazz);
        List<String> existingIndexNames = fetchExistingIndexNames(client, tableName);
        for (DynamoDbGsiConfig dynamoDbGsiConfig : dynamoDbGsiConfigs) {
            if (!existingIndexNames.contains(dynamoDbGsiConfig.getIndexName())) {
                log.info("Creating index {}", dynamoDbGsiConfig.getIndexName());
                createGlobalSecondaryIndex(client, tableName, dynamoDbGsiConfig);
            } else {
                log.info("Index {} already exists", dynamoDbGsiConfig.getIndexName());
            }
        }
    }

    private List<String> fetchExistingIndexNames(AmazonDynamoDB client, String tableName) {
        DescribeTableResult describeTableResult = client.describeTable(tableName);
        TableDescription tableDescription = describeTableResult.getTable();
        List<GlobalSecondaryIndexDescription> globalSecondaryIndexDescriptions = tableDescription.getGlobalSecondaryIndexes();
        if (globalSecondaryIndexDescriptions != null) {
            return globalSecondaryIndexDescriptions.stream().map(GlobalSecondaryIndexDescription::getIndexName).collect(Collectors.toList());
        } else {
            return Collections.emptyList();
        }
    }

    private void createGlobalSecondaryIndex(AmazonDynamoDB client, String tableName, DynamoDbGsiConfig dynamoDbGsiConfig) {
        GlobalSecondaryIndexUpdate gsiUpdates = generateGSIUpdates(dynamoDbGsiConfig);
        List<AttributeDefinition> attributeDefinitions = generateAttributeDefinitions(dynamoDbGsiConfig);
        UpdateTableRequest updateTableRequest = new UpdateTableRequest().withTableName(tableName).withGlobalSecondaryIndexUpdates(gsiUpdates).withAttributeDefinitions(attributeDefinitions);
        try {
            client.updateTable(updateTableRequest);
        } catch (Exception e) {
            log.info("The command will create one index at a time and the rest of the new indexes are ignored. Please wait until the indexing finished for another one." + e.getMessage());
        }
    }

    private List<AttributeDefinition> generateAttributeDefinitions(DynamoDbGsiConfig dynamoDbGsiConfig) {
        List<AttributeDefinition> attributeDefinitions = new ArrayList<>();
        AttributeDefinition hashKeyAttributeDefinition = new AttributeDefinition().withAttributeName(dynamoDbGsiConfig.getHashKey()).withAttributeType("S");
        AttributeDefinition sortKeyAttributeDefinition = new AttributeDefinition().withAttributeName(dynamoDbGsiConfig.getSortKey()).withAttributeType("S");
        attributeDefinitions.add(hashKeyAttributeDefinition);
        if (dynamoDbGsiConfig.getSortKey() != null) {
            attributeDefinitions.add(sortKeyAttributeDefinition);
        }
        return attributeDefinitions;
    }

    private GlobalSecondaryIndexUpdate generateGSIUpdates(DynamoDbGsiConfig gsiConfig) {
        CreateGlobalSecondaryIndexAction createGlobalSecondaryIndexAction = new CreateGlobalSecondaryIndexAction()
                    .withIndexName(gsiConfig.getIndexName())
                    .withProjection(new Projection().withProjectionType(gsiConfig.getProjectionType()))
                    .withProvisionedThroughput(new ProvisionedThroughput(gsiConfig.getReadThroughput(), gsiConfig.getWriteThroughput()));
        KeySchemaElement hashKeyType = new KeySchemaElement().withAttributeName(gsiConfig.getHashKey()).withKeyType(KeyType.HASH);
        if (gsiConfig.getSortKey() == null) {
            createGlobalSecondaryIndexAction.withKeySchema(hashKeyType);
        } else {
            KeySchemaElement sortKeyType = new KeySchemaElement().withAttributeName(gsiConfig.getSortKey()).withKeyType(KeyType.RANGE);
            createGlobalSecondaryIndexAction.withKeySchema(hashKeyType, sortKeyType);
        }
        return new GlobalSecondaryIndexUpdate().withCreate(createGlobalSecondaryIndexAction);
    }

    protected String getTableNameWithEnvironmentalPrefix(DynamoDBMapper dynamoDBMapper, Class clazz) {
        CreateTableRequest createTableRequest = dynamoDBMapper.generateCreateTableRequest(clazz);
        return createTableRequest.getTableName();
    }


    protected void enableTimeToLive(AmazonDynamoDB client,
                                  DynamoDBMapper dynamoDBMapper,
                                  Class clazz,
                                  Predicate checkForTTL,
                                  String ttlAttributeName) {
        try {
            if(Strings.isNullOrEmpty(ttlAttributeName) || Strings.isNullOrEmpty(ttlAttributeName.trim())) {
                throw new RuntimeException("TTL Attribute cannot be empty");
            }

            if (checkForTTL.test(clazz)) {
                DynamoDBTableMapper<?, ?, ?> tableMapper = dynamoDBMapper.newTableMapper(clazz);
                String tableName = tableMapper.describeTable().getTableName();

                DescribeTimeToLiveResult describeTimeToLiveResult = client.describeTimeToLive(new DescribeTimeToLiveRequest()
                        .withTableName(tableName));

                if(describeTimeToLiveResult != null
                        && describeTimeToLiveResult.getTimeToLiveDescription() != null
                        && "ENABLED".equalsIgnoreCase(describeTimeToLiveResult.getTimeToLiveDescription().getTimeToLiveStatus())) {
                    log.info("TTL is already enabled on table : " + tableName);
                    return;
                }

                UpdateTimeToLiveRequest updateTimeToLiveRequest = new UpdateTimeToLiveRequest()
                        .withTableName(tableName)
                        .withTimeToLiveSpecification(new TimeToLiveSpecification()
                                .withEnabled(true)
                                .withAttributeName(ttlAttributeName));

                client.updateTimeToLive(updateTimeToLiveRequest);
                TableUtils.waitUntilActive(client, tableName);
                log.info(String.format("Set TTL on table %s", tableName));
            }
        } catch (Throwable e) {
            log.error(String.format("Unable to set TTL on class %s", clazz), e);
        }
    }


    protected void enableTableStreaming(AmazonDynamoDB client, DynamoDBMapper dynamoDBMapper, Class clazz) {
        Annotation dynamoDBStreamAnnotation =  clazz.getAnnotation(DynamoDBStream.class);
        if(dynamoDBStreamAnnotation != null && dynamoDBStreamAnnotation instanceof DynamoDBStream) {
            DynamoDBTableMapper<?, ?, ?> tableMapper = dynamoDBMapper.newTableMapper(clazz);
            String tableName = tableMapper.describeTable().getTableName();

            try {

                DescribeTableResult describeTableResult = client.describeTable(tableName);
                if(describeTableResult != null
                        && describeTableResult.getTable() != null
                        && describeTableResult.getTable().getStreamSpecification() != null
                        && describeTableResult.getTable().getStreamSpecification().isStreamEnabled()) {
                    log.info("Streams already enabled on table: " + tableName);
                    return;
                }

                UpdateTableRequest updateTableRequest = new UpdateTableRequest()
                        .withTableName(tableName)
                        .withStreamSpecification(new StreamSpecification()
                                .withStreamEnabled(true)
                                .withStreamViewType(((DynamoDBStream)dynamoDBStreamAnnotation).value()));

                client.updateTable(updateTableRequest);
                TableUtils.waitUntilActive(client, tableName);
                log.info("Streams enabled on table: " + tableName);

            } catch (Throwable e) {
                log.error(String.format("Unable to enable Streaming on table %s", tableName));
            }
        }
    }


    private static Optional<GlobalSecondaryIndexDescription> getGsiIndex(String gsiName, AmazonDynamoDB client, String tableName) {
        DescribeTableResult describeTableResult = client.describeTable(tableName);

        if (describeTableResult.getTable().getGlobalSecondaryIndexes() != null) {
            return describeTableResult.getTable().getGlobalSecondaryIndexes().stream().filter(index -> gsiName.equals(index.getIndexName())).findFirst();
        }
        return Optional.empty();
    }

    protected <T> void addGolbalSecondaryIndex(Class<T> entityClass,
                                                DynamoDBMapper mapper,
                                                DynamoDBMapperConfig dynamoDBMapperConfig,
                                                AmazonDynamoDB client,
                                               Long gsiReadCapacity,
                                               Long gsiWriteCapacity,
                                               @NotNull final Map<String, Projection> gsiProjections) {

        DynamoDBMapperTableModel<T> tableModel = mapper.getTableModel(entityClass);
        Collection<GlobalSecondaryIndex> gsis = tableModel.globalSecondaryIndexes();

        final String tableName = dynamoDBMapperConfig.getTableNameResolver().getTableName(entityClass, dynamoDBMapperConfig);

        if (gsis == null || gsis.isEmpty()) {
            return; //no gsis
        }
        Projection defaultProjection = new Projection().withProjectionType(ProjectionType.KEYS_ONLY);

        try {

            if(gsiReadCapacity == null || gsiReadCapacity <=0 || gsiWriteCapacity == null || gsiWriteCapacity < 0) {
                throw new RuntimeException("GSI Read & Write Capacity must be a non zero number");
            }

            ProvisionedThroughput provisionedThroughput = new ProvisionedThroughput(gsiReadCapacity, gsiWriteCapacity);

            gsis.forEach(
                    gsi -> {
                        if (getGsiIndex(gsi.getIndexName(), client, tableName).isPresent()) {
                            log.info(tableName + "." + gsi.getIndexName() + " already exists.");
                        } else {
                            DescribeTableResult describeTableResult = client.describeTable(tableName);

                            if (describeTableResult.getTable().getGlobalSecondaryIndexes() != null) {
                                Optional<?> actualGsi = describeTableResult.getTable().getGlobalSecondaryIndexes().stream().filter(index -> gsi.getIndexName().equals(index.getIndexName())).findFirst();
                                if (actualGsi.isPresent()) {
                                    return; //gsi exists already
                                }
                            }


                            CreateGlobalSecondaryIndexAction createRequest = new CreateGlobalSecondaryIndexAction()
                                    .withIndexName(gsi.getIndexName())
                                    .withProjection(gsiProjections.getOrDefault(gsi.getIndexName(), defaultProjection))
                                    .withKeySchema(gsi.getKeySchema())
                                    .withProvisionedThroughput(provisionedThroughput);

                            List<AttributeDefinition> attributes = gsi.getKeySchema().stream()
                                    .map(key -> new AttributeDefinition()
                                            .withAttributeName(key.getAttributeName())
                                            .withAttributeType(describeTableResult.getTable()
                                                    .getAttributeDefinitions().stream()
                                                    .filter(a -> a.getAttributeName().equals(key.getAttributeName()))
                                                    .map(a -> a.getAttributeType())
                                                    .findFirst()
                                                    .orElse(ScalarAttributeType.S.toString())
                                            ))
                                    .collect(Collectors.toList());

                            UpdateTableRequest updateTableRequest = new UpdateTableRequest()
                                    .withTableName(tableName)
                                    .withAttributeDefinitions(attributes)
                                    .withGlobalSecondaryIndexUpdates(new GlobalSecondaryIndexUpdate().withCreate(createRequest));

                            boolean indexActive = updateTable(client, updateTableRequest);
                            log.info("Index is active: " + indexActive);
                        }
                    }
            );
        }
        catch (Throwable e) {
            log.error(String.format("Error while creating GSI for table %s", tableName), e);
        }

    }

    private static <T> boolean updateTable(AmazonDynamoDB client, UpdateTableRequest updateTableRequest) {
        try {
            UpdateTableResult updateTableResult = client.updateTable(updateTableRequest);

            TableDescription tableDescription = updateTableResult.getTableDescription();
            log.info("Index request sent: " + tableDescription.getGlobalSecondaryIndexes());

            return awaitIndexActive(client, updateTableResult);
        } catch (Exception e) {
            log.error("Error updating table: ", e);
        }
        return false;
    }

    private static boolean awaitIndexActive(AmazonDynamoDB client, UpdateTableResult result) {

        Set<String> gsiNames = result.getTableDescription().getGlobalSecondaryIndexes()
                .stream().map(gsi -> gsi.getIndexName()).collect(Collectors.toSet());

        for (int i = 0; i < 40; i++) { //try for 40*30sec = 20min max
            DescribeTableResult describeTableResult = client.describeTable(result.getTableDescription().getTableName());
            if (gsiNames.isEmpty()) {
                return true;
            }
            if (describeTableResult.getTable().getGlobalSecondaryIndexes() != null) {
                describeTableResult.getTable().getGlobalSecondaryIndexes().forEach(
                        gsiDesc -> {
                            if (Boolean.TRUE.equals(gsiDesc.isBackfilling()) || !"ACTIVE".equals(gsiDesc.getIndexStatus())) {
                                log.info("Index status: " + gsiDesc.getIndexStatus() + ". Waiting 30 sec to refresh status.");
                                Uninterruptibles.sleepUninterruptibly(30, TimeUnit.SECONDS);
                            } else {
                                log.info("Index is active: " + gsiDesc.getIndexName());
                                gsiNames.remove(gsiDesc.getIndexName());
                                if (gsiNames.isEmpty()) {
                                    return;
                                }
                            }
                        }
                );
            } else {
                log.info("Waiting 30 sec to see index creating.");
                Uninterruptibles.sleepUninterruptibly(30, TimeUnit.SECONDS);
            }
        }
        return false;
    }


    @FunctionalInterface
    protected interface Command {

        void run(
                AmazonDynamoDB client,
                DynamoDBMapper dynamoDBMapper) throws InterruptedException;
    }

    @FunctionalInterface
    protected interface CommandWithDynamoDBConfig {

        void run(
                AmazonDynamoDB client,
                DynamoDBMapper dynamoDBMapper,
                DynamoDBMapperConfig dynamoDBMapperConfig) throws InterruptedException;
    }
}
