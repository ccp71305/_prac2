package com.inttra.mercury.config;

import org.apache.commons.text.lookup.StringLookup;
import org.apache.commons.text.lookup.StringLookupFactory;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;


import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

public class ParameterStoreConfigTransformTest {

    private static final StringLookup LOOKUP = StringLookupFactory.INSTANCE
            .mapStringLookup(Map.of("/inttra/key", "the value"));

    private final ParameterStoreConfigTransform transform = new ParameterStoreConfigTransform(LOOKUP);

    static Stream<TestCase> validPlaceholders() {
        return Stream.of(
                new TestCase("param: ${awsps:/inttra/key}", "param: the value"));
    }

    static class TestCase {
        final String input;
        final String expected;

        TestCase(String input, String expected) {
            this.input = input;
            this.expected = expected;
        }
    }

    @Nested
    class SubstitutionTests {
        @ParameterizedTest
        @MethodSource("com.inttra.mercury.config.ParameterStoreConfigTransformTest#validPlaceholders")
        void shouldSubstituteAwsParamStorePlaceholders(TestCase testCase) {
            // Act
            String result = transform.apply(testCase.input);

            // Assert
            assertThat(result)
                    .as("Should substitute AWS Parameter Store placeholder")
                    .isEqualTo(testCase.expected);
        }
    }

    @Nested
    class UnmatchedPlaceholderTests {
        /**
         * Verifies that unmatched placeholders are left unchanged.
         *
         * @param input the config string with unmatched placeholder
         */
        @ParameterizedTest
        @MethodSource("unmatchedPlaceholders")
        void shouldIgnoreUnmatchedPlaceholder(String input) {
            // Act
            String result = transform.apply(input);

            // Assert
            assertThat(result)
                    .as("Should leave unmatched placeholder unchanged")
                    .isEqualTo(input);
        }

        static Stream<String> unmatchedPlaceholders() {
            return Stream.of(
                    "param: ${/inttra/key}",
                    "param: ${awsps:/unknown/key}",
                    "param: ${notawsps:/inttra/key}");
        }
    }
}
