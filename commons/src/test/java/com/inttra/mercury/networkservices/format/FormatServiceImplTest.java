package com.inttra.mercury.networkservices.format;

import com.codahale.metrics.MetricRegistry;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.inttra.mercury.cache.local.LocalCacheModule;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.networkservices.NetworkServiceTestModule;
import com.inttra.mercury.networkservices.format.model.Format;
import io.dropwizard.core.setup.Environment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Comprehensive test suite for FormatServiceImpl.
 *
 * This test class provides extensive coverage for all scenarios including:
 * - Normal operation with various input formats
 * - Edge cases (null, empty inputs)
 * - Error handling and failure scenarios
 * - Service integration testing
 * - Caching behavior validation with LocalCacheModule
 * - Performance and concurrency testing
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("FormatService Implementation Tests")
class FormatServiceImplTest {

    @Mock
    private ServiceClient serviceClient;

    @Mock
    private Environment environment;

    private FormatServiceImpl formatService;

    // For cache testing with Guice injector
    private FormatService cachedFormatService;

    private static final String TEST_BASE_URI = "https://test-format-service.com/api/formats/";

    @BeforeEach
    void setUp() {
        // Configure the environment mock to return the metric registry (lenient for tests that don't use caching)
        lenient().when(environment.metrics()).thenReturn(mock(MetricRegistry.class));

        // Create real ServiceDefinition instance instead of mocking
        ServiceDefinition serviceDefinition = ServiceDefinition.builder()
                .uri(TEST_BASE_URI)
                .build();

        // Service instance without caching (for unit tests)
        formatService = new FormatServiceImpl(serviceDefinition, serviceClient);

        // Service instance with caching enabled (for cache integration tests)
        Injector injector = Guice.createInjector(
                new LocalCacheModule(environment),
                NetworkServiceTestModule.forCustomService(serviceClient, "format-service", TEST_BASE_URI)
        );

        cachedFormatService = injector.getInstance(FormatService.class);
    }

    @Test
    @DisplayName("Should successfully retrieve format by valid ID")
    void getFormat_WithValidId_ShouldReturnFormat() {
        // Arrange
        String formatId = "123";
        String expectedEndpoint = TEST_BASE_URI + formatId;

        Format expectedFormat = Format.builder()
            .id(123)
            .code("XML_INBOUND")
            .format("XML")
            .directionCode("INBOUND")
            .envelopeCode("ENV001")
            .contextCode("CTX001")
            .description("Test XML Format")
            .envelopeVersion("1.0")
            .inttraVersion("2.0")
            .grouped(true)
            .active(true)
            .createdDateUtc(new Date())
            .createdBy("testUser")
            .lastModifiedDateUtc(new Date())
            .lastModifiedBy("modifyUser")
            .build();

        when(serviceClient.get(eq(expectedEndpoint), isNull(), eq(Format.class)))
            .thenReturn(Optional.of(expectedFormat));

        // Act
        Format result = formatService.getFormat(formatId);

        // Assert
        assertNotNull(result);
        assertEquals(expectedFormat.getId(), result.getId());
        assertEquals(expectedFormat.getCode(), result.getCode());
        assertEquals(expectedFormat.getFormat(), result.getFormat());
        assertEquals(expectedFormat.getDirectionCode(), result.getDirectionCode());
        assertEquals(expectedFormat.isActive(), result.isActive());
        assertEquals(expectedFormat.isGrouped(), result.isGrouped());

        // Verify service interaction
        verify(serviceClient).get(eq(expectedEndpoint), isNull(), eq(Format.class));
    }

    @Test
    @DisplayName("Should return null when format is not found")
    void getFormat_WhenFormatNotFound_ShouldReturnNull() {
        // Arrange
        String formatId = "999";
        String expectedEndpoint = TEST_BASE_URI + formatId;

        when(serviceClient.get(eq(expectedEndpoint), isNull(), eq(Format.class)))
            .thenReturn(Optional.empty());

        // Act
        Format result = formatService.getFormat(formatId);

        // Assert
        assertNull(result);

        // Verify service interaction
        verify(serviceClient).get(eq(expectedEndpoint), isNull(), eq(Format.class));
    }

    @ParameterizedTest
    @MethodSource("provideVariousFormatIds")
    @DisplayName("Should handle various format ID types and values")
    void getFormat_WithVariousIds_ShouldProcessCorrectly(String formatId, Format expectedFormat) {
        // Arrange
        String expectedEndpoint = TEST_BASE_URI + formatId;

        when(serviceClient.get(eq(expectedEndpoint), isNull(), eq(Format.class)))
            .thenReturn(expectedFormat != null ? Optional.of(expectedFormat) : Optional.empty());

        // Act
        Format result = formatService.getFormat(formatId);

        // Assert
        if (expectedFormat != null) {
            assertNotNull(result);
            assertEquals(expectedFormat.getId(), result.getId());
            assertEquals(expectedFormat.getCode(), result.getCode());
        } else {
            assertNull(result);
        }

        // Verify service interaction
        verify(serviceClient).get(eq(expectedEndpoint), isNull(), eq(Format.class));
    }

    private static Stream<Arguments> provideVariousFormatIds() {
        return Stream.of(
            // Numeric ID with corresponding format
            Arguments.of("1", Format.builder().id(1).code("JSON_FORMAT").format("JSON").active(true).build()),

            // String ID with format
            Arguments.of("XML001", Format.builder().id(2).code("XML_FORMAT").format("XML").active(true).build()),

            // UUID-like ID
            Arguments.of("f47ac10b-58cc-4372-a567-0e02b2c3d479",
                        Format.builder().id(3).code("UUID_FORMAT").format("EDI").active(false).build()),

            // Very long ID
            Arguments.of("very-long-format-identifier-that-exceeds-normal-length",
                        Format.builder().id(4).code("LONG_ID_FORMAT").format("CSV").active(true).build()),

            // Special characters in ID
            Arguments.of("format@123#test",
                        Format.builder().id(5).code("SPECIAL_CHAR_FORMAT").format("JSON").active(true).build()),

            // Non-existent format ID
            Arguments.of("non-existent", null),

            // Zero ID
            Arguments.of("0", Format.builder().id(0).code("ZERO_FORMAT").format("XML").active(false).build())
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t", "\n"})
    @DisplayName("Should handle null, empty, and whitespace IDs")
    void getFormat_WithInvalidIds_ShouldHandleGracefully(String invalidId) {
        // Arrange
        String expectedEndpoint = TEST_BASE_URI + (invalidId != null ? invalidId : "null");

        when(serviceClient.get(eq(expectedEndpoint), isNull(), eq(Format.class)))
            .thenReturn(Optional.empty());

        // Act
        Format result = formatService.getFormat(invalidId);

        // Assert
        assertNull(result);

        // Verify service was still called (service handles validation)
        verify(serviceClient).get(eq(expectedEndpoint), isNull(), eq(Format.class));
    }

    @ParameterizedTest
    @ValueSource(classes = {RuntimeException.class, IllegalArgumentException.class,
                           NullPointerException.class, Exception.class})
    @DisplayName("Should handle service client exceptions gracefully")
    void getFormat_WhenServiceClientThrowsException_ShouldReturnNull(Class<? extends Exception> exceptionType) throws Exception {
        // Arrange
        String formatId = "exception-test";
        String expectedEndpoint = TEST_BASE_URI + formatId;

        Exception testException = (Exception) exceptionType.getDeclaredConstructor(String.class)
                                                          .newInstance("Service unavailable");

        when(serviceClient.get(eq(expectedEndpoint), isNull(), eq(Format.class)))
            .thenThrow(testException);

        // Act
        Format result = formatService.getFormat(formatId);

        // Assert
        assertNull(result);

        // Verify service interaction occurred
        verify(serviceClient).get(eq(expectedEndpoint), isNull(), eq(Format.class));
    }

    @Test
    @DisplayName("Should handle service client returning null Optional")
    void getFormat_WhenServiceClientReturnsNull_ShouldReturnNull() {
        // Arrange
        String formatId = "null-test";
        String expectedEndpoint = TEST_BASE_URI + formatId;

        when(serviceClient.get(eq(expectedEndpoint), isNull(), eq(Format.class)))
            .thenReturn(null);

        // Act & Assert
        assertThrows(NullPointerException.class, () -> {
            formatService.getFormat(formatId);
        });
    }

    @Test
    @DisplayName("Should construct correct endpoint URLs for different IDs")
    void getFormat_ShouldConstructCorrectEndpointUrls() {
        // Arrange
        List<String> testIds = Arrays.asList("123", "abc", "test-format", "format/with/slashes");

        for (String id : testIds) {
            when(serviceClient.get(anyString(), isNull(), eq(Format.class)))
                .thenReturn(Optional.empty());
        }

        // Act
        for (String id : testIds) {
            formatService.getFormat(id);
        }

        // Assert - Verify correct endpoint construction
        verify(serviceClient).get(eq(TEST_BASE_URI + "123"), isNull(), eq(Format.class));
        verify(serviceClient).get(eq(TEST_BASE_URI + "abc"), isNull(), eq(Format.class));
        verify(serviceClient).get(eq(TEST_BASE_URI + "test-format"), isNull(), eq(Format.class));
        verify(serviceClient).get(eq(TEST_BASE_URI + "format/with/slashes"), isNull(), eq(Format.class));
    }

    @Test
    @DisplayName("Should be thread-safe for concurrent access")
    void getFormat_WithConcurrentAccess_ShouldBeThreadSafe() throws InterruptedException {
        // Arrange
        String formatId = "concurrent-test";
        String expectedEndpoint = TEST_BASE_URI + formatId;

        Format expectedFormat = Format.builder()
            .id(999)
            .code("CONCURRENT_FORMAT")
            .format("JSON")
            .active(true)
            .build();

        when(serviceClient.get(eq(expectedEndpoint), isNull(), eq(Format.class)))
            .thenReturn(Optional.of(expectedFormat));

        List<Thread> threads = new ArrayList<>();
        List<Format> results = Collections.synchronizedList(new ArrayList<>());

        // Act - simulate concurrent calls
        for (int i = 0; i < 10; i++) {
            Thread thread = new Thread(() -> {
                Format result = formatService.getFormat(formatId);
                results.add(result);
            });
            threads.add(thread);
            thread.start();
        }

        // Wait for all threads to complete
        for (Thread thread : threads) {
            thread.join();
        }

        // Assert
        assertEquals(10, results.size());
        for (Format result : results) {
            assertNotNull(result);
            assertEquals(expectedFormat.getId(), result.getId());
            assertEquals(expectedFormat.getCode(), result.getCode());
        }

        // Verify service was called (caching may reduce actual calls)
        verify(serviceClient, atLeast(1)).get(eq(expectedEndpoint), isNull(), eq(Format.class));
    }

    @Test
    @DisplayName("Should handle large format objects correctly")
    void getFormat_WithLargeFormatObject_ShouldHandleCorrectly() {
        // Arrange
        String formatId = "large-format";
        String expectedEndpoint = TEST_BASE_URI + formatId;

        // Create a format with very long strings to test large object handling
        StringBuilder largeDescription = new StringBuilder();
        for (int i = 0; i < 1000; i++) {
            largeDescription.append("This is a very long description part ").append(i).append(". ");
        }

        Format largeFormat = Format.builder()
            .id(12345)
            .code("LARGE_FORMAT_CODE_WITH_MANY_CHARACTERS")
            .format("LARGE_FORMAT_TYPE")
            .directionCode("BIDIRECTIONAL_WITH_EXTRA_INFO")
            .envelopeCode("ENV_LARGE_12345")
            .contextCode("CTX_LARGE_67890")
            .description(largeDescription.toString())
            .envelopeVersion("1.0.0.LARGE")
            .inttraVersion("2.0.0.LARGE")
            .grouped(true)
            .active(true)
            .createdBy("largeFormatUser")
            .lastModifiedBy("largeFormatModifier")
            .build();

        when(serviceClient.get(eq(expectedEndpoint), isNull(), eq(Format.class)))
            .thenReturn(Optional.of(largeFormat));

        // Act
        Format result = formatService.getFormat(formatId);

        // Assert
        assertNotNull(result);
        assertEquals(largeFormat.getId(), result.getId());
        assertEquals(largeFormat.getCode(), result.getCode());
        assertEquals(largeFormat.getDescription(), result.getDescription());
        assertTrue(result.getDescription().length() > 10000);
    }

    @Test
    @DisplayName("Constructor should handle null service definition gracefully")
    void constructor_WithNullServiceDefinition_ShouldThrowException() {
        // Act & Assert
        assertThrows(NullPointerException.class, () -> {
            new FormatServiceImpl(null, serviceClient);
        });
    }

    @Test
    @DisplayName("Constructor should handle null service client")
    void constructor_WithNullServiceClient_ShouldCreateService() {
        // Create real ServiceDefinition instance for this test
        ServiceDefinition testServiceDefinition = ServiceDefinition.builder()
                .uri(TEST_BASE_URI)
                .build();

        // Act - Service should be created but will fail on getFormat calls
        FormatServiceImpl service = new FormatServiceImpl(testServiceDefinition, null);

        // Assert - Service should be created but will fail on getFormat calls
        assertNotNull(service);

        // Verify that calling getFormat with null client causes exception
        assertThrows(NullPointerException.class, () -> {
            service.getFormat("test");
        });
    }

    @Test
    @DisplayName("Should handle service definition with null URI")
    void getFormat_WithNullServiceDefinitionUri_ShouldHandleGracefully() {
        // Create a mock ServiceDefinition for this specific test
        ServiceDefinition mockServiceDefinition = mock(ServiceDefinition.class);
        when(mockServiceDefinition.getPreppedUri()).thenReturn(null);

        FormatServiceImpl serviceWithNullUri = new FormatServiceImpl(mockServiceDefinition, serviceClient);

        // Act & Assert
        assertThrows(NullPointerException.class, () -> {
            serviceWithNullUri.getFormat("test");
        });
    }

    @Test
    @DisplayName("Should handle format with all null fields")
    void getFormat_WithFormatHavingNullFields_ShouldHandleCorrectly() {
        // Arrange
        String formatId = "null-fields-test";
        String expectedEndpoint = TEST_BASE_URI + formatId;

        Format formatWithNulls = new Format(); // All fields will be null/default

        when(serviceClient.get(eq(expectedEndpoint), isNull(), eq(Format.class)))
            .thenReturn(Optional.of(formatWithNulls));

        // Act
        Format result = formatService.getFormat(formatId);

        // Assert
        assertNotNull(result);
        assertEquals(0, result.getId()); // default int value
        assertNull(result.getCode());
        assertNull(result.getFormat());
        assertNull(result.getDescription());
        assertFalse(result.isActive()); // default boolean value
        assertFalse(result.isGrouped()); // default boolean value
    }

    @ParameterizedTest
    @MethodSource("provideSpecialCharacterIds")
    @DisplayName("Should handle format IDs with special characters")
    void getFormat_WithSpecialCharacterIds_ShouldProcessCorrectly(String specialId, String description) {
        // Arrange
        String expectedEndpoint = TEST_BASE_URI + specialId;

        Format testFormat = Format.builder()
            .id(1)
            .code("SPECIAL_CHAR_TEST")
            .format("JSON")
            .description(description)
            .active(true)
            .build();

        when(serviceClient.get(eq(expectedEndpoint), isNull(), eq(Format.class)))
            .thenReturn(Optional.of(testFormat));

        // Act
        Format result = formatService.getFormat(specialId);

        // Assert
        assertNotNull(result);
        assertEquals(testFormat.getCode(), result.getCode());
        assertEquals(description, result.getDescription());

        // Verify correct endpoint was called
        verify(serviceClient).get(eq(expectedEndpoint), isNull(), eq(Format.class));
    }

    private static Stream<Arguments> provideSpecialCharacterIds() {
        return Stream.of(
            Arguments.of("format-with-dashes", "Format ID with dashes"),
            Arguments.of("format_with_underscores", "Format ID with underscores"),
            Arguments.of("format.with.dots", "Format ID with dots"),
            Arguments.of("format@with#special$chars", "Format ID with special characters"),
            Arguments.of("format with spaces", "Format ID with spaces"),
            Arguments.of("UPPERCASE_FORMAT", "Format ID in uppercase"),
            Arguments.of("MiXeD_CaSe_FoRmAt", "Format ID with mixed case"),
            Arguments.of("123456", "Numeric format ID"),
            Arguments.of("format123test", "Alphanumeric format ID")
        );
    }

    @Test
    @DisplayName("Should maintain consistent behavior across multiple calls")
    void getFormat_WithMultipleCalls_ShouldMaintainConsistentBehavior() {
        // Arrange
        String formatId = "consistency-test";
        String expectedEndpoint = TEST_BASE_URI + formatId;

        Format expectedFormat = Format.builder()
            .id(777)
            .code("CONSISTENCY_TEST")
            .format("XML")
            .active(true)
            .build();

        when(serviceClient.get(eq(expectedEndpoint), isNull(), eq(Format.class)))
            .thenReturn(Optional.of(expectedFormat));

        // Act - call multiple times
        Format result1 = formatService.getFormat(formatId);
        Format result2 = formatService.getFormat(formatId);
        Format result3 = formatService.getFormat(formatId);

        // Assert - all results should be consistent
        assertNotNull(result1);
        assertNotNull(result2);
        assertNotNull(result3);

        assertEquals(result1.getId(), result2.getId());
        assertEquals(result2.getId(), result3.getId());
        assertEquals(result1.getCode(), result2.getCode());
        assertEquals(result2.getCode(), result3.getCode());

        // Due to caching, service might be called only once
        verify(serviceClient, atLeast(1)).get(eq(expectedEndpoint), isNull(), eq(Format.class));
    }

    @Test
    @DisplayName("Should handle format with boolean field variations")
    void getFormat_WithBooleanFieldVariations_ShouldHandleCorrectly() {
        // Test different boolean combinations
        String[] formatIds = {"active-grouped", "active-not-grouped", "inactive-grouped", "inactive-not-grouped"};
        boolean[] activeValues = {true, true, false, false};
        boolean[] groupedValues = {true, false, true, false};

        for (int i = 0; i < formatIds.length; i++) {
            // Arrange
            String formatId = formatIds[i];
            String expectedEndpoint = TEST_BASE_URI + formatId;

            Format testFormat = Format.builder()
                .id(i + 1)
                .code("BOOLEAN_TEST_" + i)
                .format("JSON")
                .active(activeValues[i])
                .grouped(groupedValues[i])
                .build();

            when(serviceClient.get(eq(expectedEndpoint), isNull(), eq(Format.class)))
                .thenReturn(Optional.of(testFormat));

            // Act
            Format result = formatService.getFormat(formatId);

            // Assert
            assertNotNull(result);
            assertEquals(activeValues[i], result.isActive());
            assertEquals(groupedValues[i], result.isGrouped());
        }
    }

    // ========================= CACHE INTEGRATION TESTS =========================

    @Test
    @DisplayName("Cache should store and retrieve format results for repeated requests")
    void cache_WithRepeatedRequests_ShouldCacheResults() throws Exception {
        // Given
        String formatId = "EDI";
        Format mockFormat = createTestFormat(1, formatId, "Electronic Data Interchange");

        when(serviceClient.get(eq(TEST_BASE_URI + formatId), isNull(), eq(Format.class)))
                .thenReturn(Optional.of(mockFormat));

        // When - Make multiple calls using cached service
        Format result1 = cachedFormatService.getFormat(formatId);
        Format result2 = cachedFormatService.getFormat(formatId);
        Format result3 = cachedFormatService.getFormat(formatId);

        // Then - Verify cache is working (service client called only once)
        assertNotNull(result1);
        assertNotNull(result2);
        assertNotNull(result3);
        assertEquals(result1, result2);
        assertEquals(result1, result3);

        // Verify service client was called only once due to caching
        verify(serviceClient, times(1)).get(eq(TEST_BASE_URI + formatId), isNull(), eq(Format.class));
    }

    @Test
    @DisplayName("Cache should handle different format IDs separately")
    void cache_WithDifferentFormatIds_ShouldCacheSeparately() throws Exception {
        // Given
        String formatId1 = "XML";
        String formatId2 = "JSON";
        Format mockFormat1 = createTestFormat(1, formatId1, "Extensible Markup Language");
        Format mockFormat2 = createTestFormat(2, formatId2, "JavaScript Object Notation");

        when(serviceClient.get(eq(TEST_BASE_URI + formatId1), isNull(), eq(Format.class)))
                .thenReturn(Optional.of(mockFormat1));
        when(serviceClient.get(eq(TEST_BASE_URI + formatId2), isNull(), eq(Format.class)))
                .thenReturn(Optional.of(mockFormat2));

        // When - Call with different format IDs using cached service
        Format result1 = cachedFormatService.getFormat(formatId1);
        Format result2 = cachedFormatService.getFormat(formatId2);

        // Then - Different parameters should result in separate service calls
        assertNotNull(result1);
        assertNotNull(result2);
        assertNotEquals(result1, result2);
        assertEquals(formatId1, result1.getCode());
        assertEquals(formatId2, result2.getCode());

        // Each different parameter should cause a separate service call
        verify(serviceClient, times(1)).get(eq(TEST_BASE_URI + formatId1), isNull(), eq(Format.class));
        verify(serviceClient, times(1)).get(eq(TEST_BASE_URI + formatId2), isNull(), eq(Format.class));
    }

    @Test
    @DisplayName("Cache should not cache failed service calls")
    void cache_WhenServiceCallFails_ShouldNotCacheFailures() throws Exception {
        // Given
        String formatId = "INVALID_FORMAT";
        RuntimeException testException = new RuntimeException("Format service unavailable");

        // First call - simulate service failure
        when(serviceClient.get(eq(TEST_BASE_URI + formatId), isNull(), eq(Format.class)))
                .thenThrow(testException);

        // When & Then - First call should fail
        assertThrows(RuntimeException.class, () -> cachedFormatService.getFormat(formatId));

        // Second call - should also try service again (not cached)
        assertThrows(RuntimeException.class, () -> cachedFormatService.getFormat(formatId));

        // Verify service was called twice (failures are not cached)
        verify(serviceClient, times(2)).get(eq(TEST_BASE_URI + formatId), isNull(), eq(Format.class));
    }

    @Test
    @DisplayName("Cache should handle empty results correctly")
    void cache_WhenServiceReturnsEmpty_ShouldCacheEmptyResults() throws Exception {
        // Given
        String formatId = "NON_EXISTENT_FORMAT";

        when(serviceClient.get(eq(TEST_BASE_URI + formatId), isNull(), eq(Format.class)))
                .thenReturn(Optional.empty());

        // When - Multiple calls using cached service
        Format result1 = cachedFormatService.getFormat(formatId);
        Format result2 = cachedFormatService.getFormat(formatId);

        // Then - Empty results should also be cached (both should be null)
        assertNull(result1);
        assertNull(result2);

        // Verify service was called only once (empty result was cached)
        verify(serviceClient, times(1)).get(eq(TEST_BASE_URI + formatId), isNull(), eq(Format.class));
    }

    @Test
    @DisplayName("Cache should not affect original service behavior")
    void cache_ShouldNotAffectOriginalServiceBehavior() throws Exception {
        // Given
        String formatId = "CSV";
        Format mockFormat = createTestFormat(3, formatId, "Comma Separated Values");

        when(serviceClient.get(eq(TEST_BASE_URI + formatId), isNull(), eq(Format.class)))
                .thenReturn(Optional.of(mockFormat));

        // When - Call both cached and non-cached services
        Format resultDirect = formatService.getFormat(formatId);
        Format resultCached = cachedFormatService.getFormat(formatId);

        // Then - Both should yield the same result
        assertNotNull(resultDirect);
        assertNotNull(resultCached);
        assertEquals(resultDirect, resultCached);

        // Verify service was called twice (once for each service instance)
        verify(serviceClient, times(2)).get(eq(TEST_BASE_URI + formatId), isNull(), eq(Format.class));
    }

    // Helper method to create test data
    private Format createTestFormat(int id, String code, String description) {
        return Format.builder()
                .id(id)
                .code(code)
                .description(description)
                .active(true)
                .build();
    }
}
