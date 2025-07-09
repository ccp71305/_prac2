package com.inttra.mercury.cloudsdk.database.config;

import lombok.Getter;

/**
 * Configuration for DynamoDB table encryption.
 *
 * @see DynamoDbClientConfig
 * @since 2.0.0
 */

@Getter
public final class TableEncryptionConfig {
    public enum EncryptionType {
        AWS_MANAGED,
        CUSTOMER_MANAGED
    }
    
    private final EncryptionType encryptionType;
    private final String kmsKeyArn;
    
    private TableEncryptionConfig(Builder builder) {
        this.encryptionType = builder.encryptionType;
        this.kmsKeyArn = builder.kmsKeyArn;
    }
    
    /**
     * Creates a new builder for {@link TableEncryptionConfig}.
     *
     * @return a new builder instance
     */
    public static Builder builder() {
        return new Builder();
    }
    
    /**
     * Builder for {@link TableEncryptionConfig}.
     */
    public static final class Builder {
        private EncryptionType encryptionType;
        private String kmsKeyArn;
        
        /**
         * Sets the encryption type.
         *
         * @param encryptionType the encryption type
         * @return this builder
         */
        public Builder encryptionType(EncryptionType encryptionType) {
            this.encryptionType = encryptionType;
            return this;
        }
        
        /**
         * Sets the KMS Key ARN for customer-managed encryption.
         *
         * @param kmsKeyArn the KMS Key ARN
         * @return this builder
         */
        public Builder kmsKeyArn(String kmsKeyArn) {
            this.kmsKeyArn = kmsKeyArn;
            return this;
        }
        
        /**
         * Builds the {@link TableEncryptionConfig} instance.
         *
         * @return a new TableEncryptionConfig
         */
        public TableEncryptionConfig build() {
            return new TableEncryptionConfig(this);
        }
    }
}