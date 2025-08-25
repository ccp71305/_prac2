package com.inttra.mercury.networkservices.participant.model;

import com.inttra.mercury.util.JsonSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("NetworkParticipant Model Tests")
class NetworkParticipantTest {

    @Test
    @DisplayName("Should create NetworkParticipant with builder pattern")
    void shouldCreateNetworkParticipantWithBuilder() {
        // Given
        int id = 1;
        String name = "Test Company";
        String name1 = "Test Company Name 1";
        String name2 = "Test Company Name 2";
        boolean registered = true;
        boolean headquarter = false;
        String inttraCompanyId = "INTTRA_12345";
        Integer globalParentId = 67890;
        List<Address> addresses = Arrays.asList(
            Address.builder().id(1).type(Address.AddressType.Primary).city("New York").build()
        );
        String scacCode = "SCAC";
        List<ParticipantModule> moduleStatus = Arrays.asList(
            ParticipantModule.builder().build()
        );
        String globalId = "GLOBAL_12345";

        // When
        NetworkParticipant participant = NetworkParticipant.builder()
                .id(id)
                .name(name)
                .name1(name1)
                .name2(name2)
                .registered(registered)
                .headquarter(headquarter)
                .inttraCompanyId(inttraCompanyId)
                .globalParentId(globalParentId)
                .address(addresses)
                .scacCode(scacCode)
                .moduleStatus(moduleStatus)
                .globalId(globalId)
                .build();

        // Then
        assertEquals(id, participant.getId());
        assertEquals(name, participant.getName());
        assertEquals(name1, participant.getName1());
        assertEquals(name2, participant.getName2());
        assertEquals(registered, participant.isRegistered());
        assertEquals(headquarter, participant.isHeadquarter());
        assertEquals(inttraCompanyId, participant.getInttraCompanyId());
        assertEquals(globalParentId, participant.getGlobalParentId());
        assertEquals(addresses, participant.getAddress());
        assertEquals(scacCode, participant.getScacCode());
        assertEquals(moduleStatus, participant.getModuleStatus());
        assertEquals(globalId, participant.getGlobalId());
    }

    @Test
    @DisplayName("Should create NetworkParticipant with no-args constructor")
    void shouldCreateNetworkParticipantWithNoArgsConstructor() {
        // When
        NetworkParticipant participant = new NetworkParticipant();

        // Then
        assertNotNull(participant);
        assertEquals(0, participant.getId());
        assertNull(participant.getName());
        assertNull(participant.getName1());
        assertNull(participant.getName2());
        assertFalse(participant.isRegistered());
        assertFalse(participant.isHeadquarter());
        assertNull(participant.getInttraCompanyId());
        assertNull(participant.getGlobalParentId());
        assertNull(participant.getAddress());
        assertNull(participant.getScacCode());
        assertNull(participant.getModuleStatus());
        assertNull(participant.getGlobalId());
    }

    @Test
    @DisplayName("Should create NetworkParticipant with custom constructor")
    void shouldCreateNetworkParticipantWithCustomConstructor() {
        // Given
        int id = 123;
        String name = "Custom Constructor Company";
        String inttraCompanyId = "CUSTOM_INTTRA_456";
        Integer globalParentId = 789;

        // When
        NetworkParticipant participant = new NetworkParticipant(id, name, inttraCompanyId, globalParentId);

        // Then
        assertEquals(id, participant.getId());
        assertEquals(name, participant.getName());
        assertEquals(inttraCompanyId, participant.getInttraCompanyId());
        assertEquals(globalParentId, participant.getGlobalParentId());
        assertNotNull(participant.getAddress());
        assertTrue(participant.getAddress().isEmpty()); // initialized as empty ArrayList
    }

    @ParameterizedTest
    @MethodSource("provideParticipantData")
    @DisplayName("Should handle various participant data combinations")
    void shouldHandleVariousParticipantDataCombinations(int id, String name, String inttraCompanyId,
                                                       String scacCode, boolean registered, String globalId) {
        // When
        NetworkParticipant participant = NetworkParticipant.builder()
                .id(id)
                .name(name)
                .inttraCompanyId(inttraCompanyId)
                .scacCode(scacCode)
                .registered(registered)
                .globalId(globalId)
                .build();

        // Then
        assertEquals(id, participant.getId());
        assertEquals(name, participant.getName());
        assertEquals(inttraCompanyId, participant.getInttraCompanyId());
        assertEquals(scacCode, participant.getScacCode());
        assertEquals(registered, participant.isRegistered());
        assertEquals(globalId, participant.getGlobalId());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "\t", "\n"})
    @DisplayName("Should handle null and empty string values")
    void shouldHandleNullAndEmptyStringValues(String value) {
        // When
        NetworkParticipant participant = NetworkParticipant.builder()
                .name(value)
                .name1(value)
                .name2(value)
                .inttraCompanyId(value)
                .scacCode(value)
                .globalId(value)
                .build();

        // Then
        assertEquals(value, participant.getName());
        assertEquals(value, participant.getName1());
        assertEquals(value, participant.getName2());
        assertEquals(value, participant.getInttraCompanyId());
        assertEquals(value, participant.getScacCode());
        assertEquals(value, participant.getGlobalId());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("Should handle boolean flags correctly")
    void shouldHandleBooleanFlagsCorrectly(boolean flag) {
        // When
        NetworkParticipant participant = NetworkParticipant.builder()
                .registered(flag)
                .headquarter(flag)
                .build();

        // Then
        assertEquals(flag, participant.isRegistered());
        assertEquals(flag, participant.isHeadquarter());
    }

    @Test
    @DisplayName("Should handle complex address list")
    void shouldHandleComplexAddressList() {
        // Given
        List<Address> complexAddresses = Arrays.asList(
            Address.builder()
                .id(1)
                .type(Address.AddressType.Primary)
                .street1("123 Main Street")
                .street2("Suite 100")
                .city("New York")
                .subdivision("NY")
                .country("United States")
                .postalCode("10001")
                .build(),
            Address.builder()
                .id(2)
                .type(Address.AddressType.Primary)
                .street1("456 Business Ave")
                .city("Los Angeles")
                .subdivision("CA")
                .country("United States")
                .postalCode("90001")
                .build()
        );

        // When
        NetworkParticipant participant = NetworkParticipant.builder()
                .id(1)
                .name("Multi-Address Company")
                .address(complexAddresses)
                .build();

        // Then
        assertEquals(2, participant.getAddress().size());
        assertEquals("123 Main Street", participant.getAddress().get(0).getStreet1());
        assertEquals("New York", participant.getAddress().get(0).getCity());
        assertEquals("456 Business Ave", participant.getAddress().get(1).getStreet1());
        assertEquals("Los Angeles", participant.getAddress().get(1).getCity());
    }

    @Test
    @DisplayName("Should handle null and empty address list")
    void shouldHandleNullAndEmptyAddressList() {
        // Given
        NetworkParticipant participantWithNull = NetworkParticipant.builder()
                .name("Null Address Company")
                .address(null)
                .build();

        NetworkParticipant participantWithEmpty = NetworkParticipant.builder()
                .name("Empty Address Company")
                .address(Collections.emptyList())
                .build();

        // Then
        assertNull(participantWithNull.getAddress());
        assertNotNull(participantWithEmpty.getAddress());
        assertTrue(participantWithEmpty.getAddress().isEmpty());
    }

    @Test
    @DisplayName("Should support equals and hashCode")
    void shouldSupportEqualsAndHashCode() {
        // Given
        NetworkParticipant participant1 = NetworkParticipant.builder()
                .id(1)
                .name("Test Company")
                .inttraCompanyId("INTTRA_123")
                .scacCode("SCAC")
                .registered(true)
                .build();

        NetworkParticipant participant2 = NetworkParticipant.builder()
                .id(1)
                .name("Test Company")
                .inttraCompanyId("INTTRA_123")
                .scacCode("SCAC")
                .registered(true)
                .build();

        NetworkParticipant participant3 = NetworkParticipant.builder()
                .id(2)
                .name("Different Company")
                .inttraCompanyId("INTTRA_456")
                .build();

        // Then
        assertEquals(participant1, participant2);
        assertEquals(participant1.hashCode(), participant2.hashCode());
        assertNotEquals(participant1, participant3);
        assertNotEquals(participant1.hashCode(), participant3.hashCode());
    }

    @Test
    @DisplayName("Should serialize and deserialize to JSON correctly using JsonSupport")
    void shouldSerializeAndDeserializeToJsonCorrectlyUsingJsonSupport() throws Exception {
        // Given
        List<Address> addresses = Arrays.asList(
            Address.builder()
                .id(1)
                .type(Address.AddressType.Primary)
                .city("JSON Test City")
                .country("JSON Test Country")
                .build()
        );

        NetworkParticipant originalParticipant = NetworkParticipant.builder()
                .id(999)
                .name("JSON Test Company")
                .name1("JSON Name 1")
                .name2("JSON Name 2")
                .registered(true)
                .headquarter(false)
                .inttraCompanyId("JSON_INTTRA_123")
                .globalParentId(888)
                .address(addresses)
                .scacCode("JSON")
                .globalId("JSON_GLOBAL_456")
                .build();

        // When
        String json = JsonSupport.toJson(originalParticipant);
        NetworkParticipant deserializedParticipant = JsonSupport.fromJson(json, NetworkParticipant.class);

        // Then
        assertEquals(originalParticipant.getId(), deserializedParticipant.getId());
        assertEquals(originalParticipant.getName(), deserializedParticipant.getName());
        assertEquals(originalParticipant.getName1(), deserializedParticipant.getName1());
        assertEquals(originalParticipant.getName2(), deserializedParticipant.getName2());
        assertEquals(originalParticipant.isRegistered(), deserializedParticipant.isRegistered());
        assertEquals(originalParticipant.isHeadquarter(), deserializedParticipant.isHeadquarter());
        assertEquals(originalParticipant.getInttraCompanyId(), deserializedParticipant.getInttraCompanyId());
        assertEquals(originalParticipant.getGlobalParentId(), deserializedParticipant.getGlobalParentId());
        assertEquals(originalParticipant.getScacCode(), deserializedParticipant.getScacCode());
        assertEquals(originalParticipant.getGlobalId(), deserializedParticipant.getGlobalId());

        // Verify address list
        assertEquals(1, deserializedParticipant.getAddress().size());
        assertEquals("JSON Test City", deserializedParticipant.getAddress().get(0).getCity());
        assertEquals("JSON Test Country", deserializedParticipant.getAddress().get(0).getCountry());
    }

    @Test
    @DisplayName("Should ignore unknown properties during deserialization using JsonSupport")
    void shouldIgnoreUnknownPropertiesDuringDeserializationUsingJsonSupport() throws Exception {
        // Given
        String jsonWithUnknownProperty = """
            {
                "id": 777,
                "name": "Unknown Props Company",
                "name1": "Unknown Name 1",
                "registered": true,
                "headquarter": false,
                "inttraCompanyId": "UNKNOWN_INTTRA_123",
                "globalParentId": 666,
                "scacCode": "UNKN",
                "globalId": "UNKNOWN_GLOBAL_456",
                "address": [],
                "unknownProperty": "should be ignored",
                "anotherUnknownField": 12345
            }
            """;

        // When
        NetworkParticipant participant = JsonSupport.fromJson(jsonWithUnknownProperty, NetworkParticipant.class);

        // Then
        assertNotNull(participant);
        assertEquals(777, participant.getId());
        assertEquals("Unknown Props Company", participant.getName());
        assertEquals("Unknown Name 1", participant.getName1());
        assertTrue(participant.isRegistered());
        assertFalse(participant.isHeadquarter());
        assertEquals("UNKNOWN_INTTRA_123", participant.getInttraCompanyId());
        assertEquals(Integer.valueOf(666), participant.getGlobalParentId());
        assertEquals("UNKN", participant.getScacCode());
        assertEquals("UNKNOWN_GLOBAL_456", participant.getGlobalId());
        assertNotNull(participant.getAddress());
        assertTrue(participant.getAddress().isEmpty());
    }

    @Test
    @DisplayName("Should handle null values in JSON deserialization using JsonSupport")
    void shouldHandleNullValuesInJsonDeserializationUsingJsonSupport() throws Exception {
        // Given
        String jsonWithNulls = """
            {
                "id": 555,
                "name": null,
                "name1": null,
                "name2": null,
                "registered": false,
                "headquarter": true,
                "inttraCompanyId": null,
                "globalParentId": null,
                "address": null,
                "scacCode": null,
                "moduleStatus": null,
                "globalId": null
            }
            """;

        // When
        NetworkParticipant participant = JsonSupport.fromJson(jsonWithNulls, NetworkParticipant.class);

        // Then
        assertNotNull(participant);
        assertEquals(555, participant.getId());
        assertNull(participant.getName());
        assertNull(participant.getName1());
        assertNull(participant.getName2());
        assertFalse(participant.isRegistered());
        assertTrue(participant.isHeadquarter());
        assertNull(participant.getInttraCompanyId());
        assertNull(participant.getGlobalParentId());
        assertNull(participant.getAddress());
        assertNull(participant.getScacCode());
        assertNull(participant.getModuleStatus());
        assertNull(participant.getGlobalId());
    }

    private static Stream<Arguments> provideParticipantData() {
        return Stream.of(
            Arguments.of(1, "Company 1", "INTTRA_1", "SCAC1", true, "GLOBAL_1"),
            Arguments.of(2, "Company 2", "INTTRA_2", "SCAC2", false, "GLOBAL_2"),
            Arguments.of(3, "Company 3", "INTTRA_3", "SCAC3", true, "GLOBAL_3"),
            Arguments.of(0, null, null, null, false, null),
            Arguments.of(4, "", "", "", true, ""),
            Arguments.of(5, "Company 5", "INTTRA_5", null, false, "GLOBAL_5")
        );
    }
}
