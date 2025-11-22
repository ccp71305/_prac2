package com.inttra.mercury.cloudsdk.database.util;

import com.inttra.mercury.cloudsdk.database.annotation.DynamoDBStream;
import com.inttra.mercury.cloudsdk.database.annotation.GsiConfig;
import com.inttra.mercury.cloudsdk.database.annotation.TTL;
import com.inttra.mercury.cloudsdk.database.annotation.Table;
import lombok.Builder;
import lombok.Getter;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.ProvisionedThroughput;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;
import software.amazon.awssdk.services.dynamodb.model.StreamViewType;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Extracts DynamoDB table metadata from an entity/domain class.
 *
 * @since 1.0
 */
@Builder
@Getter
public final class EntityTableMetadata {
    
    public static final long READ_CAPACITY_UNITS = 5L;
    public static final long WRITE_CAPACITY_UNITS = 5L;
    private final String tableName;
    private final List<KeySchemaElement> keySchema;
    private final List<AttributeDefinition> attributeDefinitions;
    private final ProvisionedThroughput provisionedThroughput;
    private final List<GsiMetadata> globalSecondaryIndexes;
    private final String ttlAttributeName;
    private final StreamViewType streamViewType;
    /**
     * -- GETTER --
     *  Returns true if the table is configured to use on-demand (pay per request) billing mode.
     *
     * @return true if on-demand billing is enabled, false otherwise
     */
    private final boolean onDemandMode;
    
    /**
     * Constructs an EntityTableMetadata instance.
     *
     * @param tableName              the table name
     * @param keySchema              the key schema
     * @param attributeDefinitions   the attribute definitions
     * @param provisionedThroughput  the provisioned throughput
     * @param globalSecondaryIndexes the global secondary indexes
     * @param ttlAttributeName       the TTL attribute name, or null if not enabled
     * @param streamViewType         the stream view type, or null if not enabled
     * @since 1.0
     */
    public EntityTableMetadata(
        final String tableName,
        final List<KeySchemaElement> keySchema,
        final List<AttributeDefinition> attributeDefinitions,
        final ProvisionedThroughput provisionedThroughput,
        final List<GsiMetadata> globalSecondaryIndexes,
        final String ttlAttributeName,
        final StreamViewType streamViewType,
        final boolean onDemandMode) {
        
        if (tableName == null) {
            throw new IllegalArgumentException("tableName must not be null");
        }
        if (keySchema == null) {
            throw new IllegalArgumentException("keySchema must not be null");
        }
        if (attributeDefinitions == null) {
            throw new IllegalArgumentException("attributeDefinitions must not be null");
        }
        this.tableName = tableName;
        this.keySchema = keySchema;
        this.attributeDefinitions = attributeDefinitions;
        this.provisionedThroughput = provisionedThroughput;
        this.globalSecondaryIndexes = globalSecondaryIndexes != null ? globalSecondaryIndexes : Collections.emptyList();
        this.ttlAttributeName = ttlAttributeName;
        this.streamViewType = streamViewType;
        this.onDemandMode = onDemandMode;
    }
    
    /**
     * Extracts metadata from the given entity class using DynamoDB-style
     * annotations.
     *
     * The entity class should be annotated with @DynamoDbTable(tableName = "...").
     * Partition and sort keys should be annotated with @DynamoDbPartitionKey
     * and @DynamoDbSortKey.
     * GSIs should be annotated with @DynamoDbSecondaryIndex.
     *
     * @param entityClass the entity class
     * @return the extracted metadata
     * @throws IllegalArgumentException if required annotations are missing
     * @since 1.0
     */
    public static EntityTableMetadata fromEntityClass(final Class<?> entityClass) {
        
        if (entityClass == null) {
            throw new IllegalArgumentException("entityClass must not be null");
        }

        final String tableName = extractTableName(entityClass);
        final List<KeySchemaElement> keySchema = extractKeySchema(entityClass);
        final List<AttributeDefinition> attributeDefinitions = extractAttributeDefinitions(entityClass);
        final boolean onDemandMode = extractBillingMode(entityClass);
        final Optional<ProvisionedThroughput> provisionedThroughput = extractProvisionedThroughput(entityClass);
        final List<GsiMetadata> globalSecondaryIndexes = extractGsiMetadata(entityClass);
        final String ttlAttributeName = extractTtlAttributeName(entityClass);
        final StreamViewType streamViewType = extractStreamViewType(entityClass);

        return new EntityTableMetadata(
                tableName,
                keySchema,
                attributeDefinitions,
                provisionedThroughput.orElse(null),
                globalSecondaryIndexes,
                ttlAttributeName,
                streamViewType,
                onDemandMode);
    }
    
    private static boolean extractBillingMode(final Class<?> entityClass) {
        if (entityClass == null) {
            throw new IllegalArgumentException("entityClass must not be null");
        }
        Table table = entityClass.getAnnotation(Table.class);
        return table != null && table.onDemand();
    }
    
    public Optional<String> getTtlAttributeName() { return Optional.ofNullable(ttlAttributeName); }
    public Optional<StreamViewType> getStreamViewType() { return Optional.ofNullable(streamViewType); }
    
    
    // --- Helper methods for annotation extraction ---
    
    private static String extractTableName(final Class<?> entityClass) {
        if (entityClass == null) {
            throw new IllegalArgumentException("entityClass must not be null");
        }
        Table table = entityClass.getAnnotation(Table.class);
        if (table == null || table.name().isEmpty()) {
            throw new IllegalArgumentException("Missing @Table annotation or table name on " + entityClass.getName());
        }
        return table.name();
    }

    private static List<KeySchemaElement> extractKeySchema(final Class<?> entityClass) {
        
        KeySchemaElement partitionKey = null;
        KeySchemaElement sortKey = null;
        
        // check fields
        for (final var field : entityClass.getDeclaredFields()) {
            if (field.isAnnotationPresent(DynamoDbPartitionKey.class)) {
                if (partitionKey != null) {
                    throw new IllegalArgumentException("Multiple partition keys found in " + entityClass.getName());
                }
                partitionKey = KeySchemaElement.builder()
                    .attributeName(field.getName())
                    .keyType(KeyType.HASH)
                    .build();
            }
            if (field.isAnnotationPresent(DynamoDbSortKey.class)) {
                if (sortKey != null) {
                    throw new IllegalArgumentException("Multiple sort keys found in " + entityClass.getName());
                }
                sortKey = KeySchemaElement.builder()
                    .attributeName(field.getName())
                    .keyType(KeyType.RANGE)
                    .build();
            }
        }
        
        // check methods 
        for (final var method : entityClass.getDeclaredMethods()) {
            if (method.isAnnotationPresent(DynamoDbPartitionKey.class)) {
                if (partitionKey != null) {
                    throw new IllegalArgumentException("Multiple partition keys found in " + entityClass.getName());
                }
                // Use property name from getter (e.g., getId -> id)
                String propertyName = extractPropertyNameFromGetter(method.getName());
                partitionKey = KeySchemaElement.builder()
                    .attributeName(propertyName)
                    .keyType(KeyType.HASH)
                    .build();
            }
            if (method.isAnnotationPresent(DynamoDbSortKey.class)) {
                if (sortKey != null) {
                    throw new IllegalArgumentException("Multiple sort keys found in " + entityClass.getName());
                }
                String propertyName = extractPropertyNameFromGetter(method.getName());
                sortKey = KeySchemaElement.builder()
                    .attributeName(propertyName)
                    .keyType(KeyType.RANGE)
                    .build();
            }
        }
        
        // Validate partition key exists
        if (partitionKey == null) {
            throw new IllegalArgumentException("No partition key found in " + entityClass.getName());
        }
        
        // Build key schema with proper ordering: HASH first, RANGE second
        final var keySchema = new ArrayList<KeySchemaElement>();
        keySchema.add(partitionKey);  // HASH key ALWAYS first
        if (sortKey != null) {
            keySchema.add(sortKey);    // RANGE key second (if present)
        }
        
        return keySchema;
    }
    
    /**
     * Extracts the property name from a getter method name (e.g., getId -> id).
     */
    private static String extractPropertyNameFromGetter(String methodName) {
        if (methodName.startsWith("get") && methodName.length() > 3) {
            String prop = methodName.substring(3);
            return Character.toLowerCase(prop.charAt(0)) + prop.substring(1);
        }
        return methodName;
    }
    
    /**
     * Extracts a list of attribute definitions from the specified entity class by analyzing
     * its fields and methods to identify those annotated with DynamoDB key annotations.
     *
     * This method processes fields and methods annotated with {@link DynamoDbPartitionKey},
     * {@link DynamoDbSortKey}, {@link DynamoDbSecondaryPartitionKey}, or {@link DynamoDbSecondarySortKey},
     * maps their Java types to the corresponding {@link ScalarAttributeType}, and creates
     * {@link AttributeDefinition} objects for each of these attributes.
     *
     * @param entityClass the entity class to extract attribute definitions from;
     *                    must not be {@code null}.
     * @return a list of {@link AttributeDefinition} objects representing the extracted
     *         attribute definitions, or an empty list if no applicable fields are found.
     */
    private static List<AttributeDefinition> extractAttributeDefinitions(final Class<?> entityClass) {
        final var attributes = new ArrayList<AttributeDefinition>();
        final var attributeNames = new java.util.HashSet<String>(); // Track to avoid duplicates
        
        // Check fields for primary keys
        for (final var field : entityClass.getDeclaredFields()) {
            if (field.isAnnotationPresent(DynamoDbPartitionKey.class) 
                || field.isAnnotationPresent(DynamoDbSortKey.class)) {
                ScalarAttributeType attributeType = mapJavaTypeToScalarAttributeType(field.getType());
                String attrName = field.getName();
                if (attributeNames.add(attrName)) {
                    attributes.add(AttributeDefinition.builder()
                        .attributeName(attrName)
                        .attributeType(attributeType)
                        .build());
                }
            }
        }
        
        // Check methods for primary keys AND GSI keys
        for (final var method : entityClass.getDeclaredMethods()) {
            if (method.getReturnType() == void.class) {
                continue; // skip void methods
            }
            
            String propertyName = extractPropertyNameFromGetter(method.getName());
            ScalarAttributeType attrType = null;
            
            // Primary keys
            if (method.isAnnotationPresent(DynamoDbPartitionKey.class) 
                || method.isAnnotationPresent(DynamoDbSortKey.class)) {
                attrType = mapJavaTypeToScalarAttributeType(method.getReturnType());
            }
            // GSI keys
            else if (method.isAnnotationPresent(DynamoDbSecondaryPartitionKey.class) 
                || method.isAnnotationPresent(DynamoDbSecondarySortKey.class)) {
                attrType = mapJavaTypeToScalarAttributeType(method.getReturnType());
            }
            
            // Add if we found a key annotation and haven't already added this attribute
            if (attrType != null && attributeNames.add(propertyName)) {
                attributes.add(AttributeDefinition.builder()
                    .attributeName(propertyName)
                    .attributeType(attrType)
                    .build());
            }
        }
        return attributes;
    }
    
    private static ScalarAttributeType mapJavaTypeToScalarAttributeType(final Class<?> type) {
        if (type == null || type == void.class || type == Void.class) {
            throw new IllegalArgumentException("Cannot map void or null type to DynamoDB attribute type");
        }
        if (type == String.class) {
            return ScalarAttributeType.S;
        } else if (type.isEnum()) {
            // Enums are stored as their String representation by default
            return ScalarAttributeType.S;
        } else if (Number.class.isAssignableFrom(type) 
            || type == int.class || type == long.class 
            || type == short.class || type == byte.class 
            || type == double.class || type == float.class) {
            return ScalarAttributeType.N;            
        } else if (type == ByteBuffer.class || type == byte[].class) {
            return ScalarAttributeType.B;
        } else {
            throw new IllegalArgumentException("Unsupported attribute type for DynamoDB key: " + type.getName());
        }
    }
    
    /**
     * Extracts the provisioned throughput configuration from the {@code Table} annotation
     * of the provided entity class, if defined. The provisioned throughput includes 
     * read and write capacity units for DynamoDB when the table is not configured 
     * to operate in on-demand mode.
     *
     * If the {@code Table} annotation specifies valid read and write capacity values, 
     * they will be used. Defaults are applied if the values are not set. If the table 
     * is configured for on-demand mode or the annotation is absent, an empty 
     * {@link Optional} is returned.
     *
     * @param entityClass the entity class annotated with {@code Table}; must not be {@code null}.
     * @return an {@link Optional} containing the {@link ProvisionedThroughput} configuration 
     *         if specified and applicable, or an empty {@link Optional} if the table is on-demand 
     *         or not annotated.
     * @throws IllegalArgumentException if {@code entityClass} is {@code null}.
     */
    private static Optional<ProvisionedThroughput> extractProvisionedThroughput(final Class<?> entityClass) {
        if (entityClass == null) {
            throw new IllegalArgumentException("entityClass must not be null");
        }
        Table table = entityClass.getAnnotation(Table.class);
        if (table != null && !table.onDemand()) {
            long readCapacity = table.readCapacity();
            long writeCapacity = table.writeCapacity();
            return Optional.of(ProvisionedThroughput.builder()
                .readCapacityUnits(readCapacity > 0 ? readCapacity : READ_CAPACITY_UNITS)
                .writeCapacityUnits(writeCapacity > 0 ? writeCapacity : WRITE_CAPACITY_UNITS)
                .build());
        } else {
            return Optional.empty(); // Indicates on-demand mode or no throughput needed
        }
    }
    
    /**
     * Extracts metadata for Global Secondary Indexes (GSIs) from the provided entity class.
     *
     * This method identifies getter methods in the given class annotated with DynamoDB-specific
     * annotations such as {@code @DynamoDbSecondaryPartitionKey}, {@code @DynamoDbSecondarySortKey},
     * and {@code @GsiConfig}. It uses this information to construct and return a list of
     * {@link GsiMetadata} objects representing the GSIs defined for the entity.
     *
     * The method throws an {@link IllegalArgumentException} if the given class is {@code null}.
     *
     * @param entityClass the class representing the entity, annotated with DynamoDB-specific annotations;
     *                    must not be {@code null}.
     * @return a list of {@link GsiMetadata} objects, each describing a Global Secondary Index defined for the entity.
     * @throws IllegalArgumentException if {@code entityClass} is {@code null}.
     * 
     * NOTE: Defaults to KEYS_ONLY for ProjectionType if the latter is not set. 
     */
    private static List<GsiMetadata> extractGsiMetadata(final Class<?> entityClass) {
        if (entityClass == null) {
            throw new IllegalArgumentException("entityClass must not be null");
        }
        Map<String, GsiMetadata.GsiMetadataBuilder> indexMap = new HashMap<>();
        
        for (Method method : entityClass.getDeclaredMethods()) {
            String attrName = extractAttributeName(method);
            
            // Partition key 
            DynamoDbSecondaryPartitionKey pk = method.getAnnotation(DynamoDbSecondaryPartitionKey.class);
            if (pk != null) {
                ScalarAttributeType attrType = mapJavaTypeToScalarAttributeType(method.getReturnType());
                for (String index : pk.indexNames()) {
                    indexMap.computeIfAbsent(index, k -> GsiMetadata.builder().indexName(index))
                        .partitionKey(attrName)
                        .partitionKeyType(attrType);
                }
            }
            
            // Sort key 
            DynamoDbSecondarySortKey sk = method.getAnnotation(DynamoDbSecondarySortKey.class);
            if (sk != null) {
                ScalarAttributeType attrType = mapJavaTypeToScalarAttributeType(method.getReturnType());                
                for (String index : sk.indexNames()) {
                    indexMap.computeIfAbsent(index, k -> GsiMetadata.builder().indexName(index))
                        .sortKey(attrName)
                        .sortKeyType(attrType);
                }
            }
            
            // Custom config 
            GsiConfig gsiConfig = method.getAnnotation(GsiConfig.class);
            if (gsiConfig != null) {
                String index = gsiConfig.indexName();
                indexMap.computeIfAbsent(index, k -> GsiMetadata.builder().indexName(index))
                    .projectionType(gsiConfig.projection() != null ? gsiConfig.projection().name() : "KEYS_ONLY")
                    .nonKeyAttributes(Arrays.asList(gsiConfig.projectedAttributes()))
                    .readCapacity(gsiConfig.readCapacity())
                    .writeCapacity(gsiConfig.writeCapacity());
            }
        }
        
        // Default projectionType to "KEYS" if not set
        return indexMap.values().stream()
            .map(builder -> {
                if (builder.projectionType == null) {
                    builder.projectionType("KEYS");
                }
                // Validate partitionKey
                if (builder.partitionKey == null || builder.partitionKeyType == null) {
                    throw new IllegalArgumentException("Partition key and type must be specified for GSI " + builder.indexName);                    
                }
                return builder.build();
            })
            .collect(Collectors.toList());
    }
    
    /**
     * Extracts the attribute name from a given method by removing the "get" prefix 
     * and converting the first character of the remaining string to lowercase if applicable.
     *
     * @param method the method from which the attribute name is to be extracted
     * @return the attribute name derived from the method name
     * 
     * This turns:
     * - getCategory() → "category"
     * - getCreatedAt() → "createdAt"
     * If the method doesn’t follow the getXxx() convention, it just returns the method name untouched.
     */
    private static String extractAttributeName(Method method) {
        String name = method.getName();
        return name.startsWith("get")
            ? Character.toLowerCase(name.charAt(3)) + name.substring(4)
            : name;
    }
    
    /**
     * Extracts the TTL attribute name from the entity class by finding the field annotated with {@code @TTL}.
     * <p>
     * The TTL field can be of Date type as long as it's converted to epoch seconds (Long) through:
     * <ul>
     *   <li>Date type with {@code @DynamoDbConvertedBy(DateEpochSecondAttributeConverter.class)}</li>
     *   <li>Other temporal types with appropriate converters that produce epoch seconds</li>
     * </ul>
     * DynamoDB requires TTL values to be stored as epoch seconds (Number type).
     * </p>
     * <p>
     * Note: For Date, Instant, and OffsetDateTime types, this method only validates the field type
     * is one of the commonly used temporal types. It delegates to the application to ensure proper
     * converters (annotated with {@code @DynamoDbConvertedBy}) are configured to convert these types
     * to epoch seconds. Enforcing converter validation at the library level would be too restrictive
     * and prevent custom converter implementations.
     * </p>
     *
     * @param entityClass the entity class to extract TTL attribute from; must not be null
     * @return the TTL attribute name, or null if no field is annotated with @TTL
     * @throws IllegalArgumentException if entityClass is null or if TTL field type is not supported
     */
    private static String extractTtlAttributeName(final Class<?> entityClass) {
        if (entityClass == null) {
            throw new IllegalArgumentException("entityClass must not be null");
        }
        for (Field field : entityClass.getDeclaredFields()) {
            final TTL ttl = field.getAnnotation(TTL.class);
            if (ttl != null) {
                Class<?> type = field.getType();
                boolean valid = false;
                if (type == Long.class || type == long.class) {
                    valid = true;
                } else if (type == java.util.Date.class || type == java.time.Instant.class || type == java.time.OffsetDateTime.class) {
                    // For temporal types, we trust the application has configured proper converters.
                    // Validating for these types would be too restrictive here.
                    valid = true;
                }
                // Add more valid types if needed
                if (!valid) {
                    throw new IllegalArgumentException("TTL field '" + field.getName() + "'must be Long, or temporal fields.If temporal, it is assumed they have proper Converters. Found: " + type.getName());
                }
                // use annotation value if set, else field name 
                return ttl.name().isEmpty() ? field.getName() : ttl.name();
            }
        }
        return null; // no TTL declared
    }
    
    private static StreamViewType extractStreamViewType(final Class<?> entityClass) {
        if (entityClass == null) {
            throw new IllegalArgumentException("entityClass must not be null");
        }
        DynamoDBStream annotation = entityClass.getAnnotation(DynamoDBStream.class);
        return (annotation != null) ? annotation.value() : null;
    }

    
    /**
     * Metadata for a DynamoDB Global Secondary Index (GSI).
     *
     * @since 1.0
     */
    @Getter
    @Builder
    public static final class GsiMetadata {
        
        private final String indexName;
        
        private final String partitionKey;
        
        private final ScalarAttributeType partitionKeyType;
                
        private final String sortKey;
        
        private final ScalarAttributeType sortKeyType;
                
        private final String projectionType;
        
        private final List<String> nonKeyAttributes;
        
        private final long readCapacity;
        
        private final long writeCapacity;
        
        /**
         * Constructs a GsiMetadata instance.
         *
         * @param indexName        the index name
         * @param partitionKey     the partition key
         * @param sortKey          the sort key, or null if not used
         * @param projectionType   the projection type
         * @param nonKeyAttributes the non-key attributes
         * @param readCapacity     the read capacity units
         * @param writeCapacity    the write capacity units
         * @since 1.0
         */
        public GsiMetadata(
            final String indexName,
            final String partitionKey,
            final ScalarAttributeType partitionKeyType,
            final String sortKey,
            final ScalarAttributeType sortKeyType,
            final String projectionType,
            final List<String> nonKeyAttributes,
            final long readCapacity,
            final long writeCapacity) {
            if (indexName == null) {
                throw new IllegalArgumentException("indexName must not be null");
            }
            if (partitionKey == null) {
                throw new IllegalArgumentException("partitionKey must not be null");
            }
            if (projectionType == null) {
                throw new IllegalArgumentException("projectionType must not be null");
            }
            this.indexName = indexName;
            this.partitionKey = partitionKey;
            this.partitionKeyType = partitionKeyType;
            this.sortKey = sortKey;
            this.sortKeyType = sortKeyType;
            this.projectionType = projectionType;
            this.nonKeyAttributes = nonKeyAttributes != null ? nonKeyAttributes : Collections.emptyList();
            this.readCapacity = readCapacity;
            this.writeCapacity = writeCapacity;
        }
        
    }
}
