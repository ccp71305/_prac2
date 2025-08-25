package com.inttra.mercury.networkservices.geography.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Date;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Alias Model Tests")
class AliasTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Should create Alias with builder pattern")
    void shouldCreateAliasWithBuilder() {
        // Given
        int id = 1;
        OwnerEntityType ownerType = OwnerEntityType.PARTICIPANT;
        int ownerId = 100;
        String alias = "TEST_ALIAS";
        ReferencedEntityType refType = ReferencedEntityType.LOCATION;
        int refId = 200;
        boolean prime = true;
        boolean active = true;
        Date createdDate = new Date();
        String createdBy = "test_user";
        Date lastModifiedDate = new Date();
        String lastModifiedBy = "test_modifier";
        boolean defaultCompany = false;
        boolean defaultLocation = true;
        String locationName = "Test Location";

        // When
        Alias alias1 = Alias.builder()
                .id(id)
                .ownerType(ownerType)
                .ownerId(ownerId)
                .alias(alias)
                .refType(refType)
                .refId(refId)
                .prime(prime)
                .active(active)
                .createdDateUtc(createdDate)
                .createdBy(createdBy)
                .lastModifiedDateUtc(lastModifiedDate)
                .lastModifiedBy(lastModifiedBy)
                .defaultCompany(defaultCompany)
                .defaultLocation(defaultLocation)
                .locationName(locationName)
                .build();

        // Then
        assertEquals(id, alias1.getId());
        assertEquals(ownerType, alias1.getOwnerType());
        assertEquals(ownerId, alias1.getOwnerId());
        assertEquals(alias, alias1.getAlias());
        assertEquals(refType, alias1.getRefType());
        assertEquals(refId, alias1.getRefId());
        assertEquals(prime, alias1.isPrime());
        assertEquals(active, alias1.isActive());
        assertEquals(createdDate, alias1.getCreatedDateUtc());
        assertEquals(createdBy, alias1.getCreatedBy());
        assertEquals(lastModifiedDate, alias1.getLastModifiedDateUtc());
        assertEquals(lastModifiedBy, alias1.getLastModifiedBy());
        assertEquals(defaultCompany, alias1.isDefaultCompany());
        assertEquals(defaultLocation, alias1.isDefaultLocation());
        assertEquals(locationName, alias1.getLocationName());
    }

    @Test
    @DisplayName("Should create Alias with no-args constructor")
    void shouldCreateAliasWithNoArgsConstructor() {
        // When
        Alias alias = new Alias();

        // Then
        assertNotNull(alias);
        assertEquals(0, alias.getId());
        assertNull(alias.getOwnerType());
        assertEquals(0, alias.getOwnerId());
        assertNull(alias.getAlias());
        assertNull(alias.getRefType());
        assertEquals(0, alias.getRefId());
        assertFalse(alias.isPrime());
        assertFalse(alias.isActive());
        assertNull(alias.getCreatedDateUtc());
        assertNull(alias.getCreatedBy());
        assertNull(alias.getLastModifiedDateUtc());
        assertNull(alias.getLastModifiedBy());
        assertFalse(alias.isDefaultCompany());
        assertFalse(alias.isDefaultLocation());
        assertNull(alias.getLocationName());
    }

    @ParameterizedTest
    @MethodSource("provideAliasData")
    @DisplayName("Should handle various alias data combinations")
    void shouldHandleVariousAliasDataCombinations(int id, OwnerEntityType ownerType, int ownerId, String aliasName,
                                                 ReferencedEntityType refType, int refId, boolean prime, boolean active) {
        // When
        Alias alias = Alias.builder()
                .id(id)
                .ownerType(ownerType)
                .ownerId(ownerId)
                .alias(aliasName)
                .refType(refType)
                .refId(refId)
                .prime(prime)
                .active(active)
                .build();

        // Then
        assertEquals(id, alias.getId());
        assertEquals(ownerType, alias.getOwnerType());
        assertEquals(ownerId, alias.getOwnerId());
        assertEquals(aliasName, alias.getAlias());
        assertEquals(refType, alias.getRefType());
        assertEquals(refId, alias.getRefId());
        assertEquals(prime, alias.isPrime());
        assertEquals(active, alias.isActive());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("Should handle boolean flags correctly")
    void shouldHandleBooleanFlagsCorrectly(boolean flag) {
        // When
        Alias alias = Alias.builder()
                .prime(flag)
                .active(flag)
                .defaultCompany(flag)
                .defaultLocation(flag)
                .build();

        // Then
        assertEquals(flag, alias.isPrime());
        assertEquals(flag, alias.isActive());
        assertEquals(flag, alias.isDefaultCompany());
        assertEquals(flag, alias.isDefaultLocation());
    }

    @Test
    @DisplayName("Should support equals and hashCode")
    void shouldSupportEqualsAndHashCode() {
        // Given
        Date testDate = new Date();
        Alias alias1 = Alias.builder()
                .id(1)
                .ownerType(OwnerEntityType.PARTICIPANT)
                .ownerId(100)
                .alias("TEST_ALIAS")
                .refType(ReferencedEntityType.LOCATION)
                .refId(200)
                .prime(true)
                .active(true)
                .createdDateUtc(testDate)
                .createdBy("test_user")
                .build();

        Alias alias2 = Alias.builder()
                .id(1)
                .ownerType(OwnerEntityType.PARTICIPANT)
                .ownerId(100)
                .alias("TEST_ALIAS")
                .refType(ReferencedEntityType.LOCATION)
                .refId(200)
                .prime(true)
                .active(true)
                .createdDateUtc(testDate)
                .createdBy("test_user")
                .build();

        Alias alias3 = Alias.builder()
                .id(2)
                .alias("DIFFERENT_ALIAS")
                .build();

        // Then
        assertEquals(alias1, alias2);
        assertEquals(alias1.hashCode(), alias2.hashCode());
        assertNotEquals(alias1, alias3);
        assertNotEquals(alias1.hashCode(), alias3.hashCode());
    }

    @Test
    @DisplayName("Should serialize and deserialize to JSON correctly")
    void shouldSerializeAndDeserializeToJsonCorrectly() throws Exception {
        // Given
        Date testDate = new Date();
        Alias originalAlias = Alias.builder()
                .id(1)
                .ownerType(OwnerEntityType.PARTICIPANT)
                .ownerId(100)
                .alias("JSON_TEST_ALIAS")
                .refType(ReferencedEntityType.LOCATION)
                .refId(300)
                .prime(true)
                .active(true)
                .createdDateUtc(testDate)
                .createdBy("json_test_user")
                .lastModifiedDateUtc(testDate)
                .lastModifiedBy("json_modifier")
                .defaultCompany(false)
                .defaultLocation(true)
                .locationName("JSON Test Location")
                .build();

        // When
        String json = objectMapper.writeValueAsString(originalAlias);
        Alias deserializedAlias = objectMapper.readValue(json, Alias.class);

        // Then
        assertEquals(originalAlias.getId(), deserializedAlias.getId());
        assertEquals(originalAlias.getOwnerType(), deserializedAlias.getOwnerType());
        assertEquals(originalAlias.getOwnerId(), deserializedAlias.getOwnerId());
        assertEquals(originalAlias.getAlias(), deserializedAlias.getAlias());
        assertEquals(originalAlias.getRefType(), deserializedAlias.getRefType());
        assertEquals(originalAlias.getRefId(), deserializedAlias.getRefId());
        assertEquals(originalAlias.isPrime(), deserializedAlias.isPrime());
        assertEquals(originalAlias.isActive(), deserializedAlias.isActive());
        assertEquals(originalAlias.getCreatedBy(), deserializedAlias.getCreatedBy());
        assertEquals(originalAlias.getLastModifiedBy(), deserializedAlias.getLastModifiedBy());
        assertEquals(originalAlias.isDefaultCompany(), deserializedAlias.isDefaultCompany());
        assertEquals(originalAlias.isDefaultLocation(), deserializedAlias.isDefaultLocation());
        assertEquals(originalAlias.getLocationName(), deserializedAlias.getLocationName());
    }

    @Test
    @DisplayName("Should ignore unknown properties during deserialization")
    void shouldIgnoreUnknownPropertiesDuringDeserialization() throws Exception {
        // Given
        String jsonWithUnknownProperty = """
            {
                "id": 999,
                "ownerType": "PARTICIPANT",
                "ownerId": 555,
                "alias": "UNKNOWN_PROP_TEST",
                "refType": "LOCATION",
                "refId": 777,
                "prime": true,
                "active": false,
                "unknownProperty": "This should be ignored",
                "anotherUnknownField": 123
            }
            """;

        // When
        Alias alias = objectMapper.readValue(jsonWithUnknownProperty, Alias.class);

        // Then
        assertNotNull(alias);
        assertEquals(999, alias.getId());
        assertEquals(OwnerEntityType.PARTICIPANT, alias.getOwnerType());
        assertEquals(555, alias.getOwnerId());
        assertEquals("UNKNOWN_PROP_TEST", alias.getAlias());
        assertEquals(ReferencedEntityType.LOCATION, alias.getRefType());
        assertEquals(777, alias.getRefId());
        assertTrue(alias.isPrime());
        assertFalse(alias.isActive());
    }

    @Test
    @DisplayName("Should handle null values in JSON deserialization")
    void shouldHandleNullValuesInJsonDeserialization() throws Exception {
        // Given
        String jsonWithNulls = """
            {
                "id": 123,
                "ownerType": null,
                "ownerId": 456,
                "alias": null,
                "refType": null,
                "refId": 789,
                "prime": false,
                "active": true,
                "createdBy": null,
                "locationName": null
            }
            """;

        // When
        Alias alias = objectMapper.readValue(jsonWithNulls, Alias.class);

        // Then
        assertNotNull(alias);
        assertEquals(123, alias.getId());
        assertNull(alias.getOwnerType());
        assertEquals(456, alias.getOwnerId());
        assertNull(alias.getAlias());
        assertNull(alias.getRefType());
        assertEquals(789, alias.getRefId());
        assertFalse(alias.isPrime());
        assertTrue(alias.isActive());
        assertNull(alias.getCreatedBy());
        assertNull(alias.getLocationName());
    }

    private static Stream<Arguments> provideAliasData() {
        return Stream.of(
            Arguments.of(1, OwnerEntityType.PARTICIPANT, 100, "ALIAS_1", ReferencedEntityType.LOCATION, 200, true, true),
            Arguments.of(2, OwnerEntityType.PARTICIPANT, 101, "ALIAS_2", ReferencedEntityType.PARTICIPANT, 201, false, true),
            Arguments.of(3, OwnerEntityType.PARTICIPANT, 102, "ALIAS_3", ReferencedEntityType.LOCATION, 202, true, false),
            Arguments.of(4, OwnerEntityType.PARTICIPANT, 103, "", ReferencedEntityType.LOCATION, 203, false, false),
            Arguments.of(0, OwnerEntityType.PARTICIPANT, 0, null, ReferencedEntityType.PARTICIPANT, 0, false, false)
        );
    }
}
