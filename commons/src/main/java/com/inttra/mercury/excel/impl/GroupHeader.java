package com.inttra.mercury.excel.impl;

import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * Group Header -  Annotation
 * This annotation when defined on the POJO class is used by the ExcelWriter.class to create a Grouped/Merged Header row.
 * Multiple / Repeatable annotations can be defined.
 *  rowIndex -  Zero based row number (new row will be created).
 *  title - header value
 *  mergeCells - boolean flag to enable cell merge
 *  mergeCellsStartAt -  Cell address where cell merge starts
 *  mergeCellsEndAt - Cell address where cell merge ends.
 */
@Retention(RetentionPolicy.RUNTIME)
@Repeatable(GroupHeaders.class)
public @interface GroupHeader {
    int rowIndex() default 0;
    String title() default "";
    boolean mergeCells() default false;
    String mergeCellsStartAt() default "A1";
    String mergeCellsEndAt() default "B1";
}
