package com.inttra.mercury.networkservices.subscription.model;

import com.inttra.mercury.util.JsonSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive test suite for Condition model class.
 * Tests serialization, deserialization, builder pattern, and data integrity.
 */
class ConditionTest {

    @Test
    void testConditionBuilderPattern() {
        // Given
        List<String> values = Arrays.asList("MSC", "CMA", "EVERGREEN");

        // When
        Condition condition = Condition.builder()
                .targetType(TargetType.CARRIER)
                .operator(Operator.IN)
                .valueType(ValueType.NAME)
                .values(values)
                .build();

        // Then
        assertNotNull(condition);
        assertEquals(TargetType.CARRIER, condition.getTargetType());
        assertEquals(Operator.IN, condition.getOperator());
        assertEquals(ValueType.NAME, condition.getValueType());
        assertEquals(values, condition.getValues());
    }

    @Test
    void testConditionNoArgsConstructor() {
        // When
        Condition condition = new Condition();

        // Then
        assertNotNull(condition);
        assertNull(condition.getTargetType());
        assertNull(condition.getOperator());
        assertNull(condition.getValueType());
        assertNull(condition.getValues());
    }

    @Test
    void testConditionAllArgsConstructor() {
        // Given
        List<String> values = Arrays.asList("BOOKING_CONFIRMED");

        // When
        Condition condition = new Condition(TargetType.BOOKING_STATE, Operator.EQ, ValueType.BOOKING_STATE, values);

        // Then
        assertNotNull(condition);
        assertEquals(TargetType.BOOKING_STATE, condition.getTargetType());
        assertEquals(Operator.EQ, condition.getOperator());
        assertEquals(ValueType.BOOKING_STATE, condition.getValueType());
        assertEquals(values, condition.getValues());
    }

    @ParameterizedTest
    @MethodSource("provideConditionTestData")
    void testConditionWithVariousTargetTypes(TargetType targetType, Operator operator, List<String> values) {
        // When
        Condition condition = Condition.builder()
                .targetType(targetType)
                .operator(operator)
                .valueType(ValueType.NAME)
                .values(values)
                .build();

        // Then
        assertEquals(targetType, condition.getTargetType());
        assertEquals(operator, condition.getOperator());
        assertEquals(ValueType.NAME, condition.getValueType());
        assertEquals(values, condition.getValues());
    }

    private static Stream<Arguments> provideConditionTestData() {
        return Stream.of(
                Arguments.of(TargetType.CARRIER, Operator.IN, Arrays.asList("MSC", "CMA")),
                Arguments.of(TargetType.CONTEXT_CODE, Operator.EQ, Arrays.asList("BOOKING_CONTEXT")),
                Arguments.of(TargetType.COMPANY_LOCATION, Operator.IN, Arrays.asList("USNYC", "USLAX")),
                Arguments.of(TargetType.BOOKING_STATE, Operator.NOT_EQ, Arrays.asList("CANCELLED")),
                Arguments.of(TargetType.EVENT_CODE, Operator.CONTAINS, Arrays.asList("VESSEL_123"))
        );
    }

    @Test
    void testJsonSerialization() throws Exception {
        // Given
        Condition condition = Condition.builder()
                .targetType(TargetType.CARRIER)
                .operator(Operator.IN)
                .valueType(ValueType.NAME)
                .values(Arrays.asList("MSC", "MAERSK"))
                .build();

        // When
        String json = JsonSupport.toJson(condition);
        Condition deserializedCondition = JsonSupport.fromJson(json, Condition.class);

        // Then
        assertNotNull(json);
        assertNotNull(deserializedCondition);
        assertEquals(condition.getTargetType(), deserializedCondition.getTargetType());
        assertEquals(condition.getOperator(), deserializedCondition.getOperator());
        assertEquals(condition.getValueType(), deserializedCondition.getValueType());
        assertEquals(condition.getValues(), deserializedCondition.getValues());
    }

    @Test
    void testJsonDeserializationWithUnknownProperties() throws Exception {
        // Given
        String jsonWithUnknownProperty = """
                {
                    "targetType": "CARRIER",
                    "operator": "EQUALS",
                    "valueType": "STRING",
                    "values": ["MSC"],
                    "unknownProperty": "this should be ignored",
                    "extraField": {"nested": "value"}
                }
                """;

        // When
        Condition condition = JsonSupport.fromJson(jsonWithUnknownProperty, Condition.class);

        // Then
        assertNotNull(condition);
        assertEquals(TargetType.CARRIER, condition.getTargetType());
        assertEquals(Operator.EQ, condition.getOperator());
        assertEquals(ValueType.NAME, condition.getValueType());
        assertEquals(1, condition.getValues().size());
        assertEquals("MSC", condition.getValues().get(0));
    }

    @Test
    void testEqualsAndHashCode() {
        // Given
        List<String> values = Arrays.asList("TEST_VALUE");

        Condition condition1 = Condition.builder()
                .targetType(TargetType.BOOKING_STATE)
                .operator(Operator.EQ)
                .valueType(ValueType.BOOKING_STATE)
                .values(values)
                .build();

        Condition condition2 = Condition.builder()
                .targetType(TargetType.BOOKING_OFFICE)
                .operator(Operator.EQ)
                .valueType(ValueType.COUNTRY_CODE)
                .values(values)
                .build();

        Condition condition3 = Condition.builder()
                .targetType(TargetType.CARRIER)
                .operator(Operator.IN)
                .valueType(ValueType.NAME)
                .values(Arrays.asList("DIFFERENT_VALUE"))
                .build();

        // Then
        assertEquals(condition1, condition2);
        assertEquals(condition1.hashCode(), condition2.hashCode());
        assertNotEquals(condition1, condition3);
        assertNotEquals(condition1.hashCode(), condition3.hashCode());
    }

    @Test
    void testToString() {
        // Given
        Condition condition = Condition.builder()
                .targetType(TargetType.CARRIER)
                .operator(Operator.IN)
                .values(Arrays.asList("MSC"))
                .build();

        // When
        String toString = condition.toString();

        // Then
        assertNotNull(toString);
        assertTrue(toString.contains("Condition"));
        assertTrue(toString.contains("targetType=CARRIER"));
        assertTrue(toString.contains("operator=IN"));
    }

    @Test
    void testConditionWithEmptyValues() {
        // When
        Condition condition = Condition.builder()
                .targetType(TargetType.BOOKING_OFFICE)
                .operator(Operator.IN)
                .valueType(ValueType.COUNTRY_CODE)
                .values(Arrays.asList())
                .build();

        // Then
        assertNotNull(condition);
        assertNotNull(condition.getValues());
        assertTrue(condition.getValues().isEmpty());
    }

    @Test
    void testConditionWithNullValues() {
        // When
        Condition condition = Condition.builder()
                .targetType(TargetType.CARRIER)
                .operator(Operator.EQ)
                .valueType(ValueType.NAME)
                .values(null)
                .build();

        // Then
        assertNotNull(condition);
        assertNull(condition.getValues());
    }

    @ParameterizedTest
    @MethodSource("provideOperatorTestData")
    void testConditionWithDifferentOperators(Operator operator, String description) {
        // Given
        List<String> values = Arrays.asList("TEST_VALUE");

        // When
        Condition condition = Condition.builder()
                .targetType(TargetType.BOOKERS_LOCATION)
                .operator(operator)
                .valueType(ValueType.COUNTRY_CODE)
                .values(values)
                .build();

        // Then
        assertEquals(operator, condition.getOperator());
        assertNotNull(condition.getTargetType());
        assertNotNull(condition.getValues());
    }

    private static Stream<Arguments> provideOperatorTestData() {
        return Stream.of(
                Arguments.of(Operator.EQ, "Equals operator"),
                Arguments.of(Operator.NOT_EQ, "Not equals operator"),
                Arguments.of(Operator.IN, "In operator"),
                Arguments.of(Operator.NOT_IN, "Not in operator"),
                Arguments.of(Operator.CONTAINS, "Contains operator"),
                Arguments.of(Operator.STARTS_WITH, "Starts with operator")
        );
    }
}
