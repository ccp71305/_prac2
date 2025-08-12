package com.inttra.mercury.cloudsdk.database.annotation;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * Annotation for specifying the DynamoDB attribute name for a field.
 * Needed for GSI field processing since @DynamoDbAttribute is not allowed on fields
 * ReflectionEntityMapper process this field annotation to correctly set the attribute 
 * names for KeyCondition
 * @since 1.0
 */
@Retention(RetentionPolicy.RUNTIME)
public @interface DynamoDbField {
    String value();
}
