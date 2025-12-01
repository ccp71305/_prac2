package com.inttra.mercury.cloudsdk.email.impl;

import com.google.inject.AbstractModule;
import com.inttra.mercury.cloudsdk.email.api.MailContent;
import com.inttra.mercury.cloudsdk.email.api.TemplateService;
import com.inttra.mercury.cloudsdk.email.exception.SendEmailException;
import com.inttra.mercury.cloudsdk.email.legacy.api.EmailTemplatesLoader;
import com.inttra.mercury.cloudsdk.email.model.EmailSendResult;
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

import static org.junit.jupiter.api.Assertions.fail;
import com.github.jknack.handlebars.Template;
import com.inttra.mercury.cloudsdk.email.model.HandlebarsEmailTemplate;
import java.io.IOException;
import static org.mockito.Mockito.mock;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SesEmailServiceImplTest {
    
    @Mock
    private SesV2Client sesClient;
    @Mock
    private TemplateService templateService;
    @Mock
    private EmailTemplatesLoader emailTemplatesLoader;
    
    private SesEmailServiceImpl emailService;
    
    private static final String FROM = "sender@example.com";
    private static final List<String> TO = List.of("recipient@example.com");
    private static final List<String> CC = List.of("cc@example.com");
    private static final List<String> BCC = List.of("bcc@example.com");
    
    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        emailService = new SesEmailServiceImpl(sesClient, templateService, emailTemplatesLoader);
        
        // Create a test Guice module
        AbstractModule testModule = new AbstractModule() {
            @Override
            protected void configure() {
                bind(SesV2Client.class).toInstance(sesClient);
                bind(TemplateService.class).toInstance(templateService);
            }
        };
    }
    
    @Test
    void testSesClientInjection() {
        // Mock the response from the AWS client
        SendEmailResponse mockResponse = SendEmailResponse.builder()
            .messageId("test-message-id")
            .build();
        
        when(sesClient.sendEmail(any(SendEmailRequest.class))).thenReturn(mockResponse);
        
        // Call the method under test
        emailService.sendEmail("from@example.com", List.of("to@example.com"), createMailContent());
        
        // Verify that the AWS client was called with the correct parameters
        verify(sesClient, times(1)).sendEmail(any(SendEmailRequest.class));
    }
    
    private MailContent createMailContent() {
        return MailContentImpl.builder()
            .subject("Test Subject")
            .htmlBody("<p>Test Body</p>")
            .textBody("Test Body")
            .build();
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
        
        MailContent content = createMailContent();
        
        // when/then
        assertThatThrownBy(() -> emailService.sendEmail(FROM, List.of(), content))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Recipient email list cannot be null or empty");
    }
    
    @Test
    void shouldSendTemplateEmailWithHandlebarsTemplate() {
        // given
        String templateName = "test-template";
        List<String> toEmails = List.of("user1@example.com", "user2@example.com");
        Map<String, Object> vars = Map.of("key1", "value1", "key2", "value2");
        
        // Mock template objects
        HandlebarsEmailTemplate mockTemplate = mock(HandlebarsEmailTemplate.class);
        Template sourceTemplate = mock(Template.class);
        Template subjectTemplate = mock(Template.class);
        Template htmlTemplate = mock(Template.class);
        Template textTemplate = mock(Template.class);
        
        // Set up mocks
        when(emailTemplatesLoader.getTemplate(templateName)).thenReturn(mockTemplate);
        when(mockTemplate.getSource()).thenReturn(sourceTemplate);
        when(mockTemplate.getSubject()).thenReturn(subjectTemplate);
        when(mockTemplate.getContentHtml()).thenReturn(htmlTemplate);
        when(mockTemplate.getContentText()).thenReturn(textTemplate);
        
        try {
            when(sourceTemplate.apply(vars)).thenReturn("from@example.com");
            when(subjectTemplate.apply(vars)).thenReturn("Test Subject");
            when(htmlTemplate.apply(vars)).thenReturn("<p>HTML Content</p>");
            when(textTemplate.apply(vars)).thenReturn("Text Content");
        } catch (IOException e) {
            fail("Mock setup failed", e);
        }
        
        // Mock SES response 
        when(sesClient.sendEmail(any(SendEmailRequest.class)))
            .thenReturn(SendEmailResponse.builder().messageId("test-id").build());
        
        // when
        var result = emailService.sendTemplateEmail(templateName, toEmails, vars);
        
        // then
        verify(emailTemplatesLoader).getTemplate(templateName);
        verify(sesClient).sendEmail(any(SendEmailRequest.class));
        assertThat(result).isNotNull();
    }
    
    @Test
    void shouldHandleInvalidEmailsInTemplateEmail() {
        // given
        String templateName = "test-template";
        List<String> toEmails = List.of("valid@example.com", "invalid@");
        Map<String, Object> vars = Map.of("key1", "value1");
        
        // Mock template objects
        HandlebarsEmailTemplate mockTemplate = mock(HandlebarsEmailTemplate.class);
        Template sourceTemplate = mock(Template.class);
        Template subjectTemplate = mock(Template.class);
        Template htmlTemplate = mock(Template.class);
        Template textTemplate = mock(Template.class);
        
        // Set up mocks
        when(emailTemplatesLoader.getTemplate(templateName)).thenReturn(mockTemplate);
        when(mockTemplate.getSource()).thenReturn(sourceTemplate);
        when(mockTemplate.getSubject()).thenReturn(subjectTemplate);
        when(mockTemplate.getContentHtml()).thenReturn(htmlTemplate);
        when(mockTemplate.getContentText()).thenReturn(textTemplate);
        
        try {
            when(sourceTemplate.apply(vars)).thenReturn("from@example.com");
            when(subjectTemplate.apply(vars)).thenReturn("Test Subject");
            when(htmlTemplate.apply(vars)).thenReturn("<p>HTML Content</p>");
            when(textTemplate.apply(vars)).thenReturn("Text Content");
        } catch (IOException e) {
            fail("Mock setup failed", e);
        }
        
        // Mock email sending
        when(sesClient.sendEmail(any(SendEmailRequest.class)))
            .thenReturn(SendEmailResponse.builder().messageId("test-id").build());
        
        // when
        var result = emailService.sendTemplateEmail(templateName, toEmails, vars);
        
        // then
        // Capture the request to verify only valid email was used
        ArgumentCaptor<SendEmailRequest> requestCaptor = ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(sesClient).sendEmail(requestCaptor.capture());
        
        // Verify that only valid email is included
        SendEmailRequest capturedRequest = requestCaptor.getValue();
        assertThat(capturedRequest.destination().toAddresses())
            .containsExactly("valid@example.com")
            .doesNotContain("invalid@");
    }
    
    @Test
    void shouldHandleCommaJoinedEmails() {
        // given
        String templateName = "test-template";
        List<String> toEmails = List.of("user1@example.com,user2@example.com");
        Map<String, Object> vars = Map.of("key1", "value1");
        
        // Mock template objects
        HandlebarsEmailTemplate mockTemplate = mock(HandlebarsEmailTemplate.class);
        Template sourceTemplate = mock(Template.class);
        Template subjectTemplate = mock(Template.class);
        Template htmlTemplate = mock(Template.class);
        Template textTemplate = mock(Template.class);
        
        // Set up mocks
        when(emailTemplatesLoader.getTemplate(templateName)).thenReturn(mockTemplate);
        when(mockTemplate.getSource()).thenReturn(sourceTemplate);
        when(mockTemplate.getSubject()).thenReturn(subjectTemplate);
        when(mockTemplate.getContentHtml()).thenReturn(htmlTemplate);
        when(mockTemplate.getContentText()).thenReturn(textTemplate);
        
        try {
            when(sourceTemplate.apply(vars)).thenReturn("from@example.com");
            when(subjectTemplate.apply(vars)).thenReturn("Test Subject");
            when(htmlTemplate.apply(vars)).thenReturn("<p>HTML Content</p>");
            when(textTemplate.apply(vars)).thenReturn("Text Content");
        } catch (IOException e) {
            fail("Mock setup failed", e);
        }
        
        // Mock email sending
        when(sesClient.sendEmail(any(SendEmailRequest.class)))
            .thenReturn(SendEmailResponse.builder().messageId("test-id").build());
        
        // when
        var result = emailService.sendTemplateEmail(templateName, toEmails, vars);
        
        // then
        // Capture the request to verify emails were properly split
        ArgumentCaptor<SendEmailRequest> requestCaptor = ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(sesClient).sendEmail(requestCaptor.capture());
        
        // Verify that the comma-joined emails were properly split
        SendEmailRequest capturedRequest = requestCaptor.getValue();
        assertThat(capturedRequest.destination().toAddresses())
            .containsExactlyInAnyOrder("user1@example.com", "user2@example.com");
    }
    
    @Test
    void shouldHandleEmptyTemplateVariables() {
        // given
        String templateName = "test-template";
        List<String> toEmails = List.of("user@example.com");
        Map<String, Object> vars = Map.of(); // Empty template variables
        
        HandlebarsEmailTemplate mockTemplate = mock(HandlebarsEmailTemplate.class);
        Template sourceTemplate = mock(Template.class);
        Template subjectTemplate = mock(Template.class);
        Template htmlTemplate = mock(Template.class);
        Template textTemplate = mock(Template.class);
        
        when(emailTemplatesLoader.getTemplate(templateName)).thenReturn(mockTemplate);
        when(mockTemplate.getSource()).thenReturn(sourceTemplate);
        when(mockTemplate.getSubject()).thenReturn(subjectTemplate);
        when(mockTemplate.getContentHtml()).thenReturn(htmlTemplate);
        when(mockTemplate.getContentText()).thenReturn(textTemplate);
        
        try {
            // Use empty map for vars
            when(sourceTemplate.apply(vars)).thenReturn("from@example.com");
            when(subjectTemplate.apply(vars)).thenReturn("Test Subject");
            when(htmlTemplate.apply(vars)).thenReturn("<p>HTML Content</p>");
            when(textTemplate.apply(vars)).thenReturn("Text Content");
        } catch (IOException e) {
            fail("Mock setup failed", e);
        }
        
        when(sesClient.sendEmail(any(SendEmailRequest.class)))
            .thenReturn(SendEmailResponse.builder().messageId("test-id").build());
        
        // when
        var result = emailService.sendTemplateEmail(templateName, toEmails, vars);
        
        // then
        verify(emailTemplatesLoader).getTemplate(templateName);
        verify(sesClient).sendEmail(any(SendEmailRequest.class));
        assertThat(result).isNotNull();
    }
    
    @Test
    void shouldHandleMaximumRecipients() {
        // given
        String templateName = "test-template";
        List<String> toEmails = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            toEmails.add("user" + i + "@example.com");
        }
        Map<String, Object> vars = Map.of("key1", "value1");
        
        HandlebarsEmailTemplate mockTemplate = mock(HandlebarsEmailTemplate.class);
        Template sourceTemplate = mock(Template.class);
        Template subjectTemplate = mock(Template.class);
        Template htmlTemplate = mock(Template.class);
        Template textTemplate = mock(Template.class);
        
        when(emailTemplatesLoader.getTemplate(templateName)).thenReturn(mockTemplate);
        when(mockTemplate.getSource()).thenReturn(sourceTemplate);
        when(mockTemplate.getSubject()).thenReturn(subjectTemplate);
        when(mockTemplate.getContentHtml()).thenReturn(htmlTemplate);
        when(mockTemplate.getContentText()).thenReturn(textTemplate);
        
        try {
            // Use empty map for vars
            when(sourceTemplate.apply(vars)).thenReturn("from@example.com");
            when(subjectTemplate.apply(vars)).thenReturn("Test Subject");
            when(htmlTemplate.apply(vars)).thenReturn("<p>HTML Content</p>");
            when(textTemplate.apply(vars)).thenReturn("Text Content");
        } catch (IOException e) {
            fail("Mock setup failed", e);
        }
        
        when(sesClient.sendEmail(any(SendEmailRequest.class)))
            .thenReturn(SendEmailResponse.builder().messageId("test-id").build());
        
        // when
        var result = emailService.sendTemplateEmail(templateName, toEmails, vars);
        
        // then
        verify(emailTemplatesLoader).getTemplate(templateName);
        verify(sesClient).sendEmail(any(SendEmailRequest.class));
        assertThat(result).isNotNull();
    }
    
    @Test
    void shouldSplitEmailsIntoBatchesWhenExceedingMaximumRecipients() {
        // given
        String templateName = "test-template";
        List<String> toEmails = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            toEmails.add("user" + i + "@example.com");
        }
        Map<String, Object> vars = Map.of("key1", "value1");
        
        HandlebarsEmailTemplate mockTemplate = mock(HandlebarsEmailTemplate.class);
        Template sourceTemplate = mock(Template.class);
        Template subjectTemplate = mock(Template.class);
        Template htmlTemplate = mock(Template.class);
        Template textTemplate = mock(Template.class);
        
        when(emailTemplatesLoader.getTemplate(templateName)).thenReturn(mockTemplate);
        when(mockTemplate.getSource()).thenReturn(sourceTemplate);
        when(mockTemplate.getSubject()).thenReturn(subjectTemplate);
        when(mockTemplate.getContentHtml()).thenReturn(htmlTemplate);
        when(mockTemplate.getContentText()).thenReturn(textTemplate);
        
        try {
            // Use empty map for vars
            when(sourceTemplate.apply(vars)).thenReturn("from@example.com");
            when(subjectTemplate.apply(vars)).thenReturn("Test Subject");
            when(htmlTemplate.apply(vars)).thenReturn("<p>HTML Content</p>");
            when(textTemplate.apply(vars)).thenReturn("Text Content");
        } catch (IOException e) {
            fail("Mock setup failed", e);
        }
        
        when(sesClient.sendEmail(any(SendEmailRequest.class)))
            .thenReturn(SendEmailResponse.builder().messageId("test-id").build());
        
        // when
        var result = emailService.sendTemplateEmail(templateName, toEmails, vars);
        
        // then
        verify(emailTemplatesLoader).getTemplate(templateName);
        verify(sesClient, times(2)).sendEmail(any(SendEmailRequest.class));
        assertThat(result).isNotNull();
    }
    
    @Test
    void shouldThrowExceptionForInvalidTemplateName() {
        // given
        String templateName = "invalid-template";
        List<String> toEmails = List.of("user@example.com");
        Map<String, Object> vars = Map.of("key1", "value1");
        
        RuntimeException originalException = new RuntimeException("Template not found");
        when(emailTemplatesLoader.getTemplate(templateName))
            .thenThrow(originalException);
        
        // when
        var resultCollector = emailService.sendTemplateEmail(templateName, toEmails, vars);
        
        // then - verify failure is captured in the result
        assertThat(resultCollector.getFailedEmailList()).hasSize(1);
        assertThat(resultCollector.getFailedEmailList().get(0).getException())
            .isInstanceOf(SendEmailException.class)
            .hasMessageContaining("Failed to send template email")
            .hasCause(originalException);
    }
    
    @Test
    void shouldThrowExceptionForNullEmailList() {
        // given
        String templateName = "test-template";
        Map<String, Object> vars = Map.of("key1", "value1");
        
        // when
        var resultCollector = emailService.sendTemplateEmail(templateName, null, vars);
        
        // then - verify failure is captured in the result
        assertThat(resultCollector.getFailedEmailList()).hasSize(1);
        assertThat(resultCollector.getFailedEmailList().get(0).getException())
            .isInstanceOf(SendEmailException.class)
            .hasMessageContaining("Failed to send template email")
            .hasCauseInstanceOf(IllegalArgumentException.class);
    }
    static Stream<Arguments> bodyScenarios() {
        return Stream.of(
            Arguments.of(null, null, false, false),
            Arguments.of("<p>HTML</p>", null, true, false),
            Arguments.of(null, "Text", false, true),
            Arguments.of("<p>HTML</p>", "Text", true, true)
        );
    }

    @ParameterizedTest
    @MethodSource("bodyScenarios")
    void shouldBuildEmailContentCorrectly(String htmlBody, String textBody, boolean expectHtml, boolean expectText) throws Exception {
        // Arrange
        MailContent content = MailContentImpl.builder()
            .subject("Test Subject")
            .htmlBody(htmlBody)
            .textBody(textBody)
            .build();
        SesEmailServiceImpl service = new SesEmailServiceImpl(sesClient, templateService, emailTemplatesLoader);

        // Act
        var method = service.getClass().getDeclaredMethod("buildEmailContent", MailContent.class);
        method.setAccessible(true);
        var emailContent = method.invoke(service, content);

        // Assert
        var simple = (software.amazon.awssdk.services.sesv2.model.Message) ((software.amazon.awssdk.services.sesv2.model.EmailContent) emailContent).simple();
        var body = simple.body();
        if (expectHtml) {
            assertThat(body.html()).isNotNull();
            assertThat(body.html().data()).isEqualTo(htmlBody);
        } else {
            assertThat(body.html()).isNull();
        }
        if (expectText) {
            assertThat(body.text()).isNotNull();
            assertThat(body.text().data()).isEqualTo(textBody);
        } else {
            assertThat(body.text()).isNull();
        }
    }
}