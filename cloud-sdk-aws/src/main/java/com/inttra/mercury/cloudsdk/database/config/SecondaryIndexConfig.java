package com.inttra.mercury.cloudsdk.database.config;

import java.util.List;

/**
 * Configuration for a DynamoDB secondary index.
 *
 * @see DynamoDbClientConfig
 * @since 2.0.0
 */
public final class SecondaryIndexConfig {
    private final String indexName;
    private final List<String> keyAttributes;
    private final Long readCapacityUnits;
    private final Long writeCapacityUnits;
    
    private SecondaryIndexConfig(Builder builder) {
        this.indexName = builder.indexName;
        this.keyAttributes = builder.keyAttributes;
        this.readCapacityUnits = builder.readCapacityUnits;
        this.writeCapacityUnits = builder.writeCapacityUnits;
    }
    
    public String getIndexName() {
        return indexName;
    }
    
    public List<String> getKeyAttributes() {
        return keyAttributes;
    }
    
    public Long getReadCapacityUnits() {
        return readCapacityUnits;
    }
    
    public Long getWriteCapacityUnits() {
        return writeCapacityUnits;
    }
    
    /**
     * Creates a new builder for {@link SecondaryIndexConfig}.
     *
     * @return a new builder instance
     */
    public static Builder builder() {
        return new Builder();
    }
    
    /**
     * Builder for {@link SecondaryIndexConfig}.
     */
    public static final class Builder {
        private String indexName;
        private List<String> keyAttributes;
        private Long readCapacityUnits;
        private Long writeCapacityUnits;
        
        /**
         * Sets the index name.
         *
         * @param indexName the index name
         * @return this builder
         */
        public Builder indexName(String indexName) {
            this.indexName = indexName;
            return this;
        }
        
        /**
         * Sets the key attributes for the index.
         *
         * @param keyAttributes the key attribute names
         * @return this builder
         */
        public Builder keyAttributes(List<String> keyAttributes) {
            this.keyAttributes = keyAttributes;
            return this;
        }
        
        /**
         * Sets the read capacity units for the index.
         *
         * @param readCapacityUnits the read capacity units
         * @return this builder
         */
        public Builder readCapacityUnits(Long readCapacityUnits) {
            this.readCapacityUnits = readCapacityUnits;
            return this;
        }
        
        /**
         * Sets the write capacity units for the index.
         *
         * @param writeCapacityUnits the write capacity units
         * @return this builder
         */
        public Builder writeCapacityUnits(Long writeCapacityUnits) {
            this.writeCapacityUnits = writeCapacityUnits;
            return this;
        }
        
        /**
         * Builds the {@link SecondaryIndexConfig} instance.
         *
         * @return a new SecondaryIndexConfig
         */
        public SecondaryIndexConfig build() {
            return new SecondaryIndexConfig(this);
        }
    }
}
