package com.inttra.mercury.networkservices.participant;

import com.inttra.mercury.util.JsonSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("NetworkParticipantQuery Tests")
class NetworkParticipantQueryTest {

    @Test
    @DisplayName("Should create NetworkParticipantQuery with builder pattern")
    void shouldCreateNetworkParticipantQueryWithBuilder() {
        // Given
        String type = "CARRIER";
        String globalId = "GLOBAL_12345";
        String globalParentId = "PARENT_67890";
        String name = "Test Company";
        String name1 = "Test Company Name 1";
        String name2 = "Test Company Name 2";
        String status = "ACTIVE";
        String inttraCompanyId = "INTTRA_12345";
        String carrierId = "CARRIER_67890";
        String scacCode = "SCAC";
        String networkFunctionCode = "FUNCTION_123";

        // When
        NetworkParticipantQuery query = NetworkParticipantQuery.builder()
                .type(type)
                .globalId(globalId)
                .globalParentId(globalParentId)
                .name(name)
                .name1(name1)
                .name2(name2)
                .status(status)
                .inttraCompanyId(inttraCompanyId)
                .carrierId(carrierId)
                .scacCode(scacCode)
                .networkFunctionCode(networkFunctionCode)
                .build();

        // Then
        assertEquals(type, query.type());
        assertEquals(globalId, query.globalId());
        assertEquals(globalParentId, query.globalParentId());
        assertEquals(name, query.name());
        assertEquals(name1, query.name1());
        assertEquals(name2, query.name2());
        assertEquals(status, query.status());
        assertEquals(inttraCompanyId, query.inttraCompanyId());
        assertEquals(carrierId, query.carrierId());
        assertEquals(scacCode, query.scacCode());
        assertEquals(networkFunctionCode, query.networkFunctionCode());
    }

    @Test
    @DisplayName("Should create NetworkParticipantQuery with minimal data")
    void shouldCreateNetworkParticipantQueryWithMinimalData() {
        // When
        NetworkParticipantQuery query = NetworkParticipantQuery.builder()
                .inttraCompanyId("MINIMAL_12345")
                .build();

        // Then
        assertNull(query.type());
        assertNull(query.globalId());
        assertNull(query.globalParentId());
        assertNull(query.name());
        assertNull(query.name1());
        assertNull(query.name2());
        assertNull(query.status());
        assertEquals("MINIMAL_12345", query.inttraCompanyId());
        assertNull(query.carrierId());
        assertNull(query.scacCode());
        assertNull(query.networkFunctionCode());
    }

    @ParameterizedTest
    @MethodSource("provideQueryData")
    @DisplayName("Should handle various query data combinations")
    void shouldHandleVariousQueryDataCombinations(String type, String globalId, String name, String inttraCompanyId,
                                                 String status, String scacCode) {
        // When
        NetworkParticipantQuery query = NetworkParticipantQuery.builder()
                .type(type)
                .globalId(globalId)
                .name(name)
                .inttraCompanyId(inttraCompanyId)
                .status(status)
                .scacCode(scacCode)
                .build();

        // Then
        assertEquals(type, query.type());
        assertEquals(globalId, query.globalId());
        assertEquals(name, query.name());
        assertEquals(inttraCompanyId, query.inttraCompanyId());
        assertEquals(status, query.status());
        assertEquals(scacCode, query.scacCode());
    }

    @Test
    @DisplayName("Should convert query to map with all parameters")
    void shouldConvertQueryToMapWithAllParameters() {
        // Given
        NetworkParticipantQuery query = NetworkParticipantQuery.builder()
                .type("CARRIER")
                .globalId("GLOBAL_123")
                .globalParentId("PARENT_456")
                .name("Test Company")
                .name1("Test Name 1")
                .name2("Test Name 2")
                .status("ACTIVE")
                .inttraCompanyId("INTTRA_789")
                .carrierId("CARRIER_012")
                .scacCode("SCAC")
                .networkFunctionCode("FUNC_345")
                .build();

        // When
        Map<String, String> result = query.toMap();

        // Then
        assertEquals(11, result.size());
        assertEquals("CARRIER", result.get("type"));
        assertEquals("GLOBAL_123", result.get("globalId"));
        assertEquals("PARENT_456", result.get("globalParentId"));
        assertEquals("Test Company", result.get("name"));
        assertEquals("Test Name 1", result.get("name1"));
        assertEquals("Test Name 2", result.get("name2"));
        assertEquals("ACTIVE", result.get("status"));
        assertEquals("INTTRA_789", result.get("inttraCompanyId"));
        assertEquals("CARRIER_012", result.get("carrierId"));
        assertEquals("SCAC", result.get("scacCode"));
        assertEquals("FUNC_345", result.get("networkFunctionCode"));
    }

    @Test
    @DisplayName("Should convert query to map excluding null parameters")
    void shouldConvertQueryToMapExcludingNullParameters() {
        // Given
        NetworkParticipantQuery query = NetworkParticipantQuery.builder()
                .type("CARRIER")
                .globalId(null)
                .name("Test Company")
                .inttraCompanyId(null)
                .status("ACTIVE")
                .scacCode("SCAC")
                .build();

        // When
        Map<String, String> result = query.toMap();

        // Then
        assertEquals(4, result.size()); // Only non-null values should be included
        assertEquals("CARRIER", result.get("type"));
        assertEquals("Test Company", result.get("name"));
        assertEquals("ACTIVE", result.get("status"));
        assertEquals("SCAC", result.get("scacCode"));
        assertFalse(result.containsKey("globalId"));
        assertFalse(result.containsKey("inttraCompanyId"));
    }

    @Test
    @DisplayName("Should convert empty query to empty map")
    void shouldConvertEmptyQueryToEmptyMap() {
        // Given
        NetworkParticipantQuery query = NetworkParticipantQuery.builder().build();

        // When
        Map<String, String> result = query.toMap();

        // Then
        assertTrue(result.isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "\t", "\n"})
    @DisplayName("Should handle null and empty string values in map conversion")
    void shouldHandleNullAndEmptyStringValuesInMapConversion(String value) {
        // Given
        NetworkParticipantQuery query = NetworkParticipantQuery.builder()
                .type(value)
                .name("Valid Name")
                .status(value)
                .build();

        // When
        Map<String, String> result = query.toMap();

        // Then
        if (value == null) {
            assertEquals(1, result.size());
            assertEquals("Valid Name", result.get("name"));
            assertFalse(result.containsKey("type"));
            assertFalse(result.containsKey("status"));
        } else {
            // Empty and whitespace strings are included
            assertEquals(3, result.size());
            assertEquals(value, result.get("type"));
            assertEquals("Valid Name", result.get("name"));
            assertEquals(value, result.get("status"));
        }
    }

    @Test
    @DisplayName("Should serialize and deserialize to JSON correctly using JsonSupport")
    void shouldSerializeAndDeserializeToJsonCorrectlyUsingJsonSupport() throws Exception {
        // Given
        NetworkParticipantQuery originalQuery = NetworkParticipantQuery.builder()
                .type("JSON_CARRIER")
                .globalId("JSON_GLOBAL_123")
                .name("JSON Test Company")
                .inttraCompanyId("JSON_INTTRA_456")
                .status("JSON_ACTIVE")
                .scacCode("JSON")
                .build();

        // When
        String json = JsonSupport.toJson(originalQuery);
        NetworkParticipantQuery deserializedQuery = JsonSupport.fromJson(json, NetworkParticipantQuery.class);

        // Then
        assertEquals(originalQuery.type(), deserializedQuery.type());
        assertEquals(originalQuery.globalId(), deserializedQuery.globalId());
        assertEquals(originalQuery.name(), deserializedQuery.name());
        assertEquals(originalQuery.inttraCompanyId(), deserializedQuery.inttraCompanyId());
        assertEquals(originalQuery.status(), deserializedQuery.status());
        assertEquals(originalQuery.scacCode(), deserializedQuery.scacCode());
    }

    @Test
    @DisplayName("Should handle record equality correctly")
    void shouldHandleRecordEqualityCorrectly() {
        // Given
        NetworkParticipantQuery query1 = NetworkParticipantQuery.builder()
                .type("CARRIER")
                .globalId("GLOBAL_123")
                .name("Test Company")
                .status("ACTIVE")
                .build();

        NetworkParticipantQuery query2 = NetworkParticipantQuery.builder()
                .type("CARRIER")
                .globalId("GLOBAL_123")
                .name("Test Company")
                .status("ACTIVE")
                .build();

        NetworkParticipantQuery query3 = NetworkParticipantQuery.builder()
                .type("SHIPPER")
                .globalId("GLOBAL_456")
                .name("Different Company")
                .status("INACTIVE")
                .build();

        // Then
        assertEquals(query1, query2);
        assertEquals(query1.hashCode(), query2.hashCode());
        assertNotEquals(query1, query3);
        assertNotEquals(query1.hashCode(), query3.hashCode());
    }

    @Test
    @DisplayName("Should handle toString method correctly")
    void shouldHandleToStringMethodCorrectly() {
        // Given
        NetworkParticipantQuery query = NetworkParticipantQuery.builder()
                .type("CARRIER")
                .name("Test Company")
                .inttraCompanyId("INTTRA_123")
                .build();

        // When
        String toString = query.toString();

        // Then
        assertNotNull(toString);
        assertTrue(toString.contains("NetworkParticipantQuery"));
        assertTrue(toString.contains("CARRIER"));
        assertTrue(toString.contains("Test Company"));
        assertTrue(toString.contains("INTTRA_123"));
    }

    @Test
    @DisplayName("Should handle complex query scenarios")
    void shouldHandleComplexQueryScenarios() {
        // Given - Complex query with multiple search criteria
        NetworkParticipantQuery complexQuery = NetworkParticipantQuery.builder()
                .type("FREIGHT_FORWARDER")
                .globalParentId("PARENT_COMPLEX_123")
                .name("Complex Logistics Company")
                .name1("Complex Logistics")
                .name2("CLC International")
                .status("ACTIVE")
                .inttraCompanyId("COMPLEX_INTTRA_456")
                .carrierId("COMPLEX_CARRIER_789")
                .scacCode("CPLX")
                .networkFunctionCode("MULTI_MODAL")
                .build();

        // When
        Map<String, String> result = complexQuery.toMap();

        // Then
        assertEquals(10, result.size());
        assertEquals("FREIGHT_FORWARDER", result.get("type"));
        assertEquals("PARENT_COMPLEX_123", result.get("globalParentId"));
        assertEquals("Complex Logistics Company", result.get("name"));
        assertEquals("Complex Logistics", result.get("name1"));
        assertEquals("CLC International", result.get("name2"));
        assertEquals("ACTIVE", result.get("status"));
        assertEquals("COMPLEX_INTTRA_456", result.get("inttraCompanyId"));
        assertEquals("COMPLEX_CARRIER_789", result.get("carrierId"));
        assertEquals("CPLX", result.get("scacCode"));
        assertEquals("MULTI_MODAL", result.get("networkFunctionCode"));
    }

    private static Stream<Arguments> provideQueryData() {
        return Stream.of(
            Arguments.of("CARRIER", "GLOBAL_1", "Company 1", "INTTRA_1", "ACTIVE", "SCAC1"),
            Arguments.of("SHIPPER", "GLOBAL_2", "Company 2", "INTTRA_2", "INACTIVE", "SCAC2"),
            Arguments.of("FREIGHT_FORWARDER", "GLOBAL_3", "Company 3", "INTTRA_3", "PENDING", "SCAC3"),
            Arguments.of(null, null, null, null, null, null),
            Arguments.of("", "", "", "", "", ""),
            Arguments.of("BROKER", "GLOBAL_5", "Company 5", null, "ACTIVE", "SCAC5")
        );
    }
}
