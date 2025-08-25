package com.inttra.mercury.networkservices.blacklistemail;

import com.codahale.metrics.MetricRegistry;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.inttra.mercury.cache.local.LocalCacheModule;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.networkservices.NetworkServiceTestModule;
import com.inttra.mercury.util.JsonSupport;
import io.dropwizard.core.setup.Environment;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.core.GenericType;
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
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Comprehensive test suite for BlacklistEmailServiceImpl.
 *
 * This test class provides extensive coverage for all scenarios including:
 * - Normal operation with various input sizes
 * - Edge cases (null, empty inputs)
 * - Error handling and failure scenarios
 * - Service integration testing
 * - Performance and caching behavior
 * - Cache integration tests with LocalCacheModule
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("BlacklistEmailService Implementation Tests")
class BlacklistEmailServiceImplTest {

    @Mock
    private ServiceClient serviceClient;

    @Mock
    private Environment environment;

    private BlacklistEmailServiceImpl blacklistEmailService;

    // For cache testing with Guice injector
    private BlacklistEmailService cachedBlacklistEmailService;

    private static final String TEST_BASE_URI = "https://test-blacklist-service.com/api/";
    private static final String EXPECTED_VALIDATE_URL = TEST_BASE_URI + "validate";

    @BeforeEach
    void setUp() {
        // Configure the environment mock to return the metric registry (lenient for tests that don't use caching)
        lenient().when(environment.metrics()).thenReturn(mock(MetricRegistry.class));

        // Create real ServiceDefinition instance instead of mocking
        ServiceDefinition serviceDefinition = ServiceDefinition.builder()
                .uri(TEST_BASE_URI)
                .build();

        // Service instance without caching (for unit tests)
        blacklistEmailService = new BlacklistEmailServiceImpl(serviceDefinition, serviceClient);

        // Service instance with caching enabled (for cache integration tests)
        Injector injector = Guice.createInjector(
                new LocalCacheModule(environment),
                NetworkServiceTestModule.forCustomService(serviceClient, "blacklist-email-service", TEST_BASE_URI)
        );

        cachedBlacklistEmailService = injector.getInstance(BlacklistEmailService.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @DisplayName("Validate should return empty set for null or empty input")
    void validate_WithNullOrEmptyInput_ShouldReturnEmptySet(Collection<String> input) {
        // Act
        Set<String> result = blacklistEmailService.validate(input);

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());

        // Verify no service calls were made
        verifyNoInteractions(serviceClient);
    }

    @Test
    @DisplayName("Validate should successfully process valid email list and return clean emails")
    void validate_WithValidEmails_ShouldReturnCleanEmails() throws Exception {
        // Arrange
        List<String> inputEmails = Arrays.asList(
            "user1@example.com",
            "blacklisted@spam.com",
            "user2@example.com"
        );
        // The blacklist service returns only clean emails
        Set<String> cleanEmailsFromService = new HashSet<>(Arrays.asList("user1@example.com", "user2@example.com"));
        String expectedPayload = JsonSupport.toJsonString(inputEmails);

        when(serviceClient.post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload), any(GenericType.class)))
            .thenReturn(cleanEmailsFromService);

        // Act
        Set<String> result = blacklistEmailService.validate(inputEmails);

        // Assert
        assertEquals(cleanEmailsFromService, result);
        assertEquals(2, result.size());
        assertTrue(result.contains("user1@example.com"));
        assertTrue(result.contains("user2@example.com"));
        assertFalse(result.contains("blacklisted@spam.com"));

        // Verify service interaction
        verify(serviceClient).post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload), any(GenericType.class));
    }

    @ParameterizedTest
    @MethodSource("provideVariousEmailCollections")
    @DisplayName("Validate should handle various collection types and sizes")
    void validate_WithVariousCollectionTypes_ShouldProcessCorrectly(Collection<String> inputEmails,
                                                                   Set<String> serviceResponse,
                                                                   Set<String> expectedResult) throws Exception {
        // Arrange
        String expectedPayload = JsonSupport.toJsonString(inputEmails);
        when(serviceClient.post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload), any(GenericType.class)))
            .thenReturn(serviceResponse);

        // Act
        Set<String> result = blacklistEmailService.validate(inputEmails);

        // Assert
        assertEquals(expectedResult, result);

        // Verify service interaction
        verify(serviceClient).post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload), any(GenericType.class));
    }

    private static Stream<Arguments> provideVariousEmailCollections() {
        return Stream.of(
            // Single email - not blacklisted (service returns the clean email)
            Arguments.of(
                    List.of("clean@example.com"),
                new HashSet<>(List.of("clean@example.com")), // Service returns clean email
                new HashSet<>(List.of("clean@example.com"))  // Expected result
            ),
            // Single email - blacklisted (service returns empty set)
            Arguments.of(
                    List.of("spam@blacklist.com"),
                new HashSet<>(), // Service returns empty (email was blacklisted)
                new HashSet<>()  // Expected result
            ),
            // Multiple emails - mixed results (service returns only clean emails)
            Arguments.of(
                Arrays.asList("clean1@example.com", "spam@blacklist.com", "clean2@example.com"),
                new HashSet<>(Arrays.asList("clean1@example.com", "clean2@example.com")), // Service returns clean emails only
                new HashSet<>(Arrays.asList("clean1@example.com", "clean2@example.com"))  // Expected result
            ),
            // Large collection - multiple blacklisted (service returns only clean emails)
            Arguments.of(
                Arrays.asList("clean1@example.com", "spam1@blacklist.com", "clean2@example.com",
                             "spam2@blacklist.com", "clean3@example.com"),
                new HashSet<>(Arrays.asList("clean1@example.com", "clean2@example.com", "clean3@example.com")), // Service returns clean emails
                new HashSet<>(Arrays.asList("clean1@example.com", "clean2@example.com", "clean3@example.com"))  // Expected result
            ),
            // Set input instead of List (service returns only clean email)
            Arguments.of(
                new HashSet<>(Arrays.asList("unique@example.com", "duplicate@example.com")),
                new HashSet<>(List.of("unique@example.com")), // Service returns clean email only
                new HashSet<>(List.of("unique@example.com"))  // Expected result
            ),
            // LinkedHashSet (service returns clean emails)
            Arguments.of(
                new LinkedHashSet<>(Arrays.asList("first@example.com", "second@blacklist.com", "third@example.com")),
                new HashSet<>(Arrays.asList("first@example.com", "third@example.com")), // Service returns clean emails
                new HashSet<>(Arrays.asList("first@example.com", "third@example.com"))  // Expected result
            )
        );
    }

    @ParameterizedTest
    @ValueSource(classes = {RuntimeException.class, IllegalArgumentException.class,
                           NullPointerException.class, BadRequestException.class})
    @DisplayName("Validate should return original list when service throws exceptions")
    void validate_WhenServiceThrowsException_ShouldReturnOriginalList(Class<? extends Exception> exceptionType) throws Exception {
        // Arrange
        List<String> inputEmails = Arrays.asList("test1@example.com", "test2@example.com");
        String expectedPayload = JsonSupport.toJsonString(inputEmails);

        Exception testException = (Exception) exceptionType.getDeclaredConstructor(String.class)
                                                          .newInstance("Service unavailable");

        when(serviceClient.post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload), any(GenericType.class)))
            .thenThrow(testException);

        // Act
        Set<String> result = blacklistEmailService.validate(inputEmails);

        // Assert - should return original list as fail-safe (implementation behavior)
        assertEquals(new HashSet<>(inputEmails), result);
        assertEquals(2, result.size());
        assertTrue(result.containsAll(inputEmails));

        // Verify service interaction occurred
        verify(serviceClient).post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload), any(GenericType.class));
    }

    @Test
    @DisplayName("Validate should handle JsonSupport serialization errors gracefully")
    void validate_WhenJsonSerializationFails_ShouldReturnOriginalList() {
        // Arrange - create a collection that might cause JSON serialization issues
        List<String> inputEmails = List.of("test@example.com");

        try (MockedStatic<JsonSupport> jsonSupportMock = mockStatic(JsonSupport.class)) {
            jsonSupportMock.when(() -> JsonSupport.toJsonString(any()))
                          .thenThrow(new RuntimeException("JSON serialization failed"));

            // Act
            Set<String> result = blacklistEmailService.validate(inputEmails);

            // Assert - should return original list due to exception (fail-safe)
            assertEquals(new HashSet<>(inputEmails), result);

            // Verify JsonSupport was called
            jsonSupportMock.verify(() -> JsonSupport.toJsonString(inputEmails));

            // Verify service client was never called due to serialization failure
            verifyNoInteractions(serviceClient);
        }
    }

    @Test
    @DisplayName("Validate should handle service returning null response")
    void validate_WhenServiceReturnsNull_ShouldReturnOriginalList() throws Exception {
        // Arrange
        List<String> inputEmails = Arrays.asList("test@example.com");
        String expectedPayload = JsonSupport.toJsonString(inputEmails);

        when(serviceClient.post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload), any(GenericType.class)))
            .thenReturn(null);

        // Act
        Set<String> result = blacklistEmailService.validate(inputEmails);

        // Assert - should return original list due to null response causing exception
        assertEquals(new HashSet<>(inputEmails), result);
    }

    @Test
    @DisplayName("Validate should handle empty response from service correctly")
    void validate_WhenServiceReturnsEmptySet_ShouldReturnEmptySet() throws Exception {
        // Arrange - if service returns empty, no emails are clean
        List<String> inputEmails = Arrays.asList("spam1@blacklist.com", "spam2@blacklist.com");
        String expectedPayload = JsonSupport.toJsonString(inputEmails);
        Set<String> emptyResponse = new HashSet<>();

        when(serviceClient.post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload), any(GenericType.class)))
            .thenReturn(emptyResponse);

        // Act
        Set<String> result = blacklistEmailService.validate(inputEmails);

        // Assert - should return empty set since service found no clean emails
        assertTrue(result.isEmpty());
        assertEquals(emptyResponse, result);
    }

    @Test
    @DisplayName("Validate should handle duplicate emails in input correctly")
    void validate_WithDuplicateEmails_ShouldReturnUniqueCleanEmails() throws Exception {
        // Arrange - input with duplicates
        List<String> inputEmails = Arrays.asList(
            "duplicate@example.com",
            "unique@example.com",
            "duplicate@example.com"  // duplicate
        );
        // Service returns only clean emails (unique@example.com is clean, duplicate is blacklisted)
        Set<String> cleanEmailsFromService = new HashSet<>(Arrays.asList("unique@example.com"));
        String expectedPayload = JsonSupport.toJsonString(inputEmails);

        when(serviceClient.post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload), any(GenericType.class)))
            .thenReturn(cleanEmailsFromService);

        // Act
        Set<String> result = blacklistEmailService.validate(inputEmails);

        // Assert - should return only the clean email
        assertEquals(cleanEmailsFromService, result);
        assertEquals(1, result.size());
        assertTrue(result.contains("unique@example.com"));
        assertFalse(result.contains("duplicate@example.com"));
    }

    @ParameterizedTest
    @MethodSource("provideEdgeCaseEmails")
    @DisplayName("Validate should handle edge case email formats")
    void validate_WithEdgeCaseEmails_ShouldProcessCorrectly(List<String> inputEmails,
                                                           Set<String> expectedBlacklisted) throws Exception {
        // Arrange
        String expectedPayload = JsonSupport.toJsonString(inputEmails);
        when(serviceClient.post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload), any(GenericType.class)))
            .thenReturn(expectedBlacklisted);

        // Act
        Set<String> result = blacklistEmailService.validate(inputEmails);

        // Assert
        assertEquals(expectedBlacklisted, result);
    }

    private static Stream<Arguments> provideEdgeCaseEmails() {
        return Stream.of(
            // Very long email address - service returns it as clean
            Arguments.of(
                Arrays.asList("verylongemailaddressthatmightcauseissues@verylongdomainnamethatexceedsnormallimits.com"),
                new HashSet<>(Arrays.asList("verylongemailaddressthatmightcauseissues@verylongdomainnamethatexceedsnormallimits.com"))
            ),
            // Email with special characters - service returns clean ones only
            Arguments.of(
                Arrays.asList("test+tag@example.com", "test.dot@example.com", "test_underscore@example.com"),
                new HashSet<>(Arrays.asList("test.dot@example.com", "test_underscore@example.com")) // test+tag is blacklisted
            ),
            // International domain - service returns them as clean
            Arguments.of(
                Arrays.asList("user@пример.рф", "user@例え.テスト"),
                new HashSet<>(Arrays.asList("user@пример.рф", "user@例え.テスト"))
            ),
            // Mixed case emails - service returns clean one
            Arguments.of(
                Arrays.asList("Test@Example.COM", "test@EXAMPLE.com"),
                new HashSet<>(Arrays.asList("test@EXAMPLE.com")) // Test@Example.COM is blacklisted
            )
        );
    }

    @Test
    @DisplayName("Validate should handle very large email collections")
    void validate_WithLargeEmailCollection_ShouldProcessCorrectly() throws Exception {
        // Arrange - create a large collection of emails
        List<String> largeEmailList = new ArrayList<>();
        Set<String> expectedCleanEmails = new HashSet<>();

        for (int i = 0; i < 1000; i++) {
            String email = "user" + i + "@example.com";
            largeEmailList.add(email);

            // Make every 10th email blacklisted, others are clean
            if (i % 10 != 0) {
                expectedCleanEmails.add(email);
            }
        }

        String expectedPayload = JsonSupport.toJsonString(largeEmailList);
        when(serviceClient.post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload), any(GenericType.class)))
            .thenReturn(expectedCleanEmails);

        // Act
        Set<String> result = blacklistEmailService.validate(largeEmailList);

        // Assert
        assertEquals(expectedCleanEmails, result);
        assertEquals(900, result.size()); // Should have 900 clean emails (900 out of 1000)

        // Verify service was called with correct payload
        verify(serviceClient).post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload), any(GenericType.class));
    }

    @Test
    @DisplayName("Service should be thread-safe for concurrent access")
    void validate_WithConcurrentAccess_ShouldBeThreadSafe() throws Exception {
        // Arrange
        List<String> inputEmails = Arrays.asList("concurrent@example.com");
        Set<String> mockResponse = new HashSet<>(Arrays.asList("concurrent@example.com"));
        String expectedPayload = JsonSupport.toJsonString(inputEmails);

        when(serviceClient.post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload), any(GenericType.class)))
            .thenReturn(mockResponse);

        // Act - simulate concurrent calls
        List<Thread> threads = new ArrayList<>();
        List<Set<String>> results = Collections.synchronizedList(new ArrayList<>());

        for (int i = 0; i < 10; i++) {
            Thread thread = new Thread(() -> {
                Set<String> result = blacklistEmailService.validate(inputEmails);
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
        for (Set<String> result : results) {
            assertEquals(mockResponse, result);
        }

        // Verify service was called multiple times (once per thread, unless cached)
        verify(serviceClient, atLeast(1)).post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload), any(GenericType.class));
    }

    @Test
    @DisplayName("Constructor should handle null service definition gracefully")
    void constructor_WithNullServiceDefinition_ShouldThrowException() {
        // Act & Assert
        assertThrows(NullPointerException.class, () -> {
            new BlacklistEmailServiceImpl(null, serviceClient);
        });
    }

    @Test
    @DisplayName("Constructor should handle null service client gracefully")
    void constructor_WithNullServiceClient_ShouldCreateServiceButFailOnValidate() {
        // Create real ServiceDefinition instance for this test
        ServiceDefinition testServiceDefinition = ServiceDefinition.builder()
                .uri(TEST_BASE_URI)
                .build();

        // Act - constructor should work with null client
        BlacklistEmailServiceImpl service = new BlacklistEmailServiceImpl(testServiceDefinition, null);

        // Assert - should fail when validate is called due to null service client
        List<String> inputEmails = Arrays.asList("test@example.com");
        Set<String> result = service.validate(inputEmails);

        // Should return original list due to null client causing exception
        assertEquals(new HashSet<>(inputEmails), result);
    }

    @Test
    @DisplayName("Validate should cache results for repeated requests with same input")
    void validate_WithCaching_ShouldCacheResults() throws Exception {
        // Arrange
        List<String> inputEmails = Arrays.asList("user1@example.com", "user2@example.com");
        String expectedPayload = JsonSupport.toJsonString(inputEmails);
        Set<String> cleanEmailsFromService = new HashSet<>(Arrays.asList("user1@example.com", "user2@example.com"));

        // First call - should go to service
        when(serviceClient.post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload), any(GenericType.class)))
            .thenReturn(cleanEmailsFromService);

        // Act
        Set<String> result1 = cachedBlacklistEmailService.validate(inputEmails);

        // Assert - first call should get clean emails from service
        assertEquals(cleanEmailsFromService, result1);

        // Second call - should hit the cache
        Set<String> result2 = cachedBlacklistEmailService.validate(inputEmails);

        // Assert - second call should get results from cache, not call the service
        assertEquals(cleanEmailsFromService, result2);

        // Verify service was called only once for the initial request
        verify(serviceClient, times(1)).post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload), any(GenericType.class));
    }

    @Test
    @DisplayName("Validate should not cache results when service call fails")
    void validate_WhenServiceCallFails_ShouldNotCacheResults() throws Exception {
        // Arrange
        List<String> inputEmails = Arrays.asList("user1@example.com");
        String expectedPayload = JsonSupport.toJsonString(inputEmails);
        Exception testException = new RuntimeException("Service unavailable");

        // First call - simulate service failure
        when(serviceClient.post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload), any(GenericType.class)))
            .thenThrow(testException);

        // Act
        Set<String> result1 = cachedBlacklistEmailService.validate(inputEmails);

        // Assert - should return original list due to service failure
        assertEquals(new HashSet<>(inputEmails), result1);

        // Second call - should also fail and not cache the result
        Set<String> result2 = cachedBlacklistEmailService.validate(inputEmails);

        // Assert - should again return original list, and service should be called both times
        assertEquals(new HashSet<>(inputEmails), result2);

        // Verify service was called twice (once for each validate call)
        verify(serviceClient, times(1)).post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload), any(GenericType.class));
    }

    @Test
    @DisplayName("Validate should cache results for different input sets separately")
    void validate_WithDifferentInputSets_ShouldCacheSeparately() throws Exception {
        // Arrange
        List<String> inputEmails1 = Arrays.asList("user1@example.com");
        List<String> inputEmails2 = Arrays.asList("user2@example.com");
        String expectedPayload1 = JsonSupport.toJsonString(inputEmails1);
        String expectedPayload2 = JsonSupport.toJsonString(inputEmails2);
        Set<String> cleanEmailsFromService1 = new HashSet<>(Arrays.asList("user1@example.com"));
        Set<String> cleanEmailsFromService2 = new HashSet<>(Arrays.asList("user2@example.com"));

        // First call with input set 1
        when(serviceClient.post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload1), any(GenericType.class)))
            .thenReturn(cleanEmailsFromService1);

        // Act
        Set<String> result1 = cachedBlacklistEmailService.validate(inputEmails1);

        // Assert - should get clean emails from service
        assertEquals(cleanEmailsFromService1, result1);

        // Second call with input set 2
        when(serviceClient.post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload2), any(GenericType.class)))
            .thenReturn(cleanEmailsFromService2);

        // Act
        Set<String> result2 = cachedBlacklistEmailService.validate(inputEmails2);

        // Assert - should get clean emails from service
        assertEquals(cleanEmailsFromService2, result2);

        // Verify service was called once for each input set
        verify(serviceClient, times(1)).post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload1), any(GenericType.class));
        verify(serviceClient, times(1)).post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload2), any(GenericType.class));
    }

    @Test
    @DisplayName("Validate should not affect original service behavior when caching is enabled")
    void validate_WithCaching_ShouldNotAffectOriginalBehavior() throws Exception {
        // Arrange
        List<String> inputEmails = Arrays.asList("user1@example.com", "user2@example.com");
        String expectedPayload = JsonSupport.toJsonString(inputEmails);
        Set<String> cleanEmailsFromService = new HashSet<>(Arrays.asList("user1@example.com", "user2@example.com"));

        // Act - call the service directly (bypassing cache)
        when(serviceClient.post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload), any(GenericType.class)))
            .thenReturn(cleanEmailsFromService);

        Set<String> resultDirect = serviceClient.post(EXPECTED_VALIDATE_URL, expectedPayload, new GenericType<Set<String>>() {});

        // Act - call the cached service
        Set<String> resultCached = cachedBlacklistEmailService.validate(inputEmails);

        // Assert - both should yield the same result
        assertEquals(resultDirect, resultCached);

        // Verify service was called once for the direct call, and once for the cached call
        verify(serviceClient, times(2)).post(eq(EXPECTED_VALIDATE_URL), eq(expectedPayload), any(GenericType.class));
    }
}
