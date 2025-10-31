package com.inttra.mercury.cloudsdk.database.converter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import static org.assertj.core.api.Assertions.assertThat;

class NullifyEmptyStringConverterTest {

    private NullifyEmptyStringConverter converter;

    @BeforeEach
    void setUp() {
        converter = new NullifyEmptyStringConverter();
    }

    @Nested
    class TransformFromTests {

        @ParameterizedTest
        @NullAndEmptySource
        void shouldReturnNullAttributeValueWhenStringIsNullOrEmpty(final String input) {
            // Act
            final AttributeValue result = converter.transformFrom(input);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.nul()).isTrue();
        }

        @ParameterizedTest
        @ValueSource(strings = {"test", "hello world", " ", "  ", "\t", "\n"})
        void shouldReturnStringAttributeValueWhenStringIsNotEmpty(final String input) {
            // Act
            final AttributeValue result = converter.transformFrom(input);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.s()).isEqualTo(input);
            assertThat(result.nul()).isNull();
        }
    }

    @Nested
    class TransformToTests {

        @Test
        void shouldReturnNullWhenAttributeValueIsNull() {
            // Act
            final String result = converter.transformTo(null);

            // Assert
            assertThat(result).isNull();
        }

        @Test
        void shouldReturnNullWhenAttributeValueIsNullType() {
            // Arrange
            final AttributeValue attributeValue = AttributeValue.builder().nul(true).build();

            // Act
            final String result = converter.transformTo(attributeValue);

            // Assert
            assertThat(result).isNull();
        }

        @ParameterizedTest
        @ValueSource(strings = {"test", "hello world", " ", "  ", "\t", "\n"})
        void shouldReturnStringWhenAttributeValueHasStringValue(final String expected) {
            // Arrange
            final AttributeValue attributeValue = AttributeValue.builder().s(expected).build();

            // Act
            final String result = converter.transformTo(attributeValue);

            // Assert
            assertThat(result).isEqualTo(expected);
        }
    }

    @Nested
    class TypeTests {

        @Test
        void shouldReturnStringEnhancedType() {
            // Act
            final EnhancedType<String> result = converter.type();

            // Assert
            assertThat(result).isEqualTo(EnhancedType.of(String.class));
        }
    }

    @Nested
    class AttributeValueTypeTests {

        @Test
        void shouldReturnStringAttributeValueType() {
            // Act
            final AttributeValueType result = converter.attributeValueType();

            // Assert
            assertThat(result).isEqualTo(AttributeValueType.S);
        }
    }

    @Nested
    class RoundTripTests {

        @Test
        void shouldMaintainNullThroughRoundTrip() {
            // Arrange
            final String original = null;

            // Act
            final AttributeValue attributeValue = converter.transformFrom(original);
            final String result = converter.transformTo(attributeValue);

            // Assert
            assertThat(result).isNull();
        }

        @Test
        void shouldConvertEmptyStringToNullThroughRoundTrip() {
            // Arrange
            final String original = "";

            // Act
            final AttributeValue attributeValue = converter.transformFrom(original);
            final String result = converter.transformTo(attributeValue);

            // Assert
            assertThat(result).isNull();
        }

        @ParameterizedTest
        @ValueSource(strings = {"test", "hello world", " ", "multiple words"})
        void shouldMaintainNonEmptyStringThroughRoundTrip(final String original) {
            // Act
            final AttributeValue attributeValue = converter.transformFrom(original);
            final String result = converter.transformTo(attributeValue);

            // Assert
            assertThat(result).isEqualTo(original);
        }
    }
}