package com.inttra.mercury.networkservices.integrationprofileformat.model;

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

@DisplayName("IntegrationProfileFormatRequestParams Model Tests")
class IntegrationProfileFormatRequestParamsTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Should create IntegrationProfileFormatRequestParams with builder pattern")
    void shouldCreateIntegrationProfileFormatRequestParamsWithBuilder() {
        // Given
        Integer integrationProfileId = 123;
        String format = "EDI";
        String envelopeVersion = "v1.0";
        boolean active = true;

        // When
        IntegrationProfileFormatRequestParams params = IntegrationProfileFormatRequestParams.builder()
                .integrationProfileId(integrationProfileId)
                .format(format)
                .envelopeVersion(envelopeVersion)
                .active(active)
                .build();

        // Then
        assertEquals(integrationProfileId, params.getIntegrationProfileId());
        assertEquals(format, params.getFormat());
        assertEquals(envelopeVersion, params.getEnvelopeVersion());
        assertEquals(active, params.isActive());
    }

    @Test
    @DisplayName("Should create IntegrationProfileFormatRequestParams with no-args constructor")
    void shouldCreateIntegrationProfileFormatRequestParamsWithNoArgsConstructor() {
        // When
        IntegrationProfileFormatRequestParams params = new IntegrationProfileFormatRequestParams();

        // Then
        assertNotNull(params);
        assertNull(params.getIntegrationProfileId());
        assertNull(params.getFormat());
        assertNull(params.getEnvelopeVersion());
        assertFalse(params.isActive()); // default value is true
    }

    @Test
    @DisplayName("Should create IntegrationProfileFormatRequestParams with all-args constructor")
    void shouldCreateIntegrationProfileFormatRequestParamsWithAllArgsConstructor() {
        // Given
        Integer integrationProfileId = 456;
        String format = "XML";
        String envelopeVersion = "v2.0";
        boolean active = false;

        // When
        IntegrationProfileFormatRequestParams params = new IntegrationProfileFormatRequestParams(
                integrationProfileId, format, envelopeVersion, active);

        // Then
        assertEquals(integrationProfileId, params.getIntegrationProfileId());
        assertEquals(format, params.getFormat());
        assertEquals(envelopeVersion, params.getEnvelopeVersion());
        assertEquals(active, params.isActive());
    }

    @ParameterizedTest
    @MethodSource("provideRequestParamsData")
    @DisplayName("Should handle various request parameters data combinations")
    void shouldHandleVariousRequestParametersDataCombinations(Integer profileId, String format,
                                                             String envelopeVersion, boolean active) {
        // When
        IntegrationProfileFormatRequestParams params = IntegrationProfileFormatRequestParams.builder()
                .integrationProfileId(profileId)
                .format(format)
                .envelopeVersion(envelopeVersion)
                .active(active)
                .build();

        // Then
        assertEquals(profileId, params.getIntegrationProfileId());
        assertEquals(format, params.getFormat());
        assertEquals(envelopeVersion, params.getEnvelopeVersion());
        assertEquals(active, params.isActive());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "\t", "\n"})
    @DisplayName("Should handle null and empty string values")
    void shouldHandleNullAndEmptyStringValues(String value) {
        // When
        IntegrationProfileFormatRequestParams params = IntegrationProfileFormatRequestParams.builder()
                .format(value)
                .envelopeVersion(value)
                .build();

        // Then
        assertEquals(value, params.getFormat());
        assertEquals(value, params.getEnvelopeVersion());
        assertFalse(params.isActive()); // default remains true
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("Should handle boolean active flag correctly")
    void shouldHandleBooleanActiveFlagCorrectly(boolean active) {
        // When
        IntegrationProfileFormatRequestParams params = IntegrationProfileFormatRequestParams.builder()
                .active(active)
                .build();

        // Then
        assertEquals(active, params.isActive());
    }

    @Test
    @DisplayName("Should have default active value as false")
    void shouldHaveDefaultActiveValueAsFalse() {
        // When
        IntegrationProfileFormatRequestParams params = IntegrationProfileFormatRequestParams.builder().build();

        // Then
        assertFalse(params.isActive());
    }

    @Test
    @DisplayName("Should support equals and hashCode")
    void shouldSupportEqualsAndHashCode() {
        // Given
        IntegrationProfileFormatRequestParams params1 = IntegrationProfileFormatRequestParams.builder()
                .integrationProfileId(123)
                .format("EDI")
                .envelopeVersion("v1.0")
                .active(true)
                .build();

        IntegrationProfileFormatRequestParams params2 = IntegrationProfileFormatRequestParams.builder()
                .integrationProfileId(123)
                .format("EDI")
                .envelopeVersion("v1.0")
                .active(true)
                .build();

        IntegrationProfileFormatRequestParams params3 = IntegrationProfileFormatRequestParams.builder()
                .integrationProfileId(456)
                .format("XML")
                .envelopeVersion("v2.0")
                .active(false)
                .build();

        // Then
        assertEquals(params1, params2);
        assertEquals(params1.hashCode(), params2.hashCode());
        assertNotEquals(params1, params3);
        assertNotEquals(params1.hashCode(), params3.hashCode());
    }

    @Test
    @DisplayName("Should serialize and deserialize to JSON correctly")
    void shouldSerializeAndDeserializeToJsonCorrectly() throws Exception {
        // Given
        IntegrationProfileFormatRequestParams originalParams = IntegrationProfileFormatRequestParams.builder()
                .integrationProfileId(789)
                .format("JSON")
                .envelopeVersion("v3.0")
                .active(false)
                .build();

        // When
        String json = objectMapper.writeValueAsString(originalParams);
        IntegrationProfileFormatRequestParams deserializedParams = objectMapper.readValue(json, IntegrationProfileFormatRequestParams.class);

        // Then
        assertEquals(originalParams.getIntegrationProfileId(), deserializedParams.getIntegrationProfileId());
        assertEquals(originalParams.getFormat(), deserializedParams.getFormat());
        assertEquals(originalParams.getEnvelopeVersion(), deserializedParams.getEnvelopeVersion());
        assertEquals(originalParams.isActive(), deserializedParams.isActive());
    }

    @Test
    @DisplayName("Should handle null values in JSON deserialization")
    void shouldHandleNullValuesInJsonDeserialization() throws Exception {
        // Given
        String jsonWithNulls = """
            {
                "integrationProfileId": null,
                "format": null,
                "envelopeVersion": null,
                "active": false
            }
            """;

        // When
        IntegrationProfileFormatRequestParams params = objectMapper.readValue(jsonWithNulls, IntegrationProfileFormatRequestParams.class);

        // Then
        assertNotNull(params);
        assertNull(params.getIntegrationProfileId());
        assertNull(params.getFormat());
        assertNull(params.getEnvelopeVersion());
        assertFalse(params.isActive());
    }

    @Test
    @DisplayName("Should handle partial JSON data correctly")
    void shouldHandlePartialJsonDataCorrectly() throws Exception {
        // Given - JSON with only some fields
        String partialJson = """
            {
                "integrationProfileId": 999,
                "format": "PARTIAL_FORMAT",
                "active": true
            }
            """;

        // When
        IntegrationProfileFormatRequestParams params = objectMapper.readValue(partialJson, IntegrationProfileFormatRequestParams.class);

        // Then
        assertNotNull(params);
        assertEquals(Integer.valueOf(999), params.getIntegrationProfileId());
        assertEquals("PARTIAL_FORMAT", params.getFormat());
        assertNull(params.getEnvelopeVersion());
        assertTrue(params.isActive()); // default value should be preserved
    }

    @Test
    @DisplayName("Should create params with minimal data")
    void shouldCreateParamsWithMinimalData() {
        // When - create params with only required or default values
        IntegrationProfileFormatRequestParams params = IntegrationProfileFormatRequestParams.builder()
                .integrationProfileId(1)
                .build();

        // Then
        assertEquals(Integer.valueOf(1), params.getIntegrationProfileId());
        assertNull(params.getFormat());
        assertNull(params.getEnvelopeVersion());
        assertFalse(params.isActive());
    }

    private static Stream<Arguments> provideRequestParamsData() {
        return Stream.of(
            Arguments.of(100, "EDI", "v1.0", true),
            Arguments.of(200, "XML", "v2.0", false),
            Arguments.of(300, "JSON", "v1.5", true),
            Arguments.of(null, null, null, false),
            Arguments.of(400, "", "", true),
            Arguments.of(500, "CUSTOM", null, false)
        );
    }
}
