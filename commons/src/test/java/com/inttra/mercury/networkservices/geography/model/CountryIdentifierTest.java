package com.inttra.mercury.networkservices.geography.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CountryIdentifier Model Tests")
class CountryIdentifierTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Should create CountryIdentifier with builder pattern")
    void shouldCreateCountryIdentifierWithBuilder() {
        // Given
        Integer id = 1;
        String value = "US";
        CountryIdentifierType type = CountryIdentifierType.ISOAlpha2;

        // When
        CountryIdentifier identifier = CountryIdentifier.builder()
                .id(id)
                .value(value)
                .type(type)
                .build();

        // Then
        assertEquals(id, identifier.getId());
        assertEquals(value, identifier.getValue());
        assertEquals(type, identifier.getType());
    }

    @Test
    @DisplayName("Should create CountryIdentifier with no-args constructor")
    void shouldCreateCountryIdentifierWithNoArgsConstructor() {
        // When
        CountryIdentifier identifier = new CountryIdentifier();

        // Then
        assertNotNull(identifier);
        assertNull(identifier.getId());
        assertNull(identifier.getValue());
        assertNull(identifier.getType());
    }

    @Test
    @DisplayName("Should create CountryIdentifier with all-args constructor")
    void shouldCreateCountryIdentifierWithAllArgsConstructor() {
        // Given
        Integer id = 2;
        String value = "USA";
        CountryIdentifierType type = CountryIdentifierType.ISOAlpha3;

        // When
        CountryIdentifier identifier = new CountryIdentifier(id, value, type);

        // Then
        assertEquals(id, identifier.getId());
        assertEquals(value, identifier.getValue());
        assertEquals(type, identifier.getType());
    }

    @ParameterizedTest
    @MethodSource("provideCountryIdentifierData")
    @DisplayName("Should handle various country identifier data combinations")
    void shouldHandleVariousCountryIdentifierDataCombinations(Integer id, String value, CountryIdentifierType type) {
        // When
        CountryIdentifier identifier = CountryIdentifier.builder()
                .id(id)
                .value(value)
                .type(type)
                .build();

        // Then
        assertEquals(id, identifier.getId());
        assertEquals(value, identifier.getValue());
        assertEquals(type, identifier.getType());
    }

    @ParameterizedTest
    @EnumSource(CountryIdentifierType.class)
    @DisplayName("Should handle all CountryIdentifierType enum values")
    void shouldHandleAllCountryIdentifierTypeEnumValues(CountryIdentifierType type) {
        // When
        CountryIdentifier identifier = CountryIdentifier.builder()
                .id(1)
                .value("TEST")
                .type(type)
                .build();

        // Then
        assertEquals(type, identifier.getType());
        assertNotNull(type.toString());
    }

    @Test
    @DisplayName("Should support equals and hashCode")
    void shouldSupportEqualsAndHashCode() {
        // Given
        CountryIdentifier identifier1 = CountryIdentifier.builder()
                .id(1)
                .value("FR")
                .type(CountryIdentifierType.ISOAlpha2)
                .build();

        CountryIdentifier identifier2 = CountryIdentifier.builder()
                .id(1)
                .value("FR")
                .type(CountryIdentifierType.ISOAlpha2)
                .build();

        CountryIdentifier identifier3 = CountryIdentifier.builder()
                .id(2)
                .value("ES")
                .type(CountryIdentifierType.ISOAlpha2)
                .build();

        // Then
        assertEquals(identifier1, identifier2);
        assertEquals(identifier1.hashCode(), identifier2.hashCode());
        assertNotEquals(identifier1, identifier3);
        assertNotEquals(identifier1.hashCode(), identifier3.hashCode());
    }

    @Test
    @DisplayName("Should serialize and deserialize to JSON correctly")
    void shouldSerializeAndDeserializeToJsonCorrectly() throws Exception {
        // Given
        CountryIdentifier originalIdentifier = CountryIdentifier.builder()
                .id(392)
                .value("JPN")
                .type(CountryIdentifierType.ISOAlpha3)
                .build();

        // When
        String json = objectMapper.writeValueAsString(originalIdentifier);
        CountryIdentifier deserializedIdentifier = objectMapper.readValue(json, CountryIdentifier.class);

        // Then
        assertEquals(originalIdentifier.getId(), deserializedIdentifier.getId());
        assertEquals(originalIdentifier.getValue(), deserializedIdentifier.getValue());
        assertEquals(originalIdentifier.getType(), deserializedIdentifier.getType());
    }

    @Test
    @DisplayName("Should ignore unknown properties during deserialization")
    void shouldIgnoreUnknownPropertiesDuringDeserialization() throws Exception {
        // Given
        String jsonWithUnknownProperty = """
            {
                "id": 999,
                "value": "TST",
                "type": "ISOAlpha2",
                "unknownField": "should be ignored",
                "anotherUnknownField": 12345
            }
            """;

        // When
        CountryIdentifier identifier = objectMapper.readValue(jsonWithUnknownProperty, CountryIdentifier.class);

        // Then
        assertNotNull(identifier);
        assertEquals(Integer.valueOf(999), identifier.getId());
        assertEquals("TST", identifier.getValue());
        assertEquals(CountryIdentifierType.ISOAlpha2, identifier.getType());
    }

    @Test
    @DisplayName("Should handle null values properly")
    void shouldHandleNullValuesProperly() {
        // When
        CountryIdentifier identifier = CountryIdentifier.builder()
                .id(null)
                .value(null)
                .type(null)
                .build();

        // Then
        assertNull(identifier.getId());
        assertNull(identifier.getValue());
        assertNull(identifier.getType());
    }

    @Test
    @DisplayName("Should deserialize all enum types from JSON")
    void shouldDeserializeAllEnumTypesFromJson() throws Exception {
        // Test ISOAlpha2
        String jsonAlpha2 = """
            {
                "id": 1,
                "value": "US",
                "type": "ISOAlpha2"
            }
            """;
        CountryIdentifier alpha2 = objectMapper.readValue(jsonAlpha2, CountryIdentifier.class);
        assertEquals(CountryIdentifierType.ISOAlpha2, alpha2.getType());

        // Test ISOAlpha3
        String jsonAlpha3 = """
            {
                "id": 2,
                "value": "USA",
                "type": "ISOAlpha3"
            }
            """;
        CountryIdentifier alpha3 = objectMapper.readValue(jsonAlpha3, CountryIdentifier.class);
        assertEquals(CountryIdentifierType.ISOAlpha3, alpha3.getType());

        // Test ISONumericUNM49
        String jsonNumeric = """
            {
                "id": 3,
                "value": "840",
                "type": "ISONumericUNM49"
            }
            """;
        CountryIdentifier numeric = objectMapper.readValue(jsonNumeric, CountryIdentifier.class);
        assertEquals(CountryIdentifierType.ISONumericUNM49, numeric.getType());
    }

    private static Stream<Arguments> provideCountryIdentifierData() {
        return Stream.of(
            Arguments.of(1, "US", CountryIdentifierType.ISOAlpha2),
            Arguments.of(2, "USA", CountryIdentifierType.ISOAlpha3),
            Arguments.of(3, "840", CountryIdentifierType.ISONumericUNM49),
            Arguments.of(null, null, null),
            Arguments.of(4, "", CountryIdentifierType.ISOAlpha2),
            Arguments.of(5, "TEST", null)
        );
    }
}
