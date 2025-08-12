package com.inttra.mercury.cloudsdk.database.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation that marks a class as representing a DynamoDB table. This annotation is 
 * used to define metadata related to the table, such as its name and capacity settings.
 * It supports defining on-demand capacity mode and provisioned capacity settings.
 *
 * <p>The {@code name} element is mandatory and specifies the name of the DynamoDB table. 
 * The {@code onDemand} element determines whether the table uses on-demand capacity mode.
 * By default, the table is assumed to use provisioned capacity mode unless {@code onDemand}
 * is set to {@code true}.
 *
 * <p>If provisioned capacity mode is used, the {@code readCapacity} and {@code writeCapacity}
 * elements can be optionally specified. These indicate the provisioned read and write 
 * capacity units for the table, respectively. Both default to {@code -1}, which indicates 
 * that the value is not set.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Table {
    String name();
    boolean onDemand() default false;
    long readCapacity() default -1; // -1 indicates "not set" 
    long writeCapacity() default -1; 
}
