package com.inttra.mercury.networkservices.optionalvalidation;

import com.codahale.metrics.MetricRegistry;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.inttra.mercury.cache.local.LocalCacheModule;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.networkservices.NetworkServiceTestModule;
import com.inttra.mercury.networkservices.optionalvalidation.model.*;
import io.dropwizard.core.setup.Environment;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.MultivaluedMap;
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
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@DisplayName("OptionalValidationsServiceImpl Tests")
class OptionalValidationsServiceImplTest {

    @Mock
    private ServiceClient mockServiceClient;

    @Mock
    private Environment environment;

    private OptionalValidationsServiceImpl optionalValidationsService;

    // For cache testing with Guice injector
    private OptionalValidationsService cachedOptionalValidationsService;

    private static final String BASE_SERVICE_URI = "http://test-optional-validation-service/validations/";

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
        optionalValidationsService = new OptionalValidationsServiceImpl(serviceDefinition, mockServiceClient);

        // Service instance with caching enabled (for cache integration tests)
        Injector injector = Guice.createInjector(
                new LocalCacheModule(environment),
                NetworkServiceTestModule.forCustomService(mockServiceClient, "optionalvalidation-service", BASE_SERVICE_URI)
        );

        cachedOptionalValidationsService = injector.getInstance(OptionalValidationsService.class);
    }

    @Nested
    @DisplayName("Constructor Tests")
    class ConstructorTests {

        @Test
        @DisplayName("Should initialize service with correct dependencies")
        void shouldInitializeServiceWithCorrectDependencies() {
            // Given & When - constructor called in setUp
            // Then - verify the service is properly initialized
            assertNotNull(optionalValidationsService);
        }
    }

    @Nested
    @DisplayName("getOptionalValidations Tests")
    class GetOptionalValidationsTests {

        @ParameterizedTest
        @EnumSource(ModuleType.class)
        @DisplayName("Should handle all ModuleType enum values with company ID")
        void shouldHandleAllModuleTypeEnumValuesWithCompanyId(ModuleType moduleType) {
            // Given
            String companyId = "TEST_COMPANY_123";
            List<OptionalValidation> expectedValidations = Arrays.asList(
                createTestOptionalValidation(moduleType, companyId, "Rule 1"),
                createTestOptionalValidation(moduleType, companyId, "Rule 2")
            );

            String expectedUri = BASE_SERVICE_URI + moduleType.name() + "/" + companyId;
            when(mockServiceClient.get(eq(expectedUri), any(MultivaluedMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(expectedValidations));

            // When
            List<OptionalValidation> result = optionalValidationsService.getOptionalValidations(moduleType, companyId);

            // Then
            assertNotNull(result);
            assertEquals(2, result.size());
            assertEquals(expectedValidations, result);

            // Verify correct service call with ArgumentCaptor
            ArgumentCaptor<String> uriCaptor = ArgumentCaptor.forClass(String.class);
            @SuppressWarnings("unchecked")
            ArgumentCaptor<MultivaluedMap<String, Object>> paramsCaptor = ArgumentCaptor.forClass(MultivaluedMap.class);
            verify(mockServiceClient).get(uriCaptor.capture(), paramsCaptor.capture(), any(GenericType.class));

            assertEquals(expectedUri, uriCaptor.getValue());
            assertTrue(paramsCaptor.getValue().isEmpty()); // Empty parameters map
        }

        @ParameterizedTest
        @EnumSource(ModuleType.class)
        @DisplayName("Should handle all ModuleType enum values without company ID")
        void shouldHandleAllModuleTypeEnumValuesWithoutCompanyId(ModuleType moduleType) {
            // Given
            List<OptionalValidation> expectedValidations = Collections.singletonList(
                createTestOptionalValidation(moduleType, null, "Global Rule 1")
            );

            String expectedUri = BASE_SERVICE_URI + moduleType.name();
            when(mockServiceClient.get(eq(expectedUri), any(MultivaluedMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(expectedValidations));

            // When
            List<OptionalValidation> result = optionalValidationsService.getOptionalValidations(moduleType, null);

            // Then
            assertNotNull(result);
            assertEquals(1, result.size());
            assertEquals(expectedValidations, result);

            // Verify correct URI construction without company ID
            ArgumentCaptor<String> uriCaptor = ArgumentCaptor.forClass(String.class);
            verify(mockServiceClient).get(uriCaptor.capture(), any(MultivaluedMap.class), any(GenericType.class));
            assertEquals(expectedUri, uriCaptor.getValue());
            assertFalse(uriCaptor.getValue().contains("/null"));
        }

        @ParameterizedTest
        @MethodSource("provideModuleTypeAndCompanyIdCombinations")
        @DisplayName("Should handle various module type and company ID combinations")
        void shouldHandleVariousModuleTypeAndCompanyIdCombinations(ModuleType moduleType, String companyId, int expectedValidationCount) {
            // Given
            List<OptionalValidation> expectedValidations = createTestValidationList(moduleType, companyId, expectedValidationCount);

            String expectedUri = BASE_SERVICE_URI + moduleType.name() + (companyId != null ? ("/" + companyId) : "");
            when(mockServiceClient.get(eq(expectedUri), any(MultivaluedMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(expectedValidations));

            // When
            List<OptionalValidation> result = optionalValidationsService.getOptionalValidations(moduleType, companyId);

            // Then
            assertNotNull(result);
            assertEquals(expectedValidationCount, result.size());

            // Verify URI construction
            ArgumentCaptor<String> uriCaptor = ArgumentCaptor.forClass(String.class);
            verify(mockServiceClient).get(uriCaptor.capture(), any(MultivaluedMap.class), any(GenericType.class));
            assertEquals(expectedUri, uriCaptor.getValue());
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "  ", "\t", "\n"})
        @DisplayName("Should handle empty and whitespace company IDs")
        void shouldHandleEmptyAndWhitespaceCompanyIds(String companyId) {
            // Given
            ModuleType moduleType = ModuleType.Booking;
            List<OptionalValidation> expectedValidations = Collections.singletonList(
                createTestOptionalValidation(moduleType, companyId, "Empty Company Rule")
            );

            String expectedUri = BASE_SERVICE_URI + moduleType.name() + "/" + companyId;
            when(mockServiceClient.get(eq(expectedUri), any(MultivaluedMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(expectedValidations));

            // When
            List<OptionalValidation> result = optionalValidationsService.getOptionalValidations(moduleType, companyId);

            // Then
            assertNotNull(result);
            assertEquals(1, result.size());

            // Verify URI includes the empty/whitespace company ID
            ArgumentCaptor<String> uriCaptor = ArgumentCaptor.forClass(String.class);
            verify(mockServiceClient).get(uriCaptor.capture(), any(MultivaluedMap.class), any(GenericType.class));
            assertTrue(uriCaptor.getValue().endsWith("/" + companyId));
        }

        @Test
        @DisplayName("Should return empty list when service returns empty optional")
        void shouldReturnEmptyListWhenServiceReturnsEmptyOptional() {
            // Given
            ModuleType moduleType = ModuleType.Network;
            String companyId = "NO_RESULTS_COMPANY";

            String expectedUri = BASE_SERVICE_URI + moduleType.name() + "/" + companyId;
            when(mockServiceClient.get(eq(expectedUri), any(MultivaluedMap.class), any(GenericType.class)))
                .thenReturn(Optional.empty());

            // When
            List<OptionalValidation> result = optionalValidationsService.getOptionalValidations(moduleType, companyId);

            // Then
            assertNotNull(result);
            assertTrue(result.isEmpty());
            assertEquals(Collections.emptyList(), result);
        }

        @Test
        @DisplayName("Should return empty list when service returns empty list")
        void shouldReturnEmptyListWhenServiceReturnsEmptyList() {
            // Given
            ModuleType moduleType = ModuleType.Pipeline;
            String companyId = "EMPTY_RESULTS_COMPANY";

            String expectedUri = BASE_SERVICE_URI + moduleType.name() + "/" + companyId;
            when(mockServiceClient.get(eq(expectedUri), any(MultivaluedMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.emptyList()));

            // When
            List<OptionalValidation> result = optionalValidationsService.getOptionalValidations(moduleType, companyId);

            // Then
            assertNotNull(result);
            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("Should handle large validation lists")
        void shouldHandleLargeValidationLists() {
            // Given
            ModuleType moduleType = ModuleType.BillOfLading;
            String companyId = "LARGE_COMPANY";
            List<OptionalValidation> largeValidationList = createLargeValidationList(moduleType, companyId, 100);

            String expectedUri = BASE_SERVICE_URI + moduleType.name() + "/" + companyId;
            when(mockServiceClient.get(eq(expectedUri), any(MultivaluedMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(largeValidationList));

            // When
            List<OptionalValidation> result = optionalValidationsService.getOptionalValidations(moduleType, companyId);

            // Then
            assertNotNull(result);
            assertEquals(100, result.size());
            assertEquals(largeValidationList, result);
        }

        @Test
        @DisplayName("Should handle complex validation rules with all attributes")
        void shouldHandleComplexValidationRulesWithAllAttributes() {
            // Given
            ModuleType moduleType = ModuleType.eInvoice;
            String companyId = "COMPLEX_COMPANY";

            List<Condition> complexConditions = Arrays.asList(
                Condition.builder()
                    .targetType(TargetType.PLACE_OF_RECEIPT)
                    .operator(Operator.IN)
                    .valueType(ValueType.UNLOC)
                    .values(Arrays.asList("USNYC", "USLAX", "USHOU"))
                    .build(),
                Condition.builder()
                    .targetType(TargetType.CONTAINER_TYPE)
                    .operator(Operator.NOT_IN)
                    .valueType(ValueType.CONTAINER_TYPE)
                    .values(Arrays.asList("20GP", "40GP"))
                    .build()
            );

            OptionalValidation complexValidation = OptionalValidation.builder()
                .hashKey("complex-validation-hash")
                .inttraCompanyId(companyId.hashCode())
                .moduleType(moduleType)
                .ruleName("Complex Validation Rule")
                .version(5)
                .conditions(complexConditions)
                .conditionOperator(ConditionOperator.AND)
                .ruleParameters(RuleParameters.builder()
                    .chargeTypes(Arrays.asList(ChargeType.OceanFreight, ChargeType.Additional))
                    .build())
                .activeFlag(true)
                .validationType("error")
                .build();

            String expectedUri = BASE_SERVICE_URI + moduleType.name() + "/" + companyId;
            when(mockServiceClient.get(eq(expectedUri), any(MultivaluedMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.singletonList(complexValidation)));

            // When
            List<OptionalValidation> result = optionalValidationsService.getOptionalValidations(moduleType, companyId);

            // Then
            assertNotNull(result);
            assertEquals(1, result.size());

            OptionalValidation resultValidation = result.get(0);
            assertEquals("complex-validation-hash", resultValidation.getHashKey());
            assertEquals(moduleType, resultValidation.getModuleType());
            assertEquals("Complex Validation Rule", resultValidation.getRuleName());
            assertEquals(Integer.valueOf(5), resultValidation.getVersion());
            assertEquals(2, resultValidation.getConditions().size());
            assertEquals(ConditionOperator.AND, resultValidation.getConditionOperator());
            assertNotNull(resultValidation.getRuleParameters());
            assertEquals(2, resultValidation.getRuleParameters().getChargeTypes().size());
            assertTrue(resultValidation.getActiveFlag());
            assertEquals("error", resultValidation.getValidationType());
        }

        private static Stream<Arguments> provideModuleTypeAndCompanyIdCombinations() {
            return Stream.of(
                Arguments.of(ModuleType.Booking, "COMPANY_123", 3),
                Arguments.of(ModuleType.BillOfLading, "COMPANY_456", 1),
                Arguments.of(ModuleType.ShippingInstruction, "COMPANY_789", 5),
                Arguments.of(ModuleType.ContainerEvent, null, 2),
                Arguments.of(ModuleType.OceanSchedule, "COMPANY_999", 0),
                Arguments.of(ModuleType.WebBL, "", 1),
                Arguments.of(ModuleType.InternalSystems, "GLOBAL_COMPANY", 10)
            );
        }

        private List<OptionalValidation> createTestValidationList(ModuleType moduleType, String companyId, int count) {
            return IntStream.range(0, count)
                .mapToObj(i -> createTestOptionalValidation(moduleType, companyId, "Rule " + (i + 1)))
                .toList();
        }

        private List<OptionalValidation> createLargeValidationList(ModuleType moduleType, String companyId, int count) {
            return IntStream.range(0, count)
                .mapToObj(i -> createTestOptionalValidation(moduleType, companyId, "Large Rule " + (i + 1)))
                .toList();
        }
    }

    @Nested
    @DisplayName("Service Integration Tests")
    class ServiceIntegrationTests {

        @Test
        @DisplayName("Should handle complete workflow for validation retrieval with company context")
        void shouldHandleCompleteWorkflowForValidationRetrievalWithCompanyContext() {
            // Given
            ModuleType moduleType = ModuleType.Rates;
            String companyId = "INTEGRATION_TEST_COMPANY";

            List<Condition> rateConditions = Arrays.asList(
                Condition.builder()
                    .targetType(TargetType.PORT_OF_LOAD)
                    .operator(Operator.EQ)
                    .valueType(ValueType.UNLOC)
                    .values(Collections.singletonList("USNYC"))
                    .build(),
                Condition.builder()
                    .targetType(TargetType.PORT_OF_DISCHARGE)
                    .operator(Operator.IN)
                    .valueType(ValueType.UNLOC)
                    .values(Arrays.asList("GBLON", "NLRTM", "DEHAM"))
                    .build()
            );

            OptionalValidation rateValidation = OptionalValidation.builder()
                .hashKey("integration-rate-validation")
                .inttraCompanyId(12345)
                .moduleType(moduleType)
                .ruleName("Rate Validation Rule")
                .version(1)
                .conditions(rateConditions)
                .conditionOperator(ConditionOperator.OR)
                .ruleParameters(RuleParameters.builder()
                    .chargeTypes(Arrays.asList(ChargeType.OceanFreight, ChargeType.OriginHaulage, ChargeType.DestinationHaulage))
                    .build())
                .activeFlag(true)
                .validationType("warning")
                .build();

            String expectedUri = BASE_SERVICE_URI + moduleType.name() + "/" + companyId;
            when(mockServiceClient.get(eq(expectedUri), any(MultivaluedMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.singletonList(rateValidation)));

            // When
            List<OptionalValidation> result = optionalValidationsService.getOptionalValidations(moduleType, companyId);

            // Then
            assertNotNull(result);
            assertEquals(1, result.size());

            OptionalValidation resultValidation = result.get(0);
            assertEquals("integration-rate-validation", resultValidation.getHashKey());
            assertEquals(Integer.valueOf(12345), resultValidation.getInttraCompanyId());
            assertEquals(ModuleType.Rates, resultValidation.getModuleType());
            assertEquals("Rate Validation Rule", resultValidation.getRuleName());
            assertEquals(Integer.valueOf(1), resultValidation.getVersion());
            assertEquals(2, resultValidation.getConditions().size());
            assertEquals(ConditionOperator.OR, resultValidation.getConditionOperator());
            assertEquals(3, resultValidation.getRuleParameters().getChargeTypes().size());
            assertTrue(resultValidation.getActiveFlag());
            assertEquals("warning", resultValidation.getValidationType());

            // Verify conditions details
            Condition firstCondition = resultValidation.getConditions().get(0);
            assertEquals(TargetType.PORT_OF_LOAD, firstCondition.getTargetType());
            assertEquals(Operator.EQ, firstCondition.getOperator());
            assertEquals(ValueType.UNLOC, firstCondition.getValueType());
            assertEquals(Collections.singletonList("USNYC"), firstCondition.getValues());

            Condition secondCondition = resultValidation.getConditions().get(1);
            assertEquals(TargetType.PORT_OF_DISCHARGE, secondCondition.getTargetType());
            assertEquals(Operator.IN, secondCondition.getOperator());
            assertEquals(3, secondCondition.getValues().size());
        }

        @Test
        @DisplayName("Should handle mixed service calls for different module types")
        void shouldHandleMixedServiceCallsForDifferentModuleTypes() {
            // Given - Setup for Booking module call
            ModuleType bookingModule = ModuleType.Booking;
            String bookingCompany = "BOOKING_COMPANY";
            List<OptionalValidation> bookingValidations = Arrays.asList(
                createTestOptionalValidation(bookingModule, bookingCompany, "Booking Rule 1"),
                createTestOptionalValidation(bookingModule, bookingCompany, "Booking Rule 2")
            );

            String bookingUri = BASE_SERVICE_URI + bookingModule.name() + "/" + bookingCompany;
            when(mockServiceClient.get(eq(bookingUri), any(MultivaluedMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(bookingValidations));

            // Setup for TxReport module call without company
            ModuleType txReportModule = ModuleType.TxReport;
            List<OptionalValidation> txReportValidations = Collections.singletonList(
                createTestOptionalValidation(txReportModule, null, "Global TxReport Rule")
            );

            String txReportUri = BASE_SERVICE_URI + txReportModule.name();
            when(mockServiceClient.get(eq(txReportUri), any(MultivaluedMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(txReportValidations));

            // When
            List<OptionalValidation> bookingResult = optionalValidationsService.getOptionalValidations(bookingModule, bookingCompany);
            List<OptionalValidation> txReportResult = optionalValidationsService.getOptionalValidations(txReportModule, null);

            // Then
            assertNotNull(bookingResult);
            assertEquals(2, bookingResult.size());
            assertEquals(bookingValidations, bookingResult);

            assertNotNull(txReportResult);
            assertEquals(1, txReportResult.size());
            assertEquals(txReportValidations, txReportResult);

            // Verify both service calls were made with correct URIs
            ArgumentCaptor<String> uriCaptor = ArgumentCaptor.forClass(String.class);
            verify(mockServiceClient, times(2)).get(uriCaptor.capture(), any(MultivaluedMap.class), any(GenericType.class));

            List<String> capturedUris = uriCaptor.getAllValues();
            assertTrue(capturedUris.contains(bookingUri));
            assertTrue(capturedUris.contains(txReportUri));
        }
    }

    // ========================= CACHE INTEGRATION TESTS =========================

    @Test
    @DisplayName("Cache should store and retrieve validation results for repeated requests")
    void cache_WithRepeatedRequests_ShouldCacheResults() {
        // Given
        ModuleType moduleType = ModuleType.Booking;
        String inttraCompanyId = "COMPANY_123";
        List<OptionalValidation> mockValidations = Arrays.asList(
                createTestOptionalValidation(1, moduleType, "Validation 1"),
                createTestOptionalValidation(2, moduleType, "Validation 2")
        );

        String expectedUri = BASE_SERVICE_URI + moduleType.name() + "/" + inttraCompanyId;
        when(mockServiceClient.get(eq(expectedUri), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(mockValidations));

        // When - Make multiple calls using cached service
        List<OptionalValidation> result1 = cachedOptionalValidationsService.getOptionalValidations(moduleType, inttraCompanyId);
        List<OptionalValidation> result2 = cachedOptionalValidationsService.getOptionalValidations(moduleType, inttraCompanyId);
        List<OptionalValidation> result3 = cachedOptionalValidationsService.getOptionalValidations(moduleType, inttraCompanyId);

        // Then - Verify cache is working (service client called only once)
        assertNotNull(result1);
        assertNotNull(result2);
        assertNotNull(result3);
        assertEquals(result1, result2);
        assertEquals(result1, result3);
        assertEquals(2, result1.size());

        // Verify service client was called only once due to caching
        verify(mockServiceClient, times(1)).get(eq(expectedUri), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    @DisplayName("Cache should handle different parameters separately")
    void cache_WithDifferentParameters_ShouldCacheSeparately() {
        // Given
        ModuleType moduleType1 = ModuleType.Booking;
        ModuleType moduleType2 = ModuleType.BillOfLading;
        String companyId1 = "COMPANY_123";
        String companyId2 = "COMPANY_456";

        List<OptionalValidation> mockValidations1 = Collections.singletonList(createTestOptionalValidation(1, moduleType1, "Booking Validation"));
        List<OptionalValidation> mockValidations2 = Collections.singletonList(createTestOptionalValidation(2, moduleType2, "BOL Validation"));

        String expectedUri1 = BASE_SERVICE_URI + moduleType1.name() + "/" + companyId1;
        String expectedUri2 = BASE_SERVICE_URI + moduleType2.name() + "/" + companyId2;

        when(mockServiceClient.get(eq(expectedUri1), any(MultivaluedHashMap.class), any(GenericType.class))).thenReturn(Optional.of(mockValidations1));
        when(mockServiceClient.get(eq(expectedUri2), any(MultivaluedHashMap.class), any(GenericType.class))).thenReturn(Optional.of(mockValidations2));


        // When - Call with different parameters using cached service
        List<OptionalValidation> result1 = cachedOptionalValidationsService.getOptionalValidations(moduleType1, companyId1);
        List<OptionalValidation> result2 = cachedOptionalValidationsService.getOptionalValidations(moduleType2, companyId2);

        // Then - Different parameters should result in separate service calls
        assertNotNull(result1);
        assertNotNull(result2);
        assertNotEquals(result1, result2);
        assertEquals(1, result1.size());
        assertEquals(1, result2.size());
        assertEquals(moduleType1, result1.get(0).getModuleType());
        assertEquals(moduleType2, result2.get(0).getModuleType());

        // Each different parameter should cause a separate service call
        verify(mockServiceClient, times(1)).get(eq(expectedUri1), any(MultivaluedHashMap.class), any(GenericType.class));
        verify(mockServiceClient, times(1)).get(eq(expectedUri2), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    @DisplayName("Cache should not cache failed service calls")
    void cache_WhenServiceCallFails_ShouldNotCacheFailures() {
        // Given
        ModuleType moduleType = ModuleType.Booking;
        String inttraCompanyId = "INVALID_COMPANY";
        RuntimeException testException = new RuntimeException("Optional validation service unavailable");

        String bookingUri = BASE_SERVICE_URI + moduleType.name() + "/" + inttraCompanyId;

        // First call - simulate service failure
        when(mockServiceClient.get(eq(bookingUri), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenThrow(testException);

        // When & Then - First call should fail
        assertThrows(RuntimeException.class, () -> cachedOptionalValidationsService.getOptionalValidations(moduleType, inttraCompanyId));

        // Second call - should also try service again (not cached)
        assertThrows(RuntimeException.class, () -> cachedOptionalValidationsService.getOptionalValidations(moduleType, inttraCompanyId));

        // Verify service was called twice (failures are not cached)
        verify(mockServiceClient, times(2)).get(eq(bookingUri), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    @DisplayName("Cache should handle empty results correctly")
    void cache_WhenServiceReturnsEmpty_ShouldCacheEmptyResults() {
        // Given
        ModuleType moduleType = ModuleType.Booking; // Changed from NonExistentModule to valid enum
        String inttraCompanyId = "NONEXISTENT_COMPANY";

        String expectedUri = BASE_SERVICE_URI + moduleType.name() + "/" + inttraCompanyId;
        when(mockServiceClient.get(eq(expectedUri), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.emptyList()));

        // When - Multiple calls using cached service
        List<OptionalValidation> result1 = cachedOptionalValidationsService.getOptionalValidations(moduleType, inttraCompanyId);
        List<OptionalValidation> result2 = cachedOptionalValidationsService.getOptionalValidations(moduleType, inttraCompanyId);

        // Then - Empty results should also be cached
        assertNotNull(result1);
        assertNotNull(result2);
        assertTrue(result1.isEmpty());
        assertTrue(result2.isEmpty());
        assertEquals(result1, result2);

        // Verify service was called only once (empty result was cached)
        verify(mockServiceClient, times(1)).get(eq(expectedUri), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    // Helper methods to create test data
    private OptionalValidation createTestOptionalValidation(ModuleType moduleType, String companyId, String name) {
        return OptionalValidation.builder()
                .hashKey("test-hash-" + name.replaceAll(" ", "-").toLowerCase())
                .inttraCompanyId(companyId != null ? companyId.hashCode() : null)
                .moduleType(moduleType)
                .ruleName(name)
                .version(1)
                .activeFlag(true)
                .validationType("warning")
                .build();
    }

    private OptionalValidation createTestOptionalValidation(int id, ModuleType moduleType, String name) {
        return OptionalValidation.builder()
                .hashKey("test-hash-" + id)
                .inttraCompanyId(id)
                .moduleType(moduleType)
                .ruleName(name)
                .version(1)
                .activeFlag(true)
                .validationType("warning")
                .build();
    }
}
