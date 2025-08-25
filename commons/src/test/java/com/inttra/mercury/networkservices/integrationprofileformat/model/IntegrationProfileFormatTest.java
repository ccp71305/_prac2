package com.inttra.mercury.networkservices.integrationprofileformat.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("IntegrationProfileFormat Model Tests")
class IntegrationProfileFormatTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Should create IntegrationProfileFormat with builder pattern")
    void shouldCreateIntegrationProfileFormatWithBuilder() {
        // Given
        int integrationProfileFormatId = 1;
        Integer integrationProfileId = 100;
        int formatId = 5;
        String formatCode = "EDI_X12";
        String format = "EDI";
        String archiveFormatType = "ZIP";
        String envelopeVersion = "v1.0";
        String directionCode = "INBOUND";
        String transformer = "EDITransformer";
        Boolean active = true;
        List<IntegrationProfileFormatAttribute> attributes = Arrays.asList(
            IntegrationProfileFormatAttribute.builder().code("receiverEDIId").value("RECEIVER_123").build(),
            IntegrationProfileFormatAttribute.builder().code("transactionsPerFile").value("10").build()
        );
        String createdBy = "test_user";
        String createdDateUtc = "2023-01-01 12:00:00";
        String lastModifiedBy = "modifier_user";
        String lastModifiedByDateUtc = "2023-01-02 15:30:00";

        // When
        IntegrationProfileFormat profileFormat = IntegrationProfileFormat.builder()
                .integrationProfileFormatId(integrationProfileFormatId)
                .integrationProfileId(integrationProfileId)
                .formatId(formatId)
                .formatCode(formatCode)
                .format(format)
                .archiveFormatType(archiveFormatType)
                .envelopeVersion(envelopeVersion)
                .directionCode(directionCode)
                .transformer(transformer)
                .active(active)
                .integrationProfileFormatAttributes(attributes)
                .createdBy(createdBy)
                .createdDateUtc(createdDateUtc)
                .lastModifiedBy(lastModifiedBy)
                .lastModifiedByDateUtc(lastModifiedByDateUtc)
                .build();

        // Then
        assertEquals(integrationProfileFormatId, profileFormat.getIntegrationProfileFormatId());
        assertEquals(integrationProfileId, profileFormat.getIntegrationProfileId());
        assertEquals(formatId, profileFormat.getFormatId());
        assertEquals(formatCode, profileFormat.getFormatCode());
        assertEquals(format, profileFormat.getFormat());
        assertEquals(archiveFormatType, profileFormat.getArchiveFormatType());
        assertEquals(envelopeVersion, profileFormat.getEnvelopeVersion());
        assertEquals(directionCode, profileFormat.getDirectionCode());
        assertEquals(transformer, profileFormat.getTransformer());
        assertEquals(active, profileFormat.getActive());
        assertEquals(attributes, profileFormat.getIntegrationProfileFormatAttributes());
        assertEquals(createdBy, profileFormat.getCreatedBy());
        assertEquals(createdDateUtc, profileFormat.getCreatedDateUtc());
        assertEquals(lastModifiedBy, profileFormat.getLastModifiedBy());
        assertEquals(lastModifiedByDateUtc, profileFormat.getLastModifiedByDateUtc());
    }

    @Test
    @DisplayName("Should create IntegrationProfileFormat with no-args constructor")
    void shouldCreateIntegrationProfileFormatWithNoArgsConstructor() {
        // When
        IntegrationProfileFormat profileFormat = new IntegrationProfileFormat();

        // Then
        assertNotNull(profileFormat);
        assertEquals(0, profileFormat.getIntegrationProfileFormatId());
        assertNull(profileFormat.getIntegrationProfileId());
        assertEquals(0, profileFormat.getFormatId());
        assertNull(profileFormat.getFormatCode());
        assertNull(profileFormat.getFormat());
        assertNull(profileFormat.getArchiveFormatType());
        assertNull(profileFormat.getEnvelopeVersion());
        assertNull(profileFormat.getDirectionCode());
        assertNull(profileFormat.getTransformer());
        assertNull(profileFormat.getActive());
        assertNull(profileFormat.getIntegrationProfileFormatAttributes());
        assertNull(profileFormat.getCreatedBy());
        assertNull(profileFormat.getCreatedDateUtc());
        assertNull(profileFormat.getLastModifiedBy());
        assertNull(profileFormat.getLastModifiedByDateUtc());
    }

    @ParameterizedTest
    @MethodSource("provideProfileFormatData")
    @DisplayName("Should handle various profile format data combinations")
    void shouldHandleVariousProfileFormatDataCombinations(int formatId, Integer profileId, String format,
                                                         String envelopeVersion, Boolean active) {
        // When
        IntegrationProfileFormat profileFormat = IntegrationProfileFormat.builder()
                .integrationProfileFormatId(1)
                .integrationProfileId(profileId)
                .formatId(formatId)
                .format(format)
                .envelopeVersion(envelopeVersion)
                .active(active)
                .build();

        // Then
        assertEquals(1, profileFormat.getIntegrationProfileFormatId());
        assertEquals(profileId, profileFormat.getIntegrationProfileId());
        assertEquals(formatId, profileFormat.getFormatId());
        assertEquals(format, profileFormat.getFormat());
        assertEquals(envelopeVersion, profileFormat.getEnvelopeVersion());
        assertEquals(active, profileFormat.getActive());
    }

    @Test
    @DisplayName("Should retrieve receiver EDI ID from attributes correctly")
    void shouldRetrieveReceiverEDIIdFromAttributesCorrectly() {
        // Given
        List<IntegrationProfileFormatAttribute> attributes = Arrays.asList(
            IntegrationProfileFormatAttribute.builder().code("receiverEDIId").value("RECEIVER_EDI_123").build(),
            IntegrationProfileFormatAttribute.builder().code("transactionsPerFile").value("5").build()
        );

        IntegrationProfileFormat profileFormat = IntegrationProfileFormat.builder()
                .integrationProfileFormatAttributes(attributes)
                .build();

        // When
        String receiverEdiId = profileFormat.getReceiverEdiId();

        // Then - Now that the bug is fixed, this should work correctly
        assertEquals("RECEIVER_EDI_123", receiverEdiId);
    }

    @Test
    @DisplayName("Should retrieve transactions per file from attributes correctly")
    void shouldRetrieveTransactionsPerFileFromAttributesCorrectly() {
        // Given
        List<IntegrationProfileFormatAttribute> attributes = Arrays.asList(
            IntegrationProfileFormatAttribute.builder().code("transactionsPerFile").value("15").build(),
            IntegrationProfileFormatAttribute.builder().code("receiverEDIId").value("RECEIVER_456").build()
        );

        IntegrationProfileFormat profileFormat = IntegrationProfileFormat.builder()
                .integrationProfileFormatAttributes(attributes)
                .build();

        // When
        Integer transactionsPerFile = profileFormat.getTransactionsPerFile();

        // Then - Now that the bug is fixed, this should work correctly
        assertEquals(Integer.valueOf(15), transactionsPerFile);
    }

    @Test
    @DisplayName("Should retrieve time limit in minutes from attributes correctly")
    void shouldRetrieveTimeLimitInMinutesFromAttributesCorrectly() {
        // Given
        List<IntegrationProfileFormatAttribute> attributes = Arrays.asList(
            IntegrationProfileFormatAttribute.builder().code("timeLimitInMinutes").value("30").build(),
            IntegrationProfileFormatAttribute.builder().code("receiverEDIId").value("RECEIVER_789").build()
        );

        IntegrationProfileFormat profileFormat = IntegrationProfileFormat.builder()
                .integrationProfileFormatAttributes(attributes)
                .build();

        // When
        Integer timeLimitInMinutes = profileFormat.getTimeLimitInMinutes();

        // Then - Now that the bug is fixed, this should work correctly
        assertEquals(Integer.valueOf(30), timeLimitInMinutes);
    }

    @Test
    @DisplayName("Should handle null or empty attribute values gracefully")
    void shouldHandleNullOrEmptyAttributeValuesGracefully() {
        // Given
        List<IntegrationProfileFormatAttribute> attributes = Arrays.asList(
            IntegrationProfileFormatAttribute.builder().code("receiverEDIId").value(null).build(),
            IntegrationProfileFormatAttribute.builder().code("transactionsPerFile").value("").build(),
            IntegrationProfileFormatAttribute.builder().code("timeLimitInMinutes").value("   ").build(),
            IntegrationProfileFormatAttribute.builder().code("validAttribute").value("VALID_VALUE").build()
        );

        IntegrationProfileFormat profileFormat = IntegrationProfileFormat.builder()
                .integrationProfileFormatAttributes(attributes)
                .build();

        // When & Then - After fix, null/empty values should be filtered out
        assertNull(profileFormat.getReceiverEdiId()); // null value should be filtered out
        assertNull(profileFormat.getTransactionsPerFile()); // empty string should be filtered out
        assertNull(profileFormat.getTimeLimitInMinutes()); // whitespace-only should be filtered out
    }

    @ParameterizedTest
    @NullSource
    @DisplayName("Should handle null attributes list")
    void shouldHandleNullAttributesList(List<IntegrationProfileFormatAttribute> attributes) {
        // Given
        IntegrationProfileFormat profileFormat = IntegrationProfileFormat.builder()
                .integrationProfileFormatAttributes(attributes)
                .build();

        // When & Then
        assertNull(profileFormat.getReceiverEdiId());
        assertNull(profileFormat.getTransactionsPerFile());
        assertNull(profileFormat.getTimeLimitInMinutes());
    }

    @Test
    @DisplayName("Should handle empty attributes list")
    void shouldHandleEmptyAttributesList() {
        // Given
        IntegrationProfileFormat profileFormat = IntegrationProfileFormat.builder()
                .integrationProfileFormatAttributes(Collections.emptyList())
                .build();

        // When & Then
        assertNull(profileFormat.getReceiverEdiId());
        assertNull(profileFormat.getTransactionsPerFile());
        assertNull(profileFormat.getTimeLimitInMinutes());
    }

    @Test
    @DisplayName("Should handle invalid integer values in getIntegerAttribute")
    void shouldHandleInvalidIntegerValuesInGetIntegerAttribute() {
        // Given
        List<IntegrationProfileFormatAttribute> attributes = Arrays.asList(
            IntegrationProfileFormatAttribute.builder().code("transactionsPerFile").value("invalid_number").build(),
            IntegrationProfileFormatAttribute.builder().code("timeLimitInMinutes").value("12.5").build()
        );

        IntegrationProfileFormat profileFormat = IntegrationProfileFormat.builder()
                .integrationProfileFormatAttributes(attributes)
                .build();

        // When
        Integer transactionsPerFile = profileFormat.getTransactionsPerFile();
        Integer timeLimitInMinutes = profileFormat.getTimeLimitInMinutes();

        // Then - Should handle parsing exceptions gracefully
        assertNull(transactionsPerFile);
        assertNull(timeLimitInMinutes);
    }

    @Test
    @DisplayName("Should support equals and hashCode")
    void shouldSupportEqualsAndHashCode() {
        // Given
        List<IntegrationProfileFormatAttribute> attributes = Arrays.asList(
            IntegrationProfileFormatAttribute.builder().code("receiverEDIId").value("EDI_123").build()
        );

        IntegrationProfileFormat profileFormat1 = IntegrationProfileFormat.builder()
                .integrationProfileFormatId(1)
                .integrationProfileId(100)
                .formatId(5)
                .format("EDI")
                .integrationProfileFormatAttributes(attributes)
                .active(true)
                .build();

        IntegrationProfileFormat profileFormat2 = IntegrationProfileFormat.builder()
                .integrationProfileFormatId(1)
                .integrationProfileId(100)
                .formatId(5)
                .format("EDI")
                .integrationProfileFormatAttributes(attributes)
                .active(true)
                .build();

        IntegrationProfileFormat profileFormat3 = IntegrationProfileFormat.builder()
                .integrationProfileFormatId(2)
                .format("XML")
                .build();

        // Then
        assertEquals(profileFormat1, profileFormat2);
        assertEquals(profileFormat1.hashCode(), profileFormat2.hashCode());
        assertNotEquals(profileFormat1, profileFormat3);
        assertNotEquals(profileFormat1.hashCode(), profileFormat3.hashCode());
    }

    @Test
    @DisplayName("Should serialize and deserialize to JSON correctly")
    void shouldSerializeAndDeserializeToJsonCorrectly() throws Exception {
        // Given
        List<IntegrationProfileFormatAttribute> attributes = Arrays.asList(
            IntegrationProfileFormatAttribute.builder().code("receiverEDIId").value("JSON_EDI_123").build(),
            IntegrationProfileFormatAttribute.builder().code("transactionsPerFile").value("7").build()
        );

        IntegrationProfileFormat originalProfileFormat = IntegrationProfileFormat.builder()
                .integrationProfileFormatId(999)
                .integrationProfileId(888)
                .formatId(10)
                .formatCode("JSON_EDI")
                .format("EDI")
                .archiveFormatType("TAR")
                .envelopeVersion("v2.0")
                .directionCode("OUTBOUND")
                .transformer("JSONTransformer")
                .active(false)
                .integrationProfileFormatAttributes(attributes)
                .createdBy("json_user")
                .createdDateUtc("2023-05-01 10:00:00")
                .lastModifiedBy("json_modifier")
                .lastModifiedByDateUtc("2023-05-02 11:00:00")
                .build();

        // When
        String json = objectMapper.writeValueAsString(originalProfileFormat);
        IntegrationProfileFormat deserializedProfileFormat = objectMapper.readValue(json, IntegrationProfileFormat.class);

        // Then
        assertEquals(originalProfileFormat.getIntegrationProfileFormatId(), deserializedProfileFormat.getIntegrationProfileFormatId());
        assertEquals(originalProfileFormat.getIntegrationProfileId(), deserializedProfileFormat.getIntegrationProfileId());
        assertEquals(originalProfileFormat.getFormatId(), deserializedProfileFormat.getFormatId());
        assertEquals(originalProfileFormat.getFormatCode(), deserializedProfileFormat.getFormatCode());
        assertEquals(originalProfileFormat.getFormat(), deserializedProfileFormat.getFormat());
        assertEquals(originalProfileFormat.getArchiveFormatType(), deserializedProfileFormat.getArchiveFormatType());
        assertEquals(originalProfileFormat.getEnvelopeVersion(), deserializedProfileFormat.getEnvelopeVersion());
        assertEquals(originalProfileFormat.getDirectionCode(), deserializedProfileFormat.getDirectionCode());
        assertEquals(originalProfileFormat.getTransformer(), deserializedProfileFormat.getTransformer());
        assertEquals(originalProfileFormat.getActive(), deserializedProfileFormat.getActive());
        assertEquals(originalProfileFormat.getCreatedBy(), deserializedProfileFormat.getCreatedBy());
        assertEquals(originalProfileFormat.getCreatedDateUtc(), deserializedProfileFormat.getCreatedDateUtc());
        assertEquals(originalProfileFormat.getLastModifiedBy(), deserializedProfileFormat.getLastModifiedBy());
        assertEquals(originalProfileFormat.getLastModifiedByDateUtc(), deserializedProfileFormat.getLastModifiedByDateUtc());
    }

    @Test
    @DisplayName("Should ignore unknown properties during deserialization")
    void shouldIgnoreUnknownPropertiesDuringDeserialization() throws Exception {
        // Given
        String jsonWithUnknownProperty = """
            {
                "integrationProfileFormatId": 777,
                "integrationProfileId": 666,
                "formatId": 15,
                "format": "UNKNOWN_FORMAT",
                "integrationProfileFormatAttributes": [
                    {
                        "code": "receiverEDIId",
                        "value": "UNKNOWN_EDI_789"
                    }
                ],
                "active": true,
                "createdBy": "unknown_user",
                "createdDateUtc": "2023-06-01 12:00:00",
                "unknownProperty": "should be ignored",
                "anotherUnknownField": 98765
            }
            """;

        // When
        IntegrationProfileFormat profileFormat = objectMapper.readValue(jsonWithUnknownProperty, IntegrationProfileFormat.class);

        // Then
        assertNotNull(profileFormat);
        assertEquals(777, profileFormat.getIntegrationProfileFormatId());
        assertEquals(Integer.valueOf(666), profileFormat.getIntegrationProfileId());
        assertEquals(15, profileFormat.getFormatId());
        assertEquals("UNKNOWN_FORMAT", profileFormat.getFormat());
        assertTrue(profileFormat.getActive());
        assertEquals("unknown_user", profileFormat.getCreatedBy());
        assertEquals("2023-06-01 12:00:00", profileFormat.getCreatedDateUtc());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("Should handle boolean active flag correctly")
    void shouldHandleBooleanActiveFlagCorrectly(Boolean active) {
        // When
        IntegrationProfileFormat profileFormat = IntegrationProfileFormat.builder()
                .active(active)
                .build();

        // Then
        assertEquals(active, profileFormat.getActive());
    }

    private static Stream<Arguments> provideProfileFormatData() {
        return Stream.of(
            Arguments.of(1, 100, "EDI", "v1.0", true),
            Arguments.of(2, 200, "XML", "v2.0", false),
            Arguments.of(3, 300, "JSON", "v1.5", true),
            Arguments.of(0, null, null, null, null),
            Arguments.of(4, 400, "", "", false)
        );
    }
}
