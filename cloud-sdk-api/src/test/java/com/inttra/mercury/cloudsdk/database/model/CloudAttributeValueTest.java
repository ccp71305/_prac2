package com.inttra.mercury.cloudsdk.database.model;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CloudAttributeValueTest {
    
    @Nested
    class FactoryMethodTests {
        @ParameterizedTest
        @MethodSource("validValues")
        void shouldWrapValidValues(Object input, Class<?> expectedType) {
            CloudAttributeValue cav = CloudAttributeValue.ofObject(input);
            assertThat(cav.getValue()).isInstanceOf(expectedType);
        }
        
        static Stream<Arguments> validValues() {
            return Stream.of(
                Arguments.of("foo", String.class),
                Arguments.of(123, Integer.class),
                Arguments.of(true, Boolean.class),
                Arguments.of(List.of(CloudAttributeValue.ofString("a")), List.class),
                Arguments.of(Map.of("k", CloudAttributeValue.ofNumber(1)), Map.class)
            );
        }
        
        @ParameterizedTest
        @NullSource
        void shouldThrowForNullInFactoryMethods(String s) {
            assertThatThrownBy(() -> CloudAttributeValue.ofString(s))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("String value cannot be null");
            
        }
        
        @Test
        void shouldThrowForNullInOfObject() {
            assertThatThrownBy(() -> CloudAttributeValue.ofObject(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Unsupported value type for CloudAttributeValue: null");
        }
        
        @Test
        void shouldThrowForUnsupportedType() {
            assertThatThrownBy(() -> CloudAttributeValue.ofObject(new Object()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported value type for CloudAttributeValue:");
        }
    }
    
    @Nested
    class EqualityTests {
        @Test
        void shouldBeEqualForSameValue() {
            assertThat(CloudAttributeValue.ofString("foo"))
                .isEqualTo(CloudAttributeValue.ofString("foo"));
        }
        
        @Test
        void shouldNotBeEqualForDifferentValue() {
            assertThat(CloudAttributeValue.ofString("foo"))
                .isNotEqualTo(CloudAttributeValue.ofString("bar"));
        }
    }
    
    @Nested
    class ToStringTests {
        @ParameterizedTest
        @MethodSource("toStringCases")
        void shouldProduceExpectedToString(CloudAttributeValue cav, String expected) {
            assertThat(cav.toString()).isEqualTo(expected);
        }
        
        static Stream<Arguments> toStringCases() {
            return Stream.of(
                Arguments.of(CloudAttributeValue.ofString("foo"), "\"foo\""),
                Arguments.of(CloudAttributeValue.ofNumber(1), "1"),
                Arguments.of(CloudAttributeValue.ofBoolean(true), "true"),
                Arguments.of(CloudAttributeValue.ofList(List.of(CloudAttributeValue.ofNumber(1))), "[1]"),
                Arguments.of(CloudAttributeValue.ofMap(Map.of("k", CloudAttributeValue.ofString("v"))), "{\"k\"=\"v\"}")
            );
        }
    }
}