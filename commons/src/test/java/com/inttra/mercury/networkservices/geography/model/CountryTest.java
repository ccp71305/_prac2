package com.inttra.mercury.networkservices.geography.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Country Model Tests")
class CountryTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Should create Country with builder pattern")
    void shouldCreateCountryWithBuilder() {
        // Given
        Integer id = 1;
        String standardName = "United States";
        List<CountryIdentifier> identifiers = Arrays.asList(
            CountryIdentifier.builder().id(1).value("US").type(CountryIdentifierType.ISOAlpha2).build(),
            CountryIdentifier.builder().id(2).value("USA").type(CountryIdentifierType.ISOAlpha3).build()
        );
        String status = "ACTIVE";

        // When
        Country country = Country.builder()
                .id(id)
                .standardName(standardName)
                .identifiers(identifiers)
                .status(status)
                .build();

        // Then
        assertEquals(id, country.getId());
        assertEquals(standardName, country.getStandardName());
        assertEquals(identifiers, country.getIdentifiers());
        assertEquals(status, country.getStatus());
    }

    @Test
    @DisplayName("Should create Country with no-args constructor")
    void shouldCreateCountryWithNoArgsConstructor() {
        // When
        Country country = new Country();

        // Then
        assertNotNull(country);
        assertNull(country.getId());
        assertNull(country.getStandardName());
        assertNotNull(country.getIdentifiers()); // initialized as new ArrayList
        assertTrue(country.getIdentifiers().isEmpty());
        assertNull(country.getStatus());
    }

    @Test
    @DisplayName("Should create Country with all-args constructor")
    void shouldCreateCountryWithAllArgsConstructor() {
        // Given
        Integer id = 2;
        String standardName = "Germany";
        List<CountryIdentifier> identifiers = Arrays.asList(
            CountryIdentifier.builder().id(3).value("DE").type(CountryIdentifierType.ISOAlpha2).build()
        );
        String status = "ACTIVE";

        // When
        Country country = new Country(id, standardName, identifiers, status);

        // Then
        assertEquals(id, country.getId());
        assertEquals(standardName, country.getStandardName());
        assertEquals(identifiers, country.getIdentifiers());
        assertEquals(status, country.getStatus());
    }

    @ParameterizedTest
    @MethodSource("provideCountryData")
    @DisplayName("Should handle various country data combinations")
    void shouldHandleVariousCountryDataCombinations(Integer id, String standardName, String status, int identifierCount) {
        // Given
        List<CountryIdentifier> identifiers = new ArrayList<>();
        for (int i = 0; i < identifierCount; i++) {
            identifiers.add(CountryIdentifier.builder()
                    .id(i + 1)
                    .value("TEST" + i)
                    .type(CountryIdentifierType.ISOAlpha2)
                    .build());
        }

        // When
        Country country = Country.builder()
                .id(id)
                .standardName(standardName)
                .identifiers(identifiers)
                .status(status)
                .build();

        // Then
        assertEquals(id, country.getId());
        assertEquals(standardName, country.getStandardName());
        assertEquals(identifiers, country.getIdentifiers());
        assertEquals(status, country.getStatus());
        assertEquals(identifierCount, country.getIdentifiers().size());
    }

    @Test
    @DisplayName("Should handle empty identifiers list")
    void shouldHandleEmptyIdentifiersList() {
        // Given
        Country country = Country.builder()
                .id(1)
                .standardName("Test Country")
                .identifiers(new ArrayList<>())
                .status("ACTIVE")
                .build();

        // Then
        assertNotNull(country.getIdentifiers());
        assertTrue(country.getIdentifiers().isEmpty());
    }

    @Test
    @DisplayName("Should handle null identifiers list")
    void shouldHandleNullIdentifiersList() {
        // When
        Country country = Country.builder()
                .id(1)
                .standardName("Test Country")
                .identifiers(null)
                .status("ACTIVE")
                .build();

        // Then
        assertNull(country.getIdentifiers());
    }

    @Test
    @DisplayName("Should support adding identifiers to existing list")
    void shouldSupportAddingIdentifiersToExistingList() {
        // Given
        Country country = new Country();
        CountryIdentifier identifier1 = CountryIdentifier.builder()
                .id(1)
                .value("US")
                .type(CountryIdentifierType.ISOAlpha2)
                .build();
        CountryIdentifier identifier2 = CountryIdentifier.builder()
                .id(2)
                .value("USA")
                .type(CountryIdentifierType.ISOAlpha3)
                .build();

        // When
        country.getIdentifiers().add(identifier1);
        country.getIdentifiers().add(identifier2);

        // Then
        assertEquals(2, country.getIdentifiers().size());
        assertTrue(country.getIdentifiers().contains(identifier1));
        assertTrue(country.getIdentifiers().contains(identifier2));
    }

    @Test
    @DisplayName("Should support equals and hashCode")
    void shouldSupportEqualsAndHashCode() {
        // Given
        List<CountryIdentifier> identifiers = Arrays.asList(
            CountryIdentifier.builder().id(1).value("FR").type(CountryIdentifierType.ISOAlpha2).build()
        );

        Country country1 = Country.builder()
                .id(1)
                .standardName("France")
                .identifiers(identifiers)
                .status("ACTIVE")
                .build();

        Country country2 = Country.builder()
                .id(1)
                .standardName("France")
                .identifiers(identifiers)
                .status("ACTIVE")
                .build();

        Country country3 = Country.builder()
                .id(2)
                .standardName("Spain")
                .build();

        // Then
        assertEquals(country1, country2);
        assertEquals(country1.hashCode(), country2.hashCode());
        assertNotEquals(country1, country3);
        assertNotEquals(country1.hashCode(), country3.hashCode());
    }

    @Test
    @DisplayName("Should serialize and deserialize to JSON correctly")
    void shouldSerializeAndDeserializeToJsonCorrectly() throws Exception {
        // Given
        List<CountryIdentifier> identifiers = Arrays.asList(
            CountryIdentifier.builder().id(1).value("JP").type(CountryIdentifierType.ISOAlpha2).build(),
            CountryIdentifier.builder().id(2).value("JPN").type(CountryIdentifierType.ISOAlpha3).build(),
            CountryIdentifier.builder().id(3).value("392").type(CountryIdentifierType.ISONumericUNM49).build()
        );

        Country originalCountry = Country.builder()
                .id(392)
                .standardName("Japan")
                .identifiers(identifiers)
                .status("ACTIVE")
                .build();

        // When
        String json = objectMapper.writeValueAsString(originalCountry);
        Country deserializedCountry = objectMapper.readValue(json, Country.class);

        // Then
        assertEquals(originalCountry.getId(), deserializedCountry.getId());
        assertEquals(originalCountry.getStandardName(), deserializedCountry.getStandardName());
        assertEquals(originalCountry.getStatus(), deserializedCountry.getStatus());
        assertEquals(originalCountry.getIdentifiers().size(), deserializedCountry.getIdentifiers().size());

        // Check identifiers are correctly deserialized
        for (int i = 0; i < originalCountry.getIdentifiers().size(); i++) {
            CountryIdentifier original = originalCountry.getIdentifiers().get(i);
            CountryIdentifier deserialized = deserializedCountry.getIdentifiers().get(i);
            assertEquals(original.getId(), deserialized.getId());
            assertEquals(original.getValue(), deserialized.getValue());
            assertEquals(original.getType(), deserialized.getType());
        }
    }

    @Test
    @DisplayName("Should ignore unknown properties during deserialization")
    void shouldIgnoreUnknownPropertiesDuringDeserialization() throws Exception {
        // Given
        String jsonWithUnknownProperty = """
            {
                "id": 999,
                "standardName": "Test Unknown Country",
                "identifiers": [
                    {
                        "id": 1,
                        "value": "TC",
                        "type": "ISOAlpha2"
                    }
                ],
                "status": "ACTIVE",
                "unknownField": "should be ignored",
                "anotherUnknownField": 12345
            }
            """;

        // When
        Country country = objectMapper.readValue(jsonWithUnknownProperty, Country.class);

        // Then
        assertNotNull(country);
        assertEquals(Integer.valueOf(999), country.getId());
        assertEquals("Test Unknown Country", country.getStandardName());
        assertEquals("ACTIVE", country.getStatus());
        assertEquals(1, country.getIdentifiers().size());
        assertEquals("TC", country.getIdentifiers().get(0).getValue());
        assertEquals(CountryIdentifierType.ISOAlpha2, country.getIdentifiers().get(0).getType());
    }

    private static Stream<Arguments> provideCountryData() {
        return Stream.of(
            Arguments.of(1, "United States", "ACTIVE", 3),
            Arguments.of(2, "Germany", "ACTIVE", 2),
            Arguments.of(3, "France", "INACTIVE", 1),
            Arguments.of(null, null, null, 0),
            Arguments.of(4, "", "", 0),
            Arguments.of(5, "Test Country", null, 1)
        );
    }
}
