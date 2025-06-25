package com.inttra.mercury.cloudsdk.notification.util;

import java.time.format.DateTimeFormatter;

public class DateConstants {
    public static final String DEFAULT_DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm:ss.SS";
    public static final DateTimeFormatter DEFAULT_DATE_FORMATTER = DateTimeFormatter.ofPattern(DEFAULT_DATE_TIME_PATTERN);
}
