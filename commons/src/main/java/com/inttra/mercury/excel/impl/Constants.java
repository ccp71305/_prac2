package com.inttra.mercury.excel.impl;

import java.text.SimpleDateFormat;

public class Constants {
    public static final String DEFAULT_PARAM_DATETIME_FORMAT = "dd-MMM-yyyy HH:mm:ss";
    public static final String EXCEL_PARAM_DATETIME_FORMAT = "MM/dd/yy HH:mm";
    public static final SimpleDateFormat DEFAULT_DATE_FORMATTER = new SimpleDateFormat(DEFAULT_PARAM_DATETIME_FORMAT);
    public static final SimpleDateFormat EXCEL_DATE_FORMATTER = new SimpleDateFormat(EXCEL_PARAM_DATETIME_FORMAT);
    public static final String EXCEL_HEADER_FONT_STYLE = "Open Sans";
    public static final short EXCEL_HEADER_FONT_SIZE = 11;
}
