package com.inttra.mercury.networkservices.integrationprofile.model;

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

@DisplayName("IntegrationProfile Model Tests")
class IntegrationProfileTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Should create IntegrationProfile with builder pattern")
    void shouldCreateIntegrationProfileWithBuilder() {
        // Given
        int integrationProfileId = 1;
        int networkParticipantId = 100;
        String name = "Test Integration Profile";
        String integrationProtocolCode = "EDI";
        List<IntegrationProfileAttribute> attributes = Arrays.asList(
            IntegrationProfileAttribute.builder().code("ediId").value("EDI_123").build(),
            IntegrationProfileAttribute.builder().code("mftId").value("MFT_456").build()
        );
        String status = "ACTIVE";
        String createdBy = "test_user";
        String createdDateUtc = "2023-01-01 12:00:00";
        String lastModifiedBy = "modifier_user";
        String lastModifiedByDateUtc = "2023-01-02 15:30:00";

        // When
        IntegrationProfile profile = IntegrationProfile.builder()
                .integrationProfileId(integrationProfileId)
                .networkParticipantId(networkParticipantId)
                .name(name)
                .integrationProtocolCode(integrationProtocolCode)
                .integrationProfileAttributes(attributes)
                .status(status)
                .createdBy(createdBy)
                .createdDateUtc(createdDateUtc)
                .lastModifiedBy(lastModifiedBy)
                .lastModifiedByDateUtc(lastModifiedByDateUtc)
                .build();

        // Then
        assertEquals(integrationProfileId, profile.getIntegrationProfileId());
        assertEquals(networkParticipantId, profile.getNetworkParticipantId());
        assertEquals(name, profile.getName());
        assertEquals(integrationProtocolCode, profile.getIntegrationProtocolCode());
        assertEquals(attributes, profile.getIntegrationProfileAttributes());
        assertEquals(status, profile.getStatus());
        assertEquals(createdBy, profile.getCreatedBy());
        assertEquals(createdDateUtc, profile.getCreatedDateUtc());
        assertEquals(lastModifiedBy, profile.getLastModifiedBy());
        assertEquals(lastModifiedByDateUtc, profile.getLastModifiedByDateUtc());
    }

    @Test
    @DisplayName("Should create IntegrationProfile with no-args constructor")
    void shouldCreateIntegrationProfileWithNoArgsConstructor() {
        // When
        IntegrationProfile profile = new IntegrationProfile();

        // Then
        assertNotNull(profile);
        assertEquals(0, profile.getIntegrationProfileId());
        assertEquals(0, profile.getNetworkParticipantId());
        assertNull(profile.getName());
        assertNull(profile.getIntegrationProtocolCode());
        assertNull(profile.getIntegrationProfileAttributes());
        assertNull(profile.getStatus());
        assertNull(profile.getCreatedBy());
        assertNull(profile.getCreatedDateUtc());
        assertNull(profile.getLastModifiedBy());
        assertNull(profile.getLastModifiedByDateUtc());
    }

    @ParameterizedTest
    @MethodSource("provideIntegrationProfileData")
    @DisplayName("Should handle various integration profile data combinations")
    void shouldHandleVariousIntegrationProfileDataCombinations(int profileId, int participantId, String name,
                                                               String protocolCode, String status) {
        // When
        IntegrationProfile profile = IntegrationProfile.builder()
                .integrationProfileId(profileId)
                .networkParticipantId(participantId)
                .name(name)
                .integrationProtocolCode(protocolCode)
                .status(status)
                .build();

        // Then
        assertEquals(profileId, profile.getIntegrationProfileId());
        assertEquals(participantId, profile.getNetworkParticipantId());
        assertEquals(name, profile.getName());
        assertEquals(protocolCode, profile.getIntegrationProtocolCode());
        assertEquals(status, profile.getStatus());
    }

    @Test
    @DisplayName("Should retrieve EDI ID from integration profile attributes")
    void shouldRetrieveEDIIdFromIntegrationProfileAttributes() {
        // Given
        List<IntegrationProfileAttribute> attributes = Arrays.asList(
            IntegrationProfileAttribute.builder().code("ediId").value("EDI_TEST_123").build(),
            IntegrationProfileAttribute.builder().code("mftId").value("MFT_TEST_456").build(),
            IntegrationProfileAttribute.builder().code("otherCode").value("OTHER_VALUE").build()
        );

        IntegrationProfile profile = IntegrationProfile.builder()
                .integrationProfileAttributes(attributes)
                .build();

        // When
        String ediId = profile.getEDIId();

        // Then
        assertEquals("EDI_TEST_123", ediId);
    }

    @Test
    @DisplayName("Should retrieve MFT ID from integration profile attributes")
    void shouldRetrieveMFTIdFromIntegrationProfileAttributes() {
        // Given
        List<IntegrationProfileAttribute> attributes = Arrays.asList(
            IntegrationProfileAttribute.builder().code("ediId").value("EDI_TEST_123").build(),
            IntegrationProfileAttribute.builder().code("mftId").value("MFT_TEST_789").build(),
            IntegrationProfileAttribute.builder().code("customCode").value("CUSTOM_VALUE").build()
        );

        IntegrationProfile profile = IntegrationProfile.builder()
                .integrationProfileAttributes(attributes)
                .build();

        // When
        String mftId = profile.getMFTId();

        // Then
        assertEquals("MFT_TEST_789", mftId);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ediid", "EDIID", "EdiId", "eDiId"})
    @DisplayName("Should handle case-insensitive EDI ID retrieval")
    void shouldHandleCaseInsensitiveEDIIdRetrieval(String codeValue) {
        // Given
        List<IntegrationProfileAttribute> attributes = Arrays.asList(
            IntegrationProfileAttribute.builder().code(codeValue).value("CASE_INSENSITIVE_EDI").build()
        );

        IntegrationProfile profile = IntegrationProfile.builder()
                .integrationProfileAttributes(attributes)
                .build();

        // When
        String ediId = profile.getEDIId();

        // Then
        assertEquals("CASE_INSENSITIVE_EDI", ediId);
    }

    @ParameterizedTest
    @ValueSource(strings = {"mftid", "MFTID", "MftId", "mFtId"})
    @DisplayName("Should handle case-insensitive MFT ID retrieval")
    void shouldHandleCaseInsensitiveMFTIdRetrieval(String codeValue) {
        // Given
        List<IntegrationProfileAttribute> attributes = Arrays.asList(
            IntegrationProfileAttribute.builder().code(codeValue).value("CASE_INSENSITIVE_MFT").build()
        );

        IntegrationProfile profile = IntegrationProfile.builder()
                .integrationProfileAttributes(attributes)
                .build();

        // When
        String mftId = profile.getMFTId();

        // Then
        assertEquals("CASE_INSENSITIVE_MFT", mftId);
    }

    @Test
    @DisplayName("Should return empty string when EDI ID not found")
    void shouldReturnEmptyStringWhenEDIIdNotFound() {
        // Given
        List<IntegrationProfileAttribute> attributes = Arrays.asList(
            IntegrationProfileAttribute.builder().code("mftId").value("MFT_ONLY").build(),
            IntegrationProfileAttribute.builder().code("otherCode").value("OTHER_VALUE").build()
        );

        IntegrationProfile profile = IntegrationProfile.builder()
                .integrationProfileAttributes(attributes)
                .build();

        // When
        String ediId = profile.getEDIId();

        // Then
        assertEquals("", ediId);
    }

    @Test
    @DisplayName("Should return empty string when MFT ID not found")
    void shouldReturnEmptyStringWhenMFTIdNotFound() {
        // Given
        List<IntegrationProfileAttribute> attributes = Arrays.asList(
            IntegrationProfileAttribute.builder().code("ediId").value("EDI_ONLY").build(),
            IntegrationProfileAttribute.builder().code("customCode").value("CUSTOM_VALUE").build()
        );

        IntegrationProfile profile = IntegrationProfile.builder()
                .integrationProfileAttributes(attributes)
                .build();

        // When
        String mftId = profile.getMFTId();

        // Then
        assertEquals("", mftId);
    }

    @ParameterizedTest
    @NullSource
    @DisplayName("Should handle null attributes list")
    void shouldHandleNullAttributesList(List<IntegrationProfileAttribute> attributes) {
        // Given
        IntegrationProfile profile = IntegrationProfile.builder()
                .integrationProfileAttributes(attributes)
                .build();

        // When & Then
        assertEquals("", profile.getEDIId());
        assertEquals("", profile.getMFTId());
    }

    @Test
    @DisplayName("Should handle empty attributes list")
    void shouldHandleEmptyAttributesList() {
        // Given
        IntegrationProfile profile = IntegrationProfile.builder()
                .integrationProfileAttributes(Collections.emptyList())
                .build();

        // When & Then
        assertEquals("", profile.getEDIId());
        assertEquals("", profile.getMFTId());
    }

    @Test
    @DisplayName("Should handle attributes with null values")
    void shouldHandleAttributesWithNullValues() {
        // Given
        List<IntegrationProfileAttribute> attributes = Arrays.asList(
            IntegrationProfileAttribute.builder().code("ediId").value(null).build(),
            IntegrationProfileAttribute.builder().code("mftId").value(null).build(),
            null // null attribute in the list
        );

        IntegrationProfile profile = IntegrationProfile.builder()
                .integrationProfileAttributes(attributes)
                .build();

        // When & Then
        assertEquals("", profile.getEDIId());
        assertEquals("", profile.getMFTId());
    }

    @Test
    @DisplayName("Should support equals and hashCode")
    void shouldSupportEqualsAndHashCode() {
        // Given
        List<IntegrationProfileAttribute> attributes = Arrays.asList(
            IntegrationProfileAttribute.builder().code("ediId").value("EDI_123").build()
        );

        IntegrationProfile profile1 = IntegrationProfile.builder()
                .integrationProfileId(1)
                .networkParticipantId(100)
                .name("Test Profile")
                .integrationProtocolCode("EDI")
                .integrationProfileAttributes(attributes)
                .status("ACTIVE")
                .build();

        IntegrationProfile profile2 = IntegrationProfile.builder()
                .integrationProfileId(1)
                .networkParticipantId(100)
                .name("Test Profile")
                .integrationProtocolCode("EDI")
                .integrationProfileAttributes(attributes)
                .status("ACTIVE")
                .build();

        IntegrationProfile profile3 = IntegrationProfile.builder()
                .integrationProfileId(2)
                .name("Different Profile")
                .build();

        // Then
        assertEquals(profile1, profile2);
        assertEquals(profile1.hashCode(), profile2.hashCode());
        assertNotEquals(profile1, profile3);
        assertNotEquals(profile1.hashCode(), profile3.hashCode());
    }

    @Test
    @DisplayName("Should serialize and deserialize to JSON correctly")
    void shouldSerializeAndDeserializeToJsonCorrectly() throws Exception {
        // Given
        List<IntegrationProfileAttribute> attributes = Arrays.asList(
            IntegrationProfileAttribute.builder().code("ediId").value("JSON_EDI_123").build(),
            IntegrationProfileAttribute.builder().code("mftId").value("JSON_MFT_456").build()
        );

        IntegrationProfile originalProfile = IntegrationProfile.builder()
                .integrationProfileId(999)
                .networkParticipantId(888)
                .name("JSON Test Profile")
                .integrationProtocolCode("MFT")
                .integrationProfileAttributes(attributes)
                .status("ACTIVE")
                .createdBy("json_user")
                .createdDateUtc("2023-05-01 10:00:00")
                .lastModifiedBy("json_modifier")
                .lastModifiedByDateUtc("2023-05-02 11:00:00")
                .build();

        // When
        String json = objectMapper.writeValueAsString(originalProfile);
        IntegrationProfile deserializedProfile = objectMapper.readValue(json, IntegrationProfile.class);

        // Then
        assertEquals(originalProfile.getIntegrationProfileId(), deserializedProfile.getIntegrationProfileId());
        assertEquals(originalProfile.getNetworkParticipantId(), deserializedProfile.getNetworkParticipantId());
        assertEquals(originalProfile.getName(), deserializedProfile.getName());
        assertEquals(originalProfile.getIntegrationProtocolCode(), deserializedProfile.getIntegrationProtocolCode());
        assertEquals(originalProfile.getStatus(), deserializedProfile.getStatus());
        assertEquals(originalProfile.getCreatedBy(), deserializedProfile.getCreatedBy());
        assertEquals(originalProfile.getCreatedDateUtc(), deserializedProfile.getCreatedDateUtc());
        assertEquals(originalProfile.getLastModifiedBy(), deserializedProfile.getLastModifiedBy());
        assertEquals(originalProfile.getLastModifiedByDateUtc(), deserializedProfile.getLastModifiedByDateUtc());

        // Verify helper methods still work after deserialization
        assertEquals("JSON_EDI_123", deserializedProfile.getEDIId());
        assertEquals("JSON_MFT_456", deserializedProfile.getMFTId());
    }

    @Test
    @DisplayName("Should ignore unknown properties during deserialization")
    void shouldIgnoreUnknownPropertiesDuringDeserialization() throws Exception {
        // Given
        String jsonWithUnknownProperty = """
            {
                "integrationProfileId": 777,
                "networkParticipantId": 666,
                "name": "Unknown Props Test",
                "integrationProtocolCode": "API",
                "integrationProfileAttributes": [
                    {
                        "code": "ediId",
                        "value": "UNKNOWN_EDI_789"
                    }
                ],
                "status": "INACTIVE",
                "createdBy": "unknown_user",
                "createdDateUtc": "2023-06-01 12:00:00",
                "lastModifiedBy": "unknown_modifier",
                "lastModifiedByDateUtc": "2023-06-02 13:00:00",
                "unknownProperty": "should be ignored",
                "anotherUnknownField": 98765
            }
            """;

        // When
        IntegrationProfile profile = objectMapper.readValue(jsonWithUnknownProperty, IntegrationProfile.class);

        // Then
        assertNotNull(profile);
        assertEquals(777, profile.getIntegrationProfileId());
        assertEquals(666, profile.getNetworkParticipantId());
        assertEquals("Unknown Props Test", profile.getName());
        assertEquals("API", profile.getIntegrationProtocolCode());
        assertEquals("INACTIVE", profile.getStatus());
        assertEquals("unknown_user", profile.getCreatedBy());
        assertEquals("2023-06-01 12:00:00", profile.getCreatedDateUtc());
        assertEquals("unknown_modifier", profile.getLastModifiedBy());
        assertEquals("2023-06-02 13:00:00", profile.getLastModifiedByDateUtc());
        assertEquals("UNKNOWN_EDI_789", profile.getEDIId());
    }

    private static Stream<Arguments> provideIntegrationProfileData() {
        return Stream.of(
            Arguments.of(1, 100, "Profile 1", "EDI", "ACTIVE"),
            Arguments.of(2, 200, "Profile 2", "MFT", "INACTIVE"),
            Arguments.of(3, 300, "Profile 3", "API", "PENDING"),
            Arguments.of(0, 0, null, null, null),
            Arguments.of(4, 400, "", "", ""),
            Arguments.of(5, 500, "Profile 5", null, "ACTIVE")
        );
    }
}
