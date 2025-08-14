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
 * Comprehensive test suite for ContainerType model class.
 * Tests serialization, deserialization, builder pattern, and data integrity.
 */
class ContainerTypeTest {

    @Test
    void testContainerTypeBuilderPattern() {
        // Given
        Date testDate = new Date();

        // When
        ContainerType containerType = ContainerType.builder()
                .id(1)
                .typeCode("20DV")
                .groupCode("DRY")
                .typeCategory(ContainerType.TYPE_CATEGORY_NOT_CONTROLLED)
                .description("20ft Dry Van")
                .shortDescription("20DV")
                .oogFlag(false)
                .listHeight("8'6\"")
                .height(8.5)
                .listLength("20'")
                .length(20.0)
                .listWidth("8'")
                .width(8.0)
                .spareIndicator(false)
                .nonStandardType("STANDARD")
                .displayFlag(true)
                .displayCategory("STANDARD")
                .statusCode(Status.Active)
                .teu(1.0)
                .lastModifiedDateUtc(testDate)
                .lastModifiedBy("system")
                .build();

        // Then
        assertNotNull(containerType);
        assertEquals(1, containerType.getId());
        assertEquals("20DV", containerType.getTypeCode());
        assertEquals("DRY", containerType.getGroupCode());
        assertEquals(ContainerType.TYPE_CATEGORY_NOT_CONTROLLED, containerType.getTypeCategory());
        assertEquals("20ft Dry Van", containerType.getDescription());
        assertEquals("20DV", containerType.getShortDescription());
        assertFalse(containerType.isOogFlag());
        assertEquals("8'6\"", containerType.getListHeight());
        assertEquals(8.5, containerType.getHeight());
        assertEquals("20'", containerType.getListLength());
        assertEquals(20.0, containerType.getLength());
        assertEquals("8'", containerType.getListWidth());
        assertEquals(8.0, containerType.getWidth());
        assertFalse(containerType.isSpareIndicator());
        assertEquals("STANDARD", containerType.getNonStandardType());
        assertTrue(containerType.isDisplayFlag());
        assertEquals("STANDARD", containerType.getDisplayCategory());
        assertEquals(Status.Active, containerType.getStatusCode());
        assertEquals(1.0, containerType.getTeu());
        assertEquals(testDate, containerType.getLastModifiedDateUtc());
        assertEquals("system", containerType.getLastModifiedBy());
    }

    @Test
    void testContainerTypeNoArgsConstructor() {
        // When
        ContainerType containerType = new ContainerType();

        // Then
        assertNotNull(containerType);
        assertEquals(0, containerType.getId());
        assertNull(containerType.getTypeCode());
        assertNull(containerType.getGroupCode());
        assertFalse(containerType.isOogFlag());
        assertFalse(containerType.isSpareIndicator());
        assertFalse(containerType.isDisplayFlag());
        assertEquals(0.0, containerType.getTeu());
    }

    @Test
    void testContainerTypeAllArgsConstructor() {
        // Given
        Date testDate = new Date();

        // When
        ContainerType containerType = new ContainerType(
                1, "40HC", "DRY", ContainerType.TYPE_CATEGORY_NOT_CONTROLLED,
                "40ft High Cube", "40HC", false, "9'6\"", 9.5,
                "40'", 40.0, "8'", 8.0, false, "STANDARD",
                true, "STANDARD", Status.Active, 2.0, testDate, "system"
        );

        // Then
        assertNotNull(containerType);
        assertEquals(1, containerType.getId());
        assertEquals("40HC", containerType.getTypeCode());
        assertEquals("40ft High Cube", containerType.getDescription());
        assertEquals(2.0, containerType.getTeu());
    }

    @ParameterizedTest
    @MethodSource("provideContainerTypeConstants")
    void testContainerTypeConstants(String constant, String expectedValue) {
        // Then
        assertEquals(expectedValue, constant);
    }

    private static Stream<Arguments> provideContainerTypeConstants() {
        return Stream.of(
                Arguments.of(ContainerType.TYPE_CATEGORY_REEFER, "Reefer"),
                Arguments.of(ContainerType.TYPE_CATEGORY_HYBRID, "Hybrid"),
                Arguments.of(ContainerType.TYPE_CATEGORY_NOT_CONTROLLED, "Not Controlled")
        );
    }

    @Test
    void testJsonSerialization() throws Exception {
        // Given
        Date testDate = new Date();
        ContainerType containerType = ContainerType.builder()
                .id(1)
                .typeCode("20RF")
                .typeCategory(ContainerType.TYPE_CATEGORY_REEFER)
                .description("20ft Reefer")
                .statusCode(Status.Active)
                .teu(1.0)
                .lastModifiedDateUtc(testDate)
                .lastModifiedBy("test-user")
                .build();

        // When
        String json = JsonSupport.toJson(containerType);
        ContainerType deserializedContainerType = JsonSupport.fromJson(json, ContainerType.class);

        // Then
        assertNotNull(json);
        assertNotNull(deserializedContainerType);
        assertEquals(containerType.getId(), deserializedContainerType.getId());
        assertEquals(containerType.getTypeCode(), deserializedContainerType.getTypeCode());
        assertEquals(containerType.getTypeCategory(), deserializedContainerType.getTypeCategory());
        assertEquals(containerType.getDescription(), deserializedContainerType.getDescription());
        assertEquals(containerType.getStatusCode(), deserializedContainerType.getStatusCode());
        assertEquals(containerType.getTeu(), deserializedContainerType.getTeu());
        assertEquals(containerType.getLastModifiedBy(), deserializedContainerType.getLastModifiedBy());
    }

    @Test
    void testJsonDeserializationWithUnknownProperties() throws Exception {
        // Given
        String jsonWithUnknownProperty = """
                {
                    "id": 1,
                    "typeCode": "20DV",
                    "description": "20ft Dry Van",
                    "unknownProperty": "this should be ignored",
                    "anotherUnknownField": 123
                }
                """;

        // When
        ContainerType containerType = JsonSupport.fromJson(jsonWithUnknownProperty, ContainerType.class);

        // Then
        assertNotNull(containerType);
        assertEquals(1, containerType.getId());
        assertEquals("20DV", containerType.getTypeCode());
        assertEquals("20ft Dry Van", containerType.getDescription());
    }

    @Test
    void testEqualsAndHashCode() {
        // Given
        Date testDate = new Date();
        ContainerType containerType1 = ContainerType.builder()
                .id(1)
                .typeCode("20DV")
                .description("20ft Dry Van")
                .teu(1.0)
                .lastModifiedDateUtc(testDate)
                .build();

        ContainerType containerType2 = ContainerType.builder()
                .id(1)
                .typeCode("20DV")
                .description("20ft Dry Van")
                .teu(1.0)
                .lastModifiedDateUtc(testDate)
                .build();

        ContainerType containerType3 = ContainerType.builder()
                .id(2)
                .typeCode("40HC")
                .description("40ft High Cube")
                .teu(2.0)
                .build();

        // Then
        assertEquals(containerType1, containerType2);
        assertEquals(containerType1.hashCode(), containerType2.hashCode());
        assertNotEquals(containerType1, containerType3);
        assertNotEquals(containerType1.hashCode(), containerType3.hashCode());
    }

    @Test
    void testToString() {
        // Given
        ContainerType containerType = ContainerType.builder()
                .id(1)
                .typeCode("20DV")
                .description("20ft Dry Van")
                .build();

        // When
        String toString = containerType.toString();

        // Then
        assertNotNull(toString);
        assertTrue(toString.contains("ContainerType"));
        assertTrue(toString.contains("typeCode=20DV"));
        assertTrue(toString.contains("description=20ft Dry Van"));
    }

    @ParameterizedTest
    @MethodSource("provideContainerTypesForValidation")
    void testContainerTypeValidation(String typeCode, String typeCategory, double teu, boolean expectedValid) {
        // Given
        ContainerType containerType = ContainerType.builder()
                .typeCode(typeCode)
                .typeCategory(typeCategory)
                .teu(teu)
                .build();

        // When/Then
        if (expectedValid) {
            assertNotNull(containerType.getTypeCode());
            assertTrue(containerType.getTeu() >= 0);
        } else {
            // Test negative TEU values or other invalid scenarios
            assertTrue(containerType.getTeu() < 0 || containerType.getTypeCode() == null);
        }
    }

    private static Stream<Arguments> provideContainerTypesForValidation() {
        return Stream.of(
                Arguments.of("20DV", ContainerType.TYPE_CATEGORY_NOT_CONTROLLED, 1.0, true),
                Arguments.of("40HC", ContainerType.TYPE_CATEGORY_NOT_CONTROLLED, 2.0, true),
                Arguments.of("20RF", ContainerType.TYPE_CATEGORY_REEFER, 1.0, true),
                Arguments.of(null, ContainerType.TYPE_CATEGORY_NOT_CONTROLLED, 1.0, false),
                Arguments.of("20DV", ContainerType.TYPE_CATEGORY_NOT_CONTROLLED, -1.0, false)
        );
    }
}
