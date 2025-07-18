package com.inttra.mercury.cloudsdk.database.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Table {
    String name();
    boolean onDemand() default false;
    long readCapacity() default -1; // -1 indicates "not set" 
    long writeCapacity() default -1; 
}
