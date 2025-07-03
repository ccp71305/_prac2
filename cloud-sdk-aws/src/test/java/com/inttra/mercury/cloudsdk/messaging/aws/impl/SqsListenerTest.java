package com.inttra.mercury.cloudsdk.messaging.aws.impl;

import com.inttra.mercury.cloudsdk.messaging.api.MessagingClient;
import com.inttra.mercury.cloudsdk.messaging.model.ReceiveMessageOptions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.sqs.model.Message;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SqsListenerTest {
    
    private static final String QUEUE_URL = "https://sqs.us-east-1.amazonaws.com/123456789012/test-queue";
    private static final int WAIT_TIME_SECONDS = 5;
    private static final int MAX_MESSAGES = 10;
    
    @Nested
    class ConstructorTests {
        @Test
        void shouldThrowExceptionWhenQueueUrlIsNull() {
            // Arrange
            @SuppressWarnings("unchecked")
            MessagingClient<String> messagingClient = mock(MessagingClient.class);
            @SuppressWarnings("unchecked")
            BiConsumer<List<Message>, Consumer<Message>> taskProcessor = mock(BiConsumer.class);
            
            // Assert
            assertThatThrownBy(() -> new SqsListener<>(
                messagingClient, WAIT_TIME_SECONDS, MAX_MESSAGES, null, taskProcessor))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Queue URL cannot be null or empty.");
        }
        
        @Test
        void shouldThrowExceptionWhenQueueUrlIsEmpty() {
            // Arrange
            @SuppressWarnings("unchecked")
            MessagingClient<String> messagingClient = mock(MessagingClient.class);
            @SuppressWarnings("unchecked")
            BiConsumer<List<Message>, Consumer<Message>> taskProcessor = mock(BiConsumer.class);
            
            // Assert
            assertThatThrownBy(() -> new SqsListener<>(
                messagingClient, WAIT_TIME_SECONDS, MAX_MESSAGES, "", taskProcessor))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Queue URL cannot be null or empty.");
        }
    }
    
    @Nested
    class PollAndExecuteTests {
        @SuppressWarnings("unchecked")
        @Test
        void shouldSubmitMessagesToTaskProcessor() throws Exception {
            // Arrange
            MessagingClient<String> messagingClient = mock(MessagingClient.class);
            BiConsumer<List<Message>, Consumer<Message>> taskProcessor = mock(BiConsumer.class);
            
            Message sqsMessage = Message.builder().messageId("id1").receiptHandle("rh1").build();
            SqsMessage<String> queueMessage = new SqsMessage<>(sqsMessage, "payload1");
            when(messagingClient.receiveMessages(any(ReceiveMessageOptions.class)))
                .thenReturn(List.of(queueMessage));
            
            SqsListener<String> listener = new SqsListener<>(
                messagingClient, WAIT_TIME_SECONDS, MAX_MESSAGES, QUEUE_URL, taskProcessor);
            
            // Act
            listener.pollAndExecute(ReceiveMessageOptions.builder().queueUrl(QUEUE_URL).build());
            
            // Assert
            ArgumentCaptor<List<Message>> messagesCaptor = ArgumentCaptor.forClass(List.class);
            ArgumentCaptor<Consumer<Message>> consumerCaptor = ArgumentCaptor.forClass(Consumer.class);
            verify(taskProcessor).accept(messagesCaptor.capture(), consumerCaptor.capture());
            assertThat(messagesCaptor.getValue()).containsExactly(sqsMessage);
        }
        
        @SuppressWarnings("unchecked")
        @Test
        void shouldDeleteMessageWhenConsumerIsCalled() throws Exception {
            // Arrange
            MessagingClient<String> messagingClient = mock(MessagingClient.class);
            AtomicBoolean consumerCalled = new AtomicBoolean(false);
            
            BiConsumer<List<Message>, Consumer<Message>> taskProcessor = (messages, consumer) -> {
                messages.forEach(consumer);
                consumerCalled.set(true);
            };
            
            Message sqsMessage = Message.builder().messageId("id2").receiptHandle("rh2").build();
            SqsMessage<String> queueMessage = new SqsMessage<>(sqsMessage, "payload2");
            when(messagingClient.receiveMessages(any(ReceiveMessageOptions.class)))
                .thenReturn(List.of(queueMessage));
            
            SqsListener<String> listener = new SqsListener<>(
                messagingClient, WAIT_TIME_SECONDS, MAX_MESSAGES, QUEUE_URL, taskProcessor);
            
            // Act
            listener.pollAndExecute(ReceiveMessageOptions.builder().queueUrl(QUEUE_URL).build());
            
            // Assert
            assertThat(consumerCalled).isTrue();
            verify(messagingClient).deleteMessage(QUEUE_URL, "rh2");
        }
        
        @SuppressWarnings("unchecked")
        @Test
        void shouldNotCallTaskProcessorWhenNoMessages() throws Exception {
            // Arrange
            MessagingClient<String> messagingClient = mock(MessagingClient.class);
            BiConsumer<List<Message>, Consumer<Message>> taskProcessor = mock(BiConsumer.class);
            
            when(messagingClient.receiveMessages(any(ReceiveMessageOptions.class)))
                .thenReturn(Collections.emptyList());
            
            SqsListener<String> listener = new SqsListener<>(
                messagingClient, WAIT_TIME_SECONDS, MAX_MESSAGES, QUEUE_URL, taskProcessor);
            
            // Act
            listener.pollAndExecute(ReceiveMessageOptions.builder().queueUrl(QUEUE_URL).build());
            
            // Assert
            verifyNoInteractions(taskProcessor);
        }
    }
    
    @Nested
    class ShutdownTests {
        @SuppressWarnings("unchecked")
        @Test
        void shouldStopStartupLoopAfterShutdown() throws Exception {
            // Arrange
            MessagingClient<String> messagingClient = mock(MessagingClient.class);
            BiConsumer<List<Message>, Consumer<Message>> taskProcessor = mock(BiConsumer.class);
            
            // Custom subclass to count loop iterations
            class TestSqsListener extends SqsListener<String> {
                private int loopCount = 0;
                TestSqsListener() {
                    super(messagingClient, WAIT_TIME_SECONDS, MAX_MESSAGES, QUEUE_URL, taskProcessor);
                }
                @Override
                public void startup() {
                    loopCount = 0;
                    // Only run a few iterations to simulate the loop
                    while (isNotStopped() && loopCount < 10) {
                        loopCount++;
                        try {
                            Thread.sleep(10); // Simulate work
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                    }
                }
                int getLoopCount() {
                    return loopCount;
                }
            }
            
            TestSqsListener listener = new TestSqsListener();
            
            // Act
            Thread thread = new Thread(listener::startup);
            thread.start();
            Thread.sleep(30); // Let the loop run a bit
            listener.shutdown();
            thread.join(200); // Wait for thread to finish
            
            // Assert
            assertThat(listener.getLoopCount())
                .isLessThan(10); // Should exit before max iterations due to shutdown
            assertThat(thread.isAlive()).isFalse();
        }
    }
}