package com.inttra.mercury.networkservices.referencedata.model;

import com.inttra.mercury.util.JsonSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Date;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive test suite for PackageType model class.
 * Tests serialization, deserialization, builder pattern, and data integrity.
 */
class PackageTypeTest {

    @Test
    void testPackageTypeBuilderPattern() {
        // Given
        Date testDate = new Date();

        // When
        PackageType packageType = PackageType.builder()
                .id(1)
                .standardName("Case")
                .shortName("CS")
                .description("Standard shipping case")
                .edifactCode("CS")
                .x12Code("CA")
                .xmlCode("CASE")
                .statusCode(Status.Active)
                .lastModifiedDateUtc(testDate)
                .lastModifiedBy("system")
                .build();

        // Then
        assertNotNull(packageType);
        assertEquals(1, packageType.getId());
        assertEquals("Case", packageType.getStandardName());
        assertEquals("CS", packageType.getShortName());
        assertEquals("Standard shipping case", packageType.getDescription());
        assertEquals("CS", packageType.getEdifactCode());
        assertEquals("CA", packageType.getX12Code());
        assertEquals("CASE", packageType.getXmlCode());
        assertEquals(Status.Active, packageType.getStatusCode());
        assertEquals(testDate, packageType.getLastModifiedDateUtc());
        assertEquals("system", packageType.getLastModifiedBy());
    }

    @Test
    void testPackageTypeNoArgsConstructor() {
        // When
        PackageType packageType = new PackageType();

        // Then
        assertNotNull(packageType);
        assertEquals(0, packageType.getId());
        assertNull(packageType.getStandardName());
        assertNull(packageType.getShortName());
        assertNull(packageType.getDescription());
        assertNull(packageType.getEdifactCode());
        assertNull(packageType.getX12Code());
        assertNull(packageType.getXmlCode());
        assertNull(packageType.getStatusCode());
        assertNull(packageType.getLastModifiedDateUtc());
        assertNull(packageType.getLastModifiedBy());
    }

    @Test
    void testPackageTypeAllArgsConstructor() {
        // Given
        Date testDate = new Date();

        // When
        PackageType packageType = new PackageType(
                2, "Pallet", "PL", "Standard pallet", "PL", "PL", "PALLET",
                Status.Active, testDate, "admin"
        );

        // Then
        assertNotNull(packageType);
        assertEquals(2, packageType.getId());
        assertEquals("Pallet", packageType.getStandardName());
        assertEquals("PL", packageType.getShortName());
        assertEquals("Standard pallet", packageType.getDescription());
        assertEquals("PL", packageType.getEdifactCode());
        assertEquals("PL", packageType.getX12Code());
        assertEquals("PALLET", packageType.getXmlCode());
        assertEquals(Status.Active, packageType.getStatusCode());
        assertEquals(testDate, packageType.getLastModifiedDateUtc());
        assertEquals("admin", packageType.getLastModifiedBy());
    }

    @ParameterizedTest
    @MethodSource("providePackageTypeData")
    void testPackageTypeWithVariousData(String standardName, String shortName, String edifactCode, String x12Code, String xmlCode, Status status) {
        // When
        PackageType packageType = PackageType.builder()
                .standardName(standardName)
                .shortName(shortName)
                .edifactCode(edifactCode)
                .x12Code(x12Code)
                .xmlCode(xmlCode)
                .statusCode(status)
                .build();

        // Then
        assertEquals(standardName, packageType.getStandardName());
        assertEquals(shortName, packageType.getShortName());
        assertEquals(edifactCode, packageType.getEdifactCode());
        assertEquals(x12Code, packageType.getX12Code());
        assertEquals(xmlCode, packageType.getXmlCode());
        assertEquals(status, packageType.getStatusCode());
    }

    private static Stream<Arguments> providePackageTypeData() {
        return Stream.of(
                Arguments.of("Case", "CS", "CS", "CA", "CASE", Status.Active),
                Arguments.of("Pallet", "PL", "PL", "PL", "PALLET", Status.Active),
                Arguments.of("Drum", "DR", "DR", "DM", "DRUM", Status.Inactive),
                Arguments.of("Box", "BX", "BX", "BX", "BOX", Status.Active),
                Arguments.of("Bag", "BG", "BG", "BG", "BAG", Status.Active)
        );
    }

    @Test
    void testJsonSerialization() throws Exception {
        // Given
        Date testDate = new Date();
        PackageType packageType = PackageType.builder()
                .id(5)
                .standardName("Container")
                .shortName("CT")
                .description("Shipping container")
                .edifactCode("CT")
                .x12Code("CN")
                .xmlCode("CONTAINER")
                .statusCode(Status.Active)
                .lastModifiedDateUtc(testDate)
                .lastModifiedBy("test-user")
                .build();

        // When
        String json = JsonSupport.toJson(packageType);
        PackageType deserializedPackageType = JsonSupport.fromJson(json, PackageType.class);

        // Then
        assertNotNull(json);
        assertNotNull(deserializedPackageType);
        assertEquals(packageType.getId(), deserializedPackageType.getId());
        assertEquals(packageType.getStandardName(), deserializedPackageType.getStandardName());
        assertEquals(packageType.getShortName(), deserializedPackageType.getShortName());
        assertEquals(packageType.getDescription(), deserializedPackageType.getDescription());
        assertEquals(packageType.getEdifactCode(), deserializedPackageType.getEdifactCode());
        assertEquals(packageType.getX12Code(), deserializedPackageType.getX12Code());
        assertEquals(packageType.getXmlCode(), deserializedPackageType.getXmlCode());
        assertEquals(packageType.getStatusCode(), deserializedPackageType.getStatusCode());
        assertEquals(packageType.getLastModifiedBy(), deserializedPackageType.getLastModifiedBy());
    }

    @Test
    void testJsonDeserializationWithUnknownProperties() throws Exception {
        // Given
        String jsonWithUnknownProperty = """
                {
                    "id": 1,
                    "standardName": "Case",
                    "shortName": "CS",
                    "description": "Standard case",
                    "edifactCode": "CS",
                    "x12Code": "CA",
                    "xmlCode": "CASE",
                    "statusCode": "Active",
                    "unknownProperty": "this should be ignored",
                    "extraField": {"nested": "value"}
                }
                """;

        // When
        PackageType packageType = JsonSupport.fromJson(jsonWithUnknownProperty, PackageType.class);

        // Then
        assertNotNull(packageType);
        assertEquals(1, packageType.getId());
        assertEquals("Case", packageType.getStandardName());
        assertEquals("CS", packageType.getShortName());
        assertEquals("Standard case", packageType.getDescription());
        assertEquals("CS", packageType.getEdifactCode());
        assertEquals("CA", packageType.getX12Code());
        assertEquals("CASE", packageType.getXmlCode());
        assertEquals(Status.Active, packageType.getStatusCode());
    }

    @Test
    void testEqualsAndHashCode() {
        // Given
        Date testDate = new Date();
        PackageType packageType1 = PackageType.builder()
                .id(1)
                .standardName("Case")
                .edifactCode("CS")
                .statusCode(Status.Active)
                .lastModifiedDateUtc(testDate)
                .build();

        PackageType packageType2 = PackageType.builder()
                .id(1)
                .standardName("Case")
                .edifactCode("CS")
                .statusCode(Status.Active)
                .lastModifiedDateUtc(testDate)
                .build();

        PackageType packageType3 = PackageType.builder()
                .id(2)
                .standardName("Pallet")
                .edifactCode("PL")
                .statusCode(Status.Inactive)
                .build();

        // Then
        assertEquals(packageType1, packageType2);
        assertEquals(packageType1.hashCode(), packageType2.hashCode());
        assertNotEquals(packageType1, packageType3);
        assertNotEquals(packageType1.hashCode(), packageType3.hashCode());
    }

    @Test
    void testToString() {
        // Given
        PackageType packageType = PackageType.builder()
                .id(1)
                .standardName("Case")
                .shortName("CS")
                .edifactCode("CS")
                .build();

        // When
        String toString = packageType.toString();

        // Then
        assertNotNull(toString);
        assertTrue(toString.contains("PackageType"));
        assertTrue(toString.contains("standardName=Case"));
        assertTrue(toString.contains("shortName=CS"));
        assertTrue(toString.contains("edifactCode=CS"));
    }

    @Test
    void testPackageTypeWithNullValues() {
        // When
        PackageType packageType = PackageType.builder()
                .standardName(null)
                .shortName(null)
                .description(null)
                .edifactCode(null)
                .x12Code(null)
                .xmlCode(null)
                .statusCode(null)
                .lastModifiedBy(null)
                .build();

        // Then
        assertNotNull(packageType);
        assertNull(packageType.getStandardName());
        assertNull(packageType.getShortName());
        assertNull(packageType.getDescription());
        assertNull(packageType.getEdifactCode());
        assertNull(packageType.getX12Code());
        assertNull(packageType.getXmlCode());
        assertNull(packageType.getStatusCode());
        assertNull(packageType.getLastModifiedBy());
        assertEquals(0, packageType.getId()); // default int value
    }

    @Test
    void testPackageTypeWithEmptyStrings() {
        // When
        PackageType packageType = PackageType.builder()
                .standardName("")
                .shortName("")
                .description("")
                .edifactCode("")
                .x12Code("")
                .xmlCode("")
                .lastModifiedBy("")
                .build();

        // Then
        assertNotNull(packageType);
        assertEquals("", packageType.getStandardName());
        assertEquals("", packageType.getShortName());
        assertEquals("", packageType.getDescription());
        assertEquals("", packageType.getEdifactCode());
        assertEquals("", packageType.getX12Code());
        assertEquals("", packageType.getXmlCode());
        assertEquals("", packageType.getLastModifiedBy());
    }

    @ParameterizedTest
    @MethodSource("provideStatusValues")
    void testPackageTypeWithDifferentStatuses(Status status) {
        // When
        PackageType packageType = PackageType.builder()
                .standardName("Test Package")
                .statusCode(status)
                .build();

        // Then
        assertEquals(status, packageType.getStatusCode());
    }

    private static Stream<Arguments> provideStatusValues() {
        return Stream.of(
                Arguments.of(Status.Active),
                Arguments.of(Status.Inactive)
        );
    }
}
