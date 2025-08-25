package com.inttra.mercury.networkservices.integrationprofileformat.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("IntegrationProfileFormatAttribute Model Tests")
class IntegrationProfileFormatAttributeTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Should create IntegrationProfileFormatAttribute with builder pattern")
    void shouldCreateIntegrationProfileFormatAttributeWithBuilder() {
        // Given
        Integer integrationProfileFormatAttributeId = 1;
        String code = "receiverEDIId";
        String value = "RECEIVER_EDI_123";
        String createdBy = "test_user";
        String createdDateUtc = "2023-01-01 12:00:00";
        String lastModifiedBy = "modifier_user";
        String lastModifiedByDateUtc = "2023-01-02 15:30:00";

        // When
        IntegrationProfileFormatAttribute attribute = IntegrationProfileFormatAttribute.builder()
                .integrationProfileFormatAttributeId(integrationProfileFormatAttributeId)
                .code(code)
                .value(value)
                .createdBy(createdBy)
                .createdDateUtc(createdDateUtc)
                .lastModifiedBy(lastModifiedBy)
                .lastModifiedByDateUtc(lastModifiedByDateUtc)
                .build();

        // Then
        assertEquals(integrationProfileFormatAttributeId, attribute.getIntegrationProfileFormatAttributeId());
        assertEquals(code, attribute.getCode());
        assertEquals(value, attribute.getValue());
        assertEquals(createdBy, attribute.getCreatedBy());
        assertEquals(createdDateUtc, attribute.getCreatedDateUtc());
        assertEquals(lastModifiedBy, attribute.getLastModifiedBy());
        assertEquals(lastModifiedByDateUtc, attribute.getLastModifiedByDateUtc());
    }

    @Test
    @DisplayName("Should create IntegrationProfileFormatAttribute with no-args constructor")
    void shouldCreateIntegrationProfileFormatAttributeWithNoArgsConstructor() {
        // When
        IntegrationProfileFormatAttribute attribute = new IntegrationProfileFormatAttribute();

        // Then
        assertNotNull(attribute);
        assertNull(attribute.getIntegrationProfileFormatAttributeId());
        assertNull(attribute.getCode());
        assertNull(attribute.getValue());
        assertNull(attribute.getCreatedBy());
        assertNull(attribute.getCreatedDateUtc());
        assertNull(attribute.getLastModifiedBy());
        assertNull(attribute.getLastModifiedByDateUtc());
    }

    @Test
    @DisplayName("Should create IntegrationProfileFormatAttribute with all-args constructor")
    void shouldCreateIntegrationProfileFormatAttributeWithAllArgsConstructor() {
        // Given
        Integer integrationProfileFormatAttributeId = 2;
        String code = "transactionsPerFile";
        String value = "5";
        String createdBy = "system";
        String createdDateUtc = "2023-02-01 10:00:00";
        String lastModifiedBy = "admin";
        String lastModifiedByDateUtc = "2023-02-02 11:30:00";

        // When
        IntegrationProfileFormatAttribute attribute = new IntegrationProfileFormatAttribute(
                integrationProfileFormatAttributeId, code, value, createdBy,
                createdDateUtc, lastModifiedBy, lastModifiedByDateUtc);

        // Then
        assertEquals(integrationProfileFormatAttributeId, attribute.getIntegrationProfileFormatAttributeId());
        assertEquals(code, attribute.getCode());
        assertEquals(value, attribute.getValue());
        assertEquals(createdBy, attribute.getCreatedBy());
        assertEquals(createdDateUtc, attribute.getCreatedDateUtc());
        assertEquals(lastModifiedBy, attribute.getLastModifiedBy());
        assertEquals(lastModifiedByDateUtc, attribute.getLastModifiedByDateUtc());
    }

    @ParameterizedTest
    @MethodSource("provideAttributeData")
    @DisplayName("Should handle various attribute data combinations")
    void shouldHandleVariousAttributeDataCombinations(Integer id, String code, String value,
                                                     String createdBy, String createdDate) {
        // When
        IntegrationProfileFormatAttribute attribute = IntegrationProfileFormatAttribute.builder()
                .integrationProfileFormatAttributeId(id)
                .code(code)
                .value(value)
                .createdBy(createdBy)
                .createdDateUtc(createdDate)
                .build();

        // Then
        assertEquals(id, attribute.getIntegrationProfileFormatAttributeId());
        assertEquals(code, attribute.getCode());
        assertEquals(value, attribute.getValue());
        assertEquals(createdBy, attribute.getCreatedBy());
        assertEquals(createdDate, attribute.getCreatedDateUtc());
    }

    @ParameterizedTest
    @EnumSource(IntegrationProfileFormatAttribute.ATTRIBUTES.class)
    @DisplayName("Should handle all predefined attribute enum values")
    void shouldHandleAllPredefinedAttributeEnumValues(IntegrationProfileFormatAttribute.ATTRIBUTES attributeType) {
        // When
        IntegrationProfileFormatAttribute attribute = IntegrationProfileFormatAttribute.builder()
                .integrationProfileFormatAttributeId(1)
                .code(attributeType.name())
                .value("TEST_VALUE")
                .build();

        // Then
        assertEquals(attributeType.name(), attribute.getCode());
        assertEquals("TEST_VALUE", attribute.getValue());
        assertNotNull(attributeType.toString());
    }

    @Test
    @DisplayName("Should verify all expected enum values are present")
    void shouldVerifyAllExpectedEnumValuesArePresent() {
        // Given
        IntegrationProfileFormatAttribute.ATTRIBUTES[] values = IntegrationProfileFormatAttribute.ATTRIBUTES.values();

        // Then
        assertEquals(3, values.length);
        assertTrue(containsEnum(values, IntegrationProfileFormatAttribute.ATTRIBUTES.receiverEDIId));
        assertTrue(containsEnum(values, IntegrationProfileFormatAttribute.ATTRIBUTES.transactionsPerFile));
        assertTrue(containsEnum(values, IntegrationProfileFormatAttribute.ATTRIBUTES.timeLimitInMinutes));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "\t", "\n"})
    @DisplayName("Should handle null and empty string values")
    void shouldHandleNullAndEmptyStringValues(String value) {
        // When
        IntegrationProfileFormatAttribute attribute = IntegrationProfileFormatAttribute.builder()
                .code(value)
                .value(value)
                .createdBy(value)
                .createdDateUtc(value)
                .lastModifiedBy(value)
                .lastModifiedByDateUtc(value)
                .build();

        // Then
        assertEquals(value, attribute.getCode());
        assertEquals(value, attribute.getValue());
        assertEquals(value, attribute.getCreatedBy());
        assertEquals(value, attribute.getCreatedDateUtc());
        assertEquals(value, attribute.getLastModifiedBy());
        assertEquals(value, attribute.getLastModifiedByDateUtc());
    }

    @Test
    @DisplayName("Should support equals and hashCode")
    void shouldSupportEqualsAndHashCode() {
        // Given
        IntegrationProfileFormatAttribute attribute1 = IntegrationProfileFormatAttribute.builder()
                .integrationProfileFormatAttributeId(1)
                .code("testCode")
                .value("testValue")
                .createdBy("testUser")
                .createdDateUtc("2023-01-01 12:00:00")
                .build();

        IntegrationProfileFormatAttribute attribute2 = IntegrationProfileFormatAttribute.builder()
                .integrationProfileFormatAttributeId(1)
                .code("testCode")
                .value("testValue")
                .createdBy("testUser")
                .createdDateUtc("2023-01-01 12:00:00")
                .build();

        IntegrationProfileFormatAttribute attribute3 = IntegrationProfileFormatAttribute.builder()
                .integrationProfileFormatAttributeId(2)
                .code("differentCode")
                .value("differentValue")
                .build();

        // Then
        assertEquals(attribute1, attribute2);
        assertEquals(attribute1.hashCode(), attribute2.hashCode());
        assertNotEquals(attribute1, attribute3);
        assertNotEquals(attribute1.hashCode(), attribute3.hashCode());
    }

    @Test
    @DisplayName("Should serialize and deserialize to JSON correctly")
    void shouldSerializeAndDeserializeToJsonCorrectly() throws Exception {
        // Given
        IntegrationProfileFormatAttribute originalAttribute = IntegrationProfileFormatAttribute.builder()
                .integrationProfileFormatAttributeId(123)
                .code("jsonTestCode")
                .value("jsonTestValue")
                .createdBy("jsonUser")
                .createdDateUtc("2023-03-01 14:00:00")
                .lastModifiedBy("jsonModifier")
                .lastModifiedByDateUtc("2023-03-02 15:00:00")
                .build();

        // When
        String json = objectMapper.writeValueAsString(originalAttribute);
        IntegrationProfileFormatAttribute deserializedAttribute = objectMapper.readValue(json, IntegrationProfileFormatAttribute.class);

        // Then
        assertEquals(originalAttribute, deserializedAttribute);
        assertEquals(originalAttribute.getIntegrationProfileFormatAttributeId(), deserializedAttribute.getIntegrationProfileFormatAttributeId());
        assertEquals(originalAttribute.getCode(), deserializedAttribute.getCode());
        assertEquals(originalAttribute.getValue(), deserializedAttribute.getValue());
        assertEquals(originalAttribute.getCreatedBy(), deserializedAttribute.getCreatedBy());
        assertEquals(originalAttribute.getCreatedDateUtc(), deserializedAttribute.getCreatedDateUtc());
        assertEquals(originalAttribute.getLastModifiedBy(), deserializedAttribute.getLastModifiedBy());
        assertEquals(originalAttribute.getLastModifiedByDateUtc(), deserializedAttribute.getLastModifiedByDateUtc());
    }

    @Test
    @DisplayName("Should ignore unknown properties during deserialization")
    void shouldIgnoreUnknownPropertiesDuringDeserialization() throws Exception {
        // Given
        String jsonWithUnknownProperty = """
            {
                "integrationProfileFormatAttributeId": 999,
                "code": "unknownTestCode",
                "value": "unknownTestValue",
                "createdBy": "unknownUser",
                "createdDateUtc": "2023-04-01 16:00:00",
                "lastModifiedBy": "unknownModifier",
                "lastModifiedByDateUtc": "2023-04-02 17:00:00",
                "unknownProperty": "should be ignored",
                "anotherUnknownField": 12345
            }
            """;

        // When
        IntegrationProfileFormatAttribute attribute = objectMapper.readValue(jsonWithUnknownProperty, IntegrationProfileFormatAttribute.class);

        // Then
        assertNotNull(attribute);
        assertEquals(Integer.valueOf(999), attribute.getIntegrationProfileFormatAttributeId());
        assertEquals("unknownTestCode", attribute.getCode());
        assertEquals("unknownTestValue", attribute.getValue());
        assertEquals("unknownUser", attribute.getCreatedBy());
        assertEquals("2023-04-01 16:00:00", attribute.getCreatedDateUtc());
        assertEquals("unknownModifier", attribute.getLastModifiedBy());
        assertEquals("2023-04-02 17:00:00", attribute.getLastModifiedByDateUtc());
    }

    @Test
    @DisplayName("Should handle null values in JSON deserialization")
    void shouldHandleNullValuesInJsonDeserialization() throws Exception {
        // Given
        String jsonWithNulls = """
            {
                "integrationProfileFormatAttributeId": null,
                "code": null,
                "value": null,
                "createdBy": null,
                "createdDateUtc": null,
                "lastModifiedBy": null,
                "lastModifiedByDateUtc": null
            }
            """;

        // When
        IntegrationProfileFormatAttribute attribute = objectMapper.readValue(jsonWithNulls, IntegrationProfileFormatAttribute.class);

        // Then
        assertNotNull(attribute);
        assertNull(attribute.getIntegrationProfileFormatAttributeId());
        assertNull(attribute.getCode());
        assertNull(attribute.getValue());
        assertNull(attribute.getCreatedBy());
        assertNull(attribute.getCreatedDateUtc());
        assertNull(attribute.getLastModifiedBy());
        assertNull(attribute.getLastModifiedByDateUtc());
    }

    @Test
    @DisplayName("Should create attributes using enum values")
    void shouldCreateAttributesUsingEnumValues() {
        // Given/When - Create attributes using each enum value
        IntegrationProfileFormatAttribute receiverAttribute = IntegrationProfileFormatAttribute.builder()
                .integrationProfileFormatAttributeId(1)
                .code(IntegrationProfileFormatAttribute.ATTRIBUTES.receiverEDIId.name())
                .value("RECEIVER_123")
                .build();

        IntegrationProfileFormatAttribute transactionsAttribute = IntegrationProfileFormatAttribute.builder()
                .integrationProfileFormatAttributeId(2)
                .code(IntegrationProfileFormatAttribute.ATTRIBUTES.transactionsPerFile.name())
                .value("10")
                .build();

        IntegrationProfileFormatAttribute timeAttribute = IntegrationProfileFormatAttribute.builder()
                .integrationProfileFormatAttributeId(3)
                .code(IntegrationProfileFormatAttribute.ATTRIBUTES.timeLimitInMinutes.name())
                .value("30")
                .build();

        // Then
        assertEquals("receiverEDIId", receiverAttribute.getCode());
        assertEquals("RECEIVER_123", receiverAttribute.getValue());

        assertEquals("transactionsPerFile", transactionsAttribute.getCode());
        assertEquals("10", transactionsAttribute.getValue());

        assertEquals("timeLimitInMinutes", timeAttribute.getCode());
        assertEquals("30", timeAttribute.getValue());
    }

    private boolean containsEnum(IntegrationProfileFormatAttribute.ATTRIBUTES[] values,
                                IntegrationProfileFormatAttribute.ATTRIBUTES target) {
        for (IntegrationProfileFormatAttribute.ATTRIBUTES value : values) {
            if (value == target) {
                return true;
            }
        }
        return false;
    }

    private static Stream<Arguments> provideAttributeData() {
        return Stream.of(
            Arguments.of(1, "receiverEDIId", "RECEIVER_EDI_123", "user1", "2023-01-01 10:00:00"),
            Arguments.of(2, "transactionsPerFile", "5", "user2", "2023-02-01 11:00:00"),
            Arguments.of(3, "timeLimitInMinutes", "30", "user3", "2023-03-01 12:00:00"),
            Arguments.of(null, null, null, null, null),
            Arguments.of(4, "", "", "", ""),
            Arguments.of(5, "customCode", null, "testUser", null)
        );
    }
}
