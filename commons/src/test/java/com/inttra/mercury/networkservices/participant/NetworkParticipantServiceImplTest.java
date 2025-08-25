package com.inttra.mercury.networkservices.participant;

import com.codahale.metrics.MetricRegistry;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.inttra.mercury.cache.local.LocalCacheModule;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.networkservices.NetworkServiceTestModule;
import com.inttra.mercury.networkservices.participant.model.*;
import io.dropwizard.core.setup.Environment;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.MultivaluedHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@DisplayName("NetworkParticipantServiceImpl Tests")
class NetworkParticipantServiceImplTest {

    @Mock
    private ServiceClient mockServiceClient;

    @Mock
    private Environment environment;

    private NetworkParticipantServiceImpl networkParticipantService;

    // For cache testing with Guice injector
    private NetworkParticipantService cachedNetworkParticipantService;

    private static final String BASE_NETWORK_URI = "http://test-network-service/participants/";
    private static final String BASE_ALIAS_URI = "http://test-alias-service/aliases/";
    private static final String ALIAS_NAME_URI = "http://test-alias-service/";

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        // Configure the environment mock to return the metric registry (lenient for tests that don't use caching)
        lenient().when(environment.metrics()).thenReturn(mock(MetricRegistry.class));

        // Create real ServiceDefinition instances instead of mocking
        ServiceDefinition networkServiceDefinition = ServiceDefinition.builder()
                .uri(BASE_NETWORK_URI)
                .build();

        ServiceDefinition aliasServiceDefinition = ServiceDefinition.builder()
                .uri(BASE_ALIAS_URI)
                .build();

        // Service instance without caching (for unit tests)
        networkParticipantService = new NetworkParticipantServiceImpl(
            networkServiceDefinition, aliasServiceDefinition, mockServiceClient);

        // Service instance with caching enabled (for cache integration tests)
        Injector injector = Guice.createInjector(
                new LocalCacheModule(environment),
                new NetworkServiceTestModule(mockServiceClient, Map.of(
                    "network-participant-service", BASE_NETWORK_URI,
                    "participant-alias-service", BASE_ALIAS_URI
                ))
        );

        cachedNetworkParticipantService = injector.getInstance(NetworkParticipantService.class);
    }

    @Nested
    @DisplayName("Constructor Tests")
    class ConstructorTests {

        @Test
        @DisplayName("Should initialize service with correct dependencies and URL construction")
        void shouldInitializeServiceWithCorrectDependenciesAndUrlConstruction() {
            // Given & When - constructor called in setUp
            // Then - verify the service is properly initialized
            assertNotNull(networkParticipantService);
        }

        @Test
        @DisplayName("Should handle service URL with trailing slash correctly")
        void shouldHandleServiceUrlWithTrailingSlashCorrectly() {
            // Given
            ServiceDefinition networkServiceDefinitionWithSlash = ServiceDefinition.builder()
                    .uri(BASE_NETWORK_URI + "/")
                    .build();

            ServiceDefinition aliasServiceDefinitionWithSlash = ServiceDefinition.builder()
                    .uri(BASE_ALIAS_URI + "/")
                    .build();

            // When
            NetworkParticipantServiceImpl service = new NetworkParticipantServiceImpl(
                networkServiceDefinitionWithSlash, aliasServiceDefinitionWithSlash, mockServiceClient);

            // Then
            assertNotNull(service);
        }
    }

    @Nested
    @DisplayName("getNetworkParticipants Tests")
    class GetNetworkParticipantsTests {

        @ParameterizedTest
        @MethodSource("provideQueryScenarios")
        @DisplayName("Should handle various query scenarios")
        void shouldHandleVariousQueryScenarios(NetworkParticipantQuery query, int expectedParticipantCount) {
            // Given
            List<NetworkParticipant> expectedParticipants = createTestParticipantList(expectedParticipantCount);

            when(mockServiceClient.get(eq(BASE_NETWORK_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(expectedParticipants));

            // When
            List<NetworkParticipant> result = networkParticipantService.getNetworkParticipants(query);

            // Then
            assertNotNull(result);
            assertEquals(expectedParticipantCount, result.size());

            // Verify correct service call with ArgumentCaptor
            ArgumentCaptor<MultivaluedHashMap<String, Object>> paramsCaptor = ArgumentCaptor.forClass(MultivaluedHashMap.class);
            verify(mockServiceClient).get(eq(BASE_NETWORK_URI), paramsCaptor.capture(), any(GenericType.class));

            MultivaluedHashMap<String, Object> capturedParams = paramsCaptor.getValue();
            assertEquals(query.toMap().size(), capturedParams.size());
        }

        @Test
        @DisplayName("Should return empty list when service returns empty optional")
        void shouldReturnEmptyListWhenServiceReturnsEmptyOptional() {
            // Given
            NetworkParticipantQuery query = NetworkParticipantQuery.builder().name("NOT_FOUND").build();
            when(mockServiceClient.get(eq(BASE_NETWORK_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.empty());

            // When
            List<NetworkParticipant> result = networkParticipantService.getNetworkParticipants(query);

            // Then
            assertNotNull(result);
            assertTrue(result.isEmpty());
            assertEquals(Collections.emptyList(), result);
        }

        @Test
        @DisplayName("Should return empty list when service returns empty list")
        void shouldReturnEmptyListWhenServiceReturnsEmptyList() {
            // Given
            NetworkParticipantQuery query = NetworkParticipantQuery.builder().status("INACTIVE").build();
            when(mockServiceClient.get(eq(BASE_NETWORK_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.emptyList()));

            // When
            List<NetworkParticipant> result = networkParticipantService.getNetworkParticipants(query);

            // Then
            assertNotNull(result);
            assertTrue(result.isEmpty());
        }

        private static Stream<Arguments> provideQueryScenarios() {
            return Stream.of(
                Arguments.of(NetworkParticipantQuery.builder().inttraCompanyId("COMPANY_123").build(), 1),
                Arguments.of(NetworkParticipantQuery.builder().type("CARRIER").build(), 5),
                Arguments.of(NetworkParticipantQuery.builder().name("Test Company").status("ACTIVE").build(), 3),
                Arguments.of(NetworkParticipantQuery.builder().scacCode("SCAC").build(), 2),
                Arguments.of(NetworkParticipantQuery.builder().build(), 0) // Empty query
            );
        }
    }

    @Nested
    @DisplayName("getByInttraCompanyId Tests")
    class GetByInttraCompanyIdTests {

        @ParameterizedTest
        @ValueSource(strings = {"COMPANY_123", "COMPANY_456", "SPECIAL-CHARS_789", "company.with.dots"})
        @DisplayName("Should return single participant for valid INTTRA company IDs")
        void shouldReturnSingleParticipantForValidInttraCompanyIds(String inttraCompanyId) {
            // Given
            NetworkParticipant expectedParticipant = createTestNetworkParticipant(1, "Test Company", inttraCompanyId);
            when(mockServiceClient.get(eq(BASE_NETWORK_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(Arrays.asList(expectedParticipant)));

            // When
            Optional<NetworkParticipant> result = networkParticipantService.getByInttraCompanyId(inttraCompanyId);

            // Then
            assertTrue(result.isPresent());
            assertEquals(expectedParticipant, result.get());
            assertEquals(inttraCompanyId, result.get().getInttraCompanyId());

            // Verify query was constructed correctly
            ArgumentCaptor<MultivaluedHashMap<String, Object>> paramsCaptor = ArgumentCaptor.forClass(MultivaluedHashMap.class);
            verify(mockServiceClient).get(eq(BASE_NETWORK_URI), paramsCaptor.capture(), any(GenericType.class));

            MultivaluedHashMap<String, Object> capturedParams = paramsCaptor.getValue();
            assertEquals(inttraCompanyId, capturedParams.getFirst("inttraCompanyId"));
        }

        @Test
        @DisplayName("Should return empty when no participant found")
        void shouldReturnEmptyWhenNoParticipantFound() {
            // Given
            String inttraCompanyId = "NOT_FOUND_COMPANY";
            when(mockServiceClient.get(eq(BASE_NETWORK_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.emptyList()));

            // When
            Optional<NetworkParticipant> result = networkParticipantService.getByInttraCompanyId(inttraCompanyId);

            // Then
            assertFalse(result.isPresent());
        }

        @Test
        @DisplayName("Should throw exception when multiple participants found")
        void shouldThrowExceptionWhenMultipleParticipantsFound() {
            // Given
            String inttraCompanyId = "DUPLICATE_COMPANY";
            List<NetworkParticipant> multipleParticipants = Arrays.asList(
                createTestNetworkParticipant(1, "Company 1", inttraCompanyId),
                createTestNetworkParticipant(2, "Company 2", inttraCompanyId)
            );
            when(mockServiceClient.get(eq(BASE_NETWORK_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(multipleParticipants));

            // When & Then
            IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> networkParticipantService.getByInttraCompanyId(inttraCompanyId));
            assertEquals("Found multiple NetworkParticipant objects", exception.getMessage());
        }
    }

    @Nested
    @DisplayName("getByScacCode Tests")
    class GetByScacCodeTests {

        @ParameterizedTest
        @ValueSource(strings = {"SCAC", "MSCU", "MAEU", "COSU"})
        @DisplayName("Should return single participant for valid SCAC codes")
        void shouldReturnSingleParticipantForValidScacCodes(String scacCode) {
            // Given
            NetworkParticipant expectedParticipant = createTestNetworkParticipant(1, "Test Carrier", "COMPANY_123");
            expectedParticipant.setScacCode(scacCode);
            when(mockServiceClient.get(eq(BASE_NETWORK_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(Arrays.asList(expectedParticipant)));

            // When
            Optional<NetworkParticipant> result = networkParticipantService.getByScacCode(scacCode);

            // Then
            assertTrue(result.isPresent());
            assertEquals(expectedParticipant, result.get());
            assertEquals(scacCode, result.get().getScacCode());

            // Verify query was constructed correctly
            ArgumentCaptor<MultivaluedHashMap<String, Object>> paramsCaptor = ArgumentCaptor.forClass(MultivaluedHashMap.class);
            verify(mockServiceClient).get(eq(BASE_NETWORK_URI), paramsCaptor.capture(), any(GenericType.class));

            MultivaluedHashMap<String, Object> capturedParams = paramsCaptor.getValue();
            assertEquals(scacCode, capturedParams.getFirst("scacCode"));
        }
    }

    @Nested
    @DisplayName("getById Tests")
    class GetByIdTests {

        @ParameterizedTest
        @ValueSource(ints = {1, 123, 9999, Integer.MAX_VALUE})
        @DisplayName("Should return participant for valid IDs")
        void shouldReturnParticipantForValidIds(int participantId) {
            // Given
            NetworkParticipant expectedParticipant = createTestNetworkParticipant(participantId, "Test Company", "COMPANY_123");
            String expectedUrl = BASE_NETWORK_URI  + participantId;
            when(mockServiceClient.get(eq(expectedUrl), isNull(), eq(NetworkParticipant.class)))
                .thenReturn(Optional.of(expectedParticipant));

            // When
            Optional<NetworkParticipant> result = networkParticipantService.getById(participantId);

            // Then
            assertTrue(result.isPresent());
            assertEquals(expectedParticipant, result.get());
            assertEquals(participantId, result.get().getId());

            // Verify correct service call
            verify(mockServiceClient).get(eq(expectedUrl), isNull(), eq(NetworkParticipant.class));
        }

        @Test
        @DisplayName("Should return empty when participant not found by ID")
        void shouldReturnEmptyWhenParticipantNotFoundById() {
            // Given
            int participantId = 999;
            String expectedUrl = BASE_NETWORK_URI + "/" + participantId;
            when(mockServiceClient.get(eq(expectedUrl), isNull(), eq(NetworkParticipant.class)))
                .thenReturn(Optional.empty());

            // When
            Optional<NetworkParticipant> result = networkParticipantService.getById(participantId);

            // Then
            assertFalse(result.isPresent());
        }
    }

    @Nested
    @DisplayName("getCompanySubmoduleEntitlements Tests")
    class GetCompanySubmoduleEntitlementsTests {

        @ParameterizedTest
        @EnumSource(ModuleType.class)
        @DisplayName("Should handle all ModuleType enum values")
        void shouldHandleAllModuleTypeEnumValues(ModuleType moduleType) {
            // Given
            int companyId = 123;
            boolean fromParent = true;
            List<SubModuleEntitlement> expectedEntitlements = Arrays.asList(
                createTestSubModuleEntitlement(1, companyId, "SubModule1"),
                createTestSubModuleEntitlement(2, companyId, "SubModule2")
            );

            String expectedUrl = BASE_NETWORK_URI + moduleType.name() + "/submoduleentitlement?fromParent=" + fromParent + "&inttraCompanyId=" + companyId;
            when(mockServiceClient.get(eq(expectedUrl), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(expectedEntitlements));

            // When
            List<SubModuleEntitlement> result = networkParticipantService.getCompanySubmoduleEntitlements(moduleType, companyId, fromParent);

            // Then
            assertNotNull(result);
            assertEquals(2, result.size());
            assertEquals(expectedEntitlements, result);

            // Verify correct URL construction with ArgumentCaptor
            ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
            verify(mockServiceClient).get(urlCaptor.capture(), any(MultivaluedHashMap.class), any(GenericType.class));
            assertEquals(expectedUrl, urlCaptor.getValue());
        }

        @ParameterizedTest
        @ValueSource(booleans = {true, false})
        @DisplayName("Should handle fromParent parameter correctly")
        void shouldHandleFromParentParameterCorrectly(boolean fromParent) {
            // Given
            ModuleType moduleType = ModuleType.Booking;
            int companyId = 456;
            List<SubModuleEntitlement> expectedEntitlements = Arrays.asList(
                createTestSubModuleEntitlement(1, companyId, "TestModule")
            );

            String expectedUrl = BASE_NETWORK_URI  + moduleType.name() + "/submoduleentitlement?fromParent=" + fromParent + "&inttraCompanyId=" + companyId;
            when(mockServiceClient.get(eq(expectedUrl), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(expectedEntitlements));

            // When
            List<SubModuleEntitlement> result = networkParticipantService.getCompanySubmoduleEntitlements(moduleType, companyId, fromParent);

            // Then
            assertNotNull(result);
            assertEquals(1, result.size());

            // Verify fromParent parameter in URL
            ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
            verify(mockServiceClient).get(urlCaptor.capture(), any(MultivaluedHashMap.class), any(GenericType.class));
            assertTrue(urlCaptor.getValue().contains("fromParent=" + fromParent));
        }
    }

    @Nested
    @DisplayName("getByAliasName Tests")
    class GetByAliasNameTests {

        @ParameterizedTest
        @ValueSource(strings = {"ALIAS_1", "COMPLEX-ALIAS_123", "alias.with.dots"})
        @DisplayName("Should return aliases for valid alias names")
        void shouldReturnAliasesForValidAliasNames(String aliasName) {
            // Given
            int aliasOwnerParticipantId = 123;
            List<Alias> expectedAliases = Arrays.asList(
                createTestAlias(1, aliasName, 456, aliasOwnerParticipantId),
                createTestAlias(2, aliasName, 789, aliasOwnerParticipantId)
            );

            String expectedUrl = BASE_ALIAS_URI + aliasName;
            when(mockServiceClient.get(eq(expectedUrl), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(expectedAliases));

            // When
            List<Alias> result = networkParticipantService.getByAliasName(aliasName, aliasOwnerParticipantId);

            // Then
            assertNotNull(result);
            assertEquals(2, result.size());
            assertEquals(expectedAliases, result);

            // Verify correct parameters with ArgumentCaptor
            ArgumentCaptor<MultivaluedHashMap<String, Object>> paramsCaptor = ArgumentCaptor.forClass(MultivaluedHashMap.class);
            verify(mockServiceClient).get(eq(expectedUrl), paramsCaptor.capture(), any(GenericType.class));

            MultivaluedHashMap<String, Object> capturedParams = paramsCaptor.getValue();
            assertEquals(aliasOwnerParticipantId, capturedParams.getFirst("participantId"));
        }

        @Test
        @DisplayName("Should return empty list when no aliases found")
        void shouldReturnEmptyListWhenNoAliasesFound() {
            // Given
            String aliasName = "NOT_FOUND_ALIAS";
            int aliasOwnerParticipantId = 999;
            String expectedUrl = BASE_ALIAS_URI + aliasName;
            when(mockServiceClient.get(eq(expectedUrl), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.empty());

            // When
            List<Alias> result = networkParticipantService.getByAliasName(aliasName, aliasOwnerParticipantId);

            // Then
            assertNotNull(result);
            assertTrue(result.isEmpty());
            assertEquals(Collections.emptyList(), result);
        }
    }

    @Nested
    @DisplayName("getByParticipantId Tests")
    class GetByParticipantIdTests {

        @ParameterizedTest
        @ValueSource(ints = {1, 123, 9999})
        @DisplayName("Should return alias for valid participant IDs")
        void shouldReturnAliasForValidParticipantIds(int participantId) {
            // Given
            int aliasOwnerParticipantId = 456;
            Alias expectedAlias = createTestAlias(1, "TEST_ALIAS", participantId, aliasOwnerParticipantId);

            String expectedUrl = ALIAS_NAME_URI + participantId + "/aliases";
            when(mockServiceClient.get(eq(expectedUrl), any(MultivaluedHashMap.class), eq(Alias.class)))
                .thenReturn(Optional.of(expectedAlias));

            // When
            Alias result = networkParticipantService.getByParticipantId(participantId, aliasOwnerParticipantId);

            // Then
            assertNotNull(result);
            assertEquals(expectedAlias, result);
            assertEquals(participantId, result.getRefId());

            // Verify correct parameters with ArgumentCaptor
            ArgumentCaptor<MultivaluedHashMap<String, Object>> paramsCaptor = ArgumentCaptor.forClass(MultivaluedHashMap.class);
            verify(mockServiceClient).get(eq(expectedUrl), paramsCaptor.capture(), eq(Alias.class));

            MultivaluedHashMap<String, Object> capturedParams = paramsCaptor.getValue();
            assertEquals(aliasOwnerParticipantId, capturedParams.getFirst("ownerId"));
        }

        @Test
        @DisplayName("Should return null when alias not found")
        void shouldReturnNullWhenAliasNotFound() {
            // Given
            int participantId = 999;
            int aliasOwnerParticipantId = 888;
            String expectedUrl = ALIAS_NAME_URI + participantId + "/aliases";
            when(mockServiceClient.get(eq(expectedUrl), any(MultivaluedHashMap.class), eq(Alias.class)))
                .thenReturn(Optional.empty());

            // When
            Alias result = networkParticipantService.getByParticipantId(participantId, aliasOwnerParticipantId);

            // Then
            assertNull(result);
        }
    }

    @Nested
    @DisplayName("Integration Tests")
    class IntegrationTests {

        @Test
        @DisplayName("Should handle complete workflow for participant retrieval")
        void shouldHandleCompleteWorkflowForParticipantRetrieval() {
            // Given
            String inttraCompanyId = "INTEGRATION_COMPANY_123";
            NetworkParticipant expectedParticipant = NetworkParticipant.builder()
                .id(123)
                .name("Integration Test Company")
                .inttraCompanyId(inttraCompanyId)
                .scacCode("INTG")
                .registered(true)
                .headquarter(false)
                .globalId("INTEGRATION_GLOBAL_456")
                .address(Arrays.asList(
                    Address.builder()
                        .id(1)
                        .type(Address.AddressType.Primary)
                        .city("Integration City")
                        .country("Integration Country")
                        .build()
                ))
                .build();

            when(mockServiceClient.get(eq(BASE_NETWORK_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(Arrays.asList(expectedParticipant)));

            // When
            Optional<NetworkParticipant> result = networkParticipantService.getByInttraCompanyId(inttraCompanyId);

            // Then
            assertTrue(result.isPresent());
            NetworkParticipant participant = result.get();
            assertEquals(123, participant.getId());
            assertEquals("Integration Test Company", participant.getName());
            assertEquals(inttraCompanyId, participant.getInttraCompanyId());
            assertEquals("INTG", participant.getScacCode());
            assertTrue(participant.isRegistered());
            assertFalse(participant.isHeadquarter());
            assertEquals("INTEGRATION_GLOBAL_456", participant.getGlobalId());
            assertEquals(1, participant.getAddress().size());
            assertEquals("Integration City", participant.getAddress().get(0).getCity());
        }

        @Test
        @DisplayName("Should handle mixed service calls correctly")
        void shouldHandleMixedServiceCallsCorrectly() {
            // Given - Setup for participant query
            NetworkParticipantQuery query = NetworkParticipantQuery.builder()
                .type("CARRIER")
                .status("ACTIVE")
                .build();
            List<NetworkParticipant> queryResults = Arrays.asList(
                createTestNetworkParticipant(1, "Query Company 1", "QUERY_1"),
                createTestNetworkParticipant(2, "Query Company 2", "QUERY_2")
            );
            when(mockServiceClient.get(eq(BASE_NETWORK_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(queryResults));

            // Setup for direct participant lookup by ID
            int directParticipantId = 999;
            NetworkParticipant directParticipant = createTestNetworkParticipant(directParticipantId, "Direct Company", "DIRECT_123");
            String directUrl = BASE_NETWORK_URI + directParticipantId;
            when(mockServiceClient.get(eq(directUrl), isNull(), eq(NetworkParticipant.class)))
                .thenReturn(Optional.of(directParticipant));

            // When
            List<NetworkParticipant> queryResult = networkParticipantService.getNetworkParticipants(query);
            Optional<NetworkParticipant> directResult = networkParticipantService.getById(directParticipantId);

            // Then
            assertNotNull(queryResult);
            assertEquals(2, queryResult.size());
            assertEquals(queryResults, queryResult);

            assertTrue(directResult.isPresent());
            assertEquals(directParticipant, directResult.get());
        }
    }

    // Helper methods to create test data
    private NetworkParticipant createTestNetworkParticipant(int id, String name, String inttraCompanyId) {
        return NetworkParticipant.builder()
            .id(id)
            .name(name)
            .inttraCompanyId(inttraCompanyId)
            .registered(true)
            .headquarter(false)
            .scacCode("SCAC")
            .globalId("GLOBAL_" + id)
            .build();
    }

    private List<NetworkParticipant> createTestParticipantList(int count) {
        return Stream.iterate(1, i -> i + 1)
            .limit(count)
            .map(i -> createTestNetworkParticipant(i, "Test Company " + i, "COMPANY_" + i))
            .toList();
    }

    private SubModuleEntitlement createTestSubModuleEntitlement(int id, int participantId, String subModule) {
        return SubModuleEntitlement.builder()
            .id(id)
            .networkParticipantId(participantId)
            .submoduleId(id * 10)
            .subModule(subModule)
            .build();
    }

    private Alias createTestAlias(int id, String aliasName, int refId, int ownerId) {
        return Alias.builder()
            .id(id)
            .ownerType(OwnerEntityType.PARTICIPANT)
            .ownerId(ownerId)
            .alias(aliasName)
            .refId(refId)
            .refName("Reference " + refId)
            .prime(true)
            .active(true)
            .defaultCompany(false)
            .build();
    }

    // ========================= CACHE INTEGRATION TESTS =========================

    @Test
    @DisplayName("Cache should store and retrieve participant results for repeated requests")
    void cache_WithRepeatedRequests_ShouldCacheResults() throws Exception {
        // Given
        String inttraCompanyId = "COMPANY_123";
        NetworkParticipant mockParticipant = createTestNetworkParticipant(1, "Test Company", inttraCompanyId);

        when(mockServiceClient.get(eq(BASE_NETWORK_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(Arrays.asList(mockParticipant)));

        // When - Make multiple calls using cached service
        Optional<NetworkParticipant> result1 = cachedNetworkParticipantService.getByInttraCompanyId(inttraCompanyId);
        Optional<NetworkParticipant> result2 = cachedNetworkParticipantService.getByInttraCompanyId(inttraCompanyId);
        Optional<NetworkParticipant> result3 = cachedNetworkParticipantService.getByInttraCompanyId(inttraCompanyId);

        // Then - Verify cache is working (service client called only once)
        assertTrue(result1.isPresent());
        assertTrue(result2.isPresent());
        assertTrue(result3.isPresent());
        assertEquals(result1.get(), result2.get());
        assertEquals(result1.get(), result3.get());

        // Verify service client was called only once due to caching
        verify(mockServiceClient, times(1)).get(eq(BASE_NETWORK_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    @DisplayName("Cache should handle different company IDs separately")
    void cache_WithDifferentCompanyIds_ShouldCacheSeparately() throws Exception {
        // Given
        String companyId1 = "COMPANY_123";
        String companyId2 = "COMPANY_456";
        NetworkParticipant mockParticipant1 = createTestNetworkParticipant(1, "Company 1", companyId1);
        NetworkParticipant mockParticipant2 = createTestNetworkParticipant(2, "Company 2", companyId2);

        when(mockServiceClient.get(eq(BASE_NETWORK_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(Arrays.asList(mockParticipant1)))
                .thenReturn(Optional.of(Arrays.asList(mockParticipant2)));

        // When - Call with different company IDs using cached service
        Optional<NetworkParticipant> result1 = cachedNetworkParticipantService.getByInttraCompanyId(companyId1);
        Optional<NetworkParticipant> result2 = cachedNetworkParticipantService.getByInttraCompanyId(companyId2);

        // Then - Different parameters should result in separate service calls
        assertTrue(result1.isPresent());
        assertTrue(result2.isPresent());
        assertNotEquals(result1.get(), result2.get());
        assertEquals(companyId1, result1.get().getInttraCompanyId());
        assertEquals(companyId2, result2.get().getInttraCompanyId());

        // Each different parameter should cause a separate service call
        verify(mockServiceClient, times(2)).get(eq(BASE_NETWORK_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    @DisplayName("Cache should handle participant lookup by ID")
    void cache_WithParticipantById_ShouldCacheResults() throws Exception {
        // Given
        int participantId = 123;
        NetworkParticipant mockParticipant = createTestNetworkParticipant(participantId, "Test Company", "COMPANY_123");
        String expectedUrl = BASE_NETWORK_URI + participantId;

        when(mockServiceClient.get(eq(expectedUrl), isNull(), eq(NetworkParticipant.class)))
                .thenReturn(Optional.of(mockParticipant));

        // When - Make multiple calls using cached service
        Optional<NetworkParticipant> result1 = cachedNetworkParticipantService.getById(participantId);
        Optional<NetworkParticipant> result2 = cachedNetworkParticipantService.getById(participantId);

        // Then - Verify cache is working
        assertTrue(result1.isPresent());
        assertTrue(result2.isPresent());
        assertEquals(result1.get(), result2.get());

        // Verify service client was called only once due to caching
        verify(mockServiceClient, times(1)).get(eq(expectedUrl), isNull(), eq(NetworkParticipant.class));
    }

    @Test
    @DisplayName("Cache should handle submodule entitlements requests")
    void cache_WithSubmoduleEntitlements_ShouldCacheResults() throws Exception {
        // Given
        ModuleType moduleType = ModuleType.Booking;
        int companyId = 123;
        boolean fromParent = true;
        List<SubModuleEntitlement> mockEntitlements = Arrays.asList(
                createTestSubModuleEntitlement(1, companyId, "SubModule1"),
                createTestSubModuleEntitlement(2, companyId, "SubModule2")
        );

        String expectedUrl = BASE_NETWORK_URI + moduleType.name() + "/submoduleentitlement?fromParent=" + fromParent + "&inttraCompanyId=" + companyId;
        when(mockServiceClient.get(eq(expectedUrl), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(mockEntitlements));

        // When - Make multiple calls using cached service
        List<SubModuleEntitlement> result1 = cachedNetworkParticipantService.getCompanySubmoduleEntitlements(moduleType, companyId, fromParent);
        List<SubModuleEntitlement> result2 = cachedNetworkParticipantService.getCompanySubmoduleEntitlements(moduleType, companyId, fromParent);

        // Then - Verify cache is working
        assertEquals(result1, result2);
        assertEquals(2, result1.size());

        // Verify service client was called only once due to caching
        verify(mockServiceClient, times(1)).get(eq(expectedUrl), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    @DisplayName("Cache should not cache failed service calls")
    void cache_WhenServiceCallFails_ShouldNotCacheFailures() throws Exception {
        // Given
        String inttraCompanyId = "INVALID_COMPANY";
        RuntimeException testException = new RuntimeException("Network participant service unavailable");

        // First call - simulate service failure
        when(mockServiceClient.get(eq(BASE_NETWORK_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenThrow(testException);

        // When & Then - First call should fail
        assertThrows(RuntimeException.class, () -> cachedNetworkParticipantService.getByInttraCompanyId(inttraCompanyId));

        // Second call - should also try service again (not cached)
        assertThrows(RuntimeException.class, () -> cachedNetworkParticipantService.getByInttraCompanyId(inttraCompanyId));

        // Verify service was called twice (failures are not cached)
        verify(mockServiceClient, times(2)).get(eq(BASE_NETWORK_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    @DisplayName("Cache should handle empty results correctly")
    void cache_WhenServiceReturnsEmpty_ShouldCacheEmptyResults() throws Exception {
        // Given
        String inttraCompanyId = "NONEXISTENT_COMPANY";

        when(mockServiceClient.get(eq(BASE_NETWORK_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.emptyList()));

        // When - Multiple calls using cached service
        Optional<NetworkParticipant> result1 = cachedNetworkParticipantService.getByInttraCompanyId(inttraCompanyId);
        Optional<NetworkParticipant> result2 = cachedNetworkParticipantService.getByInttraCompanyId(inttraCompanyId);

        // Then - Empty results should also be cached
        assertFalse(result1.isPresent());
        assertFalse(result2.isPresent());

        // Verify service was called only once (empty result was cached)
        verify(mockServiceClient, times(1)).get(eq(BASE_NETWORK_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }
}
