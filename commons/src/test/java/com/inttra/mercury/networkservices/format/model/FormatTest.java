package com.inttra.mercury.networkservices.format.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Date;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive test suite for Format model class.
 *
 * This test class validates the Format model's behavior including:
 * - Lombok-generated methods (getters, setters, constructors)
 * - Jackson JSON serialization/deserialization
 * - Builder pattern functionality
 * - Data integrity and validation
 * - Edge cases and boundary conditions
 */
@DisplayName("Format Model Tests")
class FormatTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Should create Format with no-args constructor")
    void shouldCreateFormatWithNoArgsConstructor() {
        // Act
        Format format = new Format();

        // Assert
        assertNotNull(format);
        assertEquals(0, format.getId());
        assertNull(format.getCode());
        assertNull(format.getFormat());
        assertNull(format.getDirectionCode());
        assertNull(format.getEnvelopeCode());
        assertNull(format.getContextCode());
        assertNull(format.getDescription());
        assertNull(format.getEnvelopeVersion());
        assertNull(format.getInttraVersion());
        assertFalse(format.isGrouped());
        assertFalse(format.isActive());
        assertNull(format.getCreatedDateUtc());
        assertNull(format.getCreatedBy());
        assertNull(format.getLastModifiedDateUtc());
        assertNull(format.getLastModifiedBy());
    }

    @Test
    @DisplayName("Should create Format with all-args constructor")
    void shouldCreateFormatWithAllArgsConstructor() {
        // Arrange
        Date createdDate = new Date();
        Date modifiedDate = new Date();

        // Act
        Format format = new Format(
            1,
            "TEST_CODE",
            "TEST_FORMAT",
            "INBOUND",
            "ENV001",
            "CTX001",
            "Test Description",
            "1.0",
            "2.0",
            true,
            true,
            createdDate,
            "testUser",
            modifiedDate,
            "modifyUser"
        );

        // Assert
        assertEquals(1, format.getId());
        assertEquals("TEST_CODE", format.getCode());
        assertEquals("TEST_FORMAT", format.getFormat());
        assertEquals("INBOUND", format.getDirectionCode());
        assertEquals("ENV001", format.getEnvelopeCode());
        assertEquals("CTX001", format.getContextCode());
        assertEquals("Test Description", format.getDescription());
        assertEquals("1.0", format.getEnvelopeVersion());
        assertEquals("2.0", format.getInttraVersion());
        assertTrue(format.isGrouped());
        assertTrue(format.isActive());
        assertEquals(createdDate, format.getCreatedDateUtc());
        assertEquals("testUser", format.getCreatedBy());
        assertEquals(modifiedDate, format.getLastModifiedDateUtc());
        assertEquals("modifyUser", format.getLastModifiedBy());
    }

    @Test
    @DisplayName("Should create Format using builder pattern")
    void shouldCreateFormatWithBuilder() {
        // Arrange
        Date testDate = new Date();

        // Act
        Format format = Format.builder()
            .id(100)
            .code("BUILDER_CODE")
            .format("BUILDER_FORMAT")
            .directionCode("OUTBOUND")
            .envelopeCode("ENV002")
            .contextCode("CTX002")
            .description("Builder Test Description")
            .envelopeVersion("2.0")
            .inttraVersion("3.0")
            .grouped(false)
            .active(true)
            .createdDateUtc(testDate)
            .createdBy("builderUser")
            .lastModifiedDateUtc(testDate)
            .lastModifiedBy("builderModifier")
            .build();

        // Assert
        assertEquals(100, format.getId());
        assertEquals("BUILDER_CODE", format.getCode());
        assertEquals("BUILDER_FORMAT", format.getFormat());
        assertEquals("OUTBOUND", format.getDirectionCode());
        assertEquals("ENV002", format.getEnvelopeCode());
        assertEquals("CTX002", format.getContextCode());
        assertEquals("Builder Test Description", format.getDescription());
        assertEquals("2.0", format.getEnvelopeVersion());
        assertEquals("3.0", format.getInttraVersion());
        assertFalse(format.isGrouped());
        assertTrue(format.isActive());
        assertEquals(testDate, format.getCreatedDateUtc());
        assertEquals("builderUser", format.getCreatedBy());
        assertEquals(testDate, format.getLastModifiedDateUtc());
        assertEquals("builderModifier", format.getLastModifiedBy());
    }

    @ParameterizedTest
    @MethodSource("provideFormatTestData")
    @DisplayName("Should handle various format configurations")
    void shouldHandleVariousFormatConfigurations(int id, String code, String format,
                                                String directionCode, boolean grouped, boolean active) {
        // Act
        Format formatObj = Format.builder()
            .id(id)
            .code(code)
            .format(format)
            .directionCode(directionCode)
            .grouped(grouped)
            .active(active)
            .build();

        // Assert
        assertEquals(id, formatObj.getId());
        assertEquals(code, formatObj.getCode());
        assertEquals(format, formatObj.getFormat());
        assertEquals(directionCode, formatObj.getDirectionCode());
        assertEquals(grouped, formatObj.isGrouped());
        assertEquals(active, formatObj.isActive());
    }

    private static Stream<Arguments> provideFormatTestData() {
        return Stream.of(
            Arguments.of(1, "XML_INBOUND", "XML", "INBOUND", true, true),
            Arguments.of(2, "JSON_OUTBOUND", "JSON", "OUTBOUND", false, true),
            Arguments.of(3, "EDI_BIDIRECTIONAL", "EDI", "BOTH", true, false),
            Arguments.of(0, "", "", "", false, false),
            Arguments.of(-1, "NEGATIVE_ID", "TEST", "UNKNOWN", true, true),
            Arguments.of(999999, "LARGE_ID", "LARGE", "TEST", false, false)
        );
    }

    @Test
    @DisplayName("Should serialize and deserialize Format to/from JSON correctly")
    void shouldSerializeAndDeserializeJson() throws Exception {
        // Arrange
        Date testDate = new Date();
        Format originalFormat = Format.builder()
            .id(123)
            .code("JSON_TEST")
            .format("JSON")
            .directionCode("INBOUND")
            .envelopeCode("ENV123")
            .contextCode("CTX123")
            .description("JSON Serialization Test")
            .envelopeVersion("1.5")
            .inttraVersion("2.5")
            .grouped(true)
            .active(true)
            .createdDateUtc(testDate)
            .createdBy("jsonUser")
            .lastModifiedDateUtc(testDate)
            .lastModifiedBy("jsonModifier")
            .build();

        // Act - Serialize to JSON
        String json = objectMapper.writeValueAsString(originalFormat);

        // Assert - JSON should not be null or empty
        assertNotNull(json);
        assertFalse(json.trim().isEmpty());
        assertTrue(json.contains("JSON_TEST"));
        assertTrue(json.contains("JSON"));

        // Act - Deserialize from JSON
        Format deserializedFormat = objectMapper.readValue(json, Format.class);

        // Assert - All fields should match
        assertEquals(originalFormat.getId(), deserializedFormat.getId());
        assertEquals(originalFormat.getCode(), deserializedFormat.getCode());
        assertEquals(originalFormat.getFormat(), deserializedFormat.getFormat());
        assertEquals(originalFormat.getDirectionCode(), deserializedFormat.getDirectionCode());
        assertEquals(originalFormat.getEnvelopeCode(), deserializedFormat.getEnvelopeCode());
        assertEquals(originalFormat.getContextCode(), deserializedFormat.getContextCode());
        assertEquals(originalFormat.getDescription(), deserializedFormat.getDescription());
        assertEquals(originalFormat.getEnvelopeVersion(), deserializedFormat.getEnvelopeVersion());
        assertEquals(originalFormat.getInttraVersion(), deserializedFormat.getInttraVersion());
        assertEquals(originalFormat.isGrouped(), deserializedFormat.isGrouped());
        assertEquals(originalFormat.isActive(), deserializedFormat.isActive());
        assertEquals(originalFormat.getCreatedBy(), deserializedFormat.getCreatedBy());
        assertEquals(originalFormat.getLastModifiedBy(), deserializedFormat.getLastModifiedBy());
    }

    @Test
    @DisplayName("Should ignore unknown JSON properties")
    void shouldIgnoreUnknownJsonProperties() throws Exception {
        // Arrange - JSON with unknown properties
        String jsonWithUnknownProps = """
            {
                "id": 456,
                "code": "IGNORE_TEST",
                "format": "XML",
                "directionCode": "OUTBOUND",
                "unknownProperty1": "should be ignored",
                "unknownProperty2": 123,
                "unknownNestedObject": {
                    "nested": "value"
                },
                "active": true
            }
            """;

        // Act
        Format format = objectMapper.readValue(jsonWithUnknownProps, Format.class);

        // Assert - Known properties should be populated, unknown ones ignored
        assertEquals(456, format.getId());
        assertEquals("IGNORE_TEST", format.getCode());
        assertEquals("XML", format.getFormat());
        assertEquals("OUTBOUND", format.getDirectionCode());
        assertTrue(format.isActive());
        // Unknown properties should not cause errors due to @JsonIgnoreProperties(ignoreUnknown = true)
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "NULL_CODE", "VERY_LONG_CODE_THAT_EXCEEDS_NORMAL_LENGTH_LIMITS"})
    @DisplayName("Should handle various code values including edge cases")
    void shouldHandleVariousCodeValues(String code) {
        // Act
        Format format = Format.builder()
            .id(1)
            .code(code)
            .format("TEST")
            .active(true)
            .build();

        // Assert
        assertEquals(code, format.getCode());
        assertEquals("TEST", format.getFormat());
        assertTrue(format.isActive());
    }

    @Test
    @DisplayName("Should demonstrate equals and hashCode behavior")
    void shouldDemonstrateEqualsAndHashCodeBehavior() {
        // Arrange
        Date testDate = new Date();

        Format format1 = Format.builder()
            .id(1)
            .code("TEST")
            .format("XML")
            .active(true)
            .createdDateUtc(testDate)
            .build();

        Format format2 = Format.builder()
            .id(1)
            .code("TEST")
            .format("XML")
            .active(true)
            .createdDateUtc(testDate)
            .build();

        Format format3 = Format.builder()
            .id(2)
            .code("DIFFERENT")
            .format("JSON")
            .active(false)
            .build();

        // Assert - Lombok @Data generates equals and hashCode
        assertEquals(format1, format2);
        assertEquals(format1.hashCode(), format2.hashCode());
        assertNotEquals(format1, format3);
        assertNotEquals(format1.hashCode(), format3.hashCode());
    }

    @Test
    @DisplayName("Should generate meaningful toString representation")
    void shouldGenerateMeaningfulToString() {
        // Arrange
        Format format = Format.builder()
            .id(999)
            .code("TOSTRING_TEST")
            .format("JSON")
            .directionCode("INBOUND")
            .active(true)
            .grouped(false)
            .description("ToString Test Description")
            .build();

        // Act
        String toString = format.toString();

        // Assert - Lombok @Data generates toString with all fields
        assertNotNull(toString);
        assertTrue(toString.contains("999"));
        assertTrue(toString.contains("TOSTRING_TEST"));
        assertTrue(toString.contains("JSON"));
        assertTrue(toString.contains("INBOUND"));
        assertTrue(toString.contains("ToString Test Description"));
        assertTrue(toString.contains("Format("));
    }

    @Test
    @DisplayName("Should handle boolean field edge cases")
    void shouldHandleBooleanFieldEdgeCases() {
        // Test all boolean combinations
        Format format1 = Format.builder().grouped(true).active(true).build();
        Format format2 = Format.builder().grouped(true).active(false).build();
        Format format3 = Format.builder().grouped(false).active(true).build();
        Format format4 = Format.builder().grouped(false).active(false).build();

        assertTrue(format1.isGrouped() && format1.isActive());
        assertTrue(format2.isGrouped() && !format2.isActive());
        assertTrue(!format3.isGrouped() && format3.isActive());
        assertTrue(!format4.isGrouped() && !format4.isActive());
    }

    @Test
    @DisplayName("Should handle date fields correctly")
    void shouldHandleDateFieldsCorrectly() {
        // Arrange
        Date pastDate = new Date(System.currentTimeMillis() - 86400000); // 1 day ago
        Date futureDate = new Date(System.currentTimeMillis() + 86400000); // 1 day from now

        // Act
        Format format = Format.builder()
            .createdDateUtc(pastDate)
            .lastModifiedDateUtc(futureDate)
            .build();

        // Assert
        assertEquals(pastDate, format.getCreatedDateUtc());
        assertEquals(futureDate, format.getLastModifiedDateUtc());
        assertTrue(format.getLastModifiedDateUtc().after(format.getCreatedDateUtc()));
    }

    @Test
    @DisplayName("Should handle null date fields")
    void shouldHandleNullDateFields() {
        // Act
        Format format = Format.builder()
            .id(1)
            .code("NULL_DATES")
            .createdDateUtc(null)
            .lastModifiedDateUtc(null)
            .build();

        // Assert
        assertNull(format.getCreatedDateUtc());
        assertNull(format.getLastModifiedDateUtc());
    }

    @ParameterizedTest
    @ValueSource(ints = {Integer.MIN_VALUE, -1, 0, 1, 100, 999999, Integer.MAX_VALUE})
    @DisplayName("Should handle various ID values including boundary values")
    void shouldHandleVariousIdValues(int id) {
        // Act
        Format format = Format.builder()
            .id(id)
            .code("ID_TEST")
            .build();

        // Assert
        assertEquals(id, format.getId());
        assertEquals("ID_TEST", format.getCode());
    }

    @Test
    @DisplayName("Should maintain data integrity when modifying fields")
    void shouldMaintainDataIntegrityWhenModifyingFields() {
        // Arrange
        Format format = new Format();

        // Act - Set fields using setters
        format.setId(500);
        format.setCode("INTEGRITY_TEST");
        format.setFormat("EDI");
        format.setDirectionCode("BIDIRECTIONAL");
        format.setActive(true);
        format.setGrouped(false);
        format.setDescription("Data Integrity Test");

        // Assert
        assertEquals(500, format.getId());
        assertEquals("INTEGRITY_TEST", format.getCode());
        assertEquals("EDI", format.getFormat());
        assertEquals("BIDIRECTIONAL", format.getDirectionCode());
        assertTrue(format.isActive());
        assertFalse(format.isGrouped());
        assertEquals("Data Integrity Test", format.getDescription());
    }
}
