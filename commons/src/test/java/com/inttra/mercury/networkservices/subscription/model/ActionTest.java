package com.inttra.mercury.networkservices.subscription.model;

import com.inttra.mercury.util.JsonSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive test suite for Action model class.
 * Tests serialization, deserialization, builder pattern, and business logic methods.
 */
class ActionTest {

    @Test
    void testActionBuilderPattern() {
        // Given
        List<ActionParameter> parameters = Arrays.asList(
                createTestActionParameter(ActionParameterType.HEADER, "Content-Type", "application/json"),
                createTestActionParameter(ActionParameterType.PARAMETER, "timeout", "30")
        );

        // When
        Action action = Action.builder()
                .actionType(ActionType.WEBHOOK)
                .refId("webhook-ref-123")
                .ediId("EDI_ACTION_456")
                .envelope("test-envelope")
                .actionParameters(parameters)
                .secure(true)
                .build();

        // Then
        assertNotNull(action);
        assertEquals(ActionType.WEBHOOK, action.getActionType());
        assertEquals("webhook-ref-123", action.getRefId());
        assertEquals("EDI_ACTION_456", action.getEdiId());
        assertEquals("test-envelope", action.getEnvelope());
        assertEquals(parameters, action.getActionParameters());
        assertTrue(action.getSecure());
    }

    @Test
    void testActionNoArgsConstructor() {
        // When
        Action action = new Action();

        // Then
        assertNotNull(action);
        assertNull(action.getActionType());
        assertNull(action.getRefId());
        assertNull(action.getEdiId());
        assertNull(action.getActionParameters());
        assertNull(action.getSecure());
    }

    @Test
    void testActionAllArgsConstructor() {
        // Given
        List<ActionParameter> parameters = Arrays.asList(
                createTestActionParameter(ActionParameterType.HEADER, "Authorization", "Bearer token")
        );

        // When
        Action action = new Action(ActionType.EMAIL, "email-ref", "EDI123", "envelope", parameters, false);

        // Then
        assertNotNull(action);
        assertEquals(ActionType.EMAIL, action.getActionType());
        assertEquals("email-ref", action.getRefId());
        assertEquals("EDI123", action.getEdiId());
        assertEquals("envelope", action.getEnvelope());
        assertEquals(parameters, action.getActionParameters());
        assertFalse(action.getSecure());
    }

    @Test
    void testGetHeaders() {
        // Given
        List<ActionParameter> parameters = Arrays.asList(
                createTestActionParameter(ActionParameterType.HEADER, "Content-Type", "application/json"),
                createTestActionParameter(ActionParameterType.PARAMETER, "timeout", "30"),
                createTestActionParameter(ActionParameterType.HEADER, "Authorization", "Bearer token"),
                createTestActionParameter(ActionParameterType.HEADER, "Accept", "application/json")
        );

        Action action = Action.builder()
                .actionParameters(parameters)
                .build();

        // When
        List<String> headers = action.getHeaders();

        // Then
        assertEquals(3, headers.size());
        assertTrue(headers.contains("Content-Type"));
        assertTrue(headers.contains("Authorization"));
        assertTrue(headers.contains("Accept"));
        assertFalse(headers.contains("timeout")); // This is a parameter, not a header
    }

    @Test
    void testGetHeaders_NullActionParameters() {
        // Given
        Action action = Action.builder()
                .actionParameters(null)
                .build();

        // When
        List<String> headers = action.getHeaders();

        // Then
        assertTrue(headers.isEmpty());
    }

    @Test
    void testGetHeaders_EmptyActionParameters() {
        // Given
        Action action = Action.builder()
                .actionParameters(Collections.emptyList())
                .build();

        // When
        List<String> headers = action.getHeaders();

        // Then
        assertTrue(headers.isEmpty());
    }

    @Test
    void testGetParameters() {
        // Given
        List<ActionParameter> parameters = Arrays.asList(
                createTestActionParameter(ActionParameterType.PARAMETER, "timeout", "30"),
                createTestActionParameter(ActionParameterType.HEADER, "Content-Type", "application/json"),
                createTestActionParameter(ActionParameterType.PARAMETER, "retries", "3"),
                createTestActionParameter(ActionParameterType.PARAMETER, "delay", "1000")
        );

        Action action = Action.builder()
                .actionParameters(parameters)
                .build();

        // When
        List<String> parameterNames = action.getParameters();

        // Then
        assertEquals(3, parameterNames.size());
        assertTrue(parameterNames.contains("timeout"));
        assertTrue(parameterNames.contains("retries"));
        assertTrue(parameterNames.contains("delay"));
        assertFalse(parameterNames.contains("Content-Type")); // This is a header, not a parameter
    }

    @Test
    void testGetParameters_NullActionParameters() {
        // Given
        Action action = Action.builder()
                .actionParameters(null)
                .build();

        // When
        List<String> parameters = action.getParameters();

        // Then
        assertTrue(parameters.isEmpty());
    }

    @ParameterizedTest
    @MethodSource("provideActionTypeTestData")
    void testActionWithDifferentTypes(ActionType actionType, String expectedRefId) {
        // When
        Action action = Action.builder()
                .actionType(actionType)
                .refId(expectedRefId)
                .build();

        // Then
        assertEquals(actionType, action.getActionType());
        assertEquals(expectedRefId, action.getRefId());
    }

    private static Stream<Arguments> provideActionTypeTestData() {
        return Stream.of(
                Arguments.of(ActionType.EMAIL, "test@example.com"),
                Arguments.of(ActionType.EDI, "EDI_ID_123"),
                Arguments.of(ActionType.WEBHOOK, "http://webhook.url"),
                Arguments.of(ActionType.ERROR_EMAIL, "error@example.com"),
                Arguments.of(ActionType.APERAK_EDI, "APERAK_EDI_456"),
                Arguments.of(ActionType.SQS, "sqs-queue-name"),
                Arguments.of(ActionType.EDI_WEBHOOK, "http://edi-webhook.url"),
                Arguments.of(ActionType.APERAK_WATERMILL, "aperak-watermill-ref"),
                Arguments.of(ActionType.EDI_WATERMILL, "edi-watermill-ref")
        );
    }

    @Test
    void testJsonSerialization() throws Exception {
        // Given
        Action action = Action.builder()
                .actionType(ActionType.WEBHOOK)
                .refId("webhook-ref")
                .ediId("EDI123")
                .secure(true)
                .build();

        // When
        String json = JsonSupport.toJson(action);
        Action deserializedAction = JsonSupport.fromJson(json, Action.class);

        // Then
        assertNotNull(json);
        assertNotNull(deserializedAction);
        assertEquals(action.getActionType(), deserializedAction.getActionType());
        assertEquals(action.getRefId(), deserializedAction.getRefId());
        assertEquals(action.getEdiId(), deserializedAction.getEdiId());
        assertEquals(action.getSecure(), deserializedAction.getSecure());
    }

    @Test
    void testJsonDeserializationWithUnknownProperties() throws Exception {
        // Given
        String jsonWithUnknownProperty = """
                {
                    "actionType": "EMAIL",
                    "refId": "test@example.com",
                    "secure": false,
                    "unknownProperty": "this should be ignored",
                    "extraField": {"nested": "value"}
                }
                """;

        // When
        Action action = JsonSupport.fromJson(jsonWithUnknownProperty, Action.class);

        // Then
        assertNotNull(action);
        assertEquals(ActionType.EMAIL, action.getActionType());
        assertEquals("test@example.com", action.getRefId());
        assertFalse(action.getSecure());
    }

    @Test
    void testEqualsAndHashCode() {
        // Given
        Action action1 = Action.builder()
                .actionType(ActionType.EMAIL)
                .refId("test@example.com")
                .secure(true)
                .build();

        Action action2 = Action.builder()
                .actionType(ActionType.EMAIL)
                .refId("test@example.com")
                .secure(true)
                .build();

        Action action3 = Action.builder()
                .actionType(ActionType.WEBHOOK)
                .refId("http://different.url")
                .secure(false)
                .build();

        // Then
        assertEquals(action1, action2);
        assertEquals(action1.hashCode(), action2.hashCode());
        assertNotEquals(action1, action3);
        assertNotEquals(action1.hashCode(), action3.hashCode());
    }

    @Test
    void testToString() {
        // Given
        Action action = Action.builder()
                .actionType(ActionType.EMAIL)
                .refId("test@example.com")
                .build();

        // When
        String toString = action.toString();

        // Then
        assertNotNull(toString);
        assertTrue(toString.contains("Action"));
        assertTrue(toString.contains("actionType=EMAIL"));
        assertTrue(toString.contains("refId=test@example.com"));
    }

    private ActionParameter createTestActionParameter(ActionParameterType type, String name, String value) {
        return ActionParameter.builder()
                .actionParameterType(type)
                .name(name)
                .value(value)
                .build();
    }
}
