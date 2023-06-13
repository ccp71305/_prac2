package com.inttra.mercury.excel.impl;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * Collection of Excel GroupedHeaders
 */
@Retention(RetentionPolicy.RUNTIME)
public @interface GroupHeaders {
    GroupHeader[] value();
}
