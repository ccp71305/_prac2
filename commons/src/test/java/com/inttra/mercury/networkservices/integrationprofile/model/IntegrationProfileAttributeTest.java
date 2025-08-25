package com.inttra.mercury.networkservices.integrationprofile.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("IntegrationProfileAttribute Model Tests")
class IntegrationProfileAttributeTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Should create IntegrationProfileAttribute with builder pattern")
    void shouldCreateIntegrationProfileAttributeWithBuilder() {
        // Given
        int integrationProfileAttributeId = 1;
        String code = "ediId";
        String value = "TEST_EDI_123";
        String createdBy = "test_user";
        String createdDateUtc = "2023-01-01 12:00:00";
        String lastModifiedBy = "modifier_user";
        String lastModifiedByDateUtc = "2023-01-02 15:30:00";

        // When
        IntegrationProfileAttribute attribute = IntegrationProfileAttribute.builder()
                .integrationProfileAttributeId(integrationProfileAttributeId)
                .code(code)
                .value(value)
                .createdBy(createdBy)
                .createdDateUtc(createdDateUtc)
                .lastModifiedBy(lastModifiedBy)
                .lastModifiedByDateUtc(lastModifiedByDateUtc)
                .build();

        // Then
        assertEquals(integrationProfileAttributeId, attribute.getIntegrationProfileAttributeId());
        assertEquals(code, attribute.getCode());
        assertEquals(value, attribute.getValue());
        assertEquals(createdBy, attribute.getCreatedBy());
        assertEquals(createdDateUtc, attribute.getCreatedDateUtc());
        assertEquals(lastModifiedBy, attribute.getLastModifiedBy());
        assertEquals(lastModifiedByDateUtc, attribute.getLastModifiedByDateUtc());
    }

    @Test
    @DisplayName("Should create IntegrationProfileAttribute with no-args constructor")
    void shouldCreateIntegrationProfileAttributeWithNoArgsConstructor() {
        // When
        IntegrationProfileAttribute attribute = new IntegrationProfileAttribute();

        // Then
        assertNotNull(attribute);
        assertEquals(0, attribute.getIntegrationProfileAttributeId());
        assertNull(attribute.getCode());
        assertNull(attribute.getValue());
        assertNull(attribute.getCreatedBy());
        assertNull(attribute.getCreatedDateUtc());
        assertNull(attribute.getLastModifiedBy());
        assertNull(attribute.getLastModifiedByDateUtc());
    }

    @Test
    @DisplayName("Should create IntegrationProfileAttribute with all-args constructor")
    void shouldCreateIntegrationProfileAttributeWithAllArgsConstructor() {
        // Given
        int integrationProfileAttributeId = 2;
        String code = "mftId";
        String value = "TEST_MFT_456";
        String createdBy = "system";
        String createdDateUtc = "2023-02-01 10:00:00";
        String lastModifiedBy = "admin";
        String lastModifiedByDateUtc = "2023-02-02 11:30:00";

        // When
        IntegrationProfileAttribute attribute = new IntegrationProfileAttribute(
                integrationProfileAttributeId, code, value, createdBy,
                createdDateUtc, lastModifiedBy, lastModifiedByDateUtc);

        // Then
        assertEquals(integrationProfileAttributeId, attribute.getIntegrationProfileAttributeId());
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
    void shouldHandleVariousAttributeDataCombinations(int id, String code, String value,
                                                     String createdBy, String createdDate) {
        // When
        IntegrationProfileAttribute attribute = IntegrationProfileAttribute.builder()
                .integrationProfileAttributeId(id)
                .code(code)
                .value(value)
                .createdBy(createdBy)
                .createdDateUtc(createdDate)
                .build();

        // Then
        assertEquals(id, attribute.getIntegrationProfileAttributeId());
        assertEquals(code, attribute.getCode());
        assertEquals(value, attribute.getValue());
        assertEquals(createdBy, attribute.getCreatedBy());
        assertEquals(createdDate, attribute.getCreatedDateUtc());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "\t", "\n"})
    @DisplayName("Should handle null and empty string values")
    void shouldHandleNullAndEmptyStringValues(String value) {
        // When
        IntegrationProfileAttribute attribute = IntegrationProfileAttribute.builder()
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
        IntegrationProfileAttribute attribute1 = IntegrationProfileAttribute.builder()
                .integrationProfileAttributeId(1)
                .code("testCode")
                .value("testValue")
                .createdBy("testUser")
                .createdDateUtc("2023-01-01 12:00:00")
                .build();

        IntegrationProfileAttribute attribute2 = IntegrationProfileAttribute.builder()
                .integrationProfileAttributeId(1)
                .code("testCode")
                .value("testValue")
                .createdBy("testUser")
                .createdDateUtc("2023-01-01 12:00:00")
                .build();

        IntegrationProfileAttribute attribute3 = IntegrationProfileAttribute.builder()
                .integrationProfileAttributeId(2)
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
        IntegrationProfileAttribute originalAttribute = IntegrationProfileAttribute.builder()
                .integrationProfileAttributeId(123)
                .code("jsonTestCode")
                .value("jsonTestValue")
                .createdBy("jsonUser")
                .createdDateUtc("2023-03-01 14:00:00")
                .lastModifiedBy("jsonModifier")
                .lastModifiedByDateUtc("2023-03-02 15:00:00")
                .build();

        // When
        String json = objectMapper.writeValueAsString(originalAttribute);
        IntegrationProfileAttribute deserializedAttribute = objectMapper.readValue(json, IntegrationProfileAttribute.class);

        // Then
        assertEquals(originalAttribute, deserializedAttribute);
        assertEquals(originalAttribute.getIntegrationProfileAttributeId(), deserializedAttribute.getIntegrationProfileAttributeId());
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
                "integrationProfileAttributeId": 999,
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
        IntegrationProfileAttribute attribute = objectMapper.readValue(jsonWithUnknownProperty, IntegrationProfileAttribute.class);

        // Then
        assertNotNull(attribute);
        assertEquals(999, attribute.getIntegrationProfileAttributeId());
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
                "integrationProfileAttributeId": 456,
                "code": null,
                "value": null,
                "createdBy": null,
                "createdDateUtc": null,
                "lastModifiedBy": null,
                "lastModifiedByDateUtc": null
            }
            """;

        // When
        IntegrationProfileAttribute attribute = objectMapper.readValue(jsonWithNulls, IntegrationProfileAttribute.class);

        // Then
        assertNotNull(attribute);
        assertEquals(456, attribute.getIntegrationProfileAttributeId());
        assertNull(attribute.getCode());
        assertNull(attribute.getValue());
        assertNull(attribute.getCreatedBy());
        assertNull(attribute.getCreatedDateUtc());
        assertNull(attribute.getLastModifiedBy());
        assertNull(attribute.getLastModifiedByDateUtc());
    }

    private static Stream<Arguments> provideAttributeData() {
        return Stream.of(
            Arguments.of(1, "ediId", "EDI_12345", "user1", "2023-01-01 10:00:00"),
            Arguments.of(2, "mftId", "MFT_67890", "user2", "2023-02-01 11:00:00"),
            Arguments.of(3, "customCode", "CUSTOM_ABC", "user3", "2023-03-01 12:00:00"),
            Arguments.of(0, null, null, null, null),
            Arguments.of(4, "", "", "", ""),
            Arguments.of(5, "testCode", null, "testUser", null)
        );
    }
}
