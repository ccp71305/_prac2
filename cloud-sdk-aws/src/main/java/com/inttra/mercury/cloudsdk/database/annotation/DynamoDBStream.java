package com.inttra.mercury.cloudsdk.database.annotation;

import software.amazon.awssdk.services.dynamodb.model.StreamViewType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
/**
 * Annotation indicating that a class mapped as a @DynamoDbBean should have
 * streaming enabled.
 */
public @interface DynamoDBStream {
    StreamViewType value();
}

