package com.inttra.mercury.cloudsdk.database.util;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DynamoDbKeyExtractorTest {
    
    @Nested
    class ExtractPartitionKeyNameTests {
        
        @Test
        void shouldExtractPartitionKeyNameWithAnnotationValue() {
            // Act
            final String partitionKeyName = DynamoDbKeyExtractor.extractPartitionKeyName(AnnotatedEntity.class);
            
            // Assert
            assertThat(partitionKeyName).isEqualTo("customPartitionKey");
        }
        
        @Test
        void shouldExtractPartitionKeyNameWithoutAnnotationValue() {
            // Act
            final String partitionKeyName = DynamoDbKeyExtractor.extractPartitionKeyName(NonAnnotatedEntity.class);
            
            // Assert
            assertThat(partitionKeyName).isEqualTo("partitionKey");
        }
        
        @Test
        void shouldThrowWhenPartitionKeyIsMissing() {
            // Act & Assert
            assertThatThrownBy(() -> DynamoDbKeyExtractor.extractPartitionKeyName(InvalidEntity.class))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("No partition key defined");
        }
    }
    
    @Nested
    class ExtractSortKeyNameTests {
        
        @Test
        void shouldExtractSortKeyNameWithAnnotationValue() {
            // Act
            final Optional<String> sortKeyName = DynamoDbKeyExtractor.extractSortKeyName(AnnotatedEntity.class);
            
            // Assert
            assertThat(sortKeyName).contains("customSortKey");
        }
        
        @Test
        void shouldExtractSortKeyNameWithoutAnnotationValue() {
            // Act
            final Optional<String> sortKeyName = DynamoDbKeyExtractor.extractSortKeyName(NonAnnotatedEntity.class);
            
            // Assert
            assertThat(sortKeyName).contains("sortKey");
        }
        
        @Test
        void shouldReturnEmptyOptionalWhenSortKeyIsMissing() {
            // Act
            final Optional<String> sortKeyName = DynamoDbKeyExtractor.extractSortKeyName(NoSortKeyEntity.class);
            
            // Assert
            assertThat(sortKeyName).isEmpty();
        }
    }
    
    static class AnnotatedEntity {
        @DynamoDbPartitionKey
        @DynamoDbAttribute("customPartitionKey")
        public String getPartitionKey() {
            return "partitionKey";
        }
        
        @DynamoDbSortKey
        @DynamoDbAttribute("customSortKey")
        public String getSortKey() {
            return "sortKey";
        }
    }
    
    static class NonAnnotatedEntity {
        @DynamoDbPartitionKey
        public String getPartitionKey() {
            return "partitionKey";
        }
        
        @DynamoDbSortKey
        public String getSortKey() {
            return "sortKey";
        }
    }
    
    static class InvalidEntity {
        // No @DynamoDbPartitionKey annotation
    }
    
    static class NoSortKeyEntity {
        @DynamoDbPartitionKey
        public String getPartitionKey() {
            return "partitionKey";
        }
    }
}
