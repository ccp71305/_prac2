package com.inttra.mercury.cloudsdk.database.model;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CloudAttributeValueConverterTest {
    
    @Nested
    class PrimitiveTypeConversionTests {
        
        @ParameterizedTest
        @MethodSource("primitiveValues")
        void shouldConvertPrimitiveTypes(CloudAttributeValue cav, 
                                         String expectedS, 
                                         String expectedN, 
                                         Boolean expectedBool) {
            // Act
            AttributeValue aws = CloudAttributeValueConverter.toAws(cav);
            
            // Assert
            assertThat(aws.s()).isEqualTo(expectedS);
            assertThat(aws.n()).isEqualTo(expectedN);
            assertThat(aws.bool()).isEqualTo(expectedBool);
        }
        
        static Stream<Arguments> primitiveValues() {
            return Stream.of(
                Arguments.of(CloudAttributeValue.ofString("foo"), "foo", null, null),
                Arguments.of(CloudAttributeValue.ofNumber(123), null, "123", null),
                Arguments.of(CloudAttributeValue.ofBoolean(true), null, null, true),
                Arguments.of(CloudAttributeValue.ofBoolean(false), null, null, false)
            );
        }
    }
    
    @Nested
    class ListConversionTests {
        
        @ParameterizedTest
        @MethodSource("validLists")
        void shouldConvertValidLists(CloudAttributeValue cav, List<Object> expected) {
            // Act
            AttributeValue aws = CloudAttributeValueConverter.toAws(cav);
            
            // Assert
            assertThat(aws.l()).hasSize(expected.size());
            for (int i = 0; i < expected.size(); i++) {
                Object exp = expected.get(i);
                AttributeValue actual = aws.l().get(i);
                if (exp instanceof String) {
                    assertThat(actual.s()).isEqualTo(exp);
                } else if (exp instanceof Integer) {
                    assertThat(actual.n()).isEqualTo(exp.toString());
                }
            }
        }
        
        static Stream<Arguments> validLists() {
            return Stream.of(
                Arguments.of(
                    CloudAttributeValue.ofList(List.of(
                        CloudAttributeValue.ofString("a"),
                        CloudAttributeValue.ofString("b")
                    )),
                    List.of("a", "b")
                ),
                Arguments.of(
                    CloudAttributeValue.ofList(List.of(
                        CloudAttributeValue.ofList(List.of(
                            CloudAttributeValue.ofNumber(1),
                            CloudAttributeValue.ofNumber(2)
                        )),
                        CloudAttributeValue.ofString("x")
                    )),
                    List.of(List.of(1, 2), "x")
                )
            );
        }
        
        @ParameterizedTest
        @MethodSource("invalidLists")
        void shouldThrowIfListContainsInvalidType(List<CloudAttributeValue> badList) {
            // Arrange
            CloudAttributeValue cav = CloudAttributeValue.ofList(badList);
            
            // Act & Assert
            assertThatThrownBy(() -> CloudAttributeValueConverter.toAws(cav))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("All elements in the list must be CloudAttributeValue");
        }
        
        static Stream<List<CloudAttributeValue>> invalidLists() {
            List<CloudAttributeValue> listWithNull = new ArrayList<>();
            listWithNull.add(CloudAttributeValue.ofString("foo"));
            listWithNull.add(null);
            return Stream.of(listWithNull);
        }
    }
    
    @Nested
    class MapConversionTests {
        
        @Test
        void shouldHandleNullMap() {
            // Arrange
            CloudAttributeValue cav = CloudAttributeValue.ofMap(null);
            
            // Act
            AttributeValue aws = CloudAttributeValueConverter.toAws(cav);
            
            // Assert
            assertThat(aws.nul())
                .withFailMessage("Expected NULL type when converting null value")
                .isNull();
        }
        
        @Test
        void shouldHandleEmptyMap() {
            // Arrange
            CloudAttributeValue cav = CloudAttributeValue.ofMap(Map.of());
            
            // Act
            AttributeValue aws = CloudAttributeValueConverter.toAws(cav);
            
            // Assert
            assertThat(aws.m())
                .withFailMessage("Expected empty map")
                .isEmpty();
        }
        
        @ParameterizedTest
        @MethodSource("validMapsWithAllTypes")
        @SuppressWarnings("unchecked")
        void shouldConvertValidMapsWithAllTypes(CloudAttributeValue cav, 
                                                Map<String, Object> expected) {
            // Act
            AttributeValue aws = CloudAttributeValueConverter.toAws(cav);
            
            // Assert
            assertThat(aws.m())
                .withFailMessage("Map size mismatch")
                .hasSize(expected.size());
            
            expected.forEach((key, value) -> {
                AttributeValue actual = aws.m().get(key);
                assertThat(actual)
                    .withFailMessage("No value found for key: %s", key)
                    .isNotNull();
                
                if (value instanceof String) {
                    assertThat(actual.s())
                        .withFailMessage("String value mismatch for key %s", key)
                        .isEqualTo(value);
                } else if (value instanceof Integer) {
                    assertThat(actual.n())
                        .withFailMessage("Number value mismatch for key %s", key)
                        .isEqualTo(value.toString());
                } else if (value instanceof Long) {
                    assertThat(actual.n())
                        .withFailMessage("Long value mismatch for key %s", key)
                        .isEqualTo(value.toString());
                } else if (value instanceof Double) {
                    assertThat(actual.n())
                        .withFailMessage("Double value mismatch for key %s", key)
                        .isEqualTo(value.toString());
                } else if (value instanceof Boolean) {
                    assertThat(actual.bool())
                        .withFailMessage("Boolean value mismatch for key %s", key)
                        .isEqualTo(value);
                } else if (value instanceof Map) {
                    verifyNestedMap(actual.m(), (Map<String, Object>) value);
                }
            });
        }
        
        @SuppressWarnings("unchecked")
        private void verifyNestedMap(Map<String, AttributeValue> actual, Map<String, Object> expected) {
            assertThat(actual)
                .withFailMessage("Nested map size mismatch")
                .hasSize(expected.size());
            
            expected.forEach((key, value) -> {
                AttributeValue nestedValue = actual.get(key);
                assertThat(nestedValue)
                    .withFailMessage("No nested value found for key: %s", key)
                    .isNotNull();
                
                if (value instanceof String) {
                    assertThat(nestedValue.s())
                        .withFailMessage("Nested string value mismatch for key %s", key)
                        .isEqualTo(value);
                } else if (value instanceof Integer) {
                    assertThat(nestedValue.n())
                        .withFailMessage("Nested number value mismatch for key %s", key)
                        .isEqualTo(value.toString());
                } else if (value instanceof Long) {
                    assertThat(nestedValue.n())
                        .withFailMessage("Nested long value mismatch for key %s", key)
                        .isEqualTo(value.toString());
                } else if (value instanceof Double) {
                    assertThat(nestedValue.n())
                        .withFailMessage("Nested double value mismatch for key %s", key)
                        .isEqualTo(value.toString());
                } else if (value instanceof Boolean) {
                    assertThat(nestedValue.bool())
                        .withFailMessage("Nested boolean value mismatch for key %s", key)
                        .isEqualTo(value);
                } else if (value instanceof Map) {
                    verifyNestedMap(nestedValue.m(), (Map<String, Object>) value);
                }
            });
        }
        
        static Stream<Arguments> validMapsWithAllTypes() {
            return Stream.of(
                // Basic types
                Arguments.of(
                    CloudAttributeValue.ofMap(Map.of(
                        "string", CloudAttributeValue.ofString("test"),
                        "integer", CloudAttributeValue.ofNumber(42),
                        "long", CloudAttributeValue.ofNumber(123L),
                        "double", CloudAttributeValue.ofNumber(3.14),
                        "boolean", CloudAttributeValue.ofBoolean(true)
                    )),
                    Map.of(
                        "string", "test",
                        "integer", 42,
                        "long", 123L,
                        "double", 3.14,
                        "boolean", true
                    )
                ),
                // Nested map
                Arguments.of(
                    CloudAttributeValue.ofMap(Map.of(
                        "nested", CloudAttributeValue.ofMap(Map.of(
                            "string", CloudAttributeValue.ofString("nested string"),
                            "integer", CloudAttributeValue.ofNumber(100),
                            "long", CloudAttributeValue.ofNumber(200L),
                            "double", CloudAttributeValue.ofNumber(2.718),
                            "boolean", CloudAttributeValue.ofBoolean(false),
                            "deeper", CloudAttributeValue.ofMap(Map.of(
                                "deepString", CloudAttributeValue.ofString("deep value"),
                                "deepInt", CloudAttributeValue.ofNumber(1000),
                                "deepLong", CloudAttributeValue.ofNumber(2000L),
                                "deepDouble", CloudAttributeValue.ofNumber(3.1415),
                                "deepBoolean", CloudAttributeValue.ofBoolean(true),
                                "deepest", CloudAttributeValue.ofMap(Map.of(
                                    "finalString", CloudAttributeValue.ofString("final"),
                                    "finalNumber", CloudAttributeValue.ofNumber(9999),
                                    "finalBoolean", CloudAttributeValue.ofBoolean(true)
                                ))
                            ))
                        ))
                    )),
                    Map.of("nested", Map.of(
                        "string", "nested string",
                        "integer", 100,
                        "long", 200L,
                        "double", 2.718,
                        "boolean", false,
                        "deeper", Map.of(
                            "deepString", "deep value",
                            "deepInt", 1000,
                            "deepLong", 2000L,
                            "deepDouble", 3.1415,
                            "deepBoolean", true,
                            "deepest", Map.of(
                                "finalString", "final",
                                "finalNumber", 9999,
                                "finalBoolean", true
                            )
                        )
                    ))
                )
                ,
                // Special characters in keys
                Arguments.of(
                    CloudAttributeValue.ofMap(Map.of(
                        "special@key", CloudAttributeValue.ofString("value"),
                        "special#key", CloudAttributeValue.ofNumber(42)
                    )),
                    Map.of(
                        "special@key", "value",
                        "special#key", 42
                    )
                )
            );
        }
        
        @Test
        @SuppressWarnings("unchecked")
        void shouldThrowForNullInput() {
            // Act & Assert
            assertThatThrownBy(() -> CloudAttributeValueConverter.toAws(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("CloudAttributeValue cannot be null");
        }
        
        @Test
        void shouldHandleLargeMap() {
            // Arrange
            Map<String, CloudAttributeValue> largeMap = new HashMap<>();
            Map<String, Object> expectedMap = new HashMap<>();
            
            for (int i = 0; i < 1000; i++) {
                String key = "key" + i;
                largeMap.put(key, CloudAttributeValue.ofString("value" + i));
                expectedMap.put(key, "value" + i);
            }
            
            CloudAttributeValue cav = CloudAttributeValue.ofMap(largeMap);
            
            // Act
            AttributeValue aws = CloudAttributeValueConverter.toAws(cav);
            
            // Assert
            assertThat(aws.m())
                .withFailMessage("Large map size mismatch")
                .hasSize(expectedMap.size());
            
            aws.m().forEach((key, value) -> {
                assertThat(value.s())
                    .withFailMessage("Value mismatch for key %s", key)
                    .isEqualTo(expectedMap.get(key));
            });
        }
        
        @Test
        @SuppressWarnings("unchecked")
        void shouldThrowIfMapKeyIsNotString() {
            // Arrange
            Map<Object, CloudAttributeValue> badMap = Map.of(
                123, CloudAttributeValue.ofString("bad")
            );
            CloudAttributeValue cav = CloudAttributeValue.ofMap((Map)badMap);
            
            // Act & Assert
            assertThatThrownBy(() -> CloudAttributeValueConverter.toAws(cav))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("All keys must be String");
        }
        
        @Test
        @SuppressWarnings("unchecked")
        void shouldThrowIfMapValueIsNotCloudAttributeValue() {
            // Arrange
            Map<String, Object> badMap = Map.of(
                "foo", "not a CloudAttributeValue"
            );
            CloudAttributeValue cav = CloudAttributeValue.ofMap((Map) badMap);
            
            // Act & Assert
            assertThatThrownBy(() -> CloudAttributeValueConverter.toAws(cav))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("All values must be CloudAttributeValue");
        }
    }
    
    @Nested
    class UnsupportedTypeTests {
        
        @ParameterizedTest
        @MethodSource("unsupportedValues")
        void shouldThrowForUnsupportedTypes(Object value) {
            // Arrange & Act & Assert
            assertThatThrownBy(() -> CloudAttributeValueConverter.toAws(CloudAttributeValue.ofObject(value)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported value type for CloudAttributeValue");
        }
        
        static Stream<Object> unsupportedValues() {
            return Stream.of(
                null,
                new Object(),
                new int[] {1, 2, 3}
            );
        }
    }
    
    @Nested
    class NumberConversionEdgeCases {
        @ParameterizedTest
        @MethodSource("numberValues")
        void shouldConvertVariousNumberTypes(Number input, String expected) {
            // Arrange
            CloudAttributeValue cav = CloudAttributeValue.ofNumber(input);
            
            // Act
            AttributeValue aws = CloudAttributeValueConverter.toAws(cav);
            
            // Assert
            assertThat(aws.n()).isEqualTo(expected);
        }
        
        static Stream<Arguments> numberValues() {
            return Stream.of(
                Arguments.of(0, "0"),
                Arguments.of(-1, "-1"),
                Arguments.of(123L, "123"),
                Arguments.of(3.14, "3.14"),
                Arguments.of(new java.math.BigDecimal("12345678901234567890"), "12345678901234567890")
            );
        }
    }
    
    @Nested
    class BooleanConversionEdgeCases {
        @ParameterizedTest
        @MethodSource("booleanValues")
        void shouldConvertBooleanTypes(Boolean input, Boolean expected) {
            // Arrange
            CloudAttributeValue cav = CloudAttributeValue.ofBoolean(input);
            
            // Act
            AttributeValue aws = CloudAttributeValueConverter.toAws(cav);
            
            // Assert
            assertThat(aws.bool()).isEqualTo(expected);
        }
        
        static Stream<Arguments> booleanValues() {
            return Stream.of(
                Arguments.of(Boolean.TRUE, true),
                Arguments.of(Boolean.FALSE, false)
            );
        }
    }
    
    @Nested
    class NullHandlingEdgeCases {
        @ParameterizedTest
        @MethodSource("mapWithNullValues")
        void shouldThrowIfMapValueIsNull(Map<String, CloudAttributeValue> badMap) {
            CloudAttributeValue cav = CloudAttributeValue.ofMap(badMap);
            
            assertThatThrownBy(() -> CloudAttributeValueConverter.toAws(cav))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("All values must be CloudAttributeValue");
        }
        
        static Stream<Map<String, CloudAttributeValue>> mapWithNullValues() {
            Map<String, CloudAttributeValue> map = new HashMap<>();
            map.put("foo", null);
            return Stream.of(map);
        }
    }
    
    @Nested
    class DeeplyNestedListTests {
        @ParameterizedTest
        @MethodSource("deepLists")
        void shouldConvertDeeplyNestedLists(CloudAttributeValue cav, List<?> expected) {
            // Act
            AttributeValue aws = CloudAttributeValueConverter.toAws(cav);
            
            // Assert
            assertThat(aws.l()).hasSize(expected.size());
            // Further assertions can be added for deeper levels if needed
        }
        
        static Stream<Arguments> deepLists() {
            return Stream.of(
                Arguments.of(
                    CloudAttributeValue.ofList(List.of(
                        CloudAttributeValue.ofList(List.of(
                            CloudAttributeValue.ofList(List.of(
                                CloudAttributeValue.ofString("deep")
                            ))
                        ))
                    )),
                    List.of(List.of(List.of("deep")))
                )
            );
        }
    }
    
    @Nested
    class EmptyListTests {
        @ParameterizedTest
        @MethodSource("emptyLists")
        void shouldConvertEmptyList(CloudAttributeValue cav) {
            // Act
            AttributeValue aws = CloudAttributeValueConverter.toAws(cav);
            
            // Assert
            assertThat(aws.l()).isEmpty();
        }
        
        static Stream<CloudAttributeValue> emptyLists() {
            return Stream.of(
                CloudAttributeValue.ofList(List.of())
            );
        }
    }
    
    @Nested
    class FromAwsTests {
        
        @ParameterizedTest
        @MethodSource("primitiveAwsValues")
        void shouldConvertPrimitiveAwsValues(AttributeValue aws, Object expected) {
            // Act
            CloudAttributeValue cav = CloudAttributeValueConverter.fromAws(aws);
            
            // Assert
            assertThat(cav.getValue()).isEqualTo(expected);
        }
        
        static Stream<Arguments> primitiveAwsValues() {
            return Stream.of(
                Arguments.of(AttributeValue.builder().s("foo").build(), "foo"),
                Arguments.of(AttributeValue.builder().n("123").build(), new BigDecimal("123")),
                Arguments.of(AttributeValue.builder().bool(true).build(), true),
                Arguments.of(AttributeValue.builder().bool(false).build(), false)
            );
        }
        
        @ParameterizedTest
        @MethodSource("listAwsValues")
        void shouldConvertListAwsValues(AttributeValue aws, List<Object> expected) {
            // Act
            CloudAttributeValue cav = CloudAttributeValueConverter.fromAws(aws);
            
            // Assert
            List<?> actual = ((List<?>) cav.getValue());
            assertThat(actual).hasSize(expected.size());
            for (int i = 0; i < expected.size(); i++) {
                assertThat(((CloudAttributeValue) actual.get(i)).getValue()).isEqualTo(expected.get(i));
            }
        }
        
        static Stream<Arguments> listAwsValues() {
            return Stream.of(
                Arguments.of(
                    AttributeValue.builder().l(
                        AttributeValue.builder().s("a").build(),
                        AttributeValue.builder().n("1").build()
                    ).build(),
                    List.of("a", new BigDecimal("1"))
                )
            );
        }
        
        @ParameterizedTest
        @MethodSource("mapAwsValues")
        void shouldConvertMapAwsValues(AttributeValue aws, Map<String, Object> expected) {
            // Act
            CloudAttributeValue cav = CloudAttributeValueConverter.fromAws(aws);
            
            // Assert
            @SuppressWarnings("unchecked")
            Map<String, CloudAttributeValue> actual = (Map<String, CloudAttributeValue>) cav.getValue();
            Map<String, Object> unwrappedActual = new HashMap<>();
            actual.forEach((k, v) -> unwrappedActual.put(k, unwrapCav(v)));
            assertThat(unwrappedActual).usingRecursiveComparison().isEqualTo(expected);
        }
        
        static Stream<Arguments> mapAwsValues() {
            return Stream.of(
                Arguments.of(
                    // The AttributeValue must be constructed with .m()
                    AttributeValue.builder()
                        .m(Map.of(
                            "string", AttributeValue.builder().s("test").build(),
                            "number", AttributeValue.builder().n("42").build(),
                            "boolean", AttributeValue.builder().bool(true).build()
                        ))
                        .build(),
                    Map.of(
                        "string", "test",
                        "number", new BigDecimal("42"),
                        "boolean", true
                    )
                ),
                // Add test case for nested maps
                Arguments.of(
                    AttributeValue.builder()
                        .m(Map.of(
                            "nested", AttributeValue.builder()
                                .m(Map.of(
                                    "inner", AttributeValue.builder().s("value").build()
                                ))
                                .build()
                        ))
                        .build(),
                    Map.of(
                        "nested", Map.of(
                            "inner", "value"
                        )
                    )
                )
            );            
        }
        
        @ParameterizedTest
        @MethodSource("unsupportedAwsValues")
        void shouldThrowForUnsupportedAwsValues(AttributeValue aws) {
            // Act & Assert
            assertThatThrownBy(() -> CloudAttributeValueConverter.fromAws(aws))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported AttributeValue");
        }
        
        static Stream<AttributeValue> unsupportedAwsValues() {
            return Stream.of(
                AttributeValue.builder().nul(true).build()
            );
        }
    }
    
    @Nested
    class RoundTripConversionTests {
        
        //  Verify that converting a value to AWS and back yields an equivalent value (idempotency).
        @ParameterizedTest
        @MethodSource("roundTripValues")
        void shouldPreserveValueThroughRoundTrip(CloudAttributeValue original) {
            // Arrange & Act
            AttributeValue aws = CloudAttributeValueConverter.toAws(original);
            CloudAttributeValue result = CloudAttributeValueConverter.fromAws(aws);
            
            // Assert
            assertThat(unwrapCav(result))
                .usingRecursiveComparison()
                .isEqualTo(unwrapCav(original));
        }
        
        static Stream<CloudAttributeValue> roundTripValues() {
            return Stream.of(
                CloudAttributeValue.ofString("foo"),
                CloudAttributeValue.ofNumber(new BigDecimal("123")),
                CloudAttributeValue.ofBoolean(true),
                CloudAttributeValue.ofList(List.of(
                    CloudAttributeValue.ofString("a"),
                    CloudAttributeValue.ofNumber(new BigDecimal("1"))
                )),
                CloudAttributeValue.ofMap(Map.of(
                    "key", CloudAttributeValue.ofString("value"),
                    "num", CloudAttributeValue.ofNumber(new BigDecimal("42"))
                )),
                CloudAttributeValue.ofMap(Map.of(
                    "nested", CloudAttributeValue.ofMap(Map.of(
                        "inner", CloudAttributeValue.ofBoolean(false)
                    ))
                ))
            );
        }
    }
    
    @Nested
    class EmptyAndZeroValueTests {
        
        // Test conversion of empty string and zero, which are valid DynamoDB values.
        
        @ParameterizedTest
        @MethodSource("emptyAndZeroValues")
        void shouldHandleEmptyStringAndZero(CloudAttributeValue cav, Object expected) {
            // Act
            AttributeValue aws = CloudAttributeValueConverter.toAws(cav);
            CloudAttributeValue result = CloudAttributeValueConverter.fromAws(aws);
            
            // Assert
            assertThat(result.getValue()).isEqualTo(expected);
        }
        
        static Stream<Arguments> emptyAndZeroValues() {
            return Stream.of(
                Arguments.of(CloudAttributeValue.ofString(""), ""),
                Arguments.of(CloudAttributeValue.ofNumber(0), new BigDecimal("0"))
            );
        }
    }
    
    @Nested
    class ComplexNestedStructuresTests {
        
        @ParameterizedTest
        @MethodSource("complexStructures")
        void shouldHandleComplexNestedStructures(CloudAttributeValue cav) {
            // Act
            AttributeValue aws = CloudAttributeValueConverter.toAws(cav);
            CloudAttributeValue result = CloudAttributeValueConverter.fromAws(aws);
            
            // Assert
            assertThat(unwrapCav(result)).usingRecursiveComparison().isEqualTo(unwrapCav(cav));
        }
        
        static Stream<CloudAttributeValue> complexStructures() {
            return Stream.of(
                // List of maps
                CloudAttributeValue.ofList(List.of(
                    CloudAttributeValue.ofMap(Map.of("a", CloudAttributeValue.ofNumber(new BigDecimal("1")))),
                    CloudAttributeValue.ofMap(Map.of("b", CloudAttributeValue.ofNumber(new BigDecimal("2"))))
                )),
                // Map of lists
                CloudAttributeValue.ofMap(Map.of(
                    "list1", CloudAttributeValue.ofList(List.of(CloudAttributeValue.ofString("x"))),
                    "list2", CloudAttributeValue.ofList(List.of(CloudAttributeValue.ofString("y")))
                ))
            );
        }
        
        @Test
        void shouldConvertDeeplyNestedLists() {
            // Arrange
            AttributeValue aws = AttributeValue.builder().l(
                AttributeValue.builder().l(
                    AttributeValue.builder().l(
                        AttributeValue.builder().s("deep").build()
                    ).build()
                ).build()
            ).build();
            
            // Act
            CloudAttributeValue cav = CloudAttributeValueConverter.fromAws(aws);
            
            // Assert
            Object unwrapped = unwrapCav(cav);
            assertThat(unwrapped).isEqualTo(List.of(List.of(List.of("deep"))));
        }
        
        @Test
        void shouldConvertListOfMaps() {
            // Arrange
            AttributeValue aws = AttributeValue.builder().l(
                AttributeValue.builder().m(Map.of("a", AttributeValue.builder().n("1").build())).build(),
                AttributeValue.builder().m(Map.of("b", AttributeValue.builder().n("2").build())).build()
            ).build();
            
            // Act
            CloudAttributeValue cav = CloudAttributeValueConverter.fromAws(aws);
            
            // Assert
            List<?> actual = (List<?>) cav.getValue();
            assertThat(actual).hasSize(2);
            assertThat(unwrapCav(actual.get(0))).isEqualTo(Map.of("a", new BigDecimal("1")));
            assertThat(unwrapCav(actual.get(1))).isEqualTo(Map.of("b", new BigDecimal("2")));
        }
    }
    
    @Nested
    class NullInputTests {
        @Test
        void shouldThrowForNullAwsValue() {
            assertThatThrownBy(() -> CloudAttributeValueConverter.fromAws(null))
                .isInstanceOf(NullPointerException.class)
                .withFailMessage("fromAws should throw NullPointerException for null input");
        }
    }
    
    @Nested
    class FromAwsMapTests {
        @ParameterizedTest
        @MethodSource("awsMaps")
        void shouldConvertAwsMapToCloudAttributeValueMap(Map<String, AttributeValue> awsMap, Map<String, Object> expected) {
            // Act
            Map<String, CloudAttributeValue> cavMap = CloudAttributeValueConverter.fromAwsMap(awsMap);
            
            // Assert
            Map<String, Object> unwrapped = new HashMap<>();
            cavMap.forEach((k, v) -> unwrapped.put(k, unwrapCav(v)));
            assertThat(unwrapped).usingRecursiveComparison().isEqualTo(expected);
        }
        
        static Stream<Arguments> awsMaps() {
            return Stream.of(
                Arguments.of(
                    Map.of(
                        "foo", AttributeValue.builder().s("bar").build(),
                        "num", AttributeValue.builder().n("42").build()
                    ),
                    Map.of(
                        "foo", "bar",
                        "num", new BigDecimal("42")
                    )
                ),
                Arguments.of(
                    Map.of(
                        "nested", AttributeValue.builder().m(Map.of(
                            "inner", AttributeValue.builder().bool(true).build()
                        )).build()
                    ),
                    Map.of(
                        "nested", Map.of("inner", true)
                    )
                )
            );
        }
    }
    
    /**
     * Recursively unwraps a CloudAttributeValue to its underlying Java value.
     * <ul>
     *   <li>If the value is a CloudAttributeValue wrapping a Map, returns a Map with all values unwrapped.</li>
     *   <li>If the value is a CloudAttributeValue wrapping a List, returns a List with all elements unwrapped.</li>
     *   <li>If the value is a CloudAttributeValue wrapping a primitive, returns the primitive.</li>
     *   <li>If the value is not a CloudAttributeValue, returns the value as is.</li>
     * </ul>
     *
     * @param value the value to unwrap (may be CloudAttributeValue, Map, List, or primitive)
     * @return the fully unwrapped value
     * @since 1.0.0
     */
    private static Object unwrapCav(Object value) {
        if (value instanceof CloudAttributeValue) {
            Object inner = ((CloudAttributeValue) value).getValue();
            if (inner instanceof Map) {
                Map<?, ?> map = (Map<?, ?>) inner;
                Map<Object, Object> unwrapped = new HashMap<>();
                map.forEach((k, v) -> unwrapped.put(k, unwrapCav(v)));
                return unwrapped;
            } else if (inner instanceof List) {
                List<?> list = (List<?>) inner;
                List<Object> unwrapped = new ArrayList<>();
                for (Object o : list) {
                    unwrapped.add(unwrapCav(o));
                }
                return unwrapped;
            } else {
                return inner;
            }
        }
        return value;
    }
}