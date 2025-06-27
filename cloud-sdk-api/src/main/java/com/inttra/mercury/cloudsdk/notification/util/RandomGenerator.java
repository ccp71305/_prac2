package com.inttra.mercury.cloudsdk.notification.util;

import com.google.inject.Singleton;
import org.apache.commons.lang3.RandomStringUtils;

import java.util.UUID;

/**
 * Utility class for generating random values.
 * This singleton class provides methods for creating random UUIDs and numeric strings.
 * It is designed to be used in various parts of the application where random values are needed,
 * such as generating unique identifiers for events or notifications.
 */
@Singleton
public class RandomGenerator {
    
    public String randomUUID() {
        return UUID.randomUUID().toString();
    }
    
    public String randomEventId() {
        return UUID.randomUUID().toString();
    }
    
    public String randomNumericWithLength(int length) {
        return RandomStringUtils.randomNumeric(length);
    }
}
