package com.inttra.mercury.cloudsdk.notification.util;

import java.time.format.DateTimeFormatter;

/**
 * Utility class containing constants related to date and time formatting.
 * <p>
 * Provides a default date-time pattern and a corresponding {@link DateTimeFormatter}
 * for consistent date-time formatting across the application.
 * </p>
 */
public class DateConstants {
    public static final String DEFAULT_DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm:ss.SS";
    public static final DateTimeFormatter DEFAULT_DATE_FORMATTER = DateTimeFormatter.ofPattern(DEFAULT_DATE_TIME_PATTERN);
}
