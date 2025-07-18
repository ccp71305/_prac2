package com.inttra.mercury.cloudsdk.database.annotation;

import software.amazon.awssdk.services.dynamodb.model.ProjectionType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;


@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface GsiConfig {
    String indexName();                     // Repeats SDK name, but used for enrichment
    ProjectionType projection() default ProjectionType.ALL;
    String[] projectedAttributes() default {};
    long readCapacity() default 5;
    long writeCapacity() default 5;
}
