package com.inttra.mercury.cloudsdk.messaging.aws.impl;

import com.inttra.mercury.cloudsdk.messaging.api.QueueMessage;
import com.inttra.mercury.cloudsdk.messaging.exception.MessagingException;
import com.inttra.mercury.cloudsdk.messaging.model.ReceiveMessageOptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentMatcher;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.awscore.exception.AwsServiceException;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.GetQueueAttributesRequest;
import software.amazon.awssdk.services.sqs.model.GetQueueAttributesResponse;
import software.amazon.awssdk.services.sqs.model.InvalidMessageContentsException;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.MessageAttributeValue;
import software.amazon.awssdk.services.sqs.model.QueueDoesNotExistException;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageResponse;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageResponse;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SqsMessagingClientTest {
    
    @Mock
    private SqsClient sqsClient;
    
    @Mock
    private SqsMessagingClient.MessageConverter<String> messageConverter;
    
    private SqsMessagingClient<String> messagingClient;
    
    private static final String QUEUE_URL = "https://sqs.example.com/queue";
    private static final String MESSAGE_BODY = "test message";
    private static final String MESSAGE_ID = "123";
    
    @BeforeEach
    void setUp() {
        messagingClient = new SqsMessagingClient<>(sqsClient, messageConverter);
    }
    
    @Nested
    class SendMessageTests {
        
        @Test
        void shouldSendMessageSuccessfully() {
            when(messageConverter.toString(MESSAGE_BODY)).thenReturn(MESSAGE_BODY);
            SendMessageResponse response = SendMessageResponse.builder()
                .messageId(MESSAGE_ID)
                .build();
            when(sqsClient.sendMessage(any(SendMessageRequest.class))).thenReturn(response);
            
            messagingClient.sendMessage(QUEUE_URL, MESSAGE_BODY);
            
            verify(messageConverter).toString(MESSAGE_BODY);
            verify(sqsClient).sendMessage(matchesSendMessageRequest());
        }
        
        @ParameterizedTest
        @MethodSource("exceptionTestCases")
        void shouldHandleExceptions(
            Class<? extends Exception> thrownException,
            String expectedMessage) {
            
            when(messageConverter.toString(MESSAGE_BODY)).thenReturn(MESSAGE_BODY);
            when(sqsClient.sendMessage(any(SendMessageRequest.class)))
                .thenThrow(thrownException);
            
            assertThatThrownBy(() -> messagingClient.sendMessage(QUEUE_URL, MESSAGE_BODY))
                .isInstanceOf(MessagingException.class)
                .hasMessage(expectedMessage)
                .hasCauseInstanceOf(thrownException);
        }
        
        private static Stream<Arguments> exceptionTestCases() {
            return Stream.of(
                Arguments.of(QueueDoesNotExistException.class,
                    String.format("Queue %s does not exist", QUEUE_URL)),
                Arguments.of(InvalidMessageContentsException.class,
                    "Invalid message content"),
                Arguments.of(UnsupportedOperationException.class,
                    "Operation not supported for FIFO queues"),
                Arguments.of(AwsServiceException.class,
                    "AWS service error: null")
            );
        }
    }
    
    @Nested
    class ReceiveMessageTests {
        
        @ParameterizedTest
        @MethodSource("messageTestCases")
        void shouldReceiveMessages(List<Message> inputMessages, List<String> expectedPayloads) {
            
            ReceiveMessageResponse response = ReceiveMessageResponse.builder()
                .messages(inputMessages)
                .build();
            when(sqsClient.receiveMessage(any(ReceiveMessageRequest.class))).thenReturn(response);
            
            // Setup message converter mocks
            for (int i = 0; i < inputMessages.size(); i++) {
                when(messageConverter.fromString(inputMessages.get(i).body()))
                    .thenReturn(expectedPayloads.get(i));
            }
            
            List<QueueMessage<String>> messages = messagingClient.receiveMessages(
                QUEUE_URL, inputMessages.size(), 20);
            
            verify(messageConverter, times(inputMessages.size())).fromString(any());
            verify(messageConverter, times(inputMessages.size())).fromString(any());
            
            assertThat(messages)
                .hasSize(expectedPayloads.size())
                .extracting(QueueMessage::getPayload)
                .containsExactlyElementsOf(expectedPayloads);
        }
        
        private static Stream<Arguments> messageTestCases() {
            return Stream.of(
                Arguments.of(
                    List.of(
                        Message.builder().body("message1").build(),
                        Message.builder().body("message2").build()
                    ),
                    List.of("message1", "message2")
                ),
                Arguments.of(List.of(), List.of()),
                Arguments.of(
                    List.of(Message.builder().body("single").build()),
                    List.of("single")
                )
            );
        }
    }
    
    private static SendMessageRequest matchesSendMessageRequest() {
        return argThat(new ArgumentMatcher<SendMessageRequest>() {
            @Override
            public boolean matches(SendMessageRequest request) {
                if (request == null) {
                    return false;
                }
                return SqsMessagingClientTest.QUEUE_URL.equals(request.queueUrl()) &&
                    SqsMessagingClientTest.MESSAGE_BODY.equals(request.messageBody());
            }
            
            @Override
            public String toString() {
                return String.format("SendMessageRequest with queueUrl='%s' and messageBody='%s'",
                    SqsMessagingClientTest.QUEUE_URL, SqsMessagingClientTest.MESSAGE_BODY);
            }
        });
    }
    
    @Nested
    class ReceiveMessageWithOptionsTests {
        
        @ParameterizedTest
        @MethodSource("receiveMessageOptionsCases")
        void shouldReceiveMessagesWithOptions(
            ReceiveMessageOptions options,
            ReceiveMessageRequest expectedRequest,
            List<Message> responseMessages,
            List<String> expectedPayloads) {
            
            // Mock the message converter for each message
            for (int i = 0; i < responseMessages.size(); i++) {
                when(messageConverter.fromString(responseMessages.get(i).body()))
                    .thenReturn(expectedPayloads.get(i));
                
            }
            
            ReceiveMessageResponse response = ReceiveMessageResponse.builder()
                .messages(responseMessages)
                .build();
            
            when(sqsClient.receiveMessage(matchesReceiveMessageRequest(expectedRequest)))
                .thenReturn(response);
            
            List<QueueMessage<String>> messages = messagingClient.receiveMessages(options);
            
            verify(sqsClient).receiveMessage(matchesReceiveMessageRequest(expectedRequest));
            assertThat(messages)
                .hasSize(expectedPayloads.size())
                .extracting(QueueMessage::getPayload)
                .containsExactlyElementsOf(expectedPayloads);
        }
        
        @ParameterizedTest
        @MethodSource("exceptionTestCases")
        void shouldHandleExceptions(
            Class<? extends Exception> thrownException,
            String expectedMessage,
            Class<? extends Throwable> expectedCause) {
            
            ReceiveMessageOptions options = ReceiveMessageOptions.builder()
                .queueUrl(QUEUE_URL)
                .maxMessages(1)
                .waitTimeSeconds(0)
                .build();
            
            when(sqsClient.receiveMessage(any(ReceiveMessageRequest.class)))
                .thenThrow(thrownException);
            
            assertThatThrownBy(() -> messagingClient.receiveMessages(options))
                .isInstanceOf(MessagingException.class)
                .hasMessage(expectedMessage)
                .hasCauseInstanceOf(expectedCause);
        }
        
        private static Stream<Arguments> exceptionTestCases() {
            return Stream.of(
                Arguments.of(
                    QueueDoesNotExistException.class,
                    String.format("Queue %s does not exist", QUEUE_URL),
                    QueueDoesNotExistException.class
                ),
                Arguments.of(
                    AwsServiceException.class,
                    "AWS service error: null",
                    AwsServiceException.class
                ),
                Arguments.of(
                    SdkClientException.class,
                    "Client-side error (network/retry issues)",
                    SdkClientException.class
                ),
                Arguments.of(
                    SdkException.class,
                    String.format("Unexpected SDK error while receiving from queue %s", QUEUE_URL),
                    SdkException.class
                )
            );
        }
        
        private static Stream<Arguments> receiveMessageOptionsCases() {
            return Stream.of(
                Arguments.of(
                    ReceiveMessageOptions.builder().queueUrl(QUEUE_URL).maxMessages(2).waitTimeSeconds(5).build(),
                    ReceiveMessageRequest.builder().queueUrl(QUEUE_URL).maxNumberOfMessages(2).waitTimeSeconds(5).build(),
                    List.of(
                        Message.builder().body("message1").build(),
                        Message.builder().body("message2").build()
                    ),
                    List.of("message1", "message2")
                ),
                Arguments.of(
                    ReceiveMessageOptions.builder().queueUrl(QUEUE_URL).maxMessages(1).waitTimeSeconds(0).build(),
                    ReceiveMessageRequest.builder().queueUrl(QUEUE_URL).maxNumberOfMessages(1).waitTimeSeconds(0).build(),
                    List.of(Message.builder().body("single").build()),
                    List.of("single")
                ),
                Arguments.of(
                    ReceiveMessageOptions.builder().queueUrl(QUEUE_URL).maxMessages(10).waitTimeSeconds(20).build(),
                    ReceiveMessageRequest.builder().queueUrl(QUEUE_URL).maxNumberOfMessages(10).waitTimeSeconds(20).build(),
                    List.of(), List.of()
                )
            );
        }
        
        private static ReceiveMessageRequest matchesReceiveMessageRequest(ReceiveMessageRequest expected) {
            return argThat(new ArgumentMatcher<ReceiveMessageRequest>() {
                @Override
                public boolean matches(ReceiveMessageRequest actual) {
                    if (actual == null) {
                        return false;
                    }
                    return expected.queueUrl().equals(actual.queueUrl()) &&
                        expected.maxNumberOfMessages() == actual.maxNumberOfMessages() &&
                        expected.waitTimeSeconds() == actual.waitTimeSeconds();
                }
                
                @Override
                public String toString() {
                    return String.format("ReceiveMessageRequest with queueUrl='%s', maxMessages=%d, waitTime=%d",
                        expected.queueUrl(), expected.maxNumberOfMessages(), expected.waitTimeSeconds());
                }
            });
        }
    }
    
    @Nested
    class DeleteMessageTests {
        
        @Test
        void shouldDeleteMessageSuccessfully() {
            // Arrange
            String queueUrl = "https://sqs.example.com/queue";
            String receiptHandle = "test-receipt-handle";
            
            // Act
            messagingClient.deleteMessage(queueUrl, receiptHandle);
            
            // Assert
            verify(sqsClient).deleteMessage(matchesDeleteMessageRequest(queueUrl, receiptHandle));
        }
        
        @ParameterizedTest
        @MethodSource("exceptionTestCases")
        void shouldHandleExceptions(
            Class<? extends Exception> thrownException,
            String expectedMessage,
            Class<? extends Throwable> expectedCause) {
            
            // Arrange
            String queueUrl = "https://sqs.example.com/queue";
            String receiptHandle = "test-receipt-handle";
            
            when(sqsClient.deleteMessage(any(DeleteMessageRequest.class)))
                .thenThrow(thrownException);
            
            // Act & Assert
            assertThatThrownBy(() -> messagingClient.deleteMessage(queueUrl, receiptHandle))
                .isInstanceOf(MessagingException.class)
                .hasMessage(expectedMessage)
                .hasCauseInstanceOf(expectedCause);
        }
        
        private static Stream<Arguments> exceptionTestCases() {
            return Stream.of(
                Arguments.of(
                    QueueDoesNotExistException.class,
                    String.format("Queue %s does not exist", QUEUE_URL),
                    QueueDoesNotExistException.class
                ),
                Arguments.of(
                    AwsServiceException.class,
                    "AWS service error: null",
                    AwsServiceException.class
                ),
                Arguments.of(
                    SdkClientException.class,
                    "Client-side error (network/retry issues)",
                    SdkClientException.class
                ),
                Arguments.of(
                    SdkException.class,
                    String.format("Unexpected SDK error while deleting from queue %s", QUEUE_URL),
                    SdkException.class
                )
            );
        }
        
        private static DeleteMessageRequest matchesDeleteMessageRequest(String expectedQueueUrl, String expectedReceiptHandle) {
            return argThat(new ArgumentMatcher<DeleteMessageRequest>() {
                @Override
                public boolean matches(DeleteMessageRequest request) {
                    if (request == null) {
                        return false;
                    }
                    return expectedQueueUrl.equals(request.queueUrl())
                        && expectedReceiptHandle.equals(request.receiptHandle());
                }
                
                @Override
                public String toString() {
                    return String.format("DeleteMessageRequest with queueUrl='%s' and receiptHandle='%s'",
                        expectedQueueUrl, expectedReceiptHandle);
                }
            });
        }
    }
    
    @Nested
    class ListMessagesTests {
        
        @Test
        void shouldListMessagesSuccessfully() {
            // Arrange
            String queueUrl = "https://sqs.example.com/queue";
            int maxMessages = 5;
            int waitTimeSeconds = 10;
            
            List<Message> responseMessages = List.of(
                Message.builder().body("message1").build(),
                Message.builder().body("message2").build()
            );
            
            ReceiveMessageResponse response = ReceiveMessageResponse.builder()
                .messages(responseMessages)
                .build();
            
            when(sqsClient.receiveMessage(matchesReceiveMessageRequest(queueUrl, maxMessages, waitTimeSeconds)))
                .thenReturn(response);
            when(messageConverter.fromString("message1")).thenReturn("message1");
            when(messageConverter.fromString("message2")).thenReturn("message2");
            
            
            // Act
            List<QueueMessage<String>> messages = messagingClient.listMessages(queueUrl, maxMessages, waitTimeSeconds);
            
            // Assert
            verify(sqsClient).receiveMessage(matchesReceiveMessageRequest(queueUrl, maxMessages, waitTimeSeconds));
            verify(messageConverter, times(2)).fromString(any());
            
            assertThat(messages)
                .hasSize(2)
                .extracting(QueueMessage::getPayload)
                .containsExactly("message1", "message2");
        }
        
        @ParameterizedTest
        @MethodSource("exceptionTestCases")
        void shouldHandleExceptions(
            Class<? extends Exception> thrownException,
            String expectedMessage,
            Class<? extends Throwable> expectedCause) {
            
            // Arrange
            String queueUrl = "https://sqs.example.com/queue";
            int maxMessages = 5;
            int waitTimeSeconds = 10;
            
            when(sqsClient.receiveMessage(any(ReceiveMessageRequest.class)))
                .thenThrow(thrownException);
            
            // Act & Assert
            assertThatThrownBy(() -> messagingClient.listMessages(queueUrl, maxMessages, waitTimeSeconds))
                .isInstanceOf(MessagingException.class)
                .hasMessage(expectedMessage)
                .hasCauseInstanceOf(expectedCause);
        }
        
        private static Stream<Arguments> exceptionTestCases() {
            return Stream.of(
                Arguments.of(
                    QueueDoesNotExistException.class,
                    String.format("Queue %s does not exist", QUEUE_URL),
                    QueueDoesNotExistException.class
                ),
                Arguments.of(
                    AwsServiceException.class,
                    "AWS service error: null",
                    AwsServiceException.class
                ),
                Arguments.of(
                    SdkClientException.class,
                    "Client-side error (network/retry issues)",
                    SdkClientException.class
                ),
                Arguments.of(
                    SdkException.class,
                    String.format("Unexpected SDK error while listing from queue %s", QUEUE_URL),
                    SdkException.class
                )
            );
        }
        
        private static ReceiveMessageRequest matchesReceiveMessageRequest(String expectedQueueUrl, int expectedMaxMessages, int expectedWaitTimeSeconds) {
            return argThat(new ArgumentMatcher<ReceiveMessageRequest>() {
                @Override
                public boolean matches(ReceiveMessageRequest request) {
                    if (request == null) {
                        return false;
                    }
                    return expectedQueueUrl.equals(request.queueUrl())
                        && expectedMaxMessages == request.maxNumberOfMessages()
                        && expectedWaitTimeSeconds == request.waitTimeSeconds();
                }
                
                @Override
                public String toString() {
                    return String.format("ReceiveMessageRequest with queueUrl='%s', maxMessages=%d, waitTime=%d",
                        expectedQueueUrl, expectedMaxMessages, expectedWaitTimeSeconds);
                }
            });
        }
    }
    
    @Nested
    class SendMessageWithAttributesTests {
        
        @Test
        void shouldSendMessageWithAttributesSuccessfully() {
            
            Map<String, String> attributes = Map.of("attr1", "value1", "attr2", "value2");
            when(messageConverter.toString("test message")).thenReturn("test message");
            
            // Create expected request with proper MessageAttributeValue format
            SendMessageRequest expectedRequest = SendMessageRequest.builder()
                .queueUrl(QUEUE_URL)
                .messageBody("test message")
                .messageAttributes(Map.of(
                    "attr1", MessageAttributeValue.builder()
                        .dataType("String")
                        .stringValue("value1")
                        .build(),
                    "attr2", MessageAttributeValue.builder()
                        .dataType("String")
                        .stringValue("value2")
                        .build()
                ))
                .build();
            
            messagingClient.sendMessage(QUEUE_URL, "test message", attributes);
            
            // Assert
            verify(messageConverter).toString("test message");
            verify(sqsClient).sendMessage(expectedRequest);
            
        }
        
        @ParameterizedTest
        @MethodSource("exceptionTestCases")
        void shouldHandleExceptions(
            Class<? extends Exception> thrownException,
            String expectedMessage,
            Class<? extends Throwable> expectedCause) {
            
            // Arrange
            Map<String, String> attributes = Map.of("key", "val");
            when(sqsClient.sendMessage(any(SendMessageRequest.class)))
                .thenThrow(thrownException);
            
            // Act & Assert
            assertThatThrownBy(() -> messagingClient.sendMessage(QUEUE_URL, MESSAGE_BODY, attributes))
                .isInstanceOf(MessagingException.class)
                .hasMessage(expectedMessage)
                .hasCauseInstanceOf(expectedCause);
        }
        
        private static Stream<Arguments> exceptionTestCases() {
            return Stream.of(
                Arguments.of(
                    QueueDoesNotExistException.class,
                    String.format("Queue %s does not exist", QUEUE_URL),
                    QueueDoesNotExistException.class
                ),
                Arguments.of(
                    AwsServiceException.class,
                    "AWS service error: null",
                    AwsServiceException.class
                ),
                Arguments.of(
                    SdkClientException.class,
                    "Client-side error (network/retry issues)",
                    SdkClientException.class
                ),
                Arguments.of(
                    SdkException.class,
                    String.format("Unexpected SDK error while sending to queue %s", QUEUE_URL),
                    SdkException.class
                )
            );
        }
        
        private static SendMessageRequest matchesSendMessageRequestWithAttributes(Map<String, String> expectedAttributes) {
            return argThat(new ArgumentMatcher<SendMessageRequest>() {
                @Override
                public boolean matches(SendMessageRequest request) {
                    if (request == null) {
                        return false;
                    }
                    if (!QUEUE_URL.equals(request.queueUrl()) ||
                        !MESSAGE_BODY.equals(request.messageBody())) {
                        return false;
                    }
                    if (expectedAttributes == null || expectedAttributes.isEmpty()) {
                        return request.messageAttributes() == null || request.messageAttributes().isEmpty();
                    }
                    Map<String, String> actualAttributes = request.messageAttributes().entrySet().stream()
                        .collect(Collectors.toMap(
                            Map.Entry::getKey,
                            e -> e.getValue().stringValue()
                        ));
                    return actualAttributes.equals(expectedAttributes);
                }
                
                @Override
                public String toString() {
                    return String.format("SendMessageRequest with queueUrl='%s', messageBody='%s', attributes=%s",
                        QUEUE_URL, MESSAGE_BODY, expectedAttributes);
                }
            });
        }
    }
    
    @Nested
    class GetQueueAttributesTests {
        
        @Test
        void shouldRetrieveQueueAttributesSuccessfully() {
            // Arrange
            Map<String, String> expectedAttributes = Map.of(
                "VisibilityTimeout", "30",
                "MaximumMessageSize", "262144"
            );
            
            GetQueueAttributesResponse response = GetQueueAttributesResponse.builder()
                .attributesWithStrings(expectedAttributes)
                .build();
            
            when(sqsClient.getQueueAttributes(any(GetQueueAttributesRequest.class))).thenReturn(response);
            
            // Act
            Map<String, String> attributes = messagingClient.getQueueAttributes(QUEUE_URL);
            
            // Assert
            verify(sqsClient).getQueueAttributes(matchesGetQueueAttributesRequest());
            
            assertThat(attributes)
                .hasSize(expectedAttributes.size())
                .containsExactlyEntriesOf(expectedAttributes);
        }
        
        @ParameterizedTest
        @MethodSource("exceptionTestCases")
        void shouldHandleExceptions(
            Class<? extends Exception> thrownException,
            String expectedMessage,
            Class<? extends Throwable> expectedCause) {
            
            // Arrange
            when(sqsClient.getQueueAttributes(any(GetQueueAttributesRequest.class)))
                .thenThrow(thrownException);
            
            // Act & Assert
            assertThatThrownBy(() -> messagingClient.getQueueAttributes(QUEUE_URL))
                .isInstanceOf(MessagingException.class)
                .hasMessage(expectedMessage)
                .hasCauseInstanceOf(expectedCause);
        }
        
        private static Stream<Arguments> exceptionTestCases() {
            return Stream.of(
                Arguments.of(
                    QueueDoesNotExistException.class,
                    String.format("Queue %s does not exist", QUEUE_URL),
                    QueueDoesNotExistException.class
                ),
                Arguments.of(
                    AwsServiceException.class,
                    "AWS service error: null",
                    AwsServiceException.class
                ),
                Arguments.of(
                    SdkClientException.class,
                    "Client-side error (network/retry issues)",
                    SdkClientException.class
                ),
                Arguments.of(
                    SdkException.class,
                    String.format("Unexpected SDK error while retrieving attributes for queue %s", QUEUE_URL),
                    SdkException.class
                )
            );
        }
        
        private static GetQueueAttributesRequest matchesGetQueueAttributesRequest() {
            return argThat(new ArgumentMatcher<GetQueueAttributesRequest>() {
                @Override
                public boolean matches(GetQueueAttributesRequest request) {
                    if (request == null) {
                        return false;
                    }
                    return QUEUE_URL.equals(request.queueUrl()) &&
                        request.attributeNamesAsStrings().contains("All");
                }
                
                @Override
                public String toString() {
                    return String.format("GetQueueAttributesRequest with queueUrl='%s' and attributeNames='All'", QUEUE_URL);
                }
            });
        }
    }
}