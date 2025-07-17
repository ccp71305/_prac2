package com.inttra.mercury.cloudsdk.database.converter;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.util.Date;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DateEpochSecondAttributeConverterTest {
    
    private final DateEpochSecondAttributeConverter converter = new DateEpochSecondAttributeConverter();
    
    @Nested
    class TransformFromTests {
        
        @ParameterizedTest
        @MethodSource("validDates")
        void shouldConvertDateToAttributeValue(Date input, AttributeValue expected) {
            // Act
            AttributeValue result = converter.transformFrom(input);
            
            // Assert
            assertThat(result).isEqualTo(expected);
        }
        
        @Test
        void shouldReturnNullForNullDate() {
            // Act
            AttributeValue result = converter.transformFrom(null);
            
            // Assert
            assertThat(result).isNull();
        }
        
        private static Stream<Arguments> validDates() {
            return Stream.of(
                Arguments.of(new Date(0), AttributeValue.builder().n("0").build()),
                Arguments.of(new Date(1_000), AttributeValue.builder().n("1").build()),
                Arguments.of(new Date(1_000_000), AttributeValue.builder().n("1000").build()),
                Arguments.of(new Date(1_600_000_000_000L), AttributeValue.builder().n("1600000000").build()),
                Arguments.of(new Date(1_640_995_200_000L), AttributeValue.builder().n("1640995200").build()) // 2022-01-01T00:00:00Z
            );
        }
    }
    
    @Nested
    class TransformToTests {
        
        @ParameterizedTest
        @MethodSource("validAttributeValues")
        void shouldConvertAttributeValueToDate(AttributeValue input, Date expected) {
            // Act
            Date result = converter.transformTo(input);
            
            // Assert
            assertThat(result).isEqualTo(expected);
        }
        
        @Test
        void shouldReturnNullForNullAttributeValue() {
            // Act
            Date result = converter.transformTo(null);
            
            // Assert
            assertThat(result).isNull();
        }
        
        @Test
        void shouldReturnNullForAttributeValueWithNullString() {
            // Act
            Date result = converter.transformTo(AttributeValue.builder().n(null).build());
            
            // Assert
            assertThat(result).isNull();
        }
        
        private static Stream<Arguments> validAttributeValues() {
            return Stream.of(
                Arguments.of(AttributeValue.builder().n("0").build(), new Date(0)),
                Arguments.of(AttributeValue.builder().n("1").build(), new Date(1_000)),
                Arguments.of(AttributeValue.builder().n("1000").build(), new Date(1_000_000)),
                Arguments.of(AttributeValue.builder().n("1600000000").build(), new Date(1_600_000_000_000L)),
                Arguments.of(AttributeValue.builder().n("1640995200").build(), new Date(1_640_995_200_000L)) // 2022-01-01T00:00:00Z
            );
        }
    }
    
    @Nested
    class EdgeCaseTests {
        
        @Test
        void shouldHandleFarFutureDate() {
            // Arrange
            Date farFuture = new Date(Long.MAX_VALUE);
            
            // Act
            AttributeValue result = converter.transformFrom(farFuture);
            
            // Assert
            assertThat(result).isEqualTo(AttributeValue.builder().n(String.valueOf(Long.MAX_VALUE / 1000)).build());
        }
        
        @Test
        void shouldHandleFarPastDate() {
            // Arrange
            Date farPast = new Date(Long.MIN_VALUE);
            
            // Act
            AttributeValue result = converter.transformFrom(farPast);
            
            // Assert
            assertThat(result).isEqualTo(AttributeValue.builder().n(String.valueOf(Long.MIN_VALUE / 1000)).build());
        }
        
        @Test
        void shouldThrowExceptionForInvalidNumericString() {
            // Arrange
            AttributeValue invalidValue = AttributeValue.builder().n("invalid").build();
            
            // Act & Assert
            assertThatThrownBy(() -> converter.transformTo(invalidValue))
                .isInstanceOf(NumberFormatException.class);
        }
    }
}