package com.inttra.mercury.excel.impl;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * Column - Annotation.
 * Field Level annotation, when defined on a field will represent a column in the excel spreadsheet
 * index-  Column Index.
 * header - Column Header name
 * columnWidth -  Width Of the column.
 */
@Retention(RetentionPolicy.RUNTIME)
public @interface Column {
    int index() default 0;
    String header() default "";
    int columnWidth() default 25;
}
