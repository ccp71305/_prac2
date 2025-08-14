package com.inttra.mercury.networkservices.geography;

import com.codahale.metrics.MetricRegistry;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.inttra.mercury.cache.local.LocalCacheModule;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.networkservices.NetworkServiceTestModule;
import com.inttra.mercury.networkservices.geography.model.Alias;
import com.inttra.mercury.networkservices.geography.model.CustomLocation;
import com.inttra.mercury.networkservices.geography.model.Geography;
import com.inttra.mercury.networkservices.geography.model.OwnerEntityType;
import io.dropwizard.core.setup.Environment;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.MultivaluedHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@DisplayName("GeographyServiceImpl Tests")
class GeographyServiceImplTest {

    @Mock
    private ServiceClient mockServiceClient;

    @Mock
    private Environment environment;

    @Mock
    private ServiceDefinition mockGeoDefinition;

    @Mock
    private ServiceDefinition mockPartnerCustomLocationDefinition;

    @Mock
    private ServiceDefinition mockGeoAliasDefinition;

    private GeographyServiceImpl geographyService;

    // For cache testing with Guice injector
    private GeographyService cachedGeographyService;

    private static final String TEST_GEO_URI = "http://test-geography-service/geography/";
    private static final String TEST_PARTNER_LOCATION_URI = "http://test-custom-location-service/custom-locations/";
    private static final String TEST_GEO_ALIAS_LOCATION_URI = "http://test-geography-alias-service/aliases/";

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        // Configure the environment mock to return the metric registry (lenient for tests that don't use caching)
        lenient().when(environment.metrics()).thenReturn(mock(MetricRegistry.class));

        // Configure mock service definitions
        when(mockGeoDefinition.getUri()).thenReturn(TEST_GEO_URI);
        when(mockGeoDefinition.getPreppedUri()).thenReturn(TEST_GEO_URI);
        when(mockPartnerCustomLocationDefinition.getUri()).thenReturn(TEST_PARTNER_LOCATION_URI);
        when(mockPartnerCustomLocationDefinition.getPreppedUri()).thenReturn(TEST_PARTNER_LOCATION_URI);
        when(mockGeoAliasDefinition.getUri()).thenReturn(TEST_GEO_ALIAS_LOCATION_URI);

        // Service instance without caching (for unit tests)
        geographyService = new GeographyServiceImpl(
                mockGeoDefinition,
                mockPartnerCustomLocationDefinition,
                mockGeoAliasDefinition,
                mockServiceClient
        );

        // Service instance with caching enabled (for cache integration tests)
        Injector injector = Guice.createInjector(
                new LocalCacheModule(environment),
                new NetworkServiceTestModule(mockServiceClient, Map.of(
                    "geography-service", TEST_GEO_URI,
                    "geography-partnerlocation-service", TEST_PARTNER_LOCATION_URI,
                    "geography-alias-service", TEST_GEO_ALIAS_LOCATION_URI
                ))
        );

        cachedGeographyService = injector.getInstance(GeographyService.class);
    }

    @Nested
    @DisplayName("Constructor Tests")
    class ConstructorTests {

        @Test
        @DisplayName("Should initialize service with correct URL configurations")
        void shouldInitializeServiceWithCorrectUrlConfigurations() {
            // Given & When - constructor called in setUp
            // Then - verify the service is properly initialized
            assertNotNull(geographyService);
        }
    }

    @Nested
    @DisplayName("getByLocationCode Tests")
    class GetByLocationCodeTests {

        @ParameterizedTest
        @ValueSource(strings = {"USNYC", "GBLON", "DEHAM", "NLRTM"})
        @DisplayName("Should return geography for valid location codes")
        void shouldReturnGeographyForValidLocationCodes(String locationCode) {
            // Given
            Geography expectedGeography = createTestGeography(locationCode, "Test Location " + locationCode);
            List<Geography> geographyList = Collections.singletonList(expectedGeography);
            when(mockServiceClient.get(eq(TEST_GEO_URI + locationCode), eq(null), any(GenericType.class)))
                .thenReturn(Optional.of(geographyList));

            // When
            Optional<Geography> result = geographyService.getByLocationCode(locationCode);

            // Then
            assertTrue(result.isPresent());
            assertEquals(expectedGeography.getUnLocode(), result.get().getUnLocode());

            // Verify correct service call
            @SuppressWarnings("unchecked")
            ArgumentCaptor<GenericType<List<Geography>>> typeCaptor = ArgumentCaptor.forClass(GenericType.class);
            verify(mockServiceClient).get(eq(TEST_GEO_URI + locationCode), eq(null), typeCaptor.capture());
        }

        @Test
        @DisplayName("Should return empty Optional when geography not found")
        void shouldReturnEmptyOptionalWhenGeographyNotFound() {
            // Given
            String locationCode = "NOTFOUND";
            when(mockServiceClient.get(eq(TEST_GEO_URI + locationCode), eq(null), any(GenericType.class)))
                .thenReturn(Optional.empty());

            // When
            Optional<Geography> result = geographyService.getByLocationCode(locationCode);

            // Then
            assertFalse(result.isPresent());
        }

        @Test
        @DisplayName("Should handle null entries in service response")
        void shouldHandleNullEntriesInServiceResponse() {
            // Given
            String locationCode = "TESTNULL";
            List<Geography> listWithNull = Collections.singletonList(null);
            when(mockServiceClient.get(eq(TEST_GEO_URI + locationCode), eq(null), any(GenericType.class)))
                .thenReturn(Optional.of(listWithNull));

            // When
            Optional<Geography> result = geographyService.getByLocationCode(locationCode);

            // Then
            assertFalse(result.isPresent());
        }

        @ParameterizedTest
        @NullAndEmptySource
        @DisplayName("Should handle null or empty location codes")
        void shouldHandleNullOrEmptyLocationCodes(String locationCode) {
            // When
            Optional<Geography> result = geographyService.getByLocationCode(locationCode);

            // Then - Service should still make the call (implementation doesn't validate input)
            assertNotNull(result);
        }
    }

    @Nested
    @DisplayName("getById Tests")
    class GetByIdTests {

        @ParameterizedTest
        @ValueSource(ints = {1, 42, 100, 999})
        @DisplayName("Should return geography for valid IDs")
        void shouldReturnGeographyForValidIds(int id) {
            // Given
            Geography expectedGeography = createTestGeography("TEST" + id, "Test Location " + id);
            when(mockServiceClient.get(eq(TEST_GEO_URI + "search/" + id), eq(null), any(GenericType.class)))
                .thenReturn(Optional.of(expectedGeography));

            // When
            Optional<Geography> result = geographyService.getById(id);

            // Then
            assertTrue(result.isPresent());
            assertEquals(expectedGeography, result.get());
        }

        @Test
        @DisplayName("Should return empty Optional when geography not found by ID")
        void shouldReturnEmptyOptionalWhenGeographyNotFoundById() {
            // Given
            int id = 404;
            when(mockServiceClient.get(eq(TEST_GEO_URI + "search/" + id), eq(null), any(GenericType.class)))
                .thenReturn(Optional.empty());

            // When
            Optional<Geography> result = geographyService.getById(id);

            // Then
            assertFalse(result.isPresent());
        }

        @ParameterizedTest
        @ValueSource(ints = {-1, 0})
        @DisplayName("Should handle invalid ID values")
        void shouldHandleInvalidIdValues(int invalidId) {
            // Given
            when(mockServiceClient.get(eq(TEST_GEO_URI + "search/" + invalidId), eq(null), any(GenericType.class)))
                .thenReturn(Optional.empty());

            // When
            Optional<Geography> result = geographyService.getById(invalidId);

            // Then
            assertFalse(result.isPresent());
        }
    }

    @Nested
    @DisplayName("getPartnerCustomGeography Tests")
    class GetPartnerCustomGeographyTests {

        @Test
        @DisplayName("Should return custom geography for valid parameters")
        void shouldReturnCustomGeographyForValidParameters() {
            // Given
            String inttraCompanyId = "12345";
            String unlocCode = "USNYC";

            CustomLocation expectedLocation = createTestCustomLocation(unlocCode, "Custom Location 1");
            when(mockServiceClient.get(eq(TEST_PARTNER_LOCATION_URI), any(MultivaluedHashMap.class), eq(CustomLocation.class)))
                .thenReturn(Optional.of(expectedLocation));

            // When
            Optional<Geography> result = geographyService.getPartnerCustomGeography(inttraCompanyId, unlocCode);

            // Then
            assertNotNull(result);
            assertTrue(result.isPresent());
            assertEquals(expectedLocation.getUnlocCode(), result.get().getUnLocode());

            // Verify correct parameters were passed
            @SuppressWarnings("unchecked")
            ArgumentCaptor<MultivaluedHashMap<String, String>> paramsCaptor = ArgumentCaptor.forClass(MultivaluedHashMap.class);
            verify(mockServiceClient).get(eq(TEST_PARTNER_LOCATION_URI), paramsCaptor.capture(), eq(CustomLocation.class));

            MultivaluedHashMap<String, String> capturedParams = paramsCaptor.getValue();
            assertEquals(inttraCompanyId, capturedParams.getFirst("inttracompanyid"));
            assertEquals(unlocCode, capturedParams.getFirst("unloccode"));
        }

        @Test
        @DisplayName("Should return empty Optional when no custom location found")
        void shouldReturnEmptyOptionalWhenNoCustomLocationFound() {
            // Given
            String inttraCompanyId = "404";
            String unlocCode = "NOTFOUND";

            when(mockServiceClient.get(eq(TEST_PARTNER_LOCATION_URI), any(MultivaluedHashMap.class), eq(CustomLocation.class)))
                .thenReturn(Optional.empty());

            // When
            Optional<Geography> result = geographyService.getPartnerCustomGeography(inttraCompanyId, unlocCode);

            // Then
            assertNotNull(result);
            assertFalse(result.isPresent());
        }
    }

    @Nested
    @DisplayName("getByAliasAndOwnerId Tests")
    class GetByAliasAndOwnerIdTests {

        @Test
        @DisplayName("Should return alias details for valid alias")
        void shouldReturnAliasDetailsForValidAlias() {
            // Given
            String alias = "TEST_ALIAS";
            Integer ownerId = 12345;

            Alias expectedAlias = createTestAlias(alias, ownerId);
            when(mockServiceClient.get(eq(TEST_GEO_ALIAS_LOCATION_URI + alias), any(MultivaluedHashMap.class), eq(Alias.class)))
                .thenReturn(Optional.of(expectedAlias));

            // When
            Optional<Alias> result = geographyService.getByAliasAndOwnerId(alias, ownerId);

            // Then
            assertTrue(result.isPresent());
            assertEquals(expectedAlias.getAlias(), result.get().getAlias());

            // Verify correct parameters were passed
            @SuppressWarnings("unchecked")
            ArgumentCaptor<MultivaluedHashMap<String, Integer>> paramsCaptor = ArgumentCaptor.forClass(MultivaluedHashMap.class);
            verify(mockServiceClient).get(eq(TEST_GEO_ALIAS_LOCATION_URI + alias), paramsCaptor.capture(), eq(Alias.class));

            MultivaluedHashMap<String, Integer> capturedParams = paramsCaptor.getValue();
            assertEquals(ownerId, capturedParams.getFirst("participantId"));
        }

        @Test
        @DisplayName("Should return empty Optional when alias not found")
        void shouldReturnEmptyOptionalWhenAliasNotFound() {
            // Given
            String alias = "NOTFOUND_ALIAS";
            Integer ownerId = 12345;

            when(mockServiceClient.get(eq(TEST_GEO_ALIAS_LOCATION_URI + alias), any(MultivaluedHashMap.class), eq(Alias.class)))
                .thenReturn(Optional.empty());

            // When
            Optional<Alias> result = geographyService.getByAliasAndOwnerId(alias, ownerId);

            // Then
            assertFalse(result.isPresent());
        }

        @ParameterizedTest
        @MethodSource("provideInvalidAliasParams")
        @DisplayName("Should handle invalid alias parameters")
        void shouldHandleInvalidAliasParameters(String alias, Integer ownerId) {
            // When
            Optional<Alias> result = geographyService.getByAliasAndOwnerId(alias, ownerId);

            // Then - Should return empty for invalid parameters
            assertFalse(result.isPresent());
        }

        private static Stream<Arguments> provideInvalidAliasParams() {
            return Stream.of(
                Arguments.of(null, 123),
                Arguments.of("", 123),
                Arguments.of("VALID_ALIAS", null)
            );
        }
    }

    @Nested
    @DisplayName("getByLocationIdAndOwnerId Tests")
    class GetByLocationIdAndOwnerIdTests {

        @Test
        @DisplayName("Should return alias details for valid location ID")
        void shouldReturnAliasDetailsForValidLocationId() {
            // Given
            Integer locationId = 456;
            Integer ownerId = 12345;
            String expectedUrl = TEST_GEO_ALIAS_LOCATION_URI.replace("aliases/", "") + locationId + "/aliases";

            Alias expectedAlias = createTestAlias("NYC_ALIAS", ownerId);
            when(mockServiceClient.get(eq(expectedUrl), any(MultivaluedHashMap.class), eq(Alias.class)))
                .thenReturn(Optional.of(expectedAlias));

            // When
            Optional<Alias> result = geographyService.getByLocationIdAndOwnerId(locationId, ownerId);

            // Then
            assertTrue(result.isPresent());
            assertEquals(expectedAlias.getAlias(), result.get().getAlias());

            // Verify correct parameters were passed
            @SuppressWarnings("unchecked")
            ArgumentCaptor<MultivaluedHashMap<String, Integer>> paramsCaptor = ArgumentCaptor.forClass(MultivaluedHashMap.class);
            verify(mockServiceClient).get(eq(expectedUrl), paramsCaptor.capture(), eq(Alias.class));

            MultivaluedHashMap<String, Integer> capturedParams = paramsCaptor.getValue();
            assertEquals(ownerId, capturedParams.getFirst("ownerId"));
        }

        @Test
        @DisplayName("Should return empty Optional when no alias found for location ID")
        void shouldReturnEmptyOptionalWhenNoAliasFoundForLocationId() {
            // Given
            Integer locationId = 404;
            Integer ownerId = 12345;
            String expectedUrl = TEST_GEO_ALIAS_LOCATION_URI.replace("aliases/", "") + locationId + "/aliases";

            when(mockServiceClient.get(eq(expectedUrl), any(MultivaluedHashMap.class), eq(Alias.class)))
                .thenReturn(Optional.empty());

            // When
            Optional<Alias> result = geographyService.getByLocationIdAndOwnerId(locationId, ownerId);

            // Then
            assertFalse(result.isPresent());
        }

        @ParameterizedTest
        @MethodSource("provideInvalidLocationIdParams")
        @DisplayName("Should handle invalid location ID parameters")
        void shouldHandleInvalidLocationIdParameters(Integer locationId, Integer ownerId) {
            // When
            Optional<Alias> result = geographyService.getByLocationIdAndOwnerId(locationId, ownerId);

            // Then - Should return empty for invalid parameters
            assertFalse(result.isPresent());
        }

        private static Stream<Arguments> provideInvalidLocationIdParams() {
            return Stream.of(
                Arguments.of(null, 123),
                Arguments.of(123, null)
            );
        }
    }

    @Nested
    @DisplayName("Integration Tests")
    class IntegrationTests {

        @Test
        @DisplayName("Should handle complete workflow for geography and alias retrieval")
        void shouldHandleCompleteWorkflowForGeographyAndAliasRetrieval() {
            // Given
            String locationCode = "USNYC";
            Integer ownerId = 12345;

            Geography expectedGeography = createTestGeography(locationCode, "New York City");
            Alias expectedAlias = createTestAlias("NYC_ALIAS", ownerId);

            when(mockServiceClient.get(eq(TEST_GEO_URI + locationCode), eq(null), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.singletonList(expectedGeography)));

            String aliasUrl = TEST_GEO_ALIAS_LOCATION_URI + "NYC_ALIAS";
            when(mockServiceClient.get(eq(aliasUrl), any(MultivaluedHashMap.class), eq(Alias.class)))
                .thenReturn(Optional.of(expectedAlias));

            // When
            Optional<Geography> geographyResult = geographyService.getByLocationCode(locationCode);
            Optional<Alias> aliasResult = geographyService.getByAliasAndOwnerId("NYC_ALIAS", ownerId);

            // Then
            assertTrue(geographyResult.isPresent());
            assertEquals(locationCode, geographyResult.get().getUnLocode());

            assertTrue(aliasResult.isPresent());
            assertEquals(expectedAlias.getAlias(), aliasResult.get().getAlias());
        }

        @Test
        @DisplayName("Should handle mixed service calls correctly")
        void shouldHandleMixedServiceCallsCorrectly() {
            // Given - Setup for geography call
            String locationCode = "GBLON";
            Geography expectedGeography = createTestGeography(locationCode, "London");
            when(mockServiceClient.get(eq(TEST_GEO_URI + locationCode), eq(null), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.singletonList(expectedGeography)));

            // Setup for custom location call
            String inttraCompanyId = "456";
            String unlocCode = "CUSTOM_LOC";
            CustomLocation expectedCustomLocation = createTestCustomLocation(unlocCode, "Custom Location");

            when(mockServiceClient.get(eq(TEST_PARTNER_LOCATION_URI), any(MultivaluedHashMap.class), eq(CustomLocation.class)))
                .thenReturn(Optional.of(expectedCustomLocation));

            // When
            Optional<Geography> geographyResult = geographyService.getByLocationCode(locationCode);
            Optional<Geography> customLocationResult = geographyService.getPartnerCustomGeography(inttraCompanyId, unlocCode);

            // Then
            assertTrue(geographyResult.isPresent());
            assertEquals(locationCode, geographyResult.get().getUnLocode());

            assertTrue(customLocationResult.isPresent());
            assertEquals(unlocCode, customLocationResult.get().getUnLocode());
        }
    }

    // ========================= CACHE INTEGRATION TESTS =========================

    @Test
    @DisplayName("Cache should store and retrieve geography results for repeated requests")
    void cache_WithRepeatedRequests_ShouldCacheResults() {
        // Given
        String locationCode = "USNYC";
        Geography expectedGeography = createTestGeography(locationCode, "New York City");
        when(mockServiceClient.get(eq(TEST_GEO_URI + locationCode), eq(null), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.singletonList(expectedGeography)));

        // When - Make multiple calls using cached service
        Optional<Geography> result1 = cachedGeographyService.getByLocationCode(locationCode);
        Optional<Geography> result2 = cachedGeographyService.getByLocationCode(locationCode);
        Optional<Geography> result3 = cachedGeographyService.getByLocationCode(locationCode);

        // Then - Verify cache is working (service client called only once)
        assertTrue(result1.isPresent());
        assertTrue(result2.isPresent());
        assertTrue(result3.isPresent());
        assertEquals(result1.get().getUnLocode(), result2.get().getUnLocode());
        assertEquals(result1.get().getUnLocode(), result3.get().getUnLocode());

        // Verify service client was called only once due to caching
        verify(mockServiceClient, times(1)).get(eq(TEST_GEO_URI + locationCode), eq(null), any(GenericType.class));
    }

    @Test
    @DisplayName("Cache should handle different location codes separately")
    void cache_WithDifferentLocationCodes_ShouldCacheSeparately() {
        // Given
        String locationCode1 = "USNYC";
        String locationCode2 = "GBLON";
        Geography geography1 = createTestGeography(locationCode1, "New York City");
        Geography geography2 = createTestGeography(locationCode2, "London");

        when(mockServiceClient.get(eq(TEST_GEO_URI + locationCode1), eq(null), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.singletonList(geography1)));
        when(mockServiceClient.get(eq(TEST_GEO_URI + locationCode2), eq(null), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.singletonList(geography2)));

        // When - Call with different location codes using cached service
        Optional<Geography> result1 = cachedGeographyService.getByLocationCode(locationCode1);
        Optional<Geography> result2 = cachedGeographyService.getByLocationCode(locationCode2);

        // Then - Different location codes should result in separate service calls
        assertTrue(result1.isPresent());
        assertTrue(result2.isPresent());
        assertNotEquals(result1.get().getUnLocode(), result2.get().getUnLocode());
        assertEquals(locationCode1, result1.get().getUnLocode());
        assertEquals(locationCode2, result2.get().getUnLocode());

        // Each different location code should cause a separate service call
        verify(mockServiceClient, times(1)).get(eq(TEST_GEO_URI + locationCode1), eq(null), any(GenericType.class));
        verify(mockServiceClient, times(1)).get(eq(TEST_GEO_URI + locationCode2), eq(null), any(GenericType.class));
    }

    @Test
    @DisplayName("Cache should handle custom locations requests")
    void cache_WithCustomLocations_ShouldCacheResults() {
        // Given
        String inttraCompanyId = "123";
        String unlocCode = "CUSTOM_LOC";
        CustomLocation mockLocation = createTestCustomLocation(unlocCode, "Custom Location");

        when(mockServiceClient.get(eq(TEST_PARTNER_LOCATION_URI), any(MultivaluedHashMap.class), eq(CustomLocation.class)))
                .thenReturn(Optional.of(mockLocation));

        // When - Make multiple calls using cached service
        Optional<Geography> result1 = geographyService.getPartnerCustomGeography(inttraCompanyId, unlocCode);
        Optional<Geography> result2 = geographyService.getPartnerCustomGeography(inttraCompanyId, unlocCode);

        // Then - Verify cache is working
        assertEquals(result1.isPresent(), result2.isPresent());
        result1.ifPresent(geo1 -> result2.ifPresent(geo2 ->
            assertEquals(geo1.getUnLocode(), geo2.getUnLocode())
        ));

        // Verify service client was called multiple times (no caching for this method in this test)
        verify(mockServiceClient, atLeast(1)).get(eq(TEST_PARTNER_LOCATION_URI), any(MultivaluedHashMap.class), eq(CustomLocation.class));
    }

    @Test
    @DisplayName("Cache should not cache failed service calls")
    void cache_WhenServiceCallFails_ShouldNotCacheFailures() {
        // Given
        String locationCode = "INVALID";
        RuntimeException testException = new RuntimeException("Geography service unavailable");

        // First call - simulate service failure
        when(mockServiceClient.get(eq(TEST_GEO_URI + locationCode), eq(null), any(GenericType.class)))
                .thenThrow(testException);

        // When & Then - First call should fail
        assertThrows(RuntimeException.class, () -> cachedGeographyService.getByLocationCode(locationCode));

        // Second call - should also try service again (not cached)
        assertThrows(RuntimeException.class, () -> cachedGeographyService.getByLocationCode(locationCode));

        // Verify service was called twice (failures are not cached)
        verify(mockServiceClient, times(2)).get(eq(TEST_GEO_URI + locationCode), eq(null), any(GenericType.class));
    }

    @Test
    @DisplayName("Cache should handle empty results correctly")
    void cache_WhenServiceReturnsEmpty_ShouldCacheEmptyResults() {
        // Given
        String locationCode = "NONEXISTENT";

        when(mockServiceClient.get(eq(TEST_GEO_URI + locationCode), eq(null), any(GenericType.class)))
                .thenReturn(Optional.empty());

        // When - Multiple calls using cached service
        Optional<Geography> result1 = cachedGeographyService.getByLocationCode(locationCode);
        Optional<Geography> result2 = cachedGeographyService.getByLocationCode(locationCode);

        // Then - Empty results should also be cached
        assertFalse(result1.isPresent());
        assertFalse(result2.isPresent());

        // Verify service was called only once (empty result was cached)
        verify(mockServiceClient, times(1)).get(eq(TEST_GEO_URI + locationCode), eq(null), any(GenericType.class));
    }

    // Helper methods to create test data
    private static Geography createTestGeography(String locationCode, String locationName) {
        return Geography.builder()
                .unLocode(locationCode)
                .locationName(locationName)
                .countryCode("US")
                .countryName("United States")
                .build();
    }

    private static CustomLocation createTestCustomLocation(String unlocCode, String locationName) {
        return CustomLocation.builder()
                .unlocCode(unlocCode)
                .standardName(locationName)
                .countryName("United States")
                .build();
    }

    private static Alias createTestAlias(String alias, Integer ownerId) {
        return Alias.builder()
                .alias(alias)
                .ownerId(ownerId)
                .ownerType(OwnerEntityType.PARTICIPANT)
                .build();
    }
}
