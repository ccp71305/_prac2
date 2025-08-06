package com.inttra.mercury.cloudsdk.database.annotation;

import software.amazon.awssdk.services.dynamodb.model.ProjectionType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation to configure a Global Secondary Index (GSI) for a DynamoDB table.
 * This annotation is used to define the properties of a GSI, including its name,
 * projection type, projected attributes, and read/write capacity settings.
 *
 * <p>Global Secondary Indexes allow querying data in a DynamoDB table using
 * non-primary key attributes.</p>
 *
 * <p>Example usage:</p>
 * <pre>{@code
 * @GsiConfig(
 *     indexName = "MyIndex",
 *     projection = ProjectionType.INCLUDE,
 *     projectedAttributes = {"attribute1", "attribute2"},
 *     readCapacity = 10,
 *     writeCapacity = 5
 * )
 * }</pre>
 *
 * @see software.amazon.awssdk.services.dynamodb.model.ProjectionType
 * @since 1.0
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface GsiConfig {
    /**
     * Specifies the name of the Global Secondary Index.
     * This name is used for enrichment and must match the name defined in the DynamoDB SDK.
     *
     * @return the name of the index
     */
    String indexName();
    
    /**
     * Defines the projection type for the index.
     * The default value is {@link ProjectionType#ALL}, which includes all attributes.
     *
     * @return the projection type
     */
    ProjectionType projection() default ProjectionType.ALL;
    
    /**
     * Specifies the attributes to be projected into the index.
     * This is only applicable when the projection type is {@link ProjectionType#INCLUDE}.
     *
     * @return an array of attribute names to project
     */
    String[] projectedAttributes() default {};
    
    /**
     * Defines the read capacity units for the index.
     * The default value is 5.
     *
     * @return the read capacity units
     */
    long readCapacity() default 5;
    
    /**
     * Defines the write capacity units for the index.
     * The default value is 5.
     *
     * @return the write capacity units
     */
    long writeCapacity() default 5;
}
