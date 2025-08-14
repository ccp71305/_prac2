package com.inttra.mercury.networkservices.optionalvalidation.model;

import com.inttra.mercury.util.JsonSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Condition Model Tests")
class ConditionTest {

    @Test
    @DisplayName("Should create Condition with builder pattern")
    void shouldCreateConditionWithBuilder() {
        // Given
        TargetType targetType = TargetType.PLACE_OF_RECEIPT;
        Operator operator = Operator.IN;
        ValueType valueType = ValueType.UNLOC;
        List<String> values = Arrays.asList("USNYC", "USLAX", "USHOU");

        // When
        Condition condition = Condition.builder()
                .targetType(targetType)
                .operator(operator)
                .valueType(valueType)
                .values(values)
                .build();

        // Then
        assertEquals(targetType, condition.getTargetType());
        assertEquals(operator, condition.getOperator());
        assertEquals(valueType, condition.getValueType());
        assertEquals(values, condition.getValues());
    }

    @Test
    @DisplayName("Should create Condition with no-args constructor")
    void shouldCreateConditionWithNoArgsConstructor() {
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
    @DisplayName("Should create Condition with all-args constructor")
    void shouldCreateConditionWithAllArgsConstructor() {
        // Given
        TargetType targetType = TargetType.BOOKER;
        Operator operator = Operator.EQ;
        ValueType valueType = ValueType.INTTRA_COMPANY_ID;
        List<String> values = Arrays.asList("12345");

        // When
        Condition condition = new Condition(targetType, operator, valueType, values);

        // Then
        assertEquals(targetType, condition.getTargetType());
        assertEquals(operator, condition.getOperator());
        assertEquals(valueType, condition.getValueType());
        assertEquals(values, condition.getValues());
    }

    @ParameterizedTest
    @MethodSource("provideConditionData")
    @DisplayName("Should handle various condition data combinations")
    void shouldHandleVariousConditionDataCombinations(TargetType targetType, Operator operator,
                                                     ValueType valueType, List<String> values) {
        // When
        Condition condition = Condition.builder()
                .targetType(targetType)
                .operator(operator)
                .valueType(valueType)
                .values(values)
                .build();

        // Then
        assertEquals(targetType, condition.getTargetType());
        assertEquals(operator, condition.getOperator());
        assertEquals(valueType, condition.getValueType());
        assertEquals(values, condition.getValues());
    }

    @ParameterizedTest
    @EnumSource(TargetType.class)
    @DisplayName("Should handle all TargetType enum values")
    void shouldHandleAllTargetTypeEnumValues(TargetType targetType) {
        // When
        Condition condition = Condition.builder()
                .targetType(targetType)
                .operator(Operator.EQ)
                .valueType(ValueType.UNLOC)
                .values(Arrays.asList("TEST"))
                .build();

        // Then
        assertEquals(targetType, condition.getTargetType());
        assertNotNull(targetType.toString());
    }

    @ParameterizedTest
    @EnumSource(Operator.class)
    @DisplayName("Should handle all Operator enum values")
    void shouldHandleAllOperatorEnumValues(Operator operator) {
        // When
        Condition condition = Condition.builder()
                .targetType(TargetType.BOOKER)
                .operator(operator)
                .valueType(ValueType.INTTRA_COMPANY_ID)
                .values(Arrays.asList("TEST"))
                .build();

        // Then
        assertEquals(operator, condition.getOperator());
        assertNotNull(operator.toString());
    }

    @ParameterizedTest
    @EnumSource(ValueType.class)
    @DisplayName("Should handle all ValueType enum values")
    void shouldHandleAllValueTypeEnumValues(ValueType valueType) {
        // When
        Condition condition = Condition.builder()
                .targetType(TargetType.PLACE_OF_RECEIPT)
                .operator(Operator.IN)
                .valueType(valueType)
                .values(Arrays.asList("TEST"))
                .build();

        // Then
        assertEquals(valueType, condition.getValueType());
        assertNotNull(valueType.toString());
    }

    @ParameterizedTest
    @NullSource
    @DisplayName("Should handle null values list")
    void shouldHandleNullValuesList(List<String> values) {
        // When
        Condition condition = Condition.builder()
                .targetType(TargetType.BOOKER)
                .operator(Operator.EQ)
                .valueType(ValueType.INTTRA_COMPANY_ID)
                .values(values)
                .build();

        // Then
        assertNull(condition.getValues());
    }

    @Test
    @DisplayName("Should handle empty values list")
    void shouldHandleEmptyValuesList() {
        // When
        Condition condition = Condition.builder()
                .targetType(TargetType.CHANNEL)
                .operator(Operator.NOT_IN)
                .valueType(ValueType.CHANNEL)
                .values(Collections.emptyList())
                .build();

        // Then
        assertNotNull(condition.getValues());
        assertTrue(condition.getValues().isEmpty());
    }

    @Test
    @DisplayName("Should handle large values list")
    void shouldHandleLargeValuesList() {
        // Given
        List<String> largeValuesList = Arrays.asList(
            "VALUE1", "VALUE2", "VALUE3", "VALUE4", "VALUE5",
            "VALUE6", "VALUE7", "VALUE8", "VALUE9", "VALUE10"
        );

        // When
        Condition condition = Condition.builder()
                .targetType(TargetType.CONTAINER_TYPE)
                .operator(Operator.IN)
                .valueType(ValueType.CONTAINER_TYPE)
                .values(largeValuesList)
                .build();

        // Then
        assertEquals(10, condition.getValues().size());
        assertEquals(largeValuesList, condition.getValues());
    }

    @Test
    @DisplayName("Should support equals and hashCode")
    void shouldSupportEqualsAndHashCode() {
        // Given
        Condition condition1 = Condition.builder()
                .targetType(TargetType.PLACE_OF_DELIVERY)
                .operator(Operator.CONTAINS)
                .valueType(ValueType.UNLOC)
                .values(Arrays.asList("USNYC", "USLAX"))
                .build();

        Condition condition2 = Condition.builder()
                .targetType(TargetType.PLACE_OF_DELIVERY)
                .operator(Operator.CONTAINS)
                .valueType(ValueType.UNLOC)
                .values(Arrays.asList("USNYC", "USLAX"))
                .build();

        Condition condition3 = Condition.builder()
                .targetType(TargetType.PORT_OF_LOAD)
                .operator(Operator.EQ)
                .valueType(ValueType.COUNTRY_CODE)
                .values(Arrays.asList("US"))
                .build();

        // Then
        assertEquals(condition1, condition2);
        assertEquals(condition1.hashCode(), condition2.hashCode());
        assertNotEquals(condition1, condition3);
        assertNotEquals(condition1.hashCode(), condition3.hashCode());
    }

    @Test
    @DisplayName("Should serialize and deserialize to JSON correctly using JsonSupport")
    void shouldSerializeAndDeserializeToJsonCorrectlyUsingJsonSupport() throws Exception {
        // Given
        Condition originalCondition = Condition.builder()
                .targetType(TargetType.OOG_HEIGHT)
                .operator(Operator.GREATER_THAN)
                .valueType(ValueType.FEET)
                .values(Arrays.asList("8.5", "9.0"))
                .build();

        // When
        String json = JsonSupport.toJson(originalCondition);
        Condition deserializedCondition = JsonSupport.fromJson(json, Condition.class);

        // Then
        assertEquals(originalCondition.getTargetType(), deserializedCondition.getTargetType());
        assertEquals(originalCondition.getOperator(), deserializedCondition.getOperator());
        assertEquals(originalCondition.getValueType(), deserializedCondition.getValueType());
        assertEquals(originalCondition.getValues(), deserializedCondition.getValues());
    }

    @Test
    @DisplayName("Should ignore unknown properties during deserialization using JsonSupport")
    void shouldIgnoreUnknownPropertiesDuringDeserializationUsingJsonSupport() throws Exception {
        // Given
        String jsonWithUnknownProperty = """
            {
                "targetType": "BOOKING_STATE",
                "operator": "NOT_EQ",
                "valueType": "BOOKING_STATE",
                "values": ["CONFIRMED", "PENDING"],
                "unknownProperty": "should be ignored",
                "anotherUnknownField": 12345
            }
            """;

        // When
        Condition condition = JsonSupport.fromJson(jsonWithUnknownProperty, Condition.class);

        // Then
        assertNotNull(condition);
        assertEquals(TargetType.BOOKING_STATE, condition.getTargetType());
        assertEquals(Operator.NOT_EQ, condition.getOperator());
        assertEquals(ValueType.BOOKING_STATE, condition.getValueType());
        assertEquals(Arrays.asList("CONFIRMED", "PENDING"), condition.getValues());
    }

    @Test
    @DisplayName("Should handle null values in JSON deserialization using JsonSupport")
    void shouldHandleNullValuesInJsonDeserializationUsingJsonSupport() throws Exception {
        // Given
        String jsonWithNulls = """
            {
                "targetType": null,
                "operator": null,
                "valueType": null,
                "values": null
            }
            """;

        // When
        Condition condition = JsonSupport.fromJson(jsonWithNulls, Condition.class);

        // Then
        assertNotNull(condition);
        assertNull(condition.getTargetType());
        assertNull(condition.getOperator());
        assertNull(condition.getValueType());
        assertNull(condition.getValues());
    }

    @Test
    @DisplayName("Should handle complex validation scenarios")
    void shouldHandleComplexValidationScenarios() {
        // Given - Complex condition for OOG dimensions
        Condition oogCondition = Condition.builder()
                .targetType(TargetType.OOG_LENGTH)
                .operator(Operator.LESS_THAN_OR_EQUAL)
                .valueType(ValueType.METER)
                .values(Arrays.asList("12.0"))
                .build();

        // Then
        assertEquals(TargetType.OOG_LENGTH, oogCondition.getTargetType());
        assertEquals(Operator.LESS_THAN_OR_EQUAL, oogCondition.getOperator());
        assertEquals(ValueType.METER, oogCondition.getValueType());
        assertEquals(1, oogCondition.getValues().size());
        assertEquals("12.0", oogCondition.getValues().get(0));

        // Given - Complex condition for party roles
        Condition partyRoleCondition = Condition.builder()
                .targetType(TargetType.PARTY_ROLE)
                .operator(Operator.IN)
                .valueType(ValueType.PARTY_ROLE)
                .values(Arrays.asList("SHIPPER", "CONSIGNEE", "NOTIFY_PARTY"))
                .build();

        // Then
        assertEquals(TargetType.PARTY_ROLE, partyRoleCondition.getTargetType());
        assertEquals(Operator.IN, partyRoleCondition.getOperator());
        assertEquals(ValueType.PARTY_ROLE, partyRoleCondition.getValueType());
        assertEquals(3, partyRoleCondition.getValues().size());
    }

    private static Stream<Arguments> provideConditionData() {
        return Stream.of(
            Arguments.of(TargetType.PLACE_OF_RECEIPT, Operator.IN, ValueType.UNLOC, Arrays.asList("USNYC", "USLAX")),
            Arguments.of(TargetType.BOOKER, Operator.EQ, ValueType.INTTRA_COMPANY_ID, Arrays.asList("12345")),
            Arguments.of(TargetType.CONTAINER_TYPE, Operator.NOT_IN, ValueType.CONTAINER_TYPE, Arrays.asList("20GP", "40HC")),
            Arguments.of(TargetType.OOG_HEIGHT, Operator.GREATER_THAN, ValueType.FEET, Arrays.asList("8.5")),
            Arguments.of(null, null, null, null),
            Arguments.of(TargetType.CHANNEL, Operator.CONTAINS, ValueType.CHANNEL, Collections.emptyList()),
            Arguments.of(TargetType.PARTY_ROLE, Operator.STARTS_WITH, ValueType.PARTY_ROLE, Arrays.asList("SHIP"))
        );
    }
}
