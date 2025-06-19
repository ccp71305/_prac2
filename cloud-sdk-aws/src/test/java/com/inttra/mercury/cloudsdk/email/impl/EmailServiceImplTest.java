package com.inttra.mercury.cloudsdk.email.impl;

import com.inttra.mercury.cloudsdk.email.api.MailContent;
import com.inttra.mercury.cloudsdk.email.api.TemplateService;
import com.inttra.mercury.cloudsdk.email.exception.SendEmailException;
import com.inttra.mercury.cloudsdk.email.legacy.api.RawEmailSender;
import com.inttra.mercury.cloudsdk.email.model.EmailRequest;
import com.inttra.mercury.cloudsdk.email.model.EmailSendResult;
import com.inttra.mercury.cloudsdk.email.model.RawEmailContent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.model.SendEmailRequest;
import software.amazon.awssdk.services.sesv2.model.SendEmailResponse;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EmailServiceImplTest {
    
    @Mock
    private SesV2Client sesClient;
    @Mock
    private RawEmailSender rawEmailSender;
    @Mock
    private TemplateService templateService;
    
    private EmailServiceImpl emailService;
    
    private static final String FROM = "sender@example.com";
    private static final List<String> TO = List.of("recipient@example.com");
    private static final List<String> CC = List.of("cc@example.com");
    private static final List<String> BCC = List.of("bcc@example.com");
    
    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        emailService = new EmailServiceImpl(sesClient, rawEmailSender, templateService);
    }
    
    private static Stream<Arguments> emailScenarios() {
        return Stream.of(
            Arguments.of("Basic email", null, null),
            Arguments.of("Email with CC/BCC", CC, BCC)
        );
    }
    
    @ParameterizedTest(name = "{0}")
    @MethodSource("emailScenarios")
    void shouldSendEmail(String scenario, List<String> cc, List<String> bcc) {
        // given
        when(sesClient.sendEmail(any(SendEmailRequest.class)))
            .thenReturn(SendEmailResponse.builder().messageId("test-id").build());
        MailContent content = createMailContent();
        
        // when
        if (cc == null && bcc == null) {
            emailService.sendEmail(FROM, TO, content);
        } else {
            emailService.sendEmail(FROM, TO, cc, bcc, content);
        }
        
        // then
        verify(sesClient).sendEmail(any(SendEmailRequest.class));
    }
    
    @Test
    void shouldThrowExceptionWhenSesClientFails() {
        // given
        when(sesClient.sendEmail(any(SendEmailRequest.class)))
            .thenThrow(new RuntimeException("SES error"));
        
        // then
        assertThatThrownBy(() -> emailService.sendEmail(FROM, TO, createMailContent()))
            .isInstanceOf(SendEmailException.class)
            .hasMessageContaining("Failed to send email");
    }
    
    @Test
    void shouldSendTemplatedEmail() {
        // given
        String templateName = "test-template";
        Map<String, String> templateData = Map.of(
            "subject", "Test Subject",
            "textBody", "Test Body"
        );
        
        when(templateService.processTemplate(templateName, templateData))
            .thenReturn("<p>Processed template</p>");
        when(sesClient.sendEmail(any(SendEmailRequest.class)))
            .thenReturn(SendEmailResponse.builder().messageId("test-id").build());
        
        // when
        emailService.sendTemplatedEmail(FROM, TO, templateName, templateData);
        
        // then
        verify(templateService).processTemplate(templateName, templateData);
        verify(sesClient).sendEmail(any(SendEmailRequest.class));
    }
    
    @ParameterizedTest(name = "Raw email sending: {0}")
    @MethodSource("rawEmailScenarios")
    void shouldHandleRawEmailScenarios(String scenario, EmailSendResult result, Class<? extends Throwable> expectedExceptionClass) {
        // given
        when(rawEmailSender.sendEmail(any(EmailRequest.class), any()))
            .thenReturn(result);
        
        // when/then
        if (expectedExceptionClass == null) {
            emailService.sendRawEmail(FROM, TO, createRawEmailContent());
            verify(rawEmailSender).sendEmail(any(EmailRequest.class), any());
        } else {
            assertThatThrownBy(() -> emailService.sendRawEmail(FROM, TO, createRawEmailContent()))
                .isInstanceOf(expectedExceptionClass);
        }
    }
    
    private static Stream<Arguments> rawEmailScenarios() {
        return Stream.of(
            Arguments.of(
                "Successful sending",
                EmailSendResult.builder().build(),
                null
            ),
            Arguments.of(
                "Failed sending",
                EmailSendResult.builder().exception(new RuntimeException("Send failed")).build(),
                SendEmailException.class
            )
        );
    }
    
    private MailContent createMailContent() {
        return MailContentImpl.builder()
            .subject("Test Subject")
            .htmlBody("<p>Test Body</p>")
            .textBody("Test Body")
            .build();
    }
    
    private RawEmailContent createRawEmailContent() {
        return RawEmailContent.builder()
            .subject("Test Subject")
            .textContent("Text content")
            .htmlContent("<p>HTML content</p>")
            .build();
    }
    
    @Test
    void shouldThrowExceptionWhenTemplateProcessingFails() {
        // given
        String templateName = "test-template";
        Map<String, String> templateData = Map.of("subject", "Test Subject");
        
        when(templateService.processTemplate(templateName, templateData))
            .thenThrow(new RuntimeException("Template processing failed"));
        
        // then
        assertThatThrownBy(() -> emailService.sendTemplatedEmail(FROM, TO, templateName, templateData))
            .isInstanceOf(SendEmailException.class)
            .hasMessageContaining("Failed to send templated email");
    }
    
    private static Stream<Arguments> emailExceptionScenarios() {
        return Stream.of(
            Arguments.of(new RuntimeException("SES error")),
            Arguments.of(new IllegalArgumentException("Invalid parameter")),
            Arguments.of(new NullPointerException("Null value"))
        );
    }
    
    @ParameterizedTest
    @MethodSource("emailExceptionScenarios")
    void shouldHandleVariousExceptionsWhenSendingEmail(RuntimeException exception) {
        // given
        when(sesClient.sendEmail(any(SendEmailRequest.class))).thenThrow(exception);
        
        // then
        assertThatThrownBy(() -> emailService.sendEmail(FROM, TO, createMailContent()))
            .isInstanceOf(SendEmailException.class)
            .hasCauseInstanceOf(exception.getClass());
    }
    
    
    @Test
    void shouldBuildCorrectSendEmailRequest() {
        // given
        when(sesClient.sendEmail(any(SendEmailRequest.class)))
            .thenReturn(SendEmailResponse.builder().messageId("test-id").build());
        MailContent content = createMailContent();
        ArgumentCaptor<SendEmailRequest> requestCaptor = ArgumentCaptor.forClass(SendEmailRequest.class);
        
        // when
        emailService.sendEmail(FROM, TO, CC, BCC, content);
        
        // then
        verify(sesClient).sendEmail(requestCaptor.capture());
        SendEmailRequest capturedRequest = requestCaptor.getValue();
        
        assertThat(capturedRequest.fromEmailAddress()).isEqualTo(FROM);
        assertThat(capturedRequest.destination().toAddresses()).containsExactlyElementsOf(TO);
        assertThat(capturedRequest.destination().ccAddresses()).containsExactlyElementsOf(CC);
        assertThat(capturedRequest.destination().bccAddresses()).containsExactlyElementsOf(BCC);
    }
    
    @Test
    void shouldHandleEmptyRecipientList() {
        // given
        when(sesClient.sendEmail(any(SendEmailRequest.class)))
            .thenReturn(SendEmailResponse.builder().messageId("test-id").build());
        MailContent content = createMailContent();
        
        // when
        emailService.sendEmail(FROM, List.of(), content);
        
        // then
        verify(sesClient).sendEmail(any(SendEmailRequest.class));
    }
}