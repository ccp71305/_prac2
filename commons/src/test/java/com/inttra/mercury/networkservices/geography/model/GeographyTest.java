package com.inttra.mercury.networkservices.geography.model;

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

@DisplayName("Geography Model Tests")
class GeographyTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Should create Geography with builder pattern")
    void shouldCreateGeographyWithBuilder() {
        // Given
        Integer locationId = 12345;
        String locationName = "New York";
        String countryName = "United States";
        String unLocode = "USNYC";
        String countryCode = "US";
        String subdivisionName = "New York";

        // When
        Geography geography = Geography.builder()
                .locationId(locationId)
                .locationName(locationName)
                .countryName(countryName)
                .unLocode(unLocode)
                .countryCode(countryCode)
                .subdivisionName(subdivisionName)
                .build();

        // Then
        assertEquals(locationId, geography.getLocationId());
        assertEquals(locationName, geography.getLocationName());
        assertEquals(countryName, geography.getCountryName());
        assertEquals(unLocode, geography.getUnLocode());
        assertEquals(countryCode, geography.getCountryCode());
        assertEquals(subdivisionName, geography.getSubdivisionName());
    }

    @Test
    @DisplayName("Should create Geography with no-args constructor")
    void shouldCreateGeographyWithNoArgsConstructor() {
        // When
        Geography geography = new Geography();

        // Then
        assertNotNull(geography);
        assertNull(geography.getLocationId());
        assertNull(geography.getLocationName());
        assertNull(geography.getCountryName());
        assertNull(geography.getUnLocode());
        assertNull(geography.getCountryCode());
        assertNull(geography.getSubdivisionName());
    }

    @Test
    @DisplayName("Should create Geography with all-args constructor")
    void shouldCreateGeographyWithAllArgsConstructor() {
        // Given
        Integer locationId = 54321;
        String locationName = "London";
        String countryName = "United Kingdom";
        String unLocode = "GBLON";
        String countryCode = "GB";
        String subdivisionName = "England";

        // When
        Geography geography = new Geography(locationId, locationName, countryName, unLocode, countryCode, subdivisionName);

        // Then
        assertEquals(locationId, geography.getLocationId());
        assertEquals(locationName, geography.getLocationName());
        assertEquals(countryName, geography.getCountryName());
        assertEquals(unLocode, geography.getUnLocode());
        assertEquals(countryCode, geography.getCountryCode());
        assertEquals(subdivisionName, geography.getSubdivisionName());
    }

    @ParameterizedTest
    @MethodSource("provideDifferentGeographyData")
    @DisplayName("Should handle various geography data combinations")
    void shouldHandleVariousGeographyDataCombinations(Integer locationId, String locationName, String countryName,
                                                     String unLocode, String countryCode, String subdivisionName) {
        // When
        Geography geography = Geography.builder()
                .locationId(locationId)
                .locationName(locationName)
                .countryName(countryName)
                .unLocode(unLocode)
                .countryCode(countryCode)
                .subdivisionName(subdivisionName)
                .build();

        // Then
        assertEquals(locationId, geography.getLocationId());
        assertEquals(locationName, geography.getLocationName());
        assertEquals(countryName, geography.getCountryName());
        assertEquals(unLocode, geography.getUnLocode());
        assertEquals(countryCode, geography.getCountryCode());
        assertEquals(subdivisionName, geography.getSubdivisionName());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "\t", "\n"})
    @DisplayName("Should handle null and empty string values")
    void shouldHandleNullAndEmptyStringValues(String value) {
        // When
        Geography geography = Geography.builder()
                .locationName(value)
                .countryName(value)
                .unLocode(value)
                .countryCode(value)
                .subdivisionName(value)
                .build();

        // Then
        assertEquals(value, geography.getLocationName());
        assertEquals(value, geography.getCountryName());
        assertEquals(value, geography.getUnLocode());
        assertEquals(value, geography.getCountryCode());
        assertEquals(value, geography.getSubdivisionName());
    }

    @Test
    @DisplayName("Should support equals and hashCode")
    void shouldSupportEqualsAndHashCode() {
        // Given
        Geography geography1 = Geography.builder()
                .locationId(123)
                .locationName("Test Location")
                .countryName("Test Country")
                .unLocode("TSTLC")
                .countryCode("TC")
                .subdivisionName("Test Subdivision")
                .build();

        Geography geography2 = Geography.builder()
                .locationId(123)
                .locationName("Test Location")
                .countryName("Test Country")
                .unLocode("TSTLC")
                .countryCode("TC")
                .subdivisionName("Test Subdivision")
                .build();

        Geography geography3 = Geography.builder()
                .locationId(456)
                .locationName("Different Location")
                .build();

        // Then
        assertEquals(geography1, geography2);
        assertEquals(geography1.hashCode(), geography2.hashCode());
        assertNotEquals(geography1, geography3);
        assertNotEquals(geography1.hashCode(), geography3.hashCode());
    }

    @Test
    @DisplayName("Should support toString")
    void shouldSupportToString() {
        // Given
        Geography geography = Geography.builder()
                .locationId(123)
                .locationName("Test Location")
                .countryName("Test Country")
                .build();

        // When
        String toString = geography.toString();

        // Then
        assertNotNull(toString);
        assertTrue(toString.contains("Geography"));
        assertTrue(toString.contains("123"));
        assertTrue(toString.contains("Test Location"));
        assertTrue(toString.contains("Test Country"));
    }

    @Test
    @DisplayName("Should serialize and deserialize to JSON correctly")
    void shouldSerializeAndDeserializeToJsonCorrectly() throws Exception {
        // Given
        Geography originalGeography = Geography.builder()
                .locationId(789)
                .locationName("Tokyo")
                .countryName("Japan")
                .unLocode("JPTYO")
                .countryCode("JP")
                .subdivisionName("Tokyo Prefecture")
                .build();

        // When
        String json = objectMapper.writeValueAsString(originalGeography);
        Geography deserializedGeography = objectMapper.readValue(json, Geography.class);

        // Then
        assertEquals(originalGeography, deserializedGeography);
        assertEquals(originalGeography.getLocationId(), deserializedGeography.getLocationId());
        assertEquals(originalGeography.getLocationName(), deserializedGeography.getLocationName());
        assertEquals(originalGeography.getCountryName(), deserializedGeography.getCountryName());
        assertEquals(originalGeography.getUnLocode(), deserializedGeography.getUnLocode());
        assertEquals(originalGeography.getCountryCode(), deserializedGeography.getCountryCode());
        assertEquals(originalGeography.getSubdivisionName(), deserializedGeography.getSubdivisionName());
    }

    @Test
    @DisplayName("Should ignore unknown properties during deserialization")
    void shouldIgnoreUnknownPropertiesDuringDeserialization() throws Exception {
        // Given
        String jsonWithUnknownProperty = """
            {
                "locationId": 999,
                "locationName": "Test City",
                "countryName": "Test Country",
                "unLocode": "TSTCT",
                "countryCode": "TC",
                "subdivisionName": "Test State",
                "unknownProperty": "This should be ignored"
            }
            """;

        // When
        Geography geography = objectMapper.readValue(jsonWithUnknownProperty, Geography.class);

        // Then
        assertNotNull(geography);
        assertEquals(Integer.valueOf(999), geography.getLocationId());
        assertEquals("Test City", geography.getLocationName());
        assertEquals("Test Country", geography.getCountryName());
        assertEquals("TSTCT", geography.getUnLocode());
        assertEquals("TC", geography.getCountryCode());
        assertEquals("Test State", geography.getSubdivisionName());
    }

    private static Stream<Arguments> provideDifferentGeographyData() {
        return Stream.of(
            Arguments.of(1, "Paris", "France", "FRPAR", "FR", "Île-de-France"),
            Arguments.of(2, "Berlin", "Germany", "DEBER", "DE", "Berlin"),
            Arguments.of(3, "Sydney", "Australia", "AUSYD", "AU", "New South Wales"),
            Arguments.of(null, null, null, null, null, null),
            Arguments.of(4, "", "", "", "", ""),
            Arguments.of(5, "Madrid", null, "ESMAD", "ES", null)
        );
    }
}
