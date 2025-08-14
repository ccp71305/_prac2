package com.inttra.mercury.networkservices.integrationprofileformat;

import com.codahale.metrics.MetricRegistry;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.inttra.mercury.cache.local.LocalCacheModule;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.networkservices.NetworkServiceTestModule;
import com.inttra.mercury.networkservices.integrationprofileformat.model.IntegrationProfileFormat;
import com.inttra.mercury.networkservices.integrationprofileformat.model.IntegrationProfileFormatAttribute;
import com.inttra.mercury.networkservices.integrationprofileformat.model.IntegrationProfileFormatRequestParams;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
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

@DisplayName("IntegrationProfileFormatServiceImpl Tests")
class IntegrationProfileFormatServiceImplTest {

    @Mock
    private ServiceClient mockServiceClient;

    @Mock
    private Environment environment;

    private IntegrationProfileFormatServiceImpl integrationProfileFormatService;

    // For cache testing with Guice injector
    private IntegrationProfileFormatService cachedIntegrationProfileFormatService;

    private static final String BASE_SERVICE_URI = "http://test-integration-profile-format-service/formats/";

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
        integrationProfileFormatService = new IntegrationProfileFormatServiceImpl(serviceDefinition, mockServiceClient);

        // Service instance with caching enabled (for cache integration tests)
        Injector injector = Guice.createInjector(
                new LocalCacheModule(environment),
                NetworkServiceTestModule.forCustomService(mockServiceClient, "integration-profile-format-service", BASE_SERVICE_URI)
        );

        cachedIntegrationProfileFormatService = injector.getInstance(IntegrationProfileFormatService.class);
    }

    @Nested
    @DisplayName("Constructor Tests")
    class ConstructorTests {

        @Test
        @DisplayName("Should initialize service with correct dependencies")
        void shouldInitializeServiceWithCorrectDependencies() {
            // Given & When - constructor called in setUp
            // Then - verify the service is properly initialized
            assertNotNull(integrationProfileFormatService);
        }
    }

    @Nested
    @DisplayName("getIntegrationProfileFormat with Parameters Tests")
    class GetIntegrationProfileFormatWithParametersTests {

        @Test
        @DisplayName("Should return list of profile formats when service call succeeds with all parameters")
        void shouldReturnListOfProfileFormatsWhenServiceCallSucceedsWithAllParameters() {
            // Given
            IntegrationProfileFormatRequestParams params = IntegrationProfileFormatRequestParams.builder()
                    .integrationProfileId(100)
                    .format("EDI")
                    .envelopeVersion("v1.0")
                    .active(true)
                    .build();

            List<IntegrationProfileFormat> expectedFormats = Arrays.asList(
                createTestIntegrationProfileFormat(1, 100, "EDI", "v1.0", true),
                createTestIntegrationProfileFormat(2, 100, "EDI", "v1.0", true)
            );

            when(mockServiceClient.get(eq(BASE_SERVICE_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(expectedFormats));

            // When
            List<IntegrationProfileFormat> result = integrationProfileFormatService.getIntegrationProfileFormat(params);

            // Then
            assertNotNull(result);
            assertEquals(2, result.size());

            // Verify correct parameters were passed
            @SuppressWarnings("unchecked")
            ArgumentCaptor<MultivaluedHashMap<String, Object>> paramsCaptor = ArgumentCaptor.forClass(MultivaluedHashMap.class);
            verify(mockServiceClient).get(eq(BASE_SERVICE_URI), paramsCaptor.capture(), any(GenericType.class));

            MultivaluedHashMap<String, Object> capturedParams = paramsCaptor.getValue();
            assertEquals(100, capturedParams.getFirst("integrationProfileId"));
            assertEquals("EDI", capturedParams.getFirst("format"));
            assertEquals("v1.0", capturedParams.getFirst("envelopeVersion"));
            assertEquals(true, capturedParams.getFirst("active"));
        }

        @Test
        @DisplayName("Should handle partial parameters correctly")
        void shouldHandlePartialParametersCorrectly() {
            // Given
            IntegrationProfileFormatRequestParams params = IntegrationProfileFormatRequestParams.builder()
                    .integrationProfileId(200)
                    .active(false)
                    .build(); // format and envelopeVersion are null

            List<IntegrationProfileFormat> expectedFormats = Collections.singletonList(
                createTestIntegrationProfileFormat(3, 200, null, null, false)
            );

            when(mockServiceClient.get(eq(BASE_SERVICE_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(expectedFormats));

            // When
            List<IntegrationProfileFormat> result = integrationProfileFormatService.getIntegrationProfileFormat(params);

            // Then
            assertNotNull(result);
            assertEquals(1, result.size());

            // Verify only non-null parameters were passed
            @SuppressWarnings("unchecked")
            ArgumentCaptor<MultivaluedHashMap<String, Object>> paramsCaptor = ArgumentCaptor.forClass(MultivaluedHashMap.class);
            verify(mockServiceClient).get(eq(BASE_SERVICE_URI), paramsCaptor.capture(), any(GenericType.class));

            MultivaluedHashMap<String, Object> capturedParams = paramsCaptor.getValue();
            assertEquals(200, capturedParams.getFirst("integrationProfileId"));
            assertNull(capturedParams.getFirst("format"));
            assertNull(capturedParams.getFirst("envelopeVersion"));
            assertEquals(false, capturedParams.getFirst("active"));
        }

        @Test
        @DisplayName("Should handle null parameters object")
        void shouldHandleNullParametersObject() {
            // Given
            List<IntegrationProfileFormat> expectedFormats = Collections.singletonList(
                createTestIntegrationProfileFormat(1, 100, "DEFAULT", "v1.0", true)
            );

            when(mockServiceClient.get(eq(BASE_SERVICE_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(expectedFormats));

            // When
            List<IntegrationProfileFormat> result = integrationProfileFormatService.getIntegrationProfileFormat((IntegrationProfileFormatRequestParams) null);

            // Then
            assertNotNull(result);
            assertEquals(1, result.size());

            // Verify empty parameters were passed
            @SuppressWarnings("unchecked")
            ArgumentCaptor<MultivaluedHashMap<String, Object>> paramsCaptor = ArgumentCaptor.forClass(MultivaluedHashMap.class);
            verify(mockServiceClient).get(eq(BASE_SERVICE_URI), paramsCaptor.capture(), any(GenericType.class));

            MultivaluedHashMap<String, Object> capturedParams = paramsCaptor.getValue();
            assertTrue(capturedParams.isEmpty());
        }

        @Test
        @DisplayName("Should return empty list when service returns empty optional")
        void shouldReturnEmptyListWhenServiceReturnsEmptyOptional() {
            // Given
            IntegrationProfileFormatRequestParams params = IntegrationProfileFormatRequestParams.builder()
                    .integrationProfileId(999)
                    .build();

            when(mockServiceClient.get(eq(BASE_SERVICE_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.empty());

            // When
            List<IntegrationProfileFormat> result = integrationProfileFormatService.getIntegrationProfileFormat(params);

            // Then
            assertNotNull(result);
            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("Should return empty list when service returns empty list")
        void shouldReturnEmptyListWhenServiceReturnsEmptyList() {
            // Given
            IntegrationProfileFormatRequestParams params = IntegrationProfileFormatRequestParams.builder()
                    .format("NONEXISTENT")
                    .build();

            when(mockServiceClient.get(eq(BASE_SERVICE_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.emptyList()));

            // When
            List<IntegrationProfileFormat> result = integrationProfileFormatService.getIntegrationProfileFormat(params);

            // Then
            assertNotNull(result);
            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("Should filter out null entries from service response")
        void shouldFilterOutNullEntriesFromServiceResponse() {
            // Given
            IntegrationProfileFormatRequestParams params = IntegrationProfileFormatRequestParams.builder()
                    .format("EDI")
                    .build();

            List<IntegrationProfileFormat> responseWithNulls = Arrays.asList(
                createTestIntegrationProfileFormat(1, 100, "EDI", "v1.0", true),
                null, // This should be filtered out
                createTestIntegrationProfileFormat(2, 200, "EDI", "v2.0", true),
                null  // This should be filtered out
            );

            when(mockServiceClient.get(eq(BASE_SERVICE_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(responseWithNulls));

            // When
            List<IntegrationProfileFormat> result = integrationProfileFormatService.getIntegrationProfileFormat(params);

            // Then
            assertNotNull(result);
            assertEquals(2, result.size()); // Only non-null entries should remain
            assertNotNull(result.get(0));
            assertNotNull(result.get(1));
        }

        @Test
        @DisplayName("Should apply default values to profile formats without required attributes")
        void shouldApplyDefaultValuesToProfileFormatsWithoutRequiredAttributes() {
            // Given
            IntegrationProfileFormatRequestParams params = IntegrationProfileFormatRequestParams.builder()
                    .integrationProfileId(100)
                    .build();

            // Create a format without transactionsPerFile and timeLimitInMinutes attributes
            IntegrationProfileFormat formatWithoutDefaults = IntegrationProfileFormat.builder()
                    .integrationProfileFormatId(1)
                    .integrationProfileId(100)
                    .format("EDI")
                    .integrationProfileFormatAttributes(new ArrayList<>())
                    .build();

            when(mockServiceClient.get(eq(BASE_SERVICE_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.singletonList(formatWithoutDefaults)));

            // When
            List<IntegrationProfileFormat> result = integrationProfileFormatService.getIntegrationProfileFormat(params);

            // Then
            assertNotNull(result);
            assertEquals(1, result.size());

            IntegrationProfileFormat resultFormat = result.get(0);
            assertNotNull(resultFormat.getIntegrationProfileFormatAttributes());
            assertEquals(2, resultFormat.getIntegrationProfileFormatAttributes().size()); // Default attributes added

            // Verify default attributes were added
            boolean hasTransactionsPerFile = resultFormat.getIntegrationProfileFormatAttributes().stream()
                    .anyMatch(attr -> "transactionsPerFile".equals(attr.getCode()) && "1".equals(attr.getValue()));
            boolean hasTimeLimitInMinutes = resultFormat.getIntegrationProfileFormatAttributes().stream()
                    .anyMatch(attr -> "timeLimitInMinutes".equals(attr.getCode()) && "1".equals(attr.getValue()));

            assertTrue(hasTransactionsPerFile);
            assertTrue(hasTimeLimitInMinutes);
        }

        @ParameterizedTest
        @MethodSource("provideVariousRequestParams")
        @DisplayName("Should handle various request parameter combinations")
        void shouldHandleVariousRequestParameterCombinations(IntegrationProfileFormatRequestParams params,
                                                            int expectedParamCount) {
            // Given
            List<IntegrationProfileFormat> expectedFormats = Collections.singletonList(
                createTestIntegrationProfileFormat(1, 100, "TEST", "v1.0", true)
            );

            when(mockServiceClient.get(eq(BASE_SERVICE_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(expectedFormats));

            // When
            List<IntegrationProfileFormat> result = integrationProfileFormatService.getIntegrationProfileFormat(params);

            // Then
            assertNotNull(result);
            assertEquals(1, result.size());

            // Verify parameter count
            @SuppressWarnings("unchecked")
            ArgumentCaptor<MultivaluedHashMap<String, Object>> paramsCaptor = ArgumentCaptor.forClass(MultivaluedHashMap.class);
            verify(mockServiceClient).get(eq(BASE_SERVICE_URI), paramsCaptor.capture(), any(GenericType.class));

            MultivaluedHashMap<String, Object> capturedParams = paramsCaptor.getValue();
            assertEquals(expectedParamCount, capturedParams.size());
        }

        private static Stream<Arguments> provideVariousRequestParams() {
            return Stream.of(
                Arguments.of(IntegrationProfileFormatRequestParams.builder()
                    .integrationProfileId(100)
                    .format("EDI")
                    .envelopeVersion("v1.0")
                    .active(true)
                    .build(), 4), // All parameters
                Arguments.of(IntegrationProfileFormatRequestParams.builder()
                    .integrationProfileId(100)
                    .active(false)
                    .build(), 2), // Only profileId and active
                Arguments.of(IntegrationProfileFormatRequestParams.builder()
                    .format("XML")
                    .build(), 2), // Only format and default active
                Arguments.of(IntegrationProfileFormatRequestParams.builder()
                    .build(), 1) // Only default active
            );
        }
    }

    @Nested
    @DisplayName("getIntegrationProfileFormat by ID Tests")
    class GetIntegrationProfileFormatByIdTests {

        @ParameterizedTest
        @MethodSource("provideValidFormatIds")
        @DisplayName("Should return profile format for valid IDs")
        void shouldReturnProfileFormatForValidIds(String formatId, IntegrationProfileFormat expectedFormat) {
            // Given
            String expectedUrl = BASE_SERVICE_URI + formatId;
            when(mockServiceClient.get(eq(expectedUrl), isNull(), eq(IntegrationProfileFormat.class)))
                .thenReturn(Optional.of(expectedFormat));

            // When
            IntegrationProfileFormat result = integrationProfileFormatService.getIntegrationProfileFormat(formatId);

            // Then
            assertNotNull(result);
            assertEquals(expectedFormat.getIntegrationProfileFormatId(), result.getIntegrationProfileFormatId());
            assertEquals(expectedFormat.getFormat(), result.getFormat());

            // Verify correct service call
            verify(mockServiceClient).get(eq(expectedUrl), isNull(), eq(IntegrationProfileFormat.class));
        }

        @Test
        @DisplayName("Should return null when profile format not found")
        void shouldReturnNullWhenProfileFormatNotFound() {
            // Given
            String formatId = "NOT_FOUND";
            String expectedUrl = BASE_SERVICE_URI + formatId;
            when(mockServiceClient.get(eq(expectedUrl), isNull(), eq(IntegrationProfileFormat.class)))
                .thenReturn(Optional.empty());

            // When
            IntegrationProfileFormat result = integrationProfileFormatService.getIntegrationProfileFormat(formatId);

            // Then
            assertNull(result);
        }

        @ParameterizedTest
        @NullAndEmptySource
        @DisplayName("Should return null for blank format IDs")
        void shouldReturnNullForBlankFormatIds(String blankId) {
            // When
            IntegrationProfileFormat result = integrationProfileFormatService.getIntegrationProfileFormat(blankId);

            // Then
            assertNull(result);
            verifyNoInteractions(mockServiceClient);
        }

        private static Stream<Arguments> provideValidFormatIds() {
            return Stream.of(
                Arguments.of("1", createTestIntegrationProfileFormat(1, 100, "EDI", "v1.0", true)),
                Arguments.of("2", createTestIntegrationProfileFormat(2, 200, "XML", "v2.0", false)),
                Arguments.of("ABC123", createTestIntegrationProfileFormat(3, 300, "JSON", "v1.5", true)),
                Arguments.of("COMPLEX_ID_456", createTestIntegrationProfileFormat(4, 400, "CUSTOM", "v3.0", false))
            );
        }
    }

    @Nested
    @DisplayName("Default Values Processing Tests")
    class DefaultValuesProcessingTests {

        @Test
        @DisplayName("Should handle format with null attributes list")
        void shouldHandleFormatWithNullAttributesList() {
            // Given
            String formatId = "FORMAT_NULL_ATTRS";
            IntegrationProfileFormat formatWithNullAttributes = IntegrationProfileFormat.builder()
                    .integrationProfileFormatId(1)
                    .format("EDI")
                    .integrationProfileFormatAttributes(null)
                    .build();

            String expectedUrl = BASE_SERVICE_URI + formatId;
            when(mockServiceClient.get(eq(expectedUrl), isNull(), eq(IntegrationProfileFormat.class)))
                .thenReturn(Optional.of(formatWithNullAttributes));

            // When
            IntegrationProfileFormat result = integrationProfileFormatService.getIntegrationProfileFormat(formatId);

            // Then
            assertNotNull(result);
            assertNotNull(result.getIntegrationProfileFormatAttributes());
            assertEquals(2, result.getIntegrationProfileFormatAttributes().size());
        }

        @Test
        @DisplayName("Should handle format with empty attributes list")
        void shouldHandleFormatWithEmptyAttributesList() {
            // Given
            String formatId = "FORMAT_EMPTY_ATTRS";
            IntegrationProfileFormat formatWithEmptyAttributes = IntegrationProfileFormat.builder()
                    .integrationProfileFormatId(1)
                    .format("EDI")
                    .integrationProfileFormatAttributes(new ArrayList<>())
                    .build();

            String expectedUrl = BASE_SERVICE_URI + formatId;
            when(mockServiceClient.get(eq(expectedUrl), isNull(), eq(IntegrationProfileFormat.class)))
                .thenReturn(Optional.of(formatWithEmptyAttributes));

            // When
            IntegrationProfileFormat result = integrationProfileFormatService.getIntegrationProfileFormat(formatId);

            // Then
            assertNotNull(result);
            assertNotNull(result.getIntegrationProfileFormatAttributes());
            assertEquals(2, result.getIntegrationProfileFormatAttributes().size());
        }

        @Test
        @DisplayName("Should verify default attribute values are correct")
        void shouldVerifyDefaultAttributeValuesAreCorrect() {
            // Given
            String formatId = "FORMAT_CHECK_DEFAULTS";
            IntegrationProfileFormat formatForDefaults = IntegrationProfileFormat.builder()
                    .integrationProfileFormatId(1)
                    .format("EDI")
                    .integrationProfileFormatAttributes(new ArrayList<>())
                    .build();

            String expectedUrl = BASE_SERVICE_URI + formatId;
            when(mockServiceClient.get(eq(expectedUrl), isNull(), eq(IntegrationProfileFormat.class)))
                .thenReturn(Optional.of(formatForDefaults));

            // When
            IntegrationProfileFormat result = integrationProfileFormatService.getIntegrationProfileFormat(formatId);

            // Then
            assertNotNull(result);

            List<IntegrationProfileFormatAttribute> attributes = result.getIntegrationProfileFormatAttributes();
            assertEquals(2, attributes.size());

            // Check transactionsPerFile default
            IntegrationProfileFormatAttribute transactionsAttr = attributes.stream()
                    .filter(attr -> "transactionsPerFile".equals(attr.getCode()))
                    .findFirst()
                    .orElse(null);
            assertNotNull(transactionsAttr);
            assertEquals("1", transactionsAttr.getValue());
            assertEquals(Integer.valueOf(-1), transactionsAttr.getIntegrationProfileFormatAttributeId());

            // Check timeLimitInMinutes default
            IntegrationProfileFormatAttribute timeAttr = attributes.stream()
                    .filter(attr -> "timeLimitInMinutes".equals(attr.getCode()))
                    .findFirst()
                    .orElse(null);
            assertNotNull(timeAttr);
            assertEquals("1", timeAttr.getValue());
            assertEquals(Integer.valueOf(-1), timeAttr.getIntegrationProfileFormatAttributeId());
        }
    }

    @Nested
    @DisplayName("Integration Tests")
    class IntegrationTests {

        @Test
        @DisplayName("Should handle complete workflow for profile format retrieval with parameters")
        void shouldHandleCompleteWorkflowForProfileFormatRetrievalWithParameters() {
            // Given
            IntegrationProfileFormatRequestParams params = IntegrationProfileFormatRequestParams.builder()
                    .integrationProfileId(123)
                    .format("EDI")
                    .envelopeVersion("v2.0")
                    .active(true)
                    .build();

            List<IntegrationProfileFormatAttribute> attributes = Arrays.asList(
                IntegrationProfileFormatAttribute.builder().code("receiverEDIId").value("INTEGRATION_EDI_789").build(),
                IntegrationProfileFormatAttribute.builder().code("transactionsPerFile").value("5").build(),
                IntegrationProfileFormatAttribute.builder().code("timeLimitInMinutes").value("15").build()
            );

            IntegrationProfileFormat expectedFormat = IntegrationProfileFormat.builder()
                    .integrationProfileFormatId(456)
                    .integrationProfileId(123)
                    .formatId(10)
                    .format("EDI")
                    .envelopeVersion("v2.0")
                    .integrationProfileFormatAttributes(attributes)
                    .active(true)
                    .createdBy("integration_user")
                    .createdDateUtc("2023-08-01 12:00:00")
                    .build();

            when(mockServiceClient.get(eq(BASE_SERVICE_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.singletonList(expectedFormat)));

            // When
            List<IntegrationProfileFormat> result = integrationProfileFormatService.getIntegrationProfileFormat(params);

            // Then
            assertNotNull(result);
            assertEquals(1, result.size());

            IntegrationProfileFormat resultFormat = result.get(0);
            assertEquals(expectedFormat.getIntegrationProfileFormatId(), resultFormat.getIntegrationProfileFormatId());
            assertEquals(expectedFormat.getIntegrationProfileId(), resultFormat.getIntegrationProfileId());
            assertEquals(expectedFormat.getFormat(), resultFormat.getFormat());
            assertEquals(expectedFormat.getEnvelopeVersion(), resultFormat.getEnvelopeVersion());
            assertEquals(expectedFormat.getActive(), resultFormat.getActive());
        }

        @Test
        @DisplayName("Should handle mixed service calls correctly")
        void shouldHandleMixedServiceCallsCorrectly() {
            // Given - Setup for getIntegrationProfileFormat with params call
            IntegrationProfileFormatRequestParams params = IntegrationProfileFormatRequestParams.builder()
                    .format("XML")
                    .active(true)
                    .build();

            List<IntegrationProfileFormat> allFormats = Arrays.asList(
                createTestIntegrationProfileFormat(1, 100, "XML", "v1.0", true),
                createTestIntegrationProfileFormat(2, 200, "XML", "v2.0", true)
            );
            when(mockServiceClient.get(eq(BASE_SERVICE_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(allFormats));

            // Setup for getIntegrationProfileFormat by ID call
            String specificFormatId = "SPECIFIC_FORMAT";
            IntegrationProfileFormat specificFormat = createTestIntegrationProfileFormat(3, 300, "JSON", "v1.5", false);
            String expectedSpecificUrl = BASE_SERVICE_URI + specificFormatId;
            when(mockServiceClient.get(eq(expectedSpecificUrl), isNull(), eq(IntegrationProfileFormat.class)))
                .thenReturn(Optional.of(specificFormat));

            // When
            List<IntegrationProfileFormat> paramsResult = integrationProfileFormatService.getIntegrationProfileFormat(params);
            IntegrationProfileFormat specificResult = integrationProfileFormatService.getIntegrationProfileFormat(specificFormatId);

            // Then
            assertNotNull(paramsResult);
            assertEquals(2, paramsResult.size());

            assertNotNull(specificResult);
            assertEquals(specificFormat.getIntegrationProfileFormatId(), specificResult.getIntegrationProfileFormatId());
        }
    }

    // ========================= CACHE INTEGRATION TESTS =========================

    @Test
    @DisplayName("Cache should store and retrieve format results for repeated requests")
    void cache_WithRepeatedRequests_ShouldCacheResults() {
        // Given
        IntegrationProfileFormatRequestParams params = IntegrationProfileFormatRequestParams.builder()
                .integrationProfileId(123)
                .format("XML")
                .build();
        List<IntegrationProfileFormat> mockFormats = Arrays.asList(
                createTestIntegrationProfileFormat(1, 123, "XML", "v1.0", true),
                createTestIntegrationProfileFormat(2, 123, "XML", "v2.0", true)
        );

        when(mockServiceClient.get(eq(BASE_SERVICE_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(mockFormats));

        // When - Make multiple calls using cached service
        List<IntegrationProfileFormat> result1 = cachedIntegrationProfileFormatService.getIntegrationProfileFormat(params);
        List<IntegrationProfileFormat> result2 = cachedIntegrationProfileFormatService.getIntegrationProfileFormat(params);
        List<IntegrationProfileFormat> result3 = cachedIntegrationProfileFormatService.getIntegrationProfileFormat(params);

        // Then - Verify cache is working (service client called only once)
        assertNotNull(result1);
        assertNotNull(result2);
        assertNotNull(result3);
        assertEquals(result1, result2);
        assertEquals(result1, result3);
        assertEquals(2, result1.size());

        // Verify service client was called only once due to caching
        verify(mockServiceClient, times(1)).get(eq(BASE_SERVICE_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    @DisplayName("Cache should handle different parameters separately")
    void cache_WithDifferentParameters_ShouldCacheSeparately() {
        // Given
        IntegrationProfileFormatRequestParams params1 = IntegrationProfileFormatRequestParams.builder()
                .integrationProfileId(123)
                .format("XML")
                .build();
        IntegrationProfileFormatRequestParams params2 = IntegrationProfileFormatRequestParams.builder()
                .integrationProfileId(456)
                .format("EDI")
                .build();

        List<IntegrationProfileFormat> mockFormats1 = Collections.singletonList(createTestIntegrationProfileFormat(1, 123, "XML", "v1.0", true));
        List<IntegrationProfileFormat> mockFormats2 = Collections.singletonList(createTestIntegrationProfileFormat(2, 456, "EDI", "v2.0", true));

        when(mockServiceClient.get(eq(BASE_SERVICE_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(mockFormats1))
                .thenReturn(Optional.of(mockFormats2));

        // When - Call with different parameters using cached service
        List<IntegrationProfileFormat> result1 = cachedIntegrationProfileFormatService.getIntegrationProfileFormat(params1);
        List<IntegrationProfileFormat> result2 = cachedIntegrationProfileFormatService.getIntegrationProfileFormat(params2);

        // Then - Different parameters should result in separate service calls
        assertNotNull(result1);
        assertNotNull(result2);
        assertNotEquals(result1, result2);
        assertEquals(1, result1.size());
        assertEquals(1, result2.size());
        assertEquals(123, result1.get(0).getIntegrationProfileId());
        assertEquals(456, result2.get(0).getIntegrationProfileId());

        // Each different parameter should cause a separate service call
        verify(mockServiceClient, times(2)).get(eq(BASE_SERVICE_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    @DisplayName("Cache should handle format lookup by ID")
    void cache_WithFormatById_ShouldCacheResults() {
        // Given
        String formatId = "123";
        IntegrationProfileFormat mockFormat = createTestIntegrationProfileFormat(123, 456, "XML", "v1.0", true);
        String expectedUrl = BASE_SERVICE_URI + formatId;

        when(mockServiceClient.get(eq(expectedUrl), isNull(), eq(IntegrationProfileFormat.class)))
                .thenReturn(Optional.of(mockFormat));

        // When - Make multiple calls using cached service
        IntegrationProfileFormat result1 = cachedIntegrationProfileFormatService.getIntegrationProfileFormat(formatId);
        IntegrationProfileFormat result2 = cachedIntegrationProfileFormatService.getIntegrationProfileFormat(formatId);

        // Then - Verify cache is working
        assertNotNull(result1);
        assertNotNull(result2);
        assertEquals(result1, result2);

        // Verify service client was called only once due to caching
        verify(mockServiceClient, times(1)).get(eq(expectedUrl), isNull(), eq(IntegrationProfileFormat.class));
    }

    @Test
    @DisplayName("Cache should not cache failed service calls")
    void cache_WhenServiceCallFails_ShouldNotCacheFailures() {
        // Given
        IntegrationProfileFormatRequestParams params = IntegrationProfileFormatRequestParams.builder()
                .integrationProfileId(999)
                .format("INVALID")
                .build();
        RuntimeException testException = new RuntimeException("Integration profile format service unavailable");

        // First call - simulate service failure
        when(mockServiceClient.get(eq(BASE_SERVICE_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenThrow(testException);

        // When & Then - First call should fail
        assertThrows(RuntimeException.class, () -> cachedIntegrationProfileFormatService.getIntegrationProfileFormat(params));

        // Second call - should also try service again (not cached)
        assertThrows(RuntimeException.class, () -> cachedIntegrationProfileFormatService.getIntegrationProfileFormat(params));

        // Verify service was called twice (failures are not cached)
        verify(mockServiceClient, times(2)).get(eq(BASE_SERVICE_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    @DisplayName("Cache should handle empty results correctly")
    void cache_WhenServiceReturnsEmpty_ShouldCacheEmptyResults() {
        // Given
        IntegrationProfileFormatRequestParams params = IntegrationProfileFormatRequestParams.builder()
                .integrationProfileId(888)
                .format("NONEXISTENT")
                .build();

        when(mockServiceClient.get(eq(BASE_SERVICE_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.emptyList()));

        // When - Multiple calls using cached service
        List<IntegrationProfileFormat> result1 = cachedIntegrationProfileFormatService.getIntegrationProfileFormat(params);
        List<IntegrationProfileFormat> result2 = cachedIntegrationProfileFormatService.getIntegrationProfileFormat(params);

        // Then - Empty results should also be cached
        assertNotNull(result1);
        assertNotNull(result2);
        assertTrue(result1.isEmpty());
        assertTrue(result2.isEmpty());
        assertEquals(result1, result2);

        // Verify service was called only once (empty result was cached)
        verify(mockServiceClient, times(1)).get(eq(BASE_SERVICE_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }


    // Helper method to create test IntegrationProfileFormat objects
    private static IntegrationProfileFormat createTestIntegrationProfileFormat(int formatId, Integer profileId,
                                                                              String format, String envelopeVersion,
                                                                              Boolean active) {
        return IntegrationProfileFormat.builder()
            .integrationProfileFormatId(formatId)
            .integrationProfileId(profileId)
            .formatId(formatId * 10)
            .format(format)
            .envelopeVersion(envelopeVersion)
            .active(active)
            .integrationProfileFormatAttributes(new ArrayList<>())
            .createdBy("test_user")
            .createdDateUtc("2023-01-01 10:00:00")
            .lastModifiedBy("test_modifier")
            .lastModifiedByDateUtc("2023-01-02 11:00:00")
            .build();
    }
}
