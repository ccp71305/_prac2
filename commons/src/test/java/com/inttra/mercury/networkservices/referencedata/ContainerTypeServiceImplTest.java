package com.inttra.mercury.networkservices.referencedata;

import com.codahale.metrics.MetricRegistry;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.inttra.mercury.cache.local.LocalCacheModule;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.networkservices.NetworkServiceTestModule;
import com.inttra.mercury.networkservices.referencedata.model.ContainerType;
import com.inttra.mercury.networkservices.referencedata.model.Status;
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

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Comprehensive test suite for ContainerTypeServiceImpl.
 * Tests all service methods, error handling, caching behavior, and edge cases.
 */
@ExtendWith(MockitoExtension.class)
class ContainerTypeServiceImplTest {

    @Mock
    private ServiceClient serviceClient;

    private ContainerTypeServiceImpl containerTypeService;

    // For cache testing with Guice injector
    private ContainerTypeService cachedContainerTypeService;

    private static final String TEST_URI = "http://test-service/container-types/";

    @BeforeEach
    void setUp() {

        Environment environment = mock(Environment.class);
        // Configure the environment mock to return the metric registry (lenient for tests that don't use caching)
        lenient().when(environment.metrics()).thenReturn(mock(MetricRegistry.class));
        // Create real ServiceDefinition instance instead of mocking
        ServiceDefinition containerTypeDefinition = ServiceDefinition.builder()
                .uri(TEST_URI)
                .build();

        // Service instance without caching (for unit tests)
        containerTypeService = new ContainerTypeServiceImpl(containerTypeDefinition, serviceClient);

        // Service instance with caching enabled (for cache integration tests)
        Injector injector = Guice.createInjector(
                new LocalCacheModule(environment),
                NetworkServiceTestModule.forCustomService(serviceClient,"reference-data-containertype-service", TEST_URI)
        );

        cachedContainerTypeService = injector.getInstance(ContainerTypeService.class);
    }

    @Test
    void testGetContainerType_ValidTypeCode_ReturnsContainerType() {
        // Given
        String typeCode = "20DV";
        ContainerType expectedContainerType = createTestContainerType(typeCode, "20ft Dry Van");
        List<ContainerType> responseList = List.of(expectedContainerType);

        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(responseList));

        // When
        Optional<ContainerType> result = containerTypeService.getContainerType(typeCode);

        // Then
        assertTrue(result.isPresent());
        assertEquals(expectedContainerType, result.get());
        assertEquals(typeCode, result.get().getTypeCode());
        assertEquals("20ft Dry Van", result.get().getDescription());

        // Verify service client interaction
        ArgumentCaptor<MultivaluedHashMap<String, String>> paramsCaptor = ArgumentCaptor.forClass(MultivaluedHashMap.class);
        verify(serviceClient).get(eq(TEST_URI), paramsCaptor.capture(), any(GenericType.class));

        MultivaluedHashMap<String, String> capturedParams = paramsCaptor.getValue();
        assertEquals(typeCode, capturedParams.getFirst("typeCode"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t", "\n"})
    void testGetContainerType_InvalidTypeCode_ReturnsEmpty(String invalidTypeCode) {
        // When
        Optional<ContainerType> result = containerTypeService.getContainerType(invalidTypeCode);

        // Then
        assertFalse(result.isPresent());
        verifyNoInteractions(serviceClient);
    }

    @Test
    void testGetContainerType_ServiceReturnsEmptyList_ReturnsEmpty() {
        // Given
        String typeCode = "UNKNOWN";
        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.emptyList()));

        // When
        Optional<ContainerType> result = containerTypeService.getContainerType(typeCode);

        // Then
        assertFalse(result.isPresent());
        verify(serviceClient).get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    void testGetContainerType_ServiceReturnsListWithNullElement_ReturnsEmpty() {
        // Given
        String typeCode = "NULL_TYPE";
        List<ContainerType> responseList = new ArrayList<>();
        responseList.add(null); // Simulating a null element in the list

        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(responseList));

        // When
        Optional<ContainerType> result = containerTypeService.getContainerType(typeCode);

        // Then
        assertFalse(result.isPresent());
        verify(serviceClient).get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    void testGetContainerType_ServiceReturnsEmpty_ReturnsEmpty() {
        // Given
        String typeCode = "NO_RESPONSE";
        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.empty());

        // When
        Optional<ContainerType> result = containerTypeService.getContainerType(typeCode);

        // Then
        assertFalse(result.isPresent());
        verify(serviceClient).get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @ParameterizedTest
    @MethodSource("provideContainerTypeTestData")
    void testGetContainerType_VariousTypeCodesAndResponses(String typeCode, ContainerType expectedType, boolean shouldReturnValue) {
        // Given
        List<ContainerType> responseList = expectedType != null ? List.of(expectedType) : Collections.emptyList();
        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(responseList));

        // When
        Optional<ContainerType> result = containerTypeService.getContainerType(typeCode);

        // Then
        assertEquals(shouldReturnValue, result.isPresent());
        if (shouldReturnValue) {
            assertEquals(expectedType, result.get());
            assertEquals(typeCode, result.get().getTypeCode());
        }

        if (typeCode != null && !typeCode.trim().isEmpty()) {
            verify(serviceClient).get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class));
        }
    }

    private static Stream<Arguments> provideContainerTypeTestData() {
        return Stream.of(
                Arguments.of("20DV", createTestContainerType("20DV", "20ft Dry Van"), true),
                Arguments.of("40HC", createTestContainerType("40HC", "40ft High Cube"), true),
                Arguments.of("20RF", createTestContainerType("20RF", "20ft Reefer"), true),
                Arguments.of("45HC", createTestContainerType("45HC", "45ft High Cube"), true),
                Arguments.of("UNKNOWN", null, false)
        );
    }

    @Test
    void testGetContainerType_ServiceClientThrowsException_PropagatesException() {
        // Given
        String typeCode = "ERROR_TYPE";
        RuntimeException expectedException = new RuntimeException("Service unavailable");

        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenThrow(expectedException);

        // When & Then
        RuntimeException actualException = assertThrows(RuntimeException.class, () -> {
            containerTypeService.getContainerType(typeCode);
        });

        assertEquals(expectedException, actualException);
        assertEquals("Service unavailable", actualException.getMessage());
        verify(serviceClient).get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    void testGetContainerType_VerifyCorrectParametersPassed() {
        // Given
        String typeCode = "TEST_CODE";
        ContainerType expectedContainerType = createTestContainerType(typeCode, "Test Container");

        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(List.of(expectedContainerType)));

        // When
        containerTypeService.getContainerType(typeCode);

        // Then
        ArgumentCaptor<String> uriCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<MultivaluedHashMap<String, String>> paramsCaptor = ArgumentCaptor.forClass(MultivaluedHashMap.class);
        ArgumentCaptor<GenericType<List<ContainerType>>> typeCaptor = ArgumentCaptor.forClass(GenericType.class);

        verify(serviceClient).get(uriCaptor.capture(), paramsCaptor.capture(), typeCaptor.capture());

        assertEquals(TEST_URI, uriCaptor.getValue());

        MultivaluedHashMap<String, String> capturedParams = paramsCaptor.getValue();
        assertNotNull(capturedParams);
        assertEquals(1, capturedParams.size());
        assertEquals(typeCode, capturedParams.getFirst("typeCode"));

        assertNotNull(typeCaptor.getValue());
    }

    @Test
    void testGetContainerType_MultipleCallsWithSameTypeCode_CachingBehavior() {
        // Given
        String typeCode = "20DV";
        ContainerType expectedContainerType = createTestContainerType(typeCode, "20ft Dry Van");

        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(List.of(expectedContainerType)));

        // When - First call
        Optional<ContainerType> result1 = containerTypeService.getContainerType(typeCode);

        // When - Second call (should use cache in real scenario, but we're testing the method logic)
        Optional<ContainerType> result2 = containerTypeService.getContainerType(typeCode);

        // Then
        assertTrue(result1.isPresent());
        assertTrue(result2.isPresent());
        assertEquals(result1.get(), result2.get());

        // Note: In unit test without cache proxy, service client is called for each invocation
        // In integration test with cache, it would be called only once
        verify(serviceClient, times(2)).get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    @Test
    void testGetContainerType_WithSpecialCharactersInTypeCode() {
        // Given
        String typeCode = "20DV-TEST";
        ContainerType expectedContainerType = createTestContainerType(typeCode, "Special Container");

        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(List.of(expectedContainerType)));

        // When
        Optional<ContainerType> result = containerTypeService.getContainerType(typeCode);

        // Then
        assertTrue(result.isPresent());
        assertEquals(typeCode, result.get().getTypeCode());

        ArgumentCaptor<MultivaluedHashMap<String, String>> paramsCaptor = ArgumentCaptor.forClass(MultivaluedHashMap.class);
        verify(serviceClient).get(eq(TEST_URI), paramsCaptor.capture(), any(GenericType.class));
        assertEquals(typeCode, paramsCaptor.getValue().getFirst("typeCode"));
    }

    @Test
    void testGetContainerType_ServiceReturnsMultipleElements_ReturnsFirstElement() {
        // Given
        String typeCode = "MULTI";
        ContainerType firstContainer = createTestContainerType(typeCode, "First Container");
        ContainerType secondContainer = createTestContainerType(typeCode + "_2", "Second Container");
        List<ContainerType> responseList = List.of(firstContainer, secondContainer);

        when(serviceClient.get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class)))
                .thenReturn(Optional.of(responseList));

        // When
        Optional<ContainerType> result = containerTypeService.getContainerType(typeCode);

        // Then
        assertTrue(result.isPresent());
        assertEquals(firstContainer, result.get());
        assertEquals("First Container", result.get().getDescription());
        verify(serviceClient).get(eq(TEST_URI), any(MultivaluedHashMap.class), any(GenericType.class));
    }

    // ========================= CACHE INTEGRATION TESTS =========================

    @Test
    void testCaching_MultipleCallsWithSameTypeCode_UseCachedResult() {
        // Given
        String typeCode = "20DV";
        ContainerType mockContainerType = createTestContainerType(typeCode, "20ft Dry Van");

        when(serviceClient.get(eq(TEST_URI), any(), any(GenericType.class)))
                .thenReturn(Optional.of(List.of(mockContainerType)));

        // When - Make multiple calls with same type code using cached service
        Optional<ContainerType> result1 = cachedContainerTypeService.getContainerType(typeCode);
        Optional<ContainerType> result2 = cachedContainerTypeService.getContainerType(typeCode);
        Optional<ContainerType> result3 = cachedContainerTypeService.getContainerType(typeCode);

        // Then - Verify cache is working (service client called only once)
        assertTrue(result1.isPresent());
        assertTrue(result2.isPresent());
        assertTrue(result3.isPresent());
        assertEquals(result1.get(), result2.get());
        assertEquals(result1.get(), result3.get());

        // Verify service client was called only once due to caching
        verify(serviceClient, times(1)).get(eq(TEST_URI), any(), any(GenericType.class));
    }

    @Test
    void testCaching_DifferentTypeCodesNotCached() {
        // Given
        ContainerType containerType1 = createTestContainerType("20DV", "20ft Dry Van");
        ContainerType containerType2 = createTestContainerType("40HC", "40ft High Cube");

        when(serviceClient.get(eq(TEST_URI), any(), any(GenericType.class)))
                .thenReturn(Optional.of(List.of(containerType1)))
                .thenReturn(Optional.of(List.of(containerType2)));

        // When - Call with different type codes using cached service
        Optional<ContainerType> result1 = cachedContainerTypeService.getContainerType("20DV");
        Optional<ContainerType> result2 = cachedContainerTypeService.getContainerType("40HC");

        // Then - Different parameters should result in separate service calls
        assertTrue(result1.isPresent());
        assertTrue(result2.isPresent());
        assertNotEquals(result1.get().getTypeCode(), result2.get().getTypeCode());

        // Each different parameter should cause a separate service call
        verify(serviceClient, times(2)).get(eq(TEST_URI), any(), any(GenericType.class));
    }

    @Test
    void testCaching_SameParameterAfterDelay_UsesCache() throws InterruptedException {
        // Given
        String typeCode = "20RF";
        ContainerType mockContainerType = createTestContainerType(typeCode, "20ft Reefer");

        when(serviceClient.get(eq(TEST_URI), any(), any(GenericType.class)))
                .thenReturn(Optional.of(List.of(mockContainerType)));

        // When - Multiple calls with delay (within cache expiry time)
        Optional<ContainerType> result1 = cachedContainerTypeService.getContainerType(typeCode);

        // Small delay (well within 30-minute cache expiry)
        Thread.sleep(100);

        Optional<ContainerType> result2 = cachedContainerTypeService.getContainerType(typeCode);

        // Then - Cache should be used for same parameter
        assertEquals(result1, result2);
        verify(serviceClient, times(1)).get(eq(TEST_URI), any(), any(GenericType.class));
    }

    @Test
    void testCaching_CacheKeyBasedOnParameters() {
        // Given
        ContainerType containerType1 = createTestContainerType("20DV", "20ft Dry Van");
        ContainerType containerType2 = createTestContainerType("20DV", "Another 20DV");

        when(serviceClient.get(eq(TEST_URI), any(), any(GenericType.class)))
                .thenReturn(Optional.of(List.of(containerType1)))
                .thenReturn(Optional.of(List.of(containerType2)));

        // When - Call same type code multiple times, then different calls
        Optional<ContainerType> result1a = cachedContainerTypeService.getContainerType("20DV");
        Optional<ContainerType> result1b = cachedContainerTypeService.getContainerType("20DV"); // Should use cache

        // Reset mock to return different data
        reset(serviceClient);
        when(serviceClient.get(eq(TEST_URI), any(), any(GenericType.class)))
                .thenReturn(Optional.of(List.of(containerType2)));

        Optional<ContainerType> result2 = cachedContainerTypeService.getContainerType("40HC"); // Different parameter

        // Then - First two calls should be identical (cached), third should be different
        assertEquals(result1a, result1b);
        assertTrue(result2.isPresent());

        // Verify first call used service, second used cache, third used service again
        verify(serviceClient, times(1)).get(eq(TEST_URI), any(), any(GenericType.class));
    }

    @Test
    void testCaching_EmptyResultsCached() {
        // Given
        String typeCode = "UNKNOWN";
        when(serviceClient.get(eq(TEST_URI), any(), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.emptyList()));

        // When - Multiple calls for unknown type code
        Optional<ContainerType> result1 = cachedContainerTypeService.getContainerType(typeCode);
        Optional<ContainerType> result2 = cachedContainerTypeService.getContainerType(typeCode);

        // Then - Empty results should also be cached
        assertFalse(result1.isPresent());
        assertFalse(result2.isPresent());
        verify(serviceClient, times(1)).get(eq(TEST_URI), any(), any(GenericType.class));
    }

    private static ContainerType createTestContainerType(String typeCode, String description) {
        return ContainerType.builder()
                .id(1)
                .typeCode(typeCode)
                .groupCode("DRY")
                .typeCategory(ContainerType.TYPE_CATEGORY_NOT_CONTROLLED)
                .description(description)
                .shortDescription(typeCode)
                .oogFlag(false)
                .height(8.5)
                .length(20.0)
                .width(8.0)
                .displayFlag(true)
                .statusCode(Status.Active)
                .teu(1.0)
                .lastModifiedDateUtc(new Date())
                .lastModifiedBy("test")
                .build();
    }
}
