package com.inttra.mercury.networkservices.referencedata.model;

import com.inttra.mercury.util.JsonSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Date;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive test suite for StatusEventCode model class.
 * Tests serialization, deserialization, builder pattern, and data integrity.
 */
class StatusEventCodeTest {
    
    @Test
    void testStatusEventCodeBuilderPattern() {
        // Given
        Date createdDate = new Date();
        Date modifiedDate = new Date();

        // When
        StatusEventCode statusEventCode = StatusEventCode.builder()
                .eventCode("LOAD")
                .description("Container loaded on vessel")
                .classifier("OPERATIONAL")
                .active(true)
                .createdDateUtc(createdDate)
                .createdBy("system")
                .lastModifiedDateUtc(modifiedDate)
                .lastModifiedBy("admin")
                .build();

        // Then
        assertNotNull(statusEventCode);
        assertEquals("LOAD", statusEventCode.getEventCode());
        assertEquals("Container loaded on vessel", statusEventCode.getDescription());
        assertEquals("OPERATIONAL", statusEventCode.getClassifier());
        assertTrue(statusEventCode.isActive());
        assertEquals(createdDate, statusEventCode.getCreatedDateUtc());
        assertEquals("system", statusEventCode.getCreatedBy());
        assertEquals(modifiedDate, statusEventCode.getLastModifiedDateUtc());
        assertEquals("admin", statusEventCode.getLastModifiedBy());
    }

    @Test
    void testStatusEventCodeNoArgsConstructor() {
        // When
        StatusEventCode statusEventCode = new StatusEventCode();

        // Then
        assertNotNull(statusEventCode);
        assertNull(statusEventCode.getEventCode());
        assertNull(statusEventCode.getDescription());
        assertNull(statusEventCode.getClassifier());
        assertFalse(statusEventCode.isActive());
        assertNull(statusEventCode.getCreatedDateUtc());
        assertNull(statusEventCode.getCreatedBy());
        assertNull(statusEventCode.getLastModifiedDateUtc());
        assertNull(statusEventCode.getLastModifiedBy());
    }

    @Test
    void testStatusEventCodeAllArgsConstructor() {
        // Given
        Date createdDate = new Date();
        Date modifiedDate = new Date();

        // When
        StatusEventCode statusEventCode = new StatusEventCode(
                "DISC", "Container discharged from vessel", "OPERATIONAL",
                true, createdDate, "system", modifiedDate, "admin"
        );

        // Then
        assertNotNull(statusEventCode);
        assertEquals("DISC", statusEventCode.getEventCode());
        assertEquals("Container discharged from vessel", statusEventCode.getDescription());
        assertEquals("OPERATIONAL", statusEventCode.getClassifier());
        assertTrue(statusEventCode.isActive());
        assertEquals(createdDate, statusEventCode.getCreatedDateUtc());
        assertEquals("system", statusEventCode.getCreatedBy());
        assertEquals(modifiedDate, statusEventCode.getLastModifiedDateUtc());
        assertEquals("admin", statusEventCode.getLastModifiedBy());
    }

    @ParameterizedTest
    @MethodSource("provideStatusEventCodeData")
    void testStatusEventCodeWithVariousData(String eventCode, String description, String classifier, boolean active) {
        // When
        StatusEventCode statusEventCode = StatusEventCode.builder()
                .eventCode(eventCode)
                .description(description)
                .classifier(classifier)
                .active(active)
                .build();

        // Then
        assertEquals(eventCode, statusEventCode.getEventCode());
        assertEquals(description, statusEventCode.getDescription());
        assertEquals(classifier, statusEventCode.getClassifier());
        assertEquals(active, statusEventCode.isActive());
    }

    private static Stream<Arguments> provideStatusEventCodeData() {
        return Stream.of(
                Arguments.of("LOAD", "Container loaded", "OPERATIONAL", true),
                Arguments.of("DISC", "Container discharged", "OPERATIONAL", true),
                Arguments.of("GATE", "Gate in/out", "TERMINAL", true),
                Arguments.of("STRP", "Stripped", "CARGO", false),
                Arguments.of("STUF", "Stuffed", "CARGO", true)
        );
    }

    @Test
    void testJsonSerialization() throws Exception {
        // Given
        Date testDate = new Date();
        StatusEventCode statusEventCode = StatusEventCode.builder()
                .eventCode("ARRI")
                .description("Arrival at destination")
                .classifier("MILESTONE")
                .active(true)
                .createdDateUtc(testDate)
                .createdBy("test-user")
                .lastModifiedDateUtc(testDate)
                .lastModifiedBy("test-admin")
                .build();

        // When
        String json = JsonSupport.toJson(statusEventCode);
        StatusEventCode deserializedStatusEventCode = JsonSupport.fromJson(json, StatusEventCode.class);

        // Then
        assertNotNull(json);
        assertNotNull(deserializedStatusEventCode);
        assertEquals(statusEventCode.getEventCode(), deserializedStatusEventCode.getEventCode());
        assertEquals(statusEventCode.getDescription(), deserializedStatusEventCode.getDescription());
        assertEquals(statusEventCode.getClassifier(), deserializedStatusEventCode.getClassifier());
        assertEquals(statusEventCode.isActive(), deserializedStatusEventCode.isActive());
        assertEquals(statusEventCode.getCreatedBy(), deserializedStatusEventCode.getCreatedBy());
        assertEquals(statusEventCode.getLastModifiedBy(), deserializedStatusEventCode.getLastModifiedBy());
    }

    @Test
    void testJsonDeserializationWithUnknownProperties() throws Exception {
        // Given
        String jsonWithUnknownProperty = """
                {
                    "eventCode": "TEST",
                    "description": "Test event",
                    "classifier": "TEST_CLASS",
                    "active": true,
                    "unknownProperty": "this should be ignored",
                    "extraField": {"nested": "value"}
                }
                """;

        // When
        StatusEventCode statusEventCode = JsonSupport.fromJson(jsonWithUnknownProperty, StatusEventCode.class);

        // Then
        assertNotNull(statusEventCode);
        assertEquals("TEST", statusEventCode.getEventCode());
        assertEquals("Test event", statusEventCode.getDescription());
        assertEquals("TEST_CLASS", statusEventCode.getClassifier());
        assertTrue(statusEventCode.isActive());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void testActiveFlag(boolean activeValue) {
        // When
        StatusEventCode statusEventCode = StatusEventCode.builder()
                .eventCode("TEST")
                .active(activeValue)
                .build();

        // Then
        assertEquals(activeValue, statusEventCode.isActive());
    }

    @Test
    void testEqualsAndHashCode() {
        // Given
        Date testDate = new Date();
        StatusEventCode statusEventCode1 = StatusEventCode.builder()
                .eventCode("LOAD")
                .description("Container loaded")
                .classifier("OPERATIONAL")
                .active(true)
                .createdDateUtc(testDate)
                .build();

        StatusEventCode statusEventCode2 = StatusEventCode.builder()
                .eventCode("LOAD")
                .description("Container loaded")
                .classifier("OPERATIONAL")
                .active(true)
                .createdDateUtc(testDate)
                .build();

        StatusEventCode statusEventCode3 = StatusEventCode.builder()
                .eventCode("DISC")
                .description("Container discharged")
                .classifier("OPERATIONAL")
                .active(true)
                .build();

        // Then
        assertEquals(statusEventCode1, statusEventCode2);
        assertEquals(statusEventCode1.hashCode(), statusEventCode2.hashCode());
        assertNotEquals(statusEventCode1, statusEventCode3);
        assertNotEquals(statusEventCode1.hashCode(), statusEventCode3.hashCode());
    }

    @Test
    void testToString() {
        // Given
        StatusEventCode statusEventCode = StatusEventCode.builder()
                .eventCode("LOAD")
                .description("Container loaded")
                .classifier("OPERATIONAL")
                .build();

        // When
        String toString = statusEventCode.toString();

        // Then
        assertNotNull(toString);
        assertTrue(toString.contains("StatusEventCode"));
        assertTrue(toString.contains("eventCode=LOAD"));
        assertTrue(toString.contains("description=Container loaded"));
        assertTrue(toString.contains("classifier=OPERATIONAL"));
    }

    @Test
    void testStatusEventCodeWithNullValues() {
        // When
        StatusEventCode statusEventCode = StatusEventCode.builder()
                .eventCode(null)
                .description(null)
                .classifier(null)
                .createdBy(null)
                .lastModifiedBy(null)
                .build();

        // Then
        assertNotNull(statusEventCode);
        assertNull(statusEventCode.getEventCode());
        assertNull(statusEventCode.getDescription());
        assertNull(statusEventCode.getClassifier());
        assertNull(statusEventCode.getCreatedBy());
        assertNull(statusEventCode.getLastModifiedBy());
        assertFalse(statusEventCode.isActive()); // default boolean value
    }

    @Test
    void testStatusEventCodeWithEmptyStrings() {
        // When
        StatusEventCode statusEventCode = StatusEventCode.builder()
                .eventCode("")
                .description("")
                .classifier("")
                .createdBy("")
                .lastModifiedBy("")
                .build();

        // Then
        assertNotNull(statusEventCode);
        assertEquals("", statusEventCode.getEventCode());
        assertEquals("", statusEventCode.getDescription());
        assertEquals("", statusEventCode.getClassifier());
        assertEquals("", statusEventCode.getCreatedBy());
        assertEquals("", statusEventCode.getLastModifiedBy());
    }

    @Test
    void testJsonDateFormat() throws Exception {
        // Given
        String jsonWithFormattedDates = """
                {
                    "eventCode": "TEST",
                    "description": "Test event",
                    "active": true,
                    "createdDateUtc": "2023-12-01 10:30:00",
                    "lastModifiedDateUtc": "2023-12-02 15:45:30"
                }
                """;

        // When
        StatusEventCode statusEventCode = JsonSupport.fromJson(jsonWithFormattedDates, StatusEventCode.class);

        // Then
        assertNotNull(statusEventCode);
        assertEquals("TEST", statusEventCode.getEventCode());
        assertNotNull(statusEventCode.getCreatedDateUtc());
        assertNotNull(statusEventCode.getLastModifiedDateUtc());
    }
}
