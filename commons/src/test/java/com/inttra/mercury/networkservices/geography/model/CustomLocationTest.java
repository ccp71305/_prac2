package com.inttra.mercury.networkservices.geography.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CustomLocation Model Tests")
class CustomLocationTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Should create CustomLocation with builder pattern")
    void shouldCreateCustomLocationWithBuilder() {
        // Given
        Integer id = 1;
        String unlocCode = "USNYC";
        String standardName = "New York";
        Integer countryReference = 840;
        String countryName = "United States";
        String subdivisionName = "New York";

        // When
        CustomLocation customLocation = CustomLocation.builder()
                .id(id)
                .unlocCode(unlocCode)
                .standardName(standardName)
                .countryReference(countryReference)
                .countryName(countryName)
                .subdivisionName(subdivisionName)
                .build();

        // Then
        assertEquals(id, customLocation.getId());
        assertEquals(unlocCode, customLocation.getUnlocCode());
        assertEquals(standardName, customLocation.getStandardName());
        assertEquals(countryReference, customLocation.getCountryReference());
        assertEquals(countryName, customLocation.getCountryName());
        assertEquals(subdivisionName, customLocation.getSubdivisionName());
    }

    @Test
    @DisplayName("Should create CustomLocation with no-args constructor")
    void shouldCreateCustomLocationWithNoArgsConstructor() {
        // When
        CustomLocation customLocation = new CustomLocation();

        // Then
        assertNotNull(customLocation);
        assertNull(customLocation.getId());
        assertNull(customLocation.getUnlocCode());
        assertNull(customLocation.getStandardName());
        assertNull(customLocation.getCountryReference());
        assertNull(customLocation.getCountryName());
        assertNull(customLocation.getSubdivisionName());
    }

    @Test
    @DisplayName("Should create CustomLocation with all-args constructor")
    void shouldCreateCustomLocationWithAllArgsConstructor() {
        // Given
        Integer id = 2;
        String unlocCode = "GBLON";
        String standardName = "London";
        Integer countryReference = 826;
        String countryName = "United Kingdom";
        String subdivisionName = "England";

        // When
        CustomLocation customLocation = new CustomLocation(id, unlocCode, standardName, countryReference, countryName, subdivisionName);

        // Then
        assertEquals(id, customLocation.getId());
        assertEquals(unlocCode, customLocation.getUnlocCode());
        assertEquals(standardName, customLocation.getStandardName());
        assertEquals(countryReference, customLocation.getCountryReference());
        assertEquals(countryName, customLocation.getCountryName());
        assertEquals(subdivisionName, customLocation.getSubdivisionName());
    }

    @ParameterizedTest
    @MethodSource("provideCustomLocationData")
    @DisplayName("Should handle various custom location data combinations")
    void shouldHandleVariousCustomLocationDataCombinations(Integer id, String unlocCode, String standardName,
                                                          Integer countryReference, String countryName, String subdivisionName) {
        // When
        CustomLocation customLocation = CustomLocation.builder()
                .id(id)
                .unlocCode(unlocCode)
                .standardName(standardName)
                .countryReference(countryReference)
                .countryName(countryName)
                .subdivisionName(subdivisionName)
                .build();

        // Then
        assertEquals(id, customLocation.getId());
        assertEquals(unlocCode, customLocation.getUnlocCode());
        assertEquals(standardName, customLocation.getStandardName());
        assertEquals(countryReference, customLocation.getCountryReference());
        assertEquals(countryName, customLocation.getCountryName());
        assertEquals(subdivisionName, customLocation.getSubdivisionName());
    }

    @Test
    @DisplayName("Should convert CustomLocation to Geography correctly")
    void shouldConvertCustomLocationToGeographyCorrectly() {
        // Given
        CustomLocation customLocation = CustomLocation.builder()
                .id(123)
                .unlocCode("FRPAR")
                .standardName("Paris")
                .countryReference(250)
                .countryName("France")
                .subdivisionName("Île-de-France")
                .build();

        // When
        Geography geography = customLocation.getGeography();

        // Then
        assertNotNull(geography);
        assertEquals(customLocation.getId(), geography.getLocationId());
        assertEquals(customLocation.getStandardName(), geography.getLocationName());
        assertEquals(customLocation.getSubdivisionName(), geography.getSubdivisionName());
        assertEquals(customLocation.getCountryName(), geography.getCountryName());
        assertEquals(customLocation.getUnlocCode(), geography.getUnLocode());
        assertNull(geography.getCountryCode()); // Not mapped from CustomLocation
    }

    @Test
    @DisplayName("Should convert CustomLocation with null values to Geography")
    void shouldConvertCustomLocationWithNullValuesToGeography() {
        // Given
        CustomLocation customLocation = CustomLocation.builder()
                .id(null)
                .unlocCode(null)
                .standardName(null)
                .countryName(null)
                .subdivisionName(null)
                .build();

        // When
        Geography geography = customLocation.getGeography();

        // Then
        assertNotNull(geography);
        assertNull(geography.getLocationId());
        assertNull(geography.getLocationName());
        assertNull(geography.getSubdivisionName());
        assertNull(geography.getCountryName());
        assertNull(geography.getUnLocode());
        assertNull(geography.getCountryCode());
    }

    @Test
    @DisplayName("Should support equals and hashCode")
    void shouldSupportEqualsAndHashCode() {
        // Given
        CustomLocation customLocation1 = CustomLocation.builder()
                .id(1)
                .unlocCode("TESTCODE")
                .standardName("Test Location")
                .countryReference(999)
                .countryName("Test Country")
                .subdivisionName("Test Subdivision")
                .build();

        CustomLocation customLocation2 = CustomLocation.builder()
                .id(1)
                .unlocCode("TESTCODE")
                .standardName("Test Location")
                .countryReference(999)
                .countryName("Test Country")
                .subdivisionName("Test Subdivision")
                .build();

        CustomLocation customLocation3 = CustomLocation.builder()
                .id(2)
                .unlocCode("DIFFERENT")
                .standardName("Different Location")
                .build();

        // Then
        assertEquals(customLocation1, customLocation2);
        assertEquals(customLocation1.hashCode(), customLocation2.hashCode());
        assertNotEquals(customLocation1, customLocation3);
        assertNotEquals(customLocation1.hashCode(), customLocation3.hashCode());
    }

    @Test
    @DisplayName("Should serialize and deserialize to JSON correctly")
    void shouldSerializeAndDeserializeToJsonCorrectly() throws Exception {
        // Given
        CustomLocation originalCustomLocation = CustomLocation.builder()
                .id(456)
                .unlocCode("JPTYO")
                .standardName("Tokyo")
                .countryReference(392)
                .countryName("Japan")
                .subdivisionName("Tokyo Prefecture")
                .build();

        // When
        String json = objectMapper.writeValueAsString(originalCustomLocation);
        CustomLocation deserializedCustomLocation = objectMapper.readValue(json, CustomLocation.class);

        // Then
        assertEquals(originalCustomLocation, deserializedCustomLocation);
        assertEquals(originalCustomLocation.getId(), deserializedCustomLocation.getId());
        assertEquals(originalCustomLocation.getUnlocCode(), deserializedCustomLocation.getUnlocCode());
        assertEquals(originalCustomLocation.getStandardName(), deserializedCustomLocation.getStandardName());
        assertEquals(originalCustomLocation.getCountryReference(), deserializedCustomLocation.getCountryReference());
        assertEquals(originalCustomLocation.getCountryName(), deserializedCustomLocation.getCountryName());
        assertEquals(originalCustomLocation.getSubdivisionName(), deserializedCustomLocation.getSubdivisionName());
    }

    @Test
    @DisplayName("Should ignore unknown properties during deserialization")
    void shouldIgnoreUnknownPropertiesDuringDeserialization() throws Exception {
        // Given
        String jsonWithUnknownProperty = """
            {
                "id": 789,
                "unlocCode": "TESTUL",
                "standardName": "Test Unknown Location",
                "countryReference": 111,
                "countryName": "Test Unknown Country",
                "subdivisionName": "Test Unknown Subdivision",
                "unknownField": "should be ignored",
                "anotherUnknownField": 12345
            }
            """;

        // When
        CustomLocation customLocation = objectMapper.readValue(jsonWithUnknownProperty, CustomLocation.class);

        // Then
        assertNotNull(customLocation);
        assertEquals(Integer.valueOf(789), customLocation.getId());
        assertEquals("TESTUL", customLocation.getUnlocCode());
        assertEquals("Test Unknown Location", customLocation.getStandardName());
        assertEquals(Integer.valueOf(111), customLocation.getCountryReference());
        assertEquals("Test Unknown Country", customLocation.getCountryName());
        assertEquals("Test Unknown Subdivision", customLocation.getSubdivisionName());
    }

    @Test
    @DisplayName("Should maintain Geography conversion consistency")
    void shouldMaintainGeographyConversionConsistency() {
        // Given
        CustomLocation customLocation = CustomLocation.builder()
                .id(100)
                .unlocCode("CONSISTENT")
                .standardName("Consistent Location")
                .countryName("Consistent Country")
                .subdivisionName("Consistent Subdivision")
                .build();

        // When
        Geography geography1 = customLocation.getGeography();
        Geography geography2 = customLocation.getGeography();

        // Then
        assertEquals(geography1, geography2);
        assertEquals(geography1.getLocationId(), geography2.getLocationId());
        assertEquals(geography1.getLocationName(), geography2.getLocationName());
        assertEquals(geography1.getUnLocode(), geography2.getUnLocode());
        assertEquals(geography1.getCountryName(), geography2.getCountryName());
        assertEquals(geography1.getSubdivisionName(), geography2.getSubdivisionName());
    }

    private static Stream<Arguments> provideCustomLocationData() {
        return Stream.of(
            Arguments.of(1, "USNYC", "New York", 840, "United States", "New York"),
            Arguments.of(2, "GBLON", "London", 826, "United Kingdom", "England"),
            Arguments.of(3, "FRPAR", "Paris", 250, "France", "Île-de-France"),
            Arguments.of(null, null, null, null, null, null),
            Arguments.of(4, "", "", null, "", ""),
            Arguments.of(5, "DEBER", "Berlin", 276, null, "Berlin")
        );
    }
}
