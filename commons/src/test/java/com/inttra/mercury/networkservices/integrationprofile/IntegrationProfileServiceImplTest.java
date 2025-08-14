package com.inttra.mercury.networkservices.integrationprofile;

import com.codahale.metrics.MetricRegistry;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.inttra.mercury.cache.local.LocalCacheModule;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.networkservices.NetworkServiceTestModule;
import com.inttra.mercury.networkservices.integrationprofile.model.IntegrationProfile;
import com.inttra.mercury.networkservices.integrationprofile.model.IntegrationProfileAttribute;
import io.dropwizard.core.setup.Environment;
import jakarta.ws.rs.core.GenericType;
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

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@DisplayName("IntegrationProfileServiceImpl Tests")
class IntegrationProfileServiceImplTest {

    @Mock
    private ServiceClient mockServiceClient;

    @Mock
    private Environment environment;

    private IntegrationProfileServiceImpl integrationProfileService;

    // For cache testing with Guice injector
    private IntegrationProfileService cachedIntegrationProfileService;

    private static final String BASE_SERVICE_URI = "http://test-integration-profile-service/profiles/";

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        // Configure the environment mock to return the metric registry (lenient for tests that don't use caching)
        lenient().when(environment.metrics()).thenReturn(mock(MetricRegistry.class));

        // Create real ServiceDefinition instance instead of mocking
        ServiceDefinition serviceDefinition = ServiceDefinition.builder()
                .uri(BASE_SERVICE_URI)
                .build();

        // Service instance without caching (for unit tests)
        integrationProfileService = new IntegrationProfileServiceImpl(serviceDefinition, mockServiceClient);

        // Service instance with caching enabled (for cache integration tests)
        Injector injector = Guice.createInjector(
                new LocalCacheModule(environment),
                NetworkServiceTestModule.forCustomService(mockServiceClient, "integration-profile-service", BASE_SERVICE_URI)
        );

        cachedIntegrationProfileService = injector.getInstance(IntegrationProfileService.class);
    }

    @Nested
    @DisplayName("Constructor Tests")
    class ConstructorTests {

        @Test
        @DisplayName("Should initialize service with correct dependencies")
        void shouldInitializeServiceWithCorrectDependencies() {
            // Given & When - constructor called in setUp
            // Then - verify the service is properly initialized
            assertNotNull(integrationProfileService);
        }
    }

    @Nested
    @DisplayName("getIntegrationProfiles Tests")
    class GetIntegrationProfilesTests {

        @Test
        @DisplayName("Should return list of integration profiles when service call succeeds")
        void shouldReturnListOfIntegrationProfilesWhenServiceCallSucceeds() {
            // Given
            List<IntegrationProfile> expectedProfiles = Arrays.asList(
                createTestIntegrationProfile(1, 100, "Profile 1", "EDI", "ACTIVE"),
                createTestIntegrationProfile(2, 200, "Profile 2", "MFT", "ACTIVE"),
                createTestIntegrationProfile(3, 300, "Profile 3", "API", "INACTIVE")
            );

            when(mockServiceClient.get(eq(BASE_SERVICE_URI), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(expectedProfiles));

            // When
            List<IntegrationProfile> result = integrationProfileService.getIntegrationProfiles();

            // Then
            assertNotNull(result);
            assertEquals(3, result.size());
            assertEquals(expectedProfiles, result);

            // Verify correct service call
            @SuppressWarnings("unchecked")
            ArgumentCaptor<GenericType<List<IntegrationProfile>>> typeCaptor = ArgumentCaptor.forClass(GenericType.class);
            verify(mockServiceClient).get(eq(BASE_SERVICE_URI), isNull(), typeCaptor.capture());
        }

        @Test
        @DisplayName("Should return empty list when service returns empty optional")
        void shouldReturnEmptyListWhenServiceReturnsEmptyOptional() {
            // Given
            when(mockServiceClient.get(eq(BASE_SERVICE_URI), isNull(), any(GenericType.class)))
                .thenReturn(Optional.empty());

            // When
            List<IntegrationProfile> result = integrationProfileService.getIntegrationProfiles();

            // Then
            assertNotNull(result);
            assertTrue(result.isEmpty());
            assertEquals(Collections.emptyList(), result);
        }

        @Test
        @DisplayName("Should return empty list when service returns empty list")
        void shouldReturnEmptyListWhenServiceReturnsEmptyList() {
            // Given
            when(mockServiceClient.get(eq(BASE_SERVICE_URI), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.emptyList()));

            // When
            List<IntegrationProfile> result = integrationProfileService.getIntegrationProfiles();

            // Then
            assertNotNull(result);
            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("Should return single profile in list when service returns single profile")
        void shouldReturnSingleProfileInListWhenServiceReturnsSingleProfile() {
            // Given
            IntegrationProfile singleProfile = createTestIntegrationProfile(1, 100, "Single Profile", "EDI", "ACTIVE");
            List<IntegrationProfile> singleProfileList = Collections.singletonList(singleProfile);

            when(mockServiceClient.get(eq(BASE_SERVICE_URI), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(singleProfileList));

            // When
            List<IntegrationProfile> result = integrationProfileService.getIntegrationProfiles();

            // Then
            assertNotNull(result);
            assertEquals(1, result.size());
            assertEquals(singleProfile, result.get(0));
        }

        @ParameterizedTest
        @MethodSource("provideLargeProfileLists")
        @DisplayName("Should handle large lists of integration profiles")
        void shouldHandleLargeListsOfIntegrationProfiles(List<IntegrationProfile> largeProfileList) {
            // Given
            when(mockServiceClient.get(eq(BASE_SERVICE_URI), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(largeProfileList));

            // When
            List<IntegrationProfile> result = integrationProfileService.getIntegrationProfiles();

            // Then
            assertNotNull(result);
            assertEquals(largeProfileList.size(), result.size());
            assertEquals(largeProfileList, result);
        }

        private static Stream<Arguments> provideLargeProfileLists() {
            // Create different sized lists for testing
            List<IntegrationProfile> mediumList = Stream.iterate(1, i -> i + 1)
                .limit(50)
                .map(i -> createTestIntegrationProfile(i, i * 10, "Profile " + i, "EDI", "ACTIVE"))
                .toList();

            List<IntegrationProfile> largeList = Stream.iterate(1, i -> i + 1)
                .limit(100)
                .map(i -> createTestIntegrationProfile(i, i * 10, "Profile " + i, "MFT", "ACTIVE"))
                .toList();

            return Stream.of(
                Arguments.of(mediumList),
                Arguments.of(largeList)
            );
        }
    }

    @Nested
    @DisplayName("getIntegrationProfile Tests")
    class GetIntegrationProfileTests {

        @ParameterizedTest
        @MethodSource("provideValidProfileIds")
        @DisplayName("Should return integration profile for valid IDs")
        void shouldReturnIntegrationProfileForValidIds(String profileId, IntegrationProfile expectedProfile) {
            // Given
            String expectedUrl = BASE_SERVICE_URI + profileId;
            when(mockServiceClient.get(eq(expectedUrl), isNull(), eq(IntegrationProfile.class)))
                .thenReturn(Optional.of(expectedProfile));

            // When
            IntegrationProfile result = integrationProfileService.getIntegrationProfile(profileId);

            // Then
            assertNotNull(result);
            assertEquals(expectedProfile, result);
            assertEquals(expectedProfile.getIntegrationProfileId(), result.getIntegrationProfileId());
            assertEquals(expectedProfile.getName(), result.getName());
            assertEquals(expectedProfile.getIntegrationProtocolCode(), result.getIntegrationProtocolCode());

            // Verify correct service call
            verify(mockServiceClient).get(eq(expectedUrl), isNull(), eq(IntegrationProfile.class));
        }

        @Test
        @DisplayName("Should return null when profile not found")
        void shouldReturnNullWhenProfileNotFound() {
            // Given
            String profileId = "NOT_FOUND";
            String expectedUrl = BASE_SERVICE_URI + profileId;
            when(mockServiceClient.get(eq(expectedUrl), isNull(), eq(IntegrationProfile.class)))
                .thenReturn(Optional.empty());

            // When
            IntegrationProfile result = integrationProfileService.getIntegrationProfile(profileId);

            // Then
            assertNull(result);
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"  ", "\t", "\n", " \t \n "})
        @DisplayName("Should return null for blank profile IDs")
        void shouldReturnNullForBlankProfileIds(String blankId) {
            // When
            IntegrationProfile result = integrationProfileService.getIntegrationProfile(blankId);

            // Then
            assertNull(result);
        }

        @Test
        @DisplayName("Should handle profile with complex attributes")
        void shouldHandleProfileWithComplexAttributes() {
            // Given
            String profileId = "COMPLEX_PROFILE";
            List<IntegrationProfileAttribute> complexAttributes = Arrays.asList(
                IntegrationProfileAttribute.builder().code("ediId").value("COMPLEX_EDI_123").build(),
                IntegrationProfileAttribute.builder().code("mftId").value("COMPLEX_MFT_456").build(),
                IntegrationProfileAttribute.builder().code("customAttribute1").value("CUSTOM_VALUE_1").build(),
                IntegrationProfileAttribute.builder().code("customAttribute2").value("CUSTOM_VALUE_2").build()
            );

            IntegrationProfile complexProfile = IntegrationProfile.builder()
                .integrationProfileId(999)
                .networkParticipantId(888)
                .name("Complex Integration Profile")
                .integrationProtocolCode("HYBRID")
                .integrationProfileAttributes(complexAttributes)
                .status("ACTIVE")
                .createdBy("complex_user")
                .createdDateUtc("2023-07-01 10:00:00")
                .lastModifiedBy("complex_modifier")
                .lastModifiedByDateUtc("2023-07-02 11:00:00")
                .build();

            String expectedUrl = BASE_SERVICE_URI + profileId;
            when(mockServiceClient.get(eq(expectedUrl), isNull(), eq(IntegrationProfile.class)))
                .thenReturn(Optional.of(complexProfile));

            // When
            IntegrationProfile result = integrationProfileService.getIntegrationProfile(profileId);

            // Then
            assertNotNull(result);
            assertEquals(complexProfile, result);
            assertEquals(4, result.getIntegrationProfileAttributes().size());
            assertEquals("COMPLEX_EDI_123", result.getEDIId());
            assertEquals("COMPLEX_MFT_456", result.getMFTId());
        }

        @ParameterizedTest
        @ValueSource(strings = {"1", "123", "PROFILE_ABC", "SPECIAL-CHARS_123", "profile.with.dots"})
        @DisplayName("Should handle various profile ID formats")
        void shouldHandleVariousProfileIdFormats(String profileId) {
            // Given
            IntegrationProfile testProfile = createTestIntegrationProfile(1, 100, "Test Profile", "EDI", "ACTIVE");
            String expectedUrl = BASE_SERVICE_URI + profileId;
            when(mockServiceClient.get(eq(expectedUrl), isNull(), eq(IntegrationProfile.class)))
                .thenReturn(Optional.of(testProfile));

            // When
            IntegrationProfile result = integrationProfileService.getIntegrationProfile(profileId);

            // Then
            assertNotNull(result);
            assertEquals(testProfile, result);
        }

        private static Stream<Arguments> provideValidProfileIds() {
            return Stream.of(
                Arguments.of("1", createTestIntegrationProfile(1, 100, "Profile 1", "EDI", "ACTIVE")),
                Arguments.of("2", createTestIntegrationProfile(2, 200, "Profile 2", "MFT", "ACTIVE")),
                Arguments.of("ABC123", createTestIntegrationProfile(3, 300, "Profile ABC", "API", "INACTIVE")),
                Arguments.of("COMPLEX_ID_456", createTestIntegrationProfile(4, 400, "Complex Profile", "HYBRID", "PENDING"))
            );
        }
    }

    @Nested
    @DisplayName("Integration Tests")
    class IntegrationTests {

        @Test
        @DisplayName("Should handle complete workflow for profile retrieval")
        void shouldHandleCompleteWorkflowForProfileRetrieval() {
            // Given
            String profileId = "INTEGRATION_TEST";
            List<IntegrationProfileAttribute> attributes = Arrays.asList(
                IntegrationProfileAttribute.builder().code("ediId").value("INTEGRATION_EDI_789").build(),
                IntegrationProfileAttribute.builder().code("mftId").value("INTEGRATION_MFT_012").build()
            );

            IntegrationProfile expectedProfile = IntegrationProfile.builder()
                .integrationProfileId(123)
                .networkParticipantId(456)
                .name("Integration Test Profile")
                .integrationProtocolCode("EDI")
                .integrationProfileAttributes(attributes)
                .status("ACTIVE")
                .createdBy("integration_user")
                .createdDateUtc("2023-08-01 12:00:00")
                .lastModifiedBy("integration_modifier")
                .lastModifiedByDateUtc("2023-08-02 13:00:00")
                .build();

            String expectedUrl = BASE_SERVICE_URI + profileId;
            when(mockServiceClient.get(eq(expectedUrl), isNull(), eq(IntegrationProfile.class)))
                .thenReturn(Optional.of(expectedProfile));

            // When
            IntegrationProfile result = integrationProfileService.getIntegrationProfile(profileId);

            // Then
            assertNotNull(result);
            assertEquals(expectedProfile.getIntegrationProfileId(), result.getIntegrationProfileId());
            assertEquals(expectedProfile.getNetworkParticipantId(), result.getNetworkParticipantId());
            assertEquals(expectedProfile.getName(), result.getName());
            assertEquals(expectedProfile.getIntegrationProtocolCode(), result.getIntegrationProtocolCode());
            assertEquals(expectedProfile.getStatus(), result.getStatus());
            assertEquals(expectedProfile.getCreatedBy(), result.getCreatedBy());
            assertEquals(expectedProfile.getCreatedDateUtc(), result.getCreatedDateUtc());
            assertEquals(expectedProfile.getLastModifiedBy(), result.getLastModifiedBy());
            assertEquals(expectedProfile.getLastModifiedByDateUtc(), result.getLastModifiedByDateUtc());

            // Verify helper methods work correctly
            assertEquals("INTEGRATION_EDI_789", result.getEDIId());
            assertEquals("INTEGRATION_MFT_012", result.getMFTId());
        }

        @Test
        @DisplayName("Should handle mixed service calls correctly")
        void shouldHandleMixedServiceCallsCorrectly() {
            // Given - Setup for getIntegrationProfiles call
            List<IntegrationProfile> allProfiles = Arrays.asList(
                createTestIntegrationProfile(1, 100, "All Profiles Test 1", "EDI", "ACTIVE"),
                createTestIntegrationProfile(2, 200, "All Profiles Test 2", "MFT", "ACTIVE")
            );
            when(mockServiceClient.get(eq(BASE_SERVICE_URI), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(allProfiles));

            // Setup for getIntegrationProfile call
            String specificProfileId = "SPECIFIC_PROFILE";
            IntegrationProfile specificProfile = createTestIntegrationProfile(3, 300, "Specific Profile Test", "API", "ACTIVE");
            String expectedSpecificUrl = BASE_SERVICE_URI + specificProfileId;
            when(mockServiceClient.get(eq(expectedSpecificUrl), isNull(), eq(IntegrationProfile.class)))
                .thenReturn(Optional.of(specificProfile));

            // When
            List<IntegrationProfile> allResult = integrationProfileService.getIntegrationProfiles();
            IntegrationProfile specificResult = integrationProfileService.getIntegrationProfile(specificProfileId);

            // Then
            assertNotNull(allResult);
            assertEquals(2, allResult.size());
            assertEquals(allProfiles, allResult);

            assertNotNull(specificResult);
            assertEquals(specificProfile, specificResult);
        }
    }

    // ========================= CACHE INTEGRATION TESTS =========================

    @Test
    @DisplayName("Cache should store and retrieve integration profile results for repeated requests")
    void cache_WithRepeatedRequests_ShouldCacheResults() {
        // Given
        List<IntegrationProfile> mockProfiles = Arrays.asList(
                createTestIntegrationProfile(1, 100, "Profile 1", "EDI", "ACTIVE"),
                createTestIntegrationProfile(2, 200, "Profile 2", "MFT", "ACTIVE")
        );

        when(mockServiceClient.get(eq(BASE_SERVICE_URI), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(mockProfiles));

        // When - Make multiple calls using cached service
        List<IntegrationProfile> result1 = cachedIntegrationProfileService.getIntegrationProfiles();
        List<IntegrationProfile> result2 = cachedIntegrationProfileService.getIntegrationProfiles();
        List<IntegrationProfile> result3 = cachedIntegrationProfileService.getIntegrationProfiles();

        // Then - Verify cache is working (service client called only once)
        assertNotNull(result1);
        assertNotNull(result2);
        assertNotNull(result3);
        assertEquals(result1, result2);
        assertEquals(result1, result3);
        assertEquals(2, result1.size());

        // Verify service client was called only once due to caching
        verify(mockServiceClient, times(1)).get(eq(BASE_SERVICE_URI), isNull(), any(GenericType.class));
    }

    @Test
    @DisplayName("Cache should handle different profile ID requests separately")
    void cache_WithDifferentProfileIds_ShouldCacheSeparately() {
        // Given
        String profileId1 = "PROFILE_123";
        String profileId2 = "PROFILE_456";
        IntegrationProfile mockProfile1 = createTestIntegrationProfile(1, 100, "Profile 1", "EDI", "ACTIVE");
        IntegrationProfile mockProfile2 = createTestIntegrationProfile(2, 200, "Profile 2", "MFT", "ACTIVE");

        when(mockServiceClient.get(eq(BASE_SERVICE_URI + profileId1), isNull(), eq(IntegrationProfile.class)))
                .thenReturn(Optional.of(mockProfile1));
        when(mockServiceClient.get(eq(BASE_SERVICE_URI + profileId2), isNull(), eq(IntegrationProfile.class)))
                .thenReturn(Optional.of(mockProfile2));

        // When - Call with different profile IDs using cached service
        IntegrationProfile result1 = cachedIntegrationProfileService.getIntegrationProfile(profileId1);
        IntegrationProfile result2 = cachedIntegrationProfileService.getIntegrationProfile(profileId2);

        // Then - Different profile IDs should result in separate service calls
        assertNotNull(result1);
        assertNotNull(result2);
        assertNotEquals(result1, result2);
        assertEquals(mockProfile1, result1);
        assertEquals(mockProfile2, result2);

        // Each different profile ID should cause a separate service call
        verify(mockServiceClient, times(1)).get(eq(BASE_SERVICE_URI + profileId1), isNull(), eq(IntegrationProfile.class));
        verify(mockServiceClient, times(1)).get(eq(BASE_SERVICE_URI + profileId2), isNull(), eq(IntegrationProfile.class));
    }

    @Test
    @DisplayName("Cache should handle profile lookup by ID")
    void cache_WithProfileById_ShouldCacheResults() {
        // Given
        String profileId = "123";
        IntegrationProfile mockProfile = createTestIntegrationProfile(123, 100, "Test Profile", "EDI", "ACTIVE");
        String expectedUrl = BASE_SERVICE_URI + profileId;

        when(mockServiceClient.get(eq(expectedUrl), isNull(), eq(IntegrationProfile.class)))
                .thenReturn(Optional.of(mockProfile));

        // When - Make multiple calls using cached service
        IntegrationProfile result1 = cachedIntegrationProfileService.getIntegrationProfile(profileId);
        IntegrationProfile result2 = cachedIntegrationProfileService.getIntegrationProfile(profileId);

        // Then - Verify cache is working
        assertNotNull(result1);
        assertNotNull(result2);
        assertEquals(result1, result2);

        // Verify service client was called only once due to caching
        verify(mockServiceClient, times(1)).get(eq(expectedUrl), isNull(), eq(IntegrationProfile.class));
    }

    @Test
    @DisplayName("Cache should not cache failed service calls")
    void cache_WhenServiceCallFails_ShouldNotCacheFailures() {
        // Given
        RuntimeException testException = new RuntimeException("Integration profile service unavailable");

        // First call - simulate service failure
        when(mockServiceClient.get(eq(BASE_SERVICE_URI), isNull(), any(GenericType.class)))
                .thenThrow(testException);

        // When & Then - First call should fail
        assertThrows(RuntimeException.class, () -> cachedIntegrationProfileService.getIntegrationProfiles());

        // Second call - should also try service again (not cached)
        assertThrows(RuntimeException.class, () -> cachedIntegrationProfileService.getIntegrationProfiles());

        // Verify service was called twice (failures are not cached)
        verify(mockServiceClient, times(2)).get(eq(BASE_SERVICE_URI), isNull(), any(GenericType.class));
    }

    @Test
    @DisplayName("Cache should handle empty results correctly")
    void cache_WhenServiceReturnsEmpty_ShouldCacheEmptyResults() {
        // Given
        when(mockServiceClient.get(eq(BASE_SERVICE_URI), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.emptyList()));

        // When - Multiple calls using cached service
        List<IntegrationProfile> result1 = cachedIntegrationProfileService.getIntegrationProfiles();
        List<IntegrationProfile> result2 = cachedIntegrationProfileService.getIntegrationProfiles();

        // Then - Empty results should also be cached
        assertNotNull(result1);
        assertNotNull(result2);
        assertTrue(result1.isEmpty());
        assertTrue(result2.isEmpty());
        assertEquals(result1, result2);

        // Verify service was called only once (empty result was cached)
        verify(mockServiceClient, times(1)).get(eq(BASE_SERVICE_URI), isNull(), any(GenericType.class));
    }

    // Helper method to create test IntegrationProfile objects
    private static IntegrationProfile createTestIntegrationProfile(int id, int participantId, String name,
                                                                  String protocolCode, String status) {
        return IntegrationProfile.builder()
            .integrationProfileId(id)
            .networkParticipantId(participantId)
            .name(name)
            .integrationProtocolCode(protocolCode)
            .status(status)
            .createdBy("test_user")
            .createdDateUtc("2023-01-01 10:00:00")
            .lastModifiedBy("test_modifier")
            .lastModifiedByDateUtc("2023-01-02 11:00:00")
            .build();
    }
}
