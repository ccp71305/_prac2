package com.inttra.mercury.cloudsdk.database.converter;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.time.OffsetDateTime;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

final class OffsetDateTimeTypeConverterTest {
    
    private static final OffsetDateTimeTypeConverter CONVERTER = new OffsetDateTimeTypeConverter();
    
    static Stream<OffsetDateTime> validDates() {
        return Stream.of(
            OffsetDateTime.parse("2025-07-16T12:34:56+02:00"),
            OffsetDateTime.parse("2000-01-01T00:00:00Z")
        );
    }
    
    static Stream<String> invalidStrings() {
        return Stream.of(
            "not-a-date",
            "2025-07-16",
            ""
        );
    }
    
    @Nested
    class TransformFromTests {
        @ParameterizedTest
        @MethodSource("com.inttra.mercury.cloudsdk.database.converter.OffsetDateTimeTypeConverterTest#validDates")
        void shouldConvertOffsetDateTimeToAttributeValue(OffsetDateTime input) {
            // Act
            final AttributeValue result = CONVERTER.transformFrom(input);
            
            // Assert
            assertThat(result.s()).isEqualTo(input.format(java.time.format.DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        }
        
        @ParameterizedTest
        @MethodSource("com.inttra.mercury.cloudsdk.database.converter.OffsetDateTimeTypeConverterTest#invalidStrings")
        void shouldThrowOnNullInput(String ignored) {
            // Assert
            assertThatThrownBy(() -> CONVERTER.transformFrom(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must not be null");
        }
    }
    
    @Nested
    class TransformToTests {
        @ParameterizedTest
        @MethodSource("com.inttra.mercury.cloudsdk.database.converter.OffsetDateTimeTypeConverterTest#validDates")
        void shouldConvertAttributeValueToOffsetDateTime(OffsetDateTime input) {
            // Arrange
            final AttributeValue attr = AttributeValue.builder().s(input.format(java.time.format.DateTimeFormatter.ISO_OFFSET_DATE_TIME)).build();
            
            // Act
            final OffsetDateTime result = CONVERTER.transformTo(attr);
            
            // Assert
            assertThat(result).isEqualTo(input);
        }
        
        @ParameterizedTest
        @MethodSource("com.inttra.mercury.cloudsdk.database.converter.OffsetDateTimeTypeConverterTest#invalidStrings")
        void shouldThrowOnInvalidString(String input) {
            // Arrange
            final AttributeValue attr = AttributeValue.builder().s(input).build();
            
            // Assert
            assertThatThrownBy(() -> CONVERTER.transformTo(attr))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Could not parse OffsetDateTime");
        }
    }
}