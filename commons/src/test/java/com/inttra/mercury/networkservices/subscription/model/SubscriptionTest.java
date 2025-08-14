package com.inttra.mercury.networkservices.subscription.model;

import com.inttra.mercury.util.JsonSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive test suite for Subscription model class.
 * Tests serialization, deserialization, builder pattern, and business logic methods.
 */
class SubscriptionTest {

    @Test
    void testSubscriptionBuilderPattern() {
        // Given
        List<Condition> conditions = Arrays.asList(
                createTestCondition(TargetType.CONTEXT_CODE, Operator.EQ, ValueType.CONTEXT_CODE, Arrays.asList("TEST_CONTEXT")),
                createTestCondition(TargetType.CARRIER, Operator.IN, ValueType.NAME, Arrays.asList("MSC", "CMA"))
        );

        List<Action> actions = Arrays.asList(
                createTestAction(ActionType.EMAIL, "test@example.com"),
                createTestAction(ActionType.EDI, "EDI123")
        );

        // When
        Subscription subscription = Subscription.builder()
                .hashKey("test-hash-123")
                .inttraCompanyId(12345)
                .ediId("EDI_TEST_123")
                .ftpId("FTP_TEST_456")
                .moduleType(ModuleType.Booking)
                .name("Test Subscription")
                .groupName("Test Group")
                .priority(1)
                .conditions(conditions)
                .conditionOperator(ConditionOperator.AND)
                .actions(actions)
                .activeFlag(true)
                .build();

        // Then
        assertNotNull(subscription);
        assertEquals("test-hash-123", subscription.getHashKey());
        assertEquals(Integer.valueOf(12345), subscription.getInttraCompanyId());
        assertEquals("EDI_TEST_123", subscription.getEdiId());
        assertEquals("FTP_TEST_456", subscription.getFtpId());
        assertEquals(ModuleType.Booking, subscription.getModuleType());
        assertEquals("Test Subscription", subscription.getName());
        assertEquals("Test Group", subscription.getGroupName());
        assertEquals(Integer.valueOf(1), subscription.getPriority());
        assertEquals(conditions, subscription.getConditions());
        assertEquals(ConditionOperator.AND, subscription.getConditionOperator());
        assertEquals(actions, subscription.getActions());
        assertTrue(subscription.getActiveFlag());
    }

    @Test
    void testSubscriptionNoArgsConstructor() {
        // When
        Subscription subscription = new Subscription();

        // Then
        assertNotNull(subscription);
        assertNull(subscription.getHashKey());
        assertNull(subscription.getInttraCompanyId());
        assertNull(subscription.getEdiId());
        assertNull(subscription.getModuleType());
        assertNull(subscription.getActiveFlag());
    }

    @Test
    void testGetEmailActions() {
        // Given
        List<Action> actions = Arrays.asList(
                createTestAction(ActionType.EMAIL, "test1@example.com"),
                createTestAction(ActionType.EDI, "EDI123"),
                createTestAction(ActionType.EMAIL, "test2@example.com"),
                createTestAction(ActionType.WEBHOOK, "http://webhook.url")
        );

        Subscription subscription = Subscription.builder()
                .actions(actions)
                .build();

        // When
        List<Action> emailActions = subscription.getEmailActions();

        // Then
        assertEquals(2, emailActions.size());
        assertTrue(emailActions.stream().allMatch(action -> action.getActionType() == ActionType.EMAIL));
    }

    @Test
    void testGetErrorEmailActions() {
        // Given
        List<Action> actions = Arrays.asList(
                createTestAction(ActionType.ERROR_EMAIL, "error1@example.com"),
                createTestAction(ActionType.EMAIL, "normal@example.com"),
                createTestAction(ActionType.ERROR_EMAIL, "error2@example.com")
        );

        Subscription subscription = Subscription.builder()
                .actions(actions)
                .build();

        // When
        List<Action> errorEmailActions = subscription.getErrorEmailActions();

        // Then
        assertEquals(2, errorEmailActions.size());
        assertTrue(errorEmailActions.stream().allMatch(action -> action.getActionType() == ActionType.ERROR_EMAIL));
    }

    @ParameterizedTest
    @MethodSource("provideSubscriptionIdentifierTestData")
    void testGetSubscriptionIdentifier(Integer companyId, String ediId, String ftpId, SubscriptionIdentifierType expected) {
        // Given
        Subscription subscription = Subscription.builder()
                .inttraCompanyId(companyId)
                .ediId(ediId)
                .ftpId(ftpId)
                .build();

        // When
        SubscriptionIdentifierType result = subscription.getSubscriptionIdentifier();

        // Then
        assertEquals(expected, result);
    }

    private static Stream<Arguments> provideSubscriptionIdentifierTestData() {
        return Stream.of(
                Arguments.of(12345, "EDI123", "FTP456", SubscriptionIdentifierType.INTTRACompanyId),
                Arguments.of(0, "EDI123", "FTP456", SubscriptionIdentifierType.EdiId),
                Arguments.of(null, "", "FTP456", SubscriptionIdentifierType.FtpId), // FtpId should be used when EdiId is null or empty
                Arguments.of(null, "EDI123", null, SubscriptionIdentifierType.EdiId), // EdiId should be used when FtpId is null or empty
                Arguments.of(null, null, "", SubscriptionIdentifierType.INTTRACompanyId) // Default case
        );
    }

    @Test
    void testGetFirstContextCode() {
        // Given
        List<Condition> conditions = Arrays.asList(
                createTestCondition(TargetType.CARRIER, Operator.EQ, ValueType.NAME, Arrays.asList("MSC")),
                createTestCondition(TargetType.CONTEXT_CODE, Operator.EQ, ValueType.CONTEXT_CODE, Arrays.asList("FIRST_CONTEXT", "SECOND_CONTEXT")),
                createTestCondition(TargetType.CONTEXT_CODE, Operator.IN, ValueType.CONTEXT_CODE, Arrays.asList("THIRD_CONTEXT"))
        );

        Subscription subscription = Subscription.builder()
                .conditions(conditions)
                .build();

        // When
        String firstContextCode = subscription.getFirstContextCode();

        // Then
        assertEquals("FIRST_CONTEXT", firstContextCode);
    }

    @Test
    void testGetFirstContextCode_NoContextCode() {
        // Given
        List<Condition> conditions = Arrays.asList(
                createTestCondition(TargetType.CARRIER, Operator.EQ, ValueType.NAME, Arrays.asList("MSC")),
                createTestCondition(TargetType.BOOKERS_LOCATION, Operator.IN, ValueType.UNLOC, Arrays.asList("USNYC"))
        );

        Subscription subscription = Subscription.builder()
                .conditions(conditions)
                .build();

        // When
        String firstContextCode = subscription.getFirstContextCode();

        // Then
        assertNull(firstContextCode);
    }

    @Test
    void testGetFirstContextCode_NullConditions() {
        // Given
        Subscription subscription = Subscription.builder()
                .conditions(null)
                .build();

        // When
        String firstContextCode = subscription.getFirstContextCode();

        // Then
        assertNull(firstContextCode);
    }

    @Test
    void testJsonSerialization() throws Exception {
        // Given
        Subscription subscription = Subscription.builder()
                .hashKey("test-hash")
                .inttraCompanyId(12345)
                .ediId("EDI123")
                .moduleType(ModuleType.Booking)
                .name("Test Subscription")
                .activeFlag(true)
                .build();

        // When
        String json = JsonSupport.toJson(subscription);
        Subscription deserializedSubscription = JsonSupport.fromJson(json, Subscription.class);

        // Then
        assertNotNull(json);
        assertNotNull(deserializedSubscription);
        assertEquals(subscription.getHashKey(), deserializedSubscription.getHashKey());
        assertEquals(subscription.getInttraCompanyId(), deserializedSubscription.getInttraCompanyId());
        assertEquals(subscription.getEdiId(), deserializedSubscription.getEdiId());
        assertEquals(subscription.getModuleType(), deserializedSubscription.getModuleType());
        assertEquals(subscription.getName(), deserializedSubscription.getName());
        assertEquals(subscription.getActiveFlag(), deserializedSubscription.getActiveFlag());
    }

    @Test
    void testJsonDeserializationWithUnknownProperties() throws Exception {
        // Given
        String jsonWithUnknownProperty = """
                {
                    "hashKey": "test-hash",
                    "inttraCompanyId": 12345,
                    "moduleType": "Booking",
                    "name": "Test Subscription",
                    "activeFlag": true,
                    "unknownProperty": "this should be ignored",
                    "extraField": {"nested": "value"}
                }
                """;

        // When
        Subscription subscription = JsonSupport.fromJson(jsonWithUnknownProperty, Subscription.class);

        // Then
        assertNotNull(subscription);
        assertEquals("test-hash", subscription.getHashKey());
        assertEquals(Integer.valueOf(12345), subscription.getInttraCompanyId());
        assertEquals(ModuleType.Booking, subscription.getModuleType());
        assertEquals("Test Subscription", subscription.getName());
        assertTrue(subscription.getActiveFlag());
    }

    @Test
    void testGetWatermillActions() {
        // Given
        List<Action> actions = Arrays.asList(
                createTestAction(ActionType.EDI_WATERMILL, "watermill1"),
                createTestAction(ActionType.EMAIL, "test@example.com"),
                createTestAction(ActionType.EDI_WATERMILL, "watermill2")
        );

        Subscription subscription = Subscription.builder()
                .actions(actions)
                .build();

        // When
        List<Action> watermillActions = subscription.getWatermillActions();

        // Then
        assertEquals(2, watermillActions.size());
        assertTrue(watermillActions.stream().allMatch(action -> action.getActionType() == ActionType.EDI_WATERMILL));
    }

    @Test
    void testGetWebhookActions() {
        // Given
        List<Action> actions = Arrays.asList(
                createTestAction(ActionType.WEBHOOK, "http://webhook1.url"),
                createTestAction(ActionType.EMAIL, "test@example.com"),
                createTestAction(ActionType.WEBHOOK, "http://webhook2.url")
        );

        Subscription subscription = Subscription.builder()
                .actions(actions)
                .build();

        // When
        List<Action> webhookActions = subscription.getWebhookActions();

        // Then
        assertEquals(2, webhookActions.size());
        assertTrue(webhookActions.stream().allMatch(action -> action.getActionType() == ActionType.WEBHOOK));
    }

    @Test
    void testGetEmails() {
        // Given
        List<Action> actions = Arrays.asList(
                createTestAction(ActionType.EMAIL, "test1@example.com"),
                createTestAction(ActionType.EDI, "EDI123"),
                createTestAction(ActionType.EMAIL, "test2@example.com")
        );

        Subscription subscription = Subscription.builder()
                .actions(actions)
                .build();

        // When
        List<String> emails = subscription.getEmails();

        // Then
        assertEquals(2, emails.size());
        assertTrue(emails.contains("test1@example.com"));
        assertTrue(emails.contains("test2@example.com"));
    }

    @Test
    void testEqualsAndHashCode() {
        // Given
        Subscription subscription1 = Subscription.builder()
                .hashKey("test-hash")
                .inttraCompanyId(12345)
                .moduleType(ModuleType.Booking)
                .build();

        Subscription subscription2 = Subscription.builder()
                .hashKey("test-hash")
                .inttraCompanyId(12345)
                .moduleType(ModuleType.Booking)
                .build();

        Subscription subscription3 = Subscription.builder()
                .hashKey("different-hash")
                .inttraCompanyId(54321)
                .moduleType(ModuleType.BillOfLading)
                .build();

        // Then
        assertEquals(subscription1, subscription2);
        assertEquals(subscription1.hashCode(), subscription2.hashCode());
        assertNotEquals(subscription1, subscription3);
        assertNotEquals(subscription1.hashCode(), subscription3.hashCode());
    }

    @Test
    void testToString() {
        // Given
        Subscription subscription = Subscription.builder()
                .hashKey("test-hash")
                .name("Test Subscription")
                .moduleType(ModuleType.Booking)
                .build();

        // When
        String toString = subscription.toString();

        // Then
        assertNotNull(toString);
        assertTrue(toString.contains("Subscription"));
        assertTrue(toString.contains("hashKey=test-hash"));
        assertTrue(toString.contains("name=Test Subscription"));
    }

    private Action createTestAction(ActionType actionType, String refId) {
        return Action.builder()
                .actionType(actionType)
                .refId(refId)
                .build();
    }

    private Condition createTestCondition(TargetType targetType, Operator operator, ValueType valueType, List<String> values) {
        return Condition.builder()
                .targetType(targetType)
                .operator(operator)
                .valueType(valueType)
                .values(values)
                .build();
    }
}
