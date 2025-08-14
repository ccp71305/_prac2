package com.inttra.mercury.networkservices.geography.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Enum Tests")
class EnumTests {

    @Nested
    @DisplayName("CountryIdentifierType Tests")
    class CountryIdentifierTypeTest {

        @ParameterizedTest
        @EnumSource(CountryIdentifierType.class)
        @DisplayName("Should have valid enum values")
        void shouldHaveValidEnumValues(CountryIdentifierType type) {
            assertNotNull(type);
            assertNotNull(type.name());
            assertFalse(type.name().isEmpty());
        }

        @Test
        @DisplayName("Should contain expected enum values")
        void shouldContainExpectedEnumValues() {
            CountryIdentifierType[] values = CountryIdentifierType.values();
            assertEquals(3, values.length);

            assertTrue(containsEnum(values, CountryIdentifierType.ISOAlpha2));
            assertTrue(containsEnum(values, CountryIdentifierType.ISOAlpha3));
            assertTrue(containsEnum(values, CountryIdentifierType.ISONumericUNM49));
        }

        @Test
        @DisplayName("Should support valueOf operations")
        void shouldSupportValueOfOperations() {
            assertEquals(CountryIdentifierType.ISOAlpha2, CountryIdentifierType.valueOf("ISOAlpha2"));
            assertEquals(CountryIdentifierType.ISOAlpha3, CountryIdentifierType.valueOf("ISOAlpha3"));
            assertEquals(CountryIdentifierType.ISONumericUNM49, CountryIdentifierType.valueOf("ISONumericUNM49"));
        }

        private boolean containsEnum(CountryIdentifierType[] values, CountryIdentifierType target) {
            for (CountryIdentifierType value : values) {
                if (value == target) {
                    return true;
                }
            }
            return false;
        }
    }

    @Nested
    @DisplayName("CountryCodeType Tests")
    class CountryCodeTypeTest {

        @ParameterizedTest
        @EnumSource(CountryCodeType.class)
        @DisplayName("Should have valid enum values")
        void shouldHaveValidEnumValues(CountryCodeType type) {
            assertNotNull(type);
            assertNotNull(type.name());
            assertFalse(type.name().isEmpty());
        }

        @Test
        @DisplayName("Should contain expected enum values")
        void shouldContainExpectedEnumValues() {
            CountryCodeType[] values = CountryCodeType.values();
            assertEquals(1, values.length);
            assertEquals(CountryCodeType.ISO, values[0]);
        }

        @Test
        @DisplayName("Should support valueOf operations")
        void shouldSupportValueOfOperations() {
            assertEquals(CountryCodeType.ISO, CountryCodeType.valueOf("ISO"));
        }
    }

    @Nested
    @DisplayName("LocationIdentifierType Tests")
    class LocationIdentifierTypeTest {

        @ParameterizedTest
        @EnumSource(LocationIdentifierType.class)
        @DisplayName("Should have valid enum values")
        void shouldHaveValidEnumValues(LocationIdentifierType type) {
            assertNotNull(type);
            assertNotNull(type.name());
            assertFalse(type.name().isEmpty());
        }

        @Test
        @DisplayName("Should contain expected enum values")
        void shouldContainExpectedEnumValues() {
            LocationIdentifierType[] values = LocationIdentifierType.values();
            assertEquals(2, values.length);

            assertTrue(containsEnum(values, LocationIdentifierType.UNLOC));
            assertTrue(containsEnum(values, LocationIdentifierType.PartnerAlias));
        }

        @Test
        @DisplayName("Should support valueOf operations")
        void shouldSupportValueOfOperations() {
            assertEquals(LocationIdentifierType.UNLOC, LocationIdentifierType.valueOf("UNLOC"));
            assertEquals(LocationIdentifierType.PartnerAlias, LocationIdentifierType.valueOf("PartnerAlias"));
        }

        private boolean containsEnum(LocationIdentifierType[] values, LocationIdentifierType target) {
            for (LocationIdentifierType value : values) {
                if (value == target) {
                    return true;
                }
            }
            return false;
        }
    }

    @Nested
    @DisplayName("OwnerEntityType Tests")
    class OwnerEntityTypeTest {

        @ParameterizedTest
        @EnumSource(OwnerEntityType.class)
        @DisplayName("Should have valid enum values")
        void shouldHaveValidEnumValues(OwnerEntityType type) {
            assertNotNull(type);
            assertNotNull(type.name());
            assertFalse(type.name().isEmpty());
        }

        @Test
        @DisplayName("Should contain expected enum values")
        void shouldContainExpectedEnumValues() {
            OwnerEntityType[] values = OwnerEntityType.values();
            assertEquals(1, values.length);
            assertEquals(OwnerEntityType.PARTICIPANT, values[0]);
        }

        @Test
        @DisplayName("Should support valueOf operations")
        void shouldSupportValueOfOperations() {
            assertEquals(OwnerEntityType.PARTICIPANT, OwnerEntityType.valueOf("PARTICIPANT"));
        }
    }

    @Nested
    @DisplayName("ReferencedEntityType Tests")
    class ReferencedEntityTypeTest {

        @ParameterizedTest
        @EnumSource(ReferencedEntityType.class)
        @DisplayName("Should have valid enum values")
        void shouldHaveValidEnumValues(ReferencedEntityType type) {
            assertNotNull(type);
            assertNotNull(type.name());
            assertFalse(type.name().isEmpty());
        }

        @Test
        @DisplayName("Should contain expected enum values")
        void shouldContainExpectedEnumValues() {
            ReferencedEntityType[] values = ReferencedEntityType.values();
            assertEquals(2, values.length);

            assertTrue(containsEnum(values, ReferencedEntityType.PARTICIPANT));
            assertTrue(containsEnum(values, ReferencedEntityType.LOCATION));
        }

        @Test
        @DisplayName("Should support valueOf operations")
        void shouldSupportValueOfOperations() {
            assertEquals(ReferencedEntityType.PARTICIPANT, ReferencedEntityType.valueOf("PARTICIPANT"));
            assertEquals(ReferencedEntityType.LOCATION, ReferencedEntityType.valueOf("LOCATION"));
        }

        private boolean containsEnum(ReferencedEntityType[] values, ReferencedEntityType target) {
            for (ReferencedEntityType value : values) {
                if (value == target) {
                    return true;
                }
            }
            return false;
        }
    }
}
