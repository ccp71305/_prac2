package com.inttra.mercury.networkservices.optionalvalidation.model;

import com.inttra.mercury.util.JsonSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("OptionalValidation Model Tests")
class OptionalValidationTest {

    @Test
    @DisplayName("Should create OptionalValidation with builder pattern")
    void shouldCreateOptionalValidationWithBuilder() {
        // Given
        String hashKey = "test-hash-key";
        Integer inttraCompanyId = 12345;
        ModuleType moduleType = ModuleType.Booking;
        String ruleName = "Test Validation Rule";
        Integer version = 1;
        List<Condition> conditions = Arrays.asList(
            Condition.builder().targetType(TargetType.BOOKER).operator(Operator.EQ).valueType(ValueType.INTTRA_COMPANY_ID).values(Arrays.asList("12345")).build()
        );
        ConditionOperator conditionOperator = ConditionOperator.AND;
        RuleParameters ruleParameters = RuleParameters.builder().chargeTypes(Arrays.asList(ChargeType.OceanFreight)).build();
        Boolean activeFlag = true;
        String validationType = "error";

        // When
        OptionalValidation validation = OptionalValidation.builder()
                .hashKey(hashKey)
                .inttraCompanyId(inttraCompanyId)
                .moduleType(moduleType)
                .ruleName(ruleName)
                .version(version)
                .conditions(conditions)
                .conditionOperator(conditionOperator)
                .ruleParameters(ruleParameters)
                .activeFlag(activeFlag)
                .validationType(validationType)
                .build();

        // Then
        assertEquals(hashKey, validation.getHashKey());
        assertEquals(inttraCompanyId, validation.getInttraCompanyId());
        assertEquals(moduleType, validation.getModuleType());
        assertEquals(ruleName, validation.getRuleName());
        assertEquals(version, validation.getVersion());
        assertEquals(conditions, validation.getConditions());
        assertEquals(conditionOperator, validation.getConditionOperator());
        assertEquals(ruleParameters, validation.getRuleParameters());
        assertEquals(activeFlag, validation.getActiveFlag());
        assertEquals(validationType, validation.getValidationType());
    }

    @Test
    @DisplayName("Should create OptionalValidation with no-args constructor")
    void shouldCreateOptionalValidationWithNoArgsConstructor() {
        // When
        OptionalValidation validation = new OptionalValidation();

        // Then
        assertNotNull(validation);
        assertNull(validation.getHashKey());
        assertNull(validation.getInttraCompanyId());
        assertNull(validation.getModuleType());
        assertNull(validation.getRuleName());
        assertNull(validation.getVersion());
        assertNotNull(validation.getConditions()); // initialized as new ArrayList
        assertTrue(validation.getConditions().isEmpty());
        assertNull(validation.getConditionOperator());
        assertNull(validation.getRuleParameters());
        assertNull(validation.getActiveFlag());
        assertNull(validation.getValidationType());
    }

    @Test
    @DisplayName("Should create OptionalValidation with all-args constructor")
    void shouldCreateOptionalValidationWithAllArgsConstructor() {
        // Given
        String hashKey = "all-args-hash";
        Integer inttraCompanyId = 67890;
        ModuleType moduleType = ModuleType.BillOfLading;
        String ruleName = "All Args Rule";
        Integer version = 2;
        List<Condition> conditions = new ArrayList<>();
        ConditionOperator conditionOperator = ConditionOperator.OR;
        RuleParameters ruleParameters = RuleParameters.builder().build();
        Boolean activeFlag = false;
        String validationType = "warning";

        // When
        OptionalValidation validation = new OptionalValidation(
                hashKey, inttraCompanyId, moduleType, ruleName, version,
                conditions, conditionOperator, ruleParameters, activeFlag, validationType);

        // Then
        assertEquals(hashKey, validation.getHashKey());
        assertEquals(inttraCompanyId, validation.getInttraCompanyId());
        assertEquals(moduleType, validation.getModuleType());
        assertEquals(ruleName, validation.getRuleName());
        assertEquals(version, validation.getVersion());
        assertEquals(conditions, validation.getConditions());
        assertEquals(conditionOperator, validation.getConditionOperator());
        assertEquals(ruleParameters, validation.getRuleParameters());
        assertEquals(activeFlag, validation.getActiveFlag());
        assertEquals(validationType, validation.getValidationType());
    }

    @ParameterizedTest
    @MethodSource("provideOptionalValidationData")
    @DisplayName("Should handle various optional validation data combinations")
    void shouldHandleVariousOptionalValidationDataCombinations(String hashKey, Integer companyId, ModuleType moduleType,
                                                              String ruleName, Boolean activeFlag, String validationType) {
        // When
        OptionalValidation validation = OptionalValidation.builder()
                .hashKey(hashKey)
                .inttraCompanyId(companyId)
                .moduleType(moduleType)
                .ruleName(ruleName)
                .activeFlag(activeFlag)
                .validationType(validationType)
                .build();

        // Then
        assertEquals(hashKey, validation.getHashKey());
        assertEquals(companyId, validation.getInttraCompanyId());
        assertEquals(moduleType, validation.getModuleType());
        assertEquals(ruleName, validation.getRuleName());
        assertEquals(activeFlag, validation.getActiveFlag());
        assertEquals(validationType, validation.getValidationType());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "\t", "\n"})
    @DisplayName("Should handle null and empty string values")
    void shouldHandleNullAndEmptyStringValues(String value) {
        // When
        OptionalValidation validation = OptionalValidation.builder()
                .hashKey(value)
                .ruleName(value)
                .validationType(value)
                .build();

        // Then
        assertEquals(value, validation.getHashKey());
        assertEquals(value, validation.getRuleName());
        assertEquals(value, validation.getValidationType());
    }

    @Test
    @DisplayName("Should handle complex conditions list")
    void shouldHandleComplexConditionsList() {
        // Given
        List<Condition> complexConditions = Arrays.asList(
            Condition.builder()
                .targetType(TargetType.PLACE_OF_RECEIPT)
                .operator(Operator.IN)
                .valueType(ValueType.UNLOC)
                .values(Arrays.asList("USNYC", "USLAX", "USHOU"))
                .build(),
            Condition.builder()
                .targetType(TargetType.BOOKER)
                .operator(Operator.NOT_EQ)
                .valueType(ValueType.INTTRA_COMPANY_ID)
                .values(Arrays.asList("99999"))
                .build(),
            Condition.builder()
                .targetType(TargetType.CONTAINER_TYPE)
                .operator(Operator.CONTAINS)
                .valueType(ValueType.CONTAINER_TYPE)
                .values(Arrays.asList("20GP", "40HC"))
                .build()
        );

        // When
        OptionalValidation validation = OptionalValidation.builder()
                .conditions(complexConditions)
                .conditionOperator(ConditionOperator.AND)
                .build();

        // Then
        assertEquals(3, validation.getConditions().size());
        assertEquals(ConditionOperator.AND, validation.getConditionOperator());
        assertEquals(TargetType.PLACE_OF_RECEIPT, validation.getConditions().get(0).getTargetType());
        assertEquals(Operator.IN, validation.getConditions().get(0).getOperator());
        assertEquals(3, validation.getConditions().get(0).getValues().size());
    }

    @Test
    @DisplayName("Should support equals and hashCode")
    void shouldSupportEqualsAndHashCode() {
        // Given
        OptionalValidation validation1 = OptionalValidation.builder()
                .hashKey("test-hash")
                .inttraCompanyId(123)
                .moduleType(ModuleType.Booking)
                .ruleName("Test Rule")
                .activeFlag(true)
                .build();

        OptionalValidation validation2 = OptionalValidation.builder()
                .hashKey("test-hash")
                .inttraCompanyId(123)
                .moduleType(ModuleType.Booking)
                .ruleName("Test Rule")
                .activeFlag(true)
                .build();

        OptionalValidation validation3 = OptionalValidation.builder()
                .hashKey("different-hash")
                .moduleType(ModuleType.ShippingInstruction)
                .build();

        // Then
        assertEquals(validation1, validation2);
        assertEquals(validation1.hashCode(), validation2.hashCode());
        assertNotEquals(validation1, validation3);
        assertNotEquals(validation1.hashCode(), validation3.hashCode());
    }

    @Test
    @DisplayName("Should serialize and deserialize to JSON correctly using JsonSupport")
    void shouldSerializeAndDeserializeToJsonCorrectlyUsingJsonSupport() throws Exception {
        // Given
        List<Condition> conditions = Arrays.asList(
            Condition.builder()
                .targetType(TargetType.PORT_OF_LOAD)
                .operator(Operator.EQ)
                .valueType(ValueType.UNLOC)
                .values(Arrays.asList("USNYC"))
                .build()
        );

        OptionalValidation originalValidation = OptionalValidation.builder()
                .hashKey("json-test-hash")
                .inttraCompanyId(54321)
                .moduleType(ModuleType.eInvoice)
                .ruleName("JSON Test Rule")
                .version(3)
                .conditions(conditions)
                .conditionOperator(ConditionOperator.OR)
                .ruleParameters(RuleParameters.builder().chargeTypes(Arrays.asList(ChargeType.Additional)).build())
                .activeFlag(true)
                .validationType("error")
                .build();

        // When
        String json = JsonSupport.toJson(originalValidation);
        OptionalValidation deserializedValidation = JsonSupport.fromJson(json, OptionalValidation.class);

        // Then
        assertEquals(originalValidation.getHashKey(), deserializedValidation.getHashKey());
        assertEquals(originalValidation.getInttraCompanyId(), deserializedValidation.getInttraCompanyId());
        assertEquals(originalValidation.getModuleType(), deserializedValidation.getModuleType());
        assertEquals(originalValidation.getRuleName(), deserializedValidation.getRuleName());
        assertEquals(originalValidation.getVersion(), deserializedValidation.getVersion());
        assertEquals(originalValidation.getConditionOperator(), deserializedValidation.getConditionOperator());
        assertEquals(originalValidation.getActiveFlag(), deserializedValidation.getActiveFlag());
        assertEquals(originalValidation.getValidationType(), deserializedValidation.getValidationType());

        // Verify conditions
        assertEquals(1, deserializedValidation.getConditions().size());
        Condition deserializedCondition = deserializedValidation.getConditions().get(0);
        assertEquals(TargetType.PORT_OF_LOAD, deserializedCondition.getTargetType());
        assertEquals(Operator.EQ, deserializedCondition.getOperator());
        assertEquals(ValueType.UNLOC, deserializedCondition.getValueType());
        assertEquals(Arrays.asList("USNYC"), deserializedCondition.getValues());
    }

    @Test
    @DisplayName("Should ignore unknown properties during deserialization using JsonSupport")
    void shouldIgnoreUnknownPropertiesDuringDeserializationUsingJsonSupport() throws Exception {
        // Given
        String jsonWithUnknownProperty = """
            {
                "hashKey": "unknown-props-test",
                "inttraCompanyId": 99999,
                "moduleType": "Network",
                "ruleName": "Unknown Props Rule",
                "version": 5,
                "conditions": [],
                "conditionOperator": "AND",
                "activeFlag": false,
                "validationType": "warning",
                "unknownProperty": "should be ignored",
                "anotherUnknownField": 12345
            }
            """;

        // When
        OptionalValidation validation = JsonSupport.fromJson(jsonWithUnknownProperty, OptionalValidation.class);

        // Then
        assertNotNull(validation);
        assertEquals("unknown-props-test", validation.getHashKey());
        assertEquals(Integer.valueOf(99999), validation.getInttraCompanyId());
        assertEquals(ModuleType.Network, validation.getModuleType());
        assertEquals("Unknown Props Rule", validation.getRuleName());
        assertEquals(Integer.valueOf(5), validation.getVersion());
        assertEquals(ConditionOperator.AND, validation.getConditionOperator());
        assertFalse(validation.getActiveFlag());
        assertEquals("warning", validation.getValidationType());
    }

    @Test
    @DisplayName("Should handle null values in JSON deserialization using JsonSupport")
    void shouldHandleNullValuesInJsonDeserializationUsingJsonSupport() throws Exception {
        // Given
        String jsonWithNulls = """
            {
                "hashKey": null,
                "inttraCompanyId": null,
                "moduleType": null,
                "ruleName": null,
                "version": null,
                "conditions": [],
                "conditionOperator": null,
                "ruleParameters": null,
                "activeFlag": null,
                "validationType": null
            }
            """;

        // When
        OptionalValidation validation = JsonSupport.fromJson(jsonWithNulls, OptionalValidation.class);

        // Then
        assertNotNull(validation);
        assertNull(validation.getHashKey());
        assertNull(validation.getInttraCompanyId());
        assertNull(validation.getModuleType());
        assertNull(validation.getRuleName());
        assertNull(validation.getVersion());
        assertNotNull(validation.getConditions()); // should be empty list
        assertTrue(validation.getConditions().isEmpty());
        assertNull(validation.getConditionOperator());
        assertNull(validation.getRuleParameters());
        assertNull(validation.getActiveFlag());
        assertNull(validation.getValidationType());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("Should handle boolean active flag correctly")
    void shouldHandleBooleanActiveFlagCorrectly(Boolean activeFlag) {
        // When
        OptionalValidation validation = OptionalValidation.builder()
                .activeFlag(activeFlag)
                .build();

        // Then
        assertEquals(activeFlag, validation.getActiveFlag());
    }

    private static Stream<Arguments> provideOptionalValidationData() {
        return Stream.of(
            Arguments.of("hash1", 100, ModuleType.Booking, "Rule 1", true, "error"),
            Arguments.of("hash2", 200, ModuleType.BillOfLading, "Rule 2", false, "warning"),
            Arguments.of("hash3", 300, ModuleType.ShippingInstruction, "Rule 3", true, "error"),
            Arguments.of(null, null, null, null, null, null),
            Arguments.of("", 0, ModuleType.Network, "", false, ""),
            Arguments.of("hash5", 500, ModuleType.WebBL, "Rule 5", true, null)
        );
    }
}
