package com.inttra.mercury.cloudsdk.database.command;

import com.inttra.mercury.cloudsdk.database.config.DynamoDbClientConfig;
import com.inttra.mercury.cloudsdk.database.util.DynamoDbAdminUtil;
import com.inttra.mercury.cloudsdk.database.util.EntityTableMetadata;
import io.dropwizard.core.Configuration;
import io.dropwizard.core.cli.ConfiguredCommand;
import io.dropwizard.core.setup.Bootstrap;
import lombok.extern.slf4j.Slf4j;
import net.sourceforge.argparse4j.inf.Namespace;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import java.util.List;

/**
 * Dropwizard command for managing DynamoDB tables and indexes using entity/domain class metadata.
 *
 * @param <T> Dropwizard configuration type
 * @since 1.0
 */
@Slf4j
public final class DynamoDbAdminCommand<T extends Configuration>
    extends ConfiguredCommand<T> {
    
    private final List<Class<?>> entityClasses;
    private final DynamoDbClientConfig clientConfig;
    
    /**
     * Constructs a new DynamoDbAdminCommand.
     *
     * @param entityClasses List of entity/domain classes annotated with DynamoDB metadata
     * @since 1.0
     */
    public DynamoDbAdminCommand(final List<Class<?>> entityClasses, final DynamoDbClientConfig clientConfig) {
        super("dynamodb-admin", "Manage DynamoDB tables and indexes from entity/domain classes.");
        if (entityClasses == null) {
            throw new IllegalArgumentException("entityClasses must not be null");
        }
        if (clientConfig == null) {
            throw new IllegalArgumentException("clientConfig must not be null");
        }
        this.entityClasses = entityClasses;
        this.clientConfig = clientConfig;
    }
    
    @Override
    protected void run(final Bootstrap<T> bootstrap, final Namespace namespace, final T configuration) {
        try (DynamoDbClient client = DynamoDbClient.create()) {
            for (final Class<?> entityClass : entityClasses) {
                final EntityTableMetadata metadata = EntityTableMetadata.fromEntityClass(entityClass);
                log.info("Ensuring table exists: {}", metadata.getTableName());
                DynamoDbAdminUtil.createTableIfNotExists(
                    client,
                    metadata.getTableName(),
                    metadata.getKeySchema(),
                    metadata.getAttributeDefinitions(),
                    metadata.getProvisionedThroughput(),
                    metadata.isOnDemandMode()
                );
                
                // GSIs
                metadata.getGlobalSecondaryIndexes().forEach(gsi -> {
                    log.info("Ensuring GSI exists: {}", gsi.getIndexName());
                    DynamoDbAdminUtil.addGlobalSecondaryIndexIfNotExists(
                        client,
                        metadata.getTableName(),
                        gsi.getIndexName(),
                        gsi.getPartitionKey(),
                        gsi.getPartitionKeyType(),
                        gsi.getSortKey(),
                        gsi.getSortKeyType(),
                        gsi.getProjectionType(),
                        gsi.getNonKeyAttributes(),
                        gsi.getReadCapacity(),
                        gsi.getWriteCapacity()
                    );
                });
                
                // TTL
                metadata.getTtlAttributeName().ifPresent(ttlAttr -> {
                    log.info("Enabling TTL on attribute: {}", ttlAttr);
                    DynamoDbAdminUtil.enableTimeToLive(client, metadata.getTableName(), ttlAttr);
                });
                
                // Streams
                metadata.getStreamViewType().ifPresent(viewType -> {
                    log.info("Enabling Streams with view type: {}", viewType);
                    DynamoDbAdminUtil.enableStreams(client, metadata.getTableName(), viewType);
                });
            }
        }
    }
}