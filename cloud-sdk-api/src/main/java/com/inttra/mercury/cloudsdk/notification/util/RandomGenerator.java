package com.inttra.mercury.cloudsdk.notification.util;

import com.google.inject.Singleton;
import org.apache.commons.lang3.RandomStringUtils;

import java.util.UUID;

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
