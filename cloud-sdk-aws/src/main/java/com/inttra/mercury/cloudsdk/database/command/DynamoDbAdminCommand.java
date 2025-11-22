package com.inttra.mercury.cloudsdk.database.command;

import com.inttra.mercury.cloudsdk.database.config.DynamoDbClientConfig;
import com.inttra.mercury.cloudsdk.database.factory.DynamoRepositoryFactory;
import com.inttra.mercury.cloudsdk.database.util.DynamoDbAdminUtil;
import com.inttra.mercury.cloudsdk.database.util.EntityTableMetadata;
import io.dropwizard.core.Configuration;
import io.dropwizard.core.cli.ConfiguredCommand;
import io.dropwizard.core.setup.Bootstrap;
import lombok.extern.slf4j.Slf4j;
import net.sourceforge.argparse4j.inf.Namespace;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.BillingMode;
import software.amazon.awssdk.services.dynamodb.model.CreateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.GlobalSecondaryIndex;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.Projection;
import software.amazon.awssdk.services.dynamodb.model.ProjectionType;
import software.amazon.awssdk.services.dynamodb.model.ProvisionedThroughput;
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Dropwizard command for managing DynamoDB tables and indexes using entity/domain class metadata.
 *
 * @param <T> Dropwizard configuration type
 * @since 1.0
 */
@Slf4j
public class DynamoDbAdminCommand<T extends Configuration>
    extends ConfiguredCommand<T> {
    
    private final List<Class<?>> entityClasses;
    // Client config resolved from the Dropwizard configuration or provided by subclass
    private DynamoDbClientConfig clientConfig;
    
    /**
     * Constructs a new DynamoDbAdminCommand.
     *
     * @param entityClasses List of entity/domain classes annotated with DynamoDB metadata
     * @since 1.0
     */
    public DynamoDbAdminCommand(final List<Class<?>> entityClasses) {
        super("dynamo-create", "Manage DynamoDB tables and indexes from entity/domain classes.");
        if (entityClasses == null) {
            throw new IllegalArgumentException("entityClasses must not be null");
        }
        this.entityClasses = entityClasses;
    }
    
    /**
     * Resolve a {@link DynamoDbClientConfig} from the Dropwizard configuration.
     * Subclasses can override this to provide a config derived from their
     * application configuration. The default implementation returns null, which
     * results in using the default Dynamo client.
     *
     * @param configuration the Dropwizard configuration instance
     * @return a DynamoDbClientConfig or null to use a default client
     */
    protected DynamoDbClientConfig resolveClientConfig(final T configuration) {
        return null;
    }
    
    /**
     * Executes the command's logic, ensuring tables exist for the specified entity classes.
     * The method resolves a {@link DynamoDbClientConfig} from the application configuration
     * and iterates over the entity classes to create tables (along with global secondary indexes)
     * if they do not already exist.
     *
     * @param bootstrap   the Dropwizard bootstrap object for application setup
     * @param namespace   the namespace object containing parsed command-line arguments
     * @param configuration the Dropwizard configuration instance
     */
    @Override
    protected void run(final Bootstrap<T> bootstrap, final Namespace namespace, final T configuration) {
        // Allow subclasses to resolve a DynamoDbClientConfig from the application configuration
        this.clientConfig = resolveClientConfig(configuration);
        // Log resolved client configuration (sanitize credentials)
        if (this.clientConfig != null) {
            log.info("Resolved DynamoDbClientConfig: tablePrefix='{}', endpointOverride='{}', region='{}'",
                this.clientConfig.getTablePrefix(), this.clientConfig.getEndpointOverride(), this.clientConfig.getRegion());
        } else {
            log.info("No DynamoDbClientConfig resolved; using default client configuration");
        }
        
        for (final Class<?> entityClass : entityClasses) {
            final EntityTableMetadata metadata = EntityTableMetadata.fromEntityClass(entityClass);
            log.info("Ensuring table exists: {}", metadata.getTableName());
            
            // Create a table with GSIs if it doesn't exist and ensure TTL/Streams
            createTableWithGsisIfNotExists(metadata);
        }
    }
    
    /**
     * Creates a DynamoDB table with GSIs if it doesn't already exist.
     *
     * This method creates the table with all GSIs in a single CreateTable request,
     * which is required when attributeDefinitions include GSI key attributes.
     *
     * @param metadata  the entity table metadata
     */
    protected void createTableWithGsisIfNotExists(final EntityTableMetadata metadata) {
        final String baseTableName = metadata.getTableName();
        final String tablePrefix = (this.clientConfig != null && this.clientConfig.getTablePrefix() != null) 
            ? this.clientConfig.getTablePrefix() 
            : "";
        final String tableName = tablePrefix + baseTableName;
        
        log.info("TableName to create is {} (base: {}, prefix: '{}')", tableName, baseTableName, tablePrefix);
        
        final DynamoDbClient client = createDynamoDbClient(this.clientConfig);
        if (client == null) {
            throw new IllegalStateException("Failed to create DynamoDbClient from clientConfig");
        }
        
        try {
            // Check if a table already exists
            try {
                client.describeTable(builder -> builder.tableName(tableName));
                log.info("Table already exists: {}", tableName);
                
                // Check if GSIs exist and add them if needed
                metadata.getGlobalSecondaryIndexes().forEach(gsi -> {
                    log.info("Ensuring GSI exists: {} (partition={}, sort={}, projection={})",
                        gsi.getIndexName(), gsi.getPartitionKey(), gsi.getSortKey(), gsi.getProjectionType());
                    DynamoDbAdminUtil.addGlobalSecondaryIndexIfNotExists(
                        client,
                        tableName,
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
            } catch (ResourceNotFoundException e) {
                // Table doesn't exist, create it
                log.info("Table does not exist. Creating table: {}", tableName);
                
                log.info("=== Building CreateTable request ===");
                // Build CreateTable request
                var createTableBuilder = CreateTableRequest.builder()
                    .tableName(tableName)
                    .keySchema(metadata.getKeySchema())
                    .attributeDefinitions(metadata.getAttributeDefinitions());

                // Log table key schema and attribute summary
                log.info("Creating table '{}' with keySchema={} and {} attributeDefinitions",
                    tableName, metadata.getKeySchema(), metadata.getAttributeDefinitions().size());
                
                // Set billing mode
                if (metadata.isOnDemandMode()) {
                    createTableBuilder.billingMode(BillingMode.PAY_PER_REQUEST);
                } else {
                    createTableBuilder
                        .billingMode(BillingMode.PROVISIONED)
                        .provisionedThroughput(metadata.getProvisionedThroughput());
                }
                
                // Add GSIs if present (must include GSIs in CreateTable when attributeDefinitions has GSI keys)
                if (!metadata.getGlobalSecondaryIndexes().isEmpty()) {
                    final var gsiList = metadata.getGlobalSecondaryIndexes().stream()
                        .map(gsi -> buildGlobalSecondaryIndex(gsi, metadata.isOnDemandMode()))
                        .collect(Collectors.toList());
                    createTableBuilder.globalSecondaryIndexes(gsiList);
                    log.info("Including {} GSI(s) in CreateTable request: {}",
                        gsiList.size(), metadata.getGlobalSecondaryIndexes().stream()
                            .map(EntityTableMetadata.GsiMetadata::getIndexName).collect(Collectors.toList()));
                }
                
                // Create table
                client.createTable(createTableBuilder.build());
                log.info("=== Waiting for table to become active ===");
                // Wait for the table to become active
                DynamoDbAdminUtil.waitForTableActive(client, tableName);
                log.info("Table created successfully: {}", tableName);
            }
            
            // TTL
            metadata.getTtlAttributeName().ifPresent(ttlAttr -> {
                log.info("Enabling TTL on attribute: {}", ttlAttr);
                DynamoDbAdminUtil.enableTimeToLive(client, tableName, ttlAttr);
            });
            
            // Streams
            metadata.getStreamViewType().ifPresent(viewType -> {
                log.info("Enabling Streams with view type: {}", viewType);
                DynamoDbAdminUtil.enableStreams(client, tableName, viewType);
            });
        } catch (Exception e) {
            log.error("Unexpected exception occurred while managing table {}: {}", metadata.getTableName(), e.getMessage());
            throw e;
        } finally {
            try {
                client.close();
            } catch (Exception ex) {
                log.warn("Failed to close DynamoDbClient: {}", ex.getMessage());
            }
        }
    }
    
    /**
     * Create a DynamoDbClient from the given {@link DynamoDbClientConfig}.
     * If the provided config contains region, endpoint override and a credential provider,
     * it will delegate to {@link DynamoRepositoryFactory#createDynamoDbClient}. Otherwise,
     * it will return the factory default client.
     */
    protected DynamoDbClient createDynamoDbClient(final DynamoDbClientConfig config) {
        // If no explicit config provided, return the factory default client
        if (config == null) {
            log.info("No DynamoDbClientConfig provided, returning default DynamoDbClient");
            return DynamoRepositoryFactory.createDefaultDynamoClient();
        }

        final boolean hasRegion = config.getRegion() != null;
        final boolean hasEndpoint = config.getEndpointOverride() != null;
        final boolean hasCredentialsProvider = config.getCredentialsProvider() != null;

        if (hasRegion && hasEndpoint && hasCredentialsProvider) {
            return DynamoRepositoryFactory.createDynamoDbClient(config);
        }

        // If any of the required bits missing, return a default client
        log.info("Region, Endpoint or credentialsProvider missing. Region != null ? {}, Endpoint != null ? {}, " +
            "CredentialsProvider != null ? {}, Returning default client", hasRegion, hasEndpoint, hasCredentialsProvider);
        return DynamoRepositoryFactory.createDefaultDynamoClient();
    }

    /**
     * Builds a GlobalSecondaryIndex from GsiMetadata.
     *
     * @param gsi the GSI metadata
     * @param onDemandMode whether the table uses on-demand billing
     * @return the GlobalSecondaryIndex
     */
    protected GlobalSecondaryIndex buildGlobalSecondaryIndex(
        final EntityTableMetadata.GsiMetadata gsi,
        final boolean onDemandMode
    ) {
        // Build key schema for GSI
        final var keySchemaBuilder = new ArrayList<KeySchemaElement>();
        
        // Partition key (required)
        keySchemaBuilder.add(
            KeySchemaElement.builder()
                .attributeName(gsi.getPartitionKey())
                .keyType(KeyType.HASH)
                .build()
        );
        
        // Sort key (optional)
        if (gsi.getSortKey() != null) {
            keySchemaBuilder.add(
                KeySchemaElement.builder()
                    .attributeName(gsi.getSortKey())
                    .keyType(KeyType.RANGE)
                    .build()
            );
        }
        
        // Build projection: map string projection types to SDK ProjectionType enum
        final String proj = gsi.getProjectionType();
        final ProjectionType projectionType;
        if (proj == null) {
            projectionType = ProjectionType.KEYS_ONLY;
        } else {
            switch (proj.toUpperCase()) {
                case "INCLUDE":
                    projectionType = ProjectionType.INCLUDE;
                    break;
                case "ALL":
                    projectionType = ProjectionType.ALL;
                    break;
                case "KEYS":
                case "KEYS_ONLY":
                default:
                    projectionType = ProjectionType.KEYS_ONLY;
                    break;
            }
        }

        final var projectionBuilder = Projection.builder()
            .projectionType(projectionType);

        if (projectionType == ProjectionType.INCLUDE && !gsi.getNonKeyAttributes().isEmpty()) {
            projectionBuilder.nonKeyAttributes(gsi.getNonKeyAttributes());
        }
        
        // Build GSI
        final var gsiBuilder = GlobalSecondaryIndex.builder()
            .indexName(gsi.getIndexName())
            .keySchema(keySchemaBuilder)
            .projection(projectionBuilder.build());
        
        // Add provisioned throughput for GSIs when the table uses provisioned capacity.
        // If the GSI does not specify read/write capacity, fall back to sensible defaults.
        if (!onDemandMode) {
            final long readCapacity = gsi.getReadCapacity() > 0 ? gsi.getReadCapacity() : EntityTableMetadata.READ_CAPACITY_UNITS;
            final long writeCapacity = gsi.getWriteCapacity() > 0 ? gsi.getWriteCapacity() : EntityTableMetadata.WRITE_CAPACITY_UNITS;
            gsiBuilder.provisionedThroughput(
                ProvisionedThroughput.builder()
                    .readCapacityUnits(readCapacity)
                    .writeCapacityUnits(writeCapacity)
                    .build()
            );
        }
        
        return gsiBuilder.build();
    }
}