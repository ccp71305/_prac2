package com.inttra.mercury.networkservices.subscription;

import com.codahale.metrics.MetricRegistry;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.inttra.mercury.cache.local.LocalCacheModule;
import com.inttra.mercury.client.ServiceClient;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.networkservices.NetworkServiceTestModule;
import com.inttra.mercury.networkservices.subscription.model.ModuleType;
import com.inttra.mercury.networkservices.subscription.model.Subscription;
import io.dropwizard.core.setup.Environment;
import jakarta.ws.rs.core.GenericType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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

/**
 * Comprehensive test suite for SubscriptionServiceImpl.
 * Tests all service methods, error handling, caching behavior, and edge cases.
 */
@ExtendWith(MockitoExtension.class)
class SubscriptionServiceImplTest {

    @Mock
    private ServiceClient serviceClient;

    private SubscriptionServiceImpl subscriptionService;

    // For cache testing with Guice injector
    private SubscriptionService cachedSubscriptionService;

    private static final String TEST_URI = "http://test-service/subscriptions/";

    @BeforeEach
    void setUp() {

        Environment environment = mock(Environment.class);
        // Configure the environment mock to return the metric registry (lenient for tests that don't use caching)
        lenient().when(environment.metrics()).thenReturn(mock(MetricRegistry.class));

        // Create real ServiceDefinition instance instead of mocking
        ServiceDefinition subscriptionDefinition = ServiceDefinition.builder()
                .uri(TEST_URI)
                .build();

        // Service instance without caching (for unit tests)
        subscriptionService = new SubscriptionServiceImpl(subscriptionDefinition, serviceClient);

        // Service instance with caching enabled (for cache integration tests)
        Injector injector = Guice.createInjector(
                new LocalCacheModule(environment),
                NetworkServiceTestModule.forCustomService(serviceClient, "subscription-service", TEST_URI)
        );

        cachedSubscriptionService = injector.getInstance(SubscriptionService.class);
    }

    @Test
    void testGetSubscriptionsByCompanyId_ValidParameters_ReturnsSubscriptions() {
        // Given
        ModuleType moduleType = ModuleType.Booking;
        String companyId = "12345";
        List<Subscription> expectedSubscriptions = Arrays.asList(
                createTestSubscription("hash1", 12345, "EDI123", moduleType),
                createTestSubscription("hash2", 12345, "EDI456", moduleType)
        );

        String expectedUri = TEST_URI +  moduleType.name() + "/" + companyId;
        when(serviceClient.get(eq(expectedUri), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(expectedSubscriptions));

        // When
        List<Subscription> result = subscriptionService.getSubscriptionsByCompanyId(moduleType, companyId);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals(expectedSubscriptions, result);

        // Verify service client interaction
        verify(serviceClient).get(eq(expectedUri), isNull(), any(GenericType.class));
    }

    @Test
    void testGetSubscriptionsByCompanyId_NullCompanyId_CallsServiceWithoutCompanyId() {
        // Given
        ModuleType moduleType = ModuleType.BillOfLading;
        String expectedUri = TEST_URI + moduleType.name();

        when(serviceClient.get(eq(expectedUri), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.emptyList()));

        // When
        List<Subscription> result = subscriptionService.getSubscriptionsByCompanyId(moduleType, null);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(serviceClient).get(eq(expectedUri), isNull(), any(GenericType.class));
    }

    @ParameterizedTest
    @MethodSource("provideModuleTypeTestData")
    void testGetSubscriptions_VariousModuleTypes_ReturnsCorrectSubscriptions(ModuleType moduleType, int expectedCount) {
        // Given
        List<Subscription> mockSubscriptions = createTestSubscriptionList(moduleType, expectedCount);
        String expectedUri = TEST_URI + moduleType.name();

        when(serviceClient.get(eq(expectedUri), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(mockSubscriptions));

        // When
        List<Subscription> result = subscriptionService.getSubscriptions(moduleType);

        // Then
        assertNotNull(result);
        assertEquals(expectedCount, result.size());
        assertEquals(mockSubscriptions, result);
        verify(serviceClient).get(eq(expectedUri), isNull(), any(GenericType.class));
    }

    private static Stream<Arguments> provideModuleTypeTestData() {
        return Stream.of(
                Arguments.of(ModuleType.Booking, 3),
                Arguments.of(ModuleType.BillOfLading, 2),
                Arguments.of(ModuleType.ContainerEvent, 1),
                Arguments.of(ModuleType.OceanSchedule, 4),
                Arguments.of(ModuleType.WebBL, 0)
        );
    }

    @Test
    void testFindByHashKey_ValidHashKey_ReturnsSubscription() {
        // Given
        String hashKey = "test-hash-123";
        Subscription expectedSubscription = createTestSubscription(hashKey, 12345, "EDI123", ModuleType.Booking);
        String expectedUri = TEST_URI + "subscription/" + hashKey;

        when(serviceClient.get(eq(expectedUri), isNull(), eq(Subscription.class)))
                .thenReturn(Optional.of(expectedSubscription));

        // When
        Subscription result = subscriptionService.findByHashKey(hashKey);

        // Then
        assertNotNull(result);
        assertEquals(expectedSubscription, result);
        assertEquals(hashKey, result.getHashKey());
        verify(serviceClient).get(eq(expectedUri), isNull(), eq(Subscription.class));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t", "\n"})
    void testFindByHashKey_InvalidHashKey_ReturnsNull(String invalidHashKey) {
        // When
        Subscription result = subscriptionService.findByHashKey(invalidHashKey);

        // Then
        assertNull(result);
        verifyNoInteractions(serviceClient);
    }

    @Test
    void testFindByHashKey_ServiceReturnsEmpty_ReturnsNull() {
        // Given
        String hashKey = "non-existent-hash";
        String expectedUri = TEST_URI + "subscription/" + hashKey;

        when(serviceClient.get(eq(expectedUri), isNull(), eq(Subscription.class)))
                .thenReturn(Optional.empty());

        // When
        Subscription result = subscriptionService.findByHashKey(hashKey);

        // Then
        assertNull(result);
        verify(serviceClient).get(eq(expectedUri), isNull(), eq(Subscription.class));
    }

    @Test
    void testGetSubscriptionsByEdiId_ValidParameters_ReturnsSubscriptions() {
        // Given
        ModuleType moduleType = ModuleType.ShippingInstruction;
        String ediId = "EDI_TEST_789";
        List<Subscription> expectedSubscriptions = Arrays.asList(
                createTestSubscription("hash1", null, ediId, moduleType)
        );

        String expectedUri = TEST_URI + moduleType.name() + "/ediid/" + ediId;
        when(serviceClient.get(eq(expectedUri), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(expectedSubscriptions));

        // When
        List<Subscription> result = subscriptionService.getSubscriptionsByEdiId(moduleType, ediId);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(expectedSubscriptions, result);
        verify(serviceClient).get(eq(expectedUri), isNull(), any(GenericType.class));
    }

    @Test
    void testGetSubscriptionsByEdiId_NullEdiId_CallsServiceWithoutEdiId() {
        // Given
        ModuleType moduleType = ModuleType.eInvoice;
        String expectedUri = TEST_URI + moduleType.name() + "/ediid";

        when(serviceClient.get(eq(expectedUri), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.emptyList()));

        // When
        List<Subscription> result = subscriptionService.getSubscriptionsByEdiId(moduleType, null);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(serviceClient).get(eq(expectedUri), isNull(), any(GenericType.class));
    }

    @Test
    void testServiceClientThrowsException_PropagatesException() {
        // Given
        ModuleType moduleType = ModuleType.Booking;
        RuntimeException expectedException = new RuntimeException("Service unavailable");

        when(serviceClient.get(anyString(), isNull(), any(GenericType.class)))
                .thenThrow(expectedException);

        // When & Then
        RuntimeException actualException = assertThrows(RuntimeException.class, () -> {
            subscriptionService.getSubscriptions(moduleType);
        });

        assertEquals(expectedException, actualException);
        assertEquals("Service unavailable", actualException.getMessage());
    }

    @Test
    void testServiceReturnsEmptyOptional_ReturnsEmptyList() {
        // Given
        ModuleType moduleType = ModuleType.Network;
        String expectedUri = TEST_URI + moduleType.name();

        when(serviceClient.get(eq(expectedUri), isNull(), any(GenericType.class)))
                .thenReturn(Optional.empty());

        // When
        List<Subscription> result = subscriptionService.getSubscriptions(moduleType);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(serviceClient).get(eq(expectedUri), isNull(), any(GenericType.class));
    }

    // ========================= CACHE INTEGRATION TESTS =========================

    @Test
    void testCaching_GetSubscriptionsByCompanyId_MultipleCallsUseCachedResult() {
        // Given
        ModuleType moduleType = ModuleType.Booking;
        String companyId = "12345";
        List<Subscription> mockSubscriptions = Arrays.asList(
                createTestSubscription("hash1", 12345, "EDI123", moduleType)
        );

        String expectedUri = TEST_URI + moduleType.name() + "/" + companyId;
        when(serviceClient.get(eq(expectedUri), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(mockSubscriptions));

        // When - Make multiple calls using cached service
        List<Subscription> result1 = cachedSubscriptionService.getSubscriptionsByCompanyId(moduleType, companyId);
        List<Subscription> result2 = cachedSubscriptionService.getSubscriptionsByCompanyId(moduleType, companyId);
        List<Subscription> result3 = cachedSubscriptionService.getSubscriptionsByCompanyId(moduleType, companyId);

        // Then - Verify cache is working (service client called only once)
        assertEquals(result1, result2);
        assertEquals(result1, result3);
        assertEquals(1, result1.size());

        // Verify service client was called only once due to caching
        verify(serviceClient, times(1)).get(eq(expectedUri), isNull(), any(GenericType.class));
    }

    @Test
    void testCaching_GetSubscriptions_MultipleCallsUseCachedResult() {
        // Given
        ModuleType moduleType = ModuleType.BillOfLading;
        List<Subscription> mockSubscriptions = Arrays.asList(
                createTestSubscription("hash1", 11111, "EDI111", moduleType),
                createTestSubscription("hash2", 22222, "EDI222", moduleType)
        );

        String expectedUri = TEST_URI + moduleType.name();
        when(serviceClient.get(eq(expectedUri), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(mockSubscriptions));

        // When - Make multiple calls using cached service
        List<Subscription> result1 = cachedSubscriptionService.getSubscriptions(moduleType);
        List<Subscription> result2 = cachedSubscriptionService.getSubscriptions(moduleType);

        // Then - Verify cache is working
        assertEquals(result1, result2);
        assertEquals(2, result1.size());

        // Verify service client was called only once due to caching
        verify(serviceClient, times(1)).get(eq(expectedUri), isNull(), any(GenericType.class));
    }

    @Test
    void testCaching_FindByHashKey_MultipleCallsUseCachedResult() {
        // Given
        String hashKey = "test-hash-456";
        Subscription mockSubscription = createTestSubscription(hashKey, 33333, "EDI333", ModuleType.ContainerEvent);

        String expectedUri = TEST_URI + "subscription/" + hashKey;
        when(serviceClient.get(eq(expectedUri), isNull(), eq(Subscription.class)))
                .thenReturn(Optional.of(mockSubscription));

        // When - Make multiple calls using cached service
        Subscription result1 = cachedSubscriptionService.findByHashKey(hashKey);
        Subscription result2 = cachedSubscriptionService.findByHashKey(hashKey);

        // Then - Verify cache is working
        assertEquals(result1, result2);
        assertEquals(hashKey, result1.getHashKey());

        // Verify service client was called only once due to caching
        verify(serviceClient, times(1)).get(eq(expectedUri), isNull(), eq(Subscription.class));
    }

    @Test
    void testCaching_DifferentParameters_NoCacheInterference() {
        // Given
        ModuleType moduleType1 = ModuleType.Booking;
        ModuleType moduleType2 = ModuleType.BillOfLading;

        List<Subscription> subscriptions1 = Arrays.asList(createTestSubscription("hash1", 1, "EDI1", moduleType1));
        List<Subscription> subscriptions2 = Arrays.asList(createTestSubscription("hash2", 2, "EDI2", moduleType2));

        when(serviceClient.get(eq(TEST_URI + moduleType1.name()), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(subscriptions1));
        when(serviceClient.get(eq(TEST_URI + moduleType2.name()), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(subscriptions2));

        // When - Call with different module types using cached service
        List<Subscription> result1 = cachedSubscriptionService.getSubscriptions(moduleType1);
        List<Subscription> result2 = cachedSubscriptionService.getSubscriptions(moduleType2);

        // Then - Different parameters should result in separate service calls
        assertNotEquals(result1, result2);
        assertEquals(1, result1.size());
        assertEquals(1, result2.size());

        // Each different parameter should cause a separate service call
        verify(serviceClient, times(1)).get(eq(TEST_URI + moduleType1.name()), isNull(), any(GenericType.class));
        verify(serviceClient, times(1)).get(eq(TEST_URI + moduleType2.name()), isNull(), any(GenericType.class));
    }

    @Test
    void testCaching_EmptyResultsCached() {
        // Given
        ModuleType moduleType = ModuleType.Pipeline;
        String expectedUri = TEST_URI + moduleType.name();

        when(serviceClient.get(eq(expectedUri), isNull(), any(GenericType.class)))
                .thenReturn(Optional.of(Collections.emptyList()));

        // When - Multiple calls using cached service
        List<Subscription> result1 = cachedSubscriptionService.getSubscriptions(moduleType);
        List<Subscription> result2 = cachedSubscriptionService.getSubscriptions(moduleType);

        // Then - Empty results should also be cached
        assertTrue(result1.isEmpty());
        assertTrue(result2.isEmpty());
        assertEquals(result1, result2);

        verify(serviceClient, times(1)).get(eq(expectedUri), isNull(), any(GenericType.class));
    }

    @Test
    void testVerifyCorrectUriConstruction() {
        // Given
        ModuleType moduleType = ModuleType.OceanSchedule;
        String companyId = "TEST_COMPANY_999";
        String ediId = "EDI_TEST_888";

        // When & Then - Test different URI constructions
        subscriptionService.getSubscriptions(moduleType);
        verify(serviceClient).get(eq(TEST_URI + moduleType.name()), isNull(), any(GenericType.class));

        reset(serviceClient);
        subscriptionService.getSubscriptionsByCompanyId(moduleType, companyId);
        verify(serviceClient).get(eq(TEST_URI + moduleType.name() + "/" + companyId), isNull(), any(GenericType.class));

        reset(serviceClient);
        subscriptionService.getSubscriptionsByEdiId(moduleType, ediId);
        verify(serviceClient).get(eq(TEST_URI + moduleType.name() + "/ediid/" + ediId), isNull(), any(GenericType.class));

        reset(serviceClient);
        String hashKey = "HASH_TEST_777";
        subscriptionService.findByHashKey(hashKey);
        verify(serviceClient).get(eq(TEST_URI + "subscription/" + hashKey), isNull(), eq(Subscription.class));
    }

    private Subscription createTestSubscription(String hashKey, Integer companyId, String ediId, ModuleType moduleType) {
        return Subscription.builder()
                .hashKey(hashKey)
                .inttraCompanyId(companyId)
                .ediId(ediId)
                .moduleType(moduleType)
                .name("Test Subscription " + hashKey)
                .activeFlag(true)
                .build();
    }

    private List<Subscription> createTestSubscriptionList(ModuleType moduleType, int count) {
        return Stream.iterate(0, i -> i + 1)
                .limit(count)
                .map(i -> createTestSubscription("hash" + i, 1000 + i, "EDI" + i, moduleType))
                .toList();
    }
}
