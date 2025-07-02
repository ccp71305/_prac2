package com.inttra.mercury.cloudsdk.messaging.model;

import lombok.Getter;

import java.util.Collections;
import java.util.Map;

/**
 * Represents options for receiving messages from a queue.
 * This class uses the Builder pattern to create instances with customizable parameters.
 *
 * @since 1.0
 */
@Getter
public class ReceiveMessageOptions {
    private final String queueUrl;
    private final int maxMessages;
    private final int visibilityTimeoutSeconds;
    private final int waitTimeSeconds;
    private final Map<String, String> attributes;
    
    private ReceiveMessageOptions(Builder builder) {
        this.queueUrl = builder.queueUrl;
        this.maxMessages = builder.maxMessages;
        this.visibilityTimeoutSeconds = builder.visibilityTimeoutSeconds;
        this.waitTimeSeconds = builder.waitTimeSeconds;
        this.attributes = Collections.unmodifiableMap(builder.attributes);
    }
    
    public static Builder builder() {
        return new Builder();
    }
    
    public static class Builder {
        private String queueUrl;
        private int maxMessages = 10;
        private int visibilityTimeoutSeconds = 30;
        private int waitTimeSeconds = 20;
        private Map<String, String> attributes = Collections.emptyMap();
        
        public Builder queueUrl(String queueUrl) {
            this.queueUrl = queueUrl;
            return this;
        }
        
        public Builder maxMessages(int maxMessages) {
            this.maxMessages = maxMessages;
            return this;
        }
        
        public Builder visibilityTimeoutSeconds(int visibilityTimeoutSeconds) {
            this.visibilityTimeoutSeconds = visibilityTimeoutSeconds;
            return this;
        }
        
        public Builder waitTimeSeconds(int waitTimeSeconds) {
            this.waitTimeSeconds = waitTimeSeconds;
            return this;
        }
        
        public Builder attributes(Map<String, String> attributes) {
            this.attributes = attributes;
            return this;
        }
        
        public ReceiveMessageOptions build() {
            return new ReceiveMessageOptions(this);
        }
    }
}