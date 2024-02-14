package com.inttra.mercury.cache.local;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Inherited
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface WithLocalCache {
    String cacheName();
    int maximumSize() default 1000;
    int expireAfterWriteInMinutes() default 60;
    boolean enableMetrics() default false;
}
