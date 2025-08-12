package com.inttra.mercury.cloudsdk.database.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation to designate a field as having a Time-to-Live (TTL) property for
 * a DynamoDB table. This annotation enables identification of a field that
 * represents the expiration time for the corresponding item in the table.
 *
 * <p>The {@code name} element allows optionally specifying the attribute name
 * in the DynamoDB table associated with the TTL field. When not set, the
 * default behavior assumes the field name as the attribute name.
 *
 * <p>Fields annotated with {@code @TTL} should contain a timestamp value
 * (usually in seconds since the epoch) that determines when the corresponding
 * item is marked for expiration in DynamoDB.
 *
 * <p>The DynamoDB Time-to-Live (TTL) feature automatically deletes items whose
 * TTL attribute value is in the past. Ensure that the DynamoDB table has TTL
 * configured and enabled for the specified attribute.
 *
 * <p>For more information about DynamoDB TTL, refer to the official AWS
 * documentation.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface TTL {
    String name() default ""; // Optional override for attribute name
}
