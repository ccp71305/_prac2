package com.inttra.mercury.dynamo.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import com.amazonaws.services.dynamodbv2.model.StreamViewType;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
/**
 * Annotation indicating that a class mapped as a @DynamoDBTable should have
 * streaming enabled.
 */
public @interface DynamoDBStream {
	public StreamViewType value();
}
