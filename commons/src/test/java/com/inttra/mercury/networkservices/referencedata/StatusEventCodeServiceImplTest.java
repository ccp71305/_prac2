package com.inttra.mercury.networkservices.referencedata;

import com.codahale.metrics.MetricRegistry;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.inttra.mercury.cache.local.LocalCacheModule;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.networkservices.NetworkServiceTestModule;
import com.inttra.mercury.networkservices.referencedata.model.StatusEventCode;
import io.dropwizard.core.setup.Environment;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.MultivaluedHashMap;
import org.junit.jupiter.api.BeforeEach;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

/**
 * Comprehensive test suite for StatusEventCodeServiceImpl.
 * Tests all service methods, error handling, caching behavior, and edge cases.
 */
@ExtendWith(MockitoExtension.class)
class StatusEventCodeServiceImplTest {

    @Mock
    private ServiceClient serviceClient;

    private StatusEventCodeServiceImpl statusEventCodeService;

    // For cache testing with Guice injector
    private StatusEventCodeService cachedStatusEventCodeService;

    private static final String TEST_URI = "http://test-service/status-event-codes/";

    @BeforeEach
    void setUp() {

        Environment environment = mock(Environment.class);
        // Configure the environment mock to return the metric registry (lenient for tests that don't use caching)
        lenient().when(environment.metrics()).thenReturn(mock(MetricRegistry.class));

        // Create real ServiceDefinition instance instead of mocking
        ServiceDefinition statusEventCodeDefinition = ServiceDefinition.builder()
                .uri(TEST_URI)
                .build();

        // Service instance without caching (for unit tests)
        statusEventCodeService = new StatusEventCodeServiceImpl(statusEventCodeDefinition, serviceClient);

        // Service instance with caching enabled (for cache integration tests)
        Injector injector = Guice.createInjector(
                new LocalCacheModule(environment),
                NetworkServiceTestModule.forCustomService(serviceClient, "reference-data-statuseventcode-service", TEST_URI)
        );

        cachedStatusEventCodeService = injector.getInstance(StatusEventCodeService.class);
    }

    @Test
    void testGetAllStatusEventCodes_ServiceReturnsData_ReturnsEventCodeSet() {
        // Given
        List<StatusEventCode> mockEventCodes = Arrays.asList(
                createTestStatusEventCode("LOAD", "Container loaded", "OPERATIONAL"),
                createTestStatusEventCode("DISC", "Container discharged", "OPERATIONAL"),
                createTestStatusEventCode("GATE", "Gate in/out", "TERMINAL")
        );

        when(serviceClient.get(eq(TEST_URI), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(mockEventCodes));

        // When
        Set<String> result = statusEventCodeService.getAllStatusEventCodes();

        // Then
        assertNotNull(result);
        assertEquals(3, result.size());
        assertTrue(result.contains("LOAD"));
        assertTrue(result.contains("DISC"));
        assertTrue(result.contains("GATE"));

        // Verify service client interaction
        verify(serviceClient).get(eq(TEST_URI), isNull(), any(GenericType.class));
    }

    @Test
    void testGetAllStatusEventCodes_ServiceReturnsEmptyList_ReturnsEmptySet() {
        // Given
        when(serviceClient.get(eq(TEST_URI), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.emptyList()));

        // When
        Set<String> result = statusEventCodeService.getAllStatusEventCodes();

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(serviceClient).get(eq(TEST_URI), isNull(), any(GenericType.class));
    }

    @Test
    void testGetAllStatusEventCodes_ServiceReturnsEmpty_ReturnsEmptySet() {
        // Given
        when(serviceClient.get(eq(TEST_URI), isNull(), any(GenericType.class)))
                .thenReturn(Optional.empty());

        // When
        Set<String> result = statusEventCodeService.getAllStatusEventCodes();

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(serviceClient).get(eq(TEST_URI), isNull(), any(GenericType.class));
    }

    @Test
    void testGetAllStatusEventCodes_ServiceThrowsException_PropagatesException() {
        // Given
        RuntimeException expectedException = new RuntimeException("Service unavailable");
        when(serviceClient.get(eq(TEST_URI), isNull(), any(GenericType.class)))
                .thenThrow(expectedException);

        // When & Then
        RuntimeException actualException = assertThrows(RuntimeException.class, () -> {
            statusEventCodeService.getAllStatusEventCodes();
        });

        assertEquals(expectedException, actualException);
        assertEquals("Service unavailable", actualException.getMessage());
        verify(serviceClient).get(eq(TEST_URI), isNull(), any(GenericType.class));
    }

    @Test
    void testGetAllStatusEventCodes_DuplicateEventCodes_ReturnsUniqueSet() {
        // Given
        List<StatusEventCode> mockEventCodesWithDuplicates = Arrays.asList(
                createTestStatusEventCode("LOAD", "Container loaded", "OPERATIONAL"),
                createTestStatusEventCode("LOAD", "Container loaded again", "OPERATIONAL"), // duplicate eventCode
                createTestStatusEventCode("DISC", "Container discharged", "OPERATIONAL")
        );

        when(serviceClient.get(eq(TEST_URI), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(mockEventCodesWithDuplicates));

        // When
        Set<String> result = statusEventCodeService.getAllStatusEventCodes();

        // Then
        assertNotNull(result);
        assertEquals(2, result.size()); // Should contain only unique event codes
        assertTrue(result.contains("LOAD"));
        assertTrue(result.contains("DISC"));
        verify(serviceClient).get(eq(TEST_URI), isNull(), any(GenericType.class));
    }

    @Test
    void testGetStatusEventCode_ValidEventCode_ReturnsStatusEventCode() {
        // Given
        String eventCode = "LOAD";
        StatusEventCode expectedEventCode = createTestStatusEventCode(eventCode, "Container loaded", "OPERATIONAL");
        List<StatusEventCode> responseList = List.of(expectedEventCode);

        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(responseList));

        // When
        Optional<StatusEventCode> result = statusEventCodeService.getStatusEventCode(eventCode);

        // Then
        assertTrue(result.isPresent());
        assertEquals(expectedEventCode, result.get());
        assertEquals(eventCode, result.get().getEventCode());
        assertEquals("Container loaded", result.get().getDescription());
        assertEquals("OPERATIONAL", result.get().getClassifier());

        // Verify service client interaction
        ArgumentCaptor<MultivaluedHashMap<String, String>> paramsCaptor = ArgumentCaptor.forClass(MultivaluedHashMap.class);
        verify(serviceClient).get(eq(TEST_URI), paramsCaptor.capture(), any(GenericType.class));

        MultivaluedHashMap<String, String> capturedParams = paramsCaptor.getValue();
        assertEquals(eventCode, capturedParams.getFirst("eventCode"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t", "\n", "   "})
    void testGetStatusEventCode_InvalidEventCode_ReturnsEmpty(String invalidEventCode) {
        // When
        Optional<StatusEventCode> result = statusEventCodeService.getStatusEventCode(invalidEventCode);

        // Then
        assertFalse(result.isPresent());
        verifyNoInteractions(serviceClient);
    }

    @Test
    void testGetStatusEventCode_ServiceReturnsEmptyList_ReturnsEmpty() {
        // Given
        String eventCode = "UNKNOWN";
        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.emptyList()));

        // When
        Optional<StatusEventCode> result = statusEventCodeService.getStatusEventCode(eventCode);

        // Then
        assertFalse(result.isPresent());
        verify(serviceClient).get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    void testGetStatusEventCode_ServiceReturnsListWithNullElement_ReturnsEmpty() {
        // Given
        String eventCode = "NULL_EVENT";
        List<StatusEventCode> responseList = Arrays.asList((StatusEventCode) null);

        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(responseList));

        // When
        Optional<StatusEventCode> result = statusEventCodeService.getStatusEventCode(eventCode);

        // Then
        assertFalse(result.isPresent());
        verify(serviceClient).get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    void testGetStatusEventCode_ServiceReturnsEmpty_ReturnsEmpty() {
        // Given
        String eventCode = "NO_RESPONSE";
        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.empty());

        // When
        Optional<StatusEventCode> result = statusEventCodeService.getStatusEventCode(eventCode);

        // Then
        assertFalse(result.isPresent());
        verify(serviceClient).get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @ParameterizedTest
    @MethodSource("provideStatusEventCodeTestData")
    void testGetStatusEventCode_VariousEventCodesAndResponses(String eventCode, StatusEventCode expectedCode, boolean shouldReturnValue) {
        // Given
        List<StatusEventCode> responseList = expectedCode != null ? List.of(expectedCode) : Collections.emptyList();
        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(responseList));

        // When
        Optional<StatusEventCode> result = statusEventCodeService.getStatusEventCode(eventCode);

        // Then
        assertEquals(shouldReturnValue, result.isPresent());
        if (shouldReturnValue) {
            assertEquals(expectedCode, result.get());
            assertEquals(eventCode, result.get().getEventCode());
        }

        if (eventCode != null && !eventCode.trim().isEmpty()) {
            verify(serviceClient).get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class));
        }
    }

    private static Stream<Arguments> provideStatusEventCodeTestData() {
        return Stream.of(
                Arguments.of("LOAD", createTestStatusEventCode("LOAD", "Container loaded", "OPERATIONAL"), true),
                Arguments.of("DISC", createTestStatusEventCode("DISC", "Container discharged", "OPERATIONAL"), true),
                Arguments.of("GATE", createTestStatusEventCode("GATE", "Gate in/out", "TERMINAL"), true),
                Arguments.of("ARRI", createTestStatusEventCode("ARRI", "Arrival", "MILESTONE"), true),
                Arguments.of("DEPA", createTestStatusEventCode("DEPA", "Departure", "MILESTONE"), true),
                Arguments.of("UNKNOWN", null, false)
        );
    }

    @Test
    void testGetStatusEventCode_ServiceClientThrowsException_PropagatesException() {
        // Given
        String eventCode = "ERROR_EVENT";
        RuntimeException expectedException = new RuntimeException("Service unavailable");

        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenThrow(expectedException);

        // When & Then
        RuntimeException actualException = assertThrows(RuntimeException.class, () -> {
            statusEventCodeService.getStatusEventCode(eventCode);
        });

        assertEquals(expectedException, actualException);
        assertEquals("Service unavailable", actualException.getMessage());
        verify(serviceClient).get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    void testGetStatusEventCode_VerifyCorrectParametersPassed() {
        // Given
        String eventCode = "TEST_EVENT";
        StatusEventCode expectedEventCode = createTestStatusEventCode(eventCode, "Test Event", "TEST");

        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(List.of(expectedEventCode)));

        // When
        statusEventCodeService.getStatusEventCode(eventCode);

        // Then
        ArgumentCaptor<String> uriCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<MultivaluedHashMap<String, String>> paramsCaptor = ArgumentCaptor.forClass(MultivaluedHashMap.class);
        ArgumentCaptor<GenericType<List<StatusEventCode>>> typeCaptor = ArgumentCaptor.forClass(GenericType.class);

        verify(serviceClient).get(uriCaptor.capture(), paramsCaptor.capture(), typeCaptor.capture());

        assertEquals(TEST_URI, uriCaptor.getValue());

        MultivaluedHashMap<String, String> capturedParams = paramsCaptor.getValue();
        assertNotNull(capturedParams);
        assertEquals(1, capturedParams.size());
        assertEquals(eventCode, capturedParams.getFirst("eventCode"));

        assertNotNull(typeCaptor.getValue());
    }

    @Test
    void testGetStatusEventCode_ServiceReturnsMultipleElements_ReturnsFirstElement() {
        // Given
        String eventCode = "MULTI";
        StatusEventCode firstEvent = createTestStatusEventCode(eventCode, "First Event", "FIRST");
        StatusEventCode secondEvent = createTestStatusEventCode(eventCode + "_2", "Second Event", "SECOND");
        List<StatusEventCode> responseList = List.of(firstEvent, secondEvent);

        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(responseList));

        // When
        Optional<StatusEventCode> result = statusEventCodeService.getStatusEventCode(eventCode);

        // Then
        assertTrue(result.isPresent());
        assertEquals(firstEvent, result.get());
        assertEquals("First Event", result.get().getDescription());
        verify(serviceClient).get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    void testGetStatusEventCode_WithSpecialCharactersInEventCode() {
        // Given
        String eventCode = "LOAD-TEST_123";
        StatusEventCode expectedEventCode = createTestStatusEventCode(eventCode, "Special Event", "SPECIAL");

        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(List.of(expectedEventCode)));

        // When
        Optional<StatusEventCode> result = statusEventCodeService.getStatusEventCode(eventCode);

        // Then
        assertTrue(result.isPresent());
        assertEquals(eventCode, result.get().getEventCode());

        ArgumentCaptor<MultivaluedHashMap<String, String>> paramsCaptor = ArgumentCaptor.forClass(MultivaluedHashMap.class);
        verify(serviceClient).get(eq(TEST_URI), paramsCaptor.capture(), any(GenericType.class));
        assertEquals(eventCode, paramsCaptor.getValue().getFirst("eventCode"));
    }

    @Test
    void testBothMethods_MultipleCallsCaching_CorrectInteractions() {
        // Given
        List<StatusEventCode> allEventCodes = Arrays.asList(
                createTestStatusEventCode("LOAD", "Container loaded", "OPERATIONAL"),
                createTestStatusEventCode("DISC", "Container discharged", "OPERATIONAL")
        );
        StatusEventCode specificEventCode = createTestStatusEventCode("LOAD", "Container loaded", "OPERATIONAL");

        when(serviceClient.get(eq(TEST_URI), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(allEventCodes));
        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(List.of(specificEventCode)));

        // When
        Set<String> allCodes = statusEventCodeService.getAllStatusEventCodes();
        Optional<StatusEventCode> singleCode = statusEventCodeService.getStatusEventCode("LOAD");

        // Then
        assertEquals(2, allCodes.size());
        assertTrue(allCodes.contains("LOAD"));
        assertTrue(allCodes.contains("DISC"));

        assertTrue(singleCode.isPresent());
        assertEquals("LOAD", singleCode.get().getEventCode());

        verify(serviceClient).get(eq(TEST_URI), isNull(), any(GenericType.class));
        verify(serviceClient).get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    void testConstructor_ValidDependencies_InitializesCorrectly() {
        // Given
        ServiceDefinition testDefinition = mock(ServiceDefinition.class);
        ServiceClient testClient = mock(ServiceClient.class);

        // When
        StatusEventCodeServiceImpl service = new StatusEventCodeServiceImpl(testDefinition, testClient);

        // Then
        assertNotNull(service);
    }

    // ========================= CACHE INTEGRATION TESTS =========================

    @Test
    void testCaching_GetAllStatusEventCodes_MultipleCallsUseCachedResult() {
        // Given
        List<StatusEventCode> mockEventCodes = Arrays.asList(
                createTestStatusEventCode("LOAD", "Container loaded", "OPERATIONAL"),
                createTestStatusEventCode("DISC", "Container discharged", "OPERATIONAL"),
                createTestStatusEventCode("GATE", "Gate in/out", "TERMINAL")
        );

        when(serviceClient.get(eq(TEST_URI), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(mockEventCodes));

        // When - Make multiple calls using cached service
        Set<String> result1 = cachedStatusEventCodeService.getAllStatusEventCodes();
        Set<String> result2 = cachedStatusEventCodeService.getAllStatusEventCodes();
        Set<String> result3 = cachedStatusEventCodeService.getAllStatusEventCodes();

        // Then - Verify cache is working (service client called only once)
        assertNotNull(result1);
        assertNotNull(result2);
        assertNotNull(result3);
        assertEquals(3, result1.size());
        assertEquals(result1, result2);
        assertEquals(result1, result3);

        // Verify service client was called only once due to caching
        verify(serviceClient, times(1)).get(eq(TEST_URI), isNull(), any(GenericType.class));
    }

    @Test
    void testCaching_GetStatusEventCode_MultipleCallsWithSameEventCode_UseCachedResult() {
        // Given
        String eventCode = "LOAD";
        StatusEventCode expectedEventCode = createTestStatusEventCode(eventCode, "Container loaded", "OPERATIONAL");
        List<StatusEventCode> responseList = List.of(expectedEventCode);

        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(responseList));

        // When - Make multiple calls with same event code using cached service
        Optional<StatusEventCode> result1 = cachedStatusEventCodeService.getStatusEventCode(eventCode);
        Optional<StatusEventCode> result2 = cachedStatusEventCodeService.getStatusEventCode(eventCode);
        Optional<StatusEventCode> result3 = cachedStatusEventCodeService.getStatusEventCode(eventCode);

        // Then - Verify cache is working (service client called only once)
        assertTrue(result1.isPresent());
        assertTrue(result2.isPresent());
        assertTrue(result3.isPresent());
        assertEquals(result1.get(), result2.get());
        assertEquals(result1.get(), result3.get());

        // Verify service client was called only once due to caching
        verify(serviceClient, times(1)).get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    void testCaching_DifferentMethodsCacheIndependently() {
        // Given
        List<StatusEventCode> allEventCodes = Arrays.asList(
                createTestStatusEventCode("LOAD", "Container loaded", "OPERATIONAL"),
                createTestStatusEventCode("DISC", "Container discharged", "OPERATIONAL")
        );

        StatusEventCode specificEventCode = createTestStatusEventCode("LOAD", "Container loaded", "OPERATIONAL");

        when(serviceClient.get(eq(TEST_URI), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(allEventCodes));
        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(List.of(specificEventCode)));

        // When - Call different methods multiple times using cached service
        Set<String> allCodes1 = cachedStatusEventCodeService.getAllStatusEventCodes();
        Set<String> allCodes2 = cachedStatusEventCodeService.getAllStatusEventCodes();

        Optional<StatusEventCode> specific1 = cachedStatusEventCodeService.getStatusEventCode("LOAD");
        Optional<StatusEventCode> specific2 = cachedStatusEventCodeService.getStatusEventCode("LOAD");

        // Then - Verify both methods use their own cache
        assertEquals(allCodes1, allCodes2);
        assertEquals(specific1, specific2);

        // Each method should be called only once due to caching
        verify(serviceClient, times(1)).get(eq(TEST_URI), isNull(), any(GenericType.class));
        verify(serviceClient, times(1)).get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    void testCaching_DifferentEventCodesNotCached() {
        // Given
        StatusEventCode eventCode1 = createTestStatusEventCode("LOAD", "Container loaded", "OPERATIONAL");
        StatusEventCode eventCode2 = createTestStatusEventCode("DISC", "Container discharged", "OPERATIONAL");

        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(List.of(eventCode1)))
                .thenReturn(Optional.of(List.of(eventCode2)));

        // When - Call with different event codes using cached service
        Optional<StatusEventCode> result1 = cachedStatusEventCodeService.getStatusEventCode("LOAD");
        Optional<StatusEventCode> result2 = cachedStatusEventCodeService.getStatusEventCode("DISC");

        // Then - Different parameters should result in separate service calls
        assertTrue(result1.isPresent());
        assertTrue(result2.isPresent());
        assertNotEquals(result1.get().getEventCode(), result2.get().getEventCode());

        // Each different parameter should cause a separate service call
        verify(serviceClient, times(2)).get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    void testCaching_SameParameterAfterDelay_UsesCache() throws InterruptedException {
        // Given
        String eventCode = "ARRI";
        StatusEventCode mockEventCode = createTestStatusEventCode(eventCode, "Arrival", "MILESTONE");

        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(List.of(mockEventCode)));

        // When - Multiple calls with delay (within cache expiry time)
        Optional<StatusEventCode> result1 = cachedStatusEventCodeService.getStatusEventCode(eventCode);

        // Small delay (well within 60-minute cache expiry)
        Thread.sleep(100);

        Optional<StatusEventCode> result2 = cachedStatusEventCodeService.getStatusEventCode(eventCode);

        // Then - Cache should be used for same parameter
        assertEquals(result1, result2);
        verify(serviceClient, times(1)).get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    void testCaching_EmptyResultsCached() {
        // Given
        String eventCode = "UNKNOWN";
        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.emptyList()));

        // When - Multiple calls for unknown event code using cached service
        Optional<StatusEventCode> result1 = cachedStatusEventCodeService.getStatusEventCode(eventCode);
        Optional<StatusEventCode> result2 = cachedStatusEventCodeService.getStatusEventCode(eventCode);

        // Then - Empty results should also be cached
        assertFalse(result1.isPresent());
        assertFalse(result2.isPresent());
        verify(serviceClient, times(1)).get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    void testCaching_GetAllStatusEventCodes_EmptyResultsCached() {
        // Given
        when(serviceClient.get(eq(TEST_URI), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.emptyList()));

        // When - Multiple calls for getAllStatusEventCodes using cached service
        Set<String> result1 = cachedStatusEventCodeService.getAllStatusEventCodes();
        Set<String> result2 = cachedStatusEventCodeService.getAllStatusEventCodes();

        // Then - Empty results should also be cached
        assertTrue(result1.isEmpty());
        assertTrue(result2.isEmpty());
        assertEquals(result1, result2);
        verify(serviceClient, times(1)).get(eq(TEST_URI), isNull(), any(GenericType.class));
    }

    private static StatusEventCode createTestStatusEventCode(String eventCode, String description, String classifier) {
        return StatusEventCode.builder()
                .eventCode(eventCode)
                .description(description)
                .classifier(classifier)
                .active(true)
                .createdDateUtc(new Date())
                .createdBy("test")
                .lastModifiedDateUtc(new Date())
                .lastModifiedBy("test")
                .build();
    }
}
