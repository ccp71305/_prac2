
package com.inttra.mercury.cloudsdk.email.legacy.api;

import com.github.jknack.handlebars.Template;
import com.inttra.mercury.cloudsdk.email.legacy.model.EmailMessage;
import com.inttra.mercury.cloudsdk.email.model.HandlebarsEmailTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import com.inttra.mercury.cloudsdk.email.model.EmailRequest;
import com.inttra.mercury.cloudsdk.email.model.EmailSendResult;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.io.IOException;
import java.util.*;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class HandlebarsTemplateEmailSenderTest {
    
    @Mock
    private SimpleEmailSender simpleEmailSender;
    @Mock
    private RawEmailSender rawEmailSender;
    @Mock
    private EmailTemplatesLoader emailTemplatesLoader;
    @Mock
    private Template template;
    
    private HandlebarsTemplateEmailSender emailSender;
    private HandlebarsEmailTemplate mockEmailTemplate;
    
    @BeforeEach
    void setUp() throws IOException {
        emailSender = new HandlebarsTemplateEmailSender(simpleEmailSender, rawEmailSender, emailTemplatesLoader);
        
    }
    
    @Nested
    @DisplayName("Email Address Validation Tests")
    class EmailAddressValidationTests {
        // Email validation tests remain unchanged
        @ParameterizedTest
        @ValueSource(strings = {
            "valid@example.com",
            "user.name@domain.com",
            "user+label@domain.com"
        })
        void shouldAcceptValidEmailAddresses(String email) {
            List<String> result = emailSender.filterInvalidAddress(List.of(email));
            assertThat(result)
                .hasSize(1)
                .contains(email);
        }
        
        @ParameterizedTest
        @ValueSource(strings = {
            "@domain.com",
            "user@.com",
            "user name@domain.com"
        })
        void shouldFilterOutInvalidEmailAddresses(String email) {
            List<String> result = emailSender.filterInvalidAddress(List.of(email));
            assertThat(result).isEmpty();
        }
    }
    
    @Test
    void shouldAcceptEmailsWithoutCompleteTopLevelDomain() {
        String email = "invalid@email";
        List<String> result = emailSender.filterInvalidAddress(List.of(email));
        assertThat(result).containsExactly(email);
    }
    
    @Nested
    @DisplayName("Email Batch Processing Tests")
    class EmailBatchProcessingTests {
        
        @ParameterizedTest
        @MethodSource("com.inttra.mercury.cloudsdk.email.legacy.api.HandlebarsTemplateEmailSenderTest#emailBatchesProvider")
        void shouldSplitEmailsIntoCorrectBatches(List<String> emails, int expectedBatches) throws IOException {
            // Arrange
            String templateName = "test-template";
            Map<String, Object> vars = new HashMap<>();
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
            
            when(sourceTemplate.apply(vars)).thenReturn("source content");
            when(subjectTemplate.apply(vars)).thenReturn("subject content");
            when(htmlTemplate.apply(vars)).thenReturn("html content");
            when(textTemplate.apply(vars)).thenReturn("text content");
            
            EmailSendResult mockResult = new EmailSendResult(
                "test-id",
                "test@example.com",
                null,
                EmailRequest.builder()
                    .source("source content")
                    .subject("subject content")
                    .contentHtml("html content")
                    .contentText("text content")
                    .build()
            );
            
            when(rawEmailSender.sendEmail(any(EmailRequest.class), any())).thenReturn(mockResult);
            
            // Act
            EmailResultCollector<EmailSendResult> result = emailSender.sendTemplateEmail(templateName, emails, vars);
            
            // Assert
            verify(rawEmailSender, times(expectedBatches)).sendEmail(any(EmailRequest.class), any());
        }
        
        @Test
        void shouldHandleCommaSeparatedEmailsInTemplateEmail() throws IOException {
            // Arrange
            String templateName = "test-template";
            List<String> emails = Arrays.asList("user1@example.com,user2@example.com", "user3@example.com");
            Map<String, Object> vars = new HashMap<>();
            
            HandlebarsEmailTemplate mockTemplate = mock(HandlebarsEmailTemplate.class);
            Template sourceTemplate = mock(Template.class);
            Template subjectTemplate = mock(Template.class);
            Template htmlTemplate = mock(Template.class);
            Template textTemplate = mock(Template.class);
            
            // Setup template loader mock
            when(emailTemplatesLoader.getTemplate(templateName)).thenReturn(mockTemplate);
            
            // Setup template content mocks
            when(mockTemplate.getSource()).thenReturn(sourceTemplate);
            when(mockTemplate.getSubject()).thenReturn(subjectTemplate);
            when(mockTemplate.getContentHtml()).thenReturn(htmlTemplate);
            when(mockTemplate.getContentText()).thenReturn(textTemplate);
            
            // Setup template evaluation mocks with specific values
            when(sourceTemplate.apply(vars)).thenReturn("test-source");
            when(subjectTemplate.apply(vars)).thenReturn("test-subject");
            when(htmlTemplate.apply(vars)).thenReturn("test-html-content");
            when(textTemplate.apply(vars)).thenReturn("test-text-content");
            
            // Setup email send result
            EmailSendResult mockResult = new EmailSendResult(
                "test-id",
                null, // we don't need emailAddress for this test
                null, // no exception
                EmailRequest.builder()
                    .source("test-source")
                    .subject("test-subject")
                    .contentHtml("test-html-content")
                    .contentText("test-text-content")
                    .build()
            );
            
            when(rawEmailSender.sendEmail(any(EmailRequest.class), eq(vars))).thenReturn(mockResult);
            
            // Act
            EmailResultCollector<EmailSendResult> result = emailSender.sendTemplateEmail(templateName, emails, vars);
            
            // Assert
            ArgumentCaptor<EmailRequest> requestCaptor = ArgumentCaptor.forClass(EmailRequest.class);
            verify(rawEmailSender).sendEmail(requestCaptor.capture(), eq(vars));
            
            List<String> capturedEmails = requestCaptor.getValue().getToEmail();
            assertThat(capturedEmails)
                .hasSize(3)
                .containsExactlyInAnyOrder("user1@example.com", "user2@example.com", "user3@example.com");
        }
        
    }
    
    
    @Nested
    @DisplayName("Template Processing Tests")
    class TemplateProcessingTests {
        
        @Test
        void shouldGenerateEmailWithCorrectContent() throws IOException {
            // Arrange
            String templateName = "test-template";
            String toEmail = "test@example.com";
            String toName = "Test User";
            Map<String, Object> vars = new HashMap<>();
            vars.put("name", "Test");
            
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
            
            when(sourceTemplate.apply(vars)).thenReturn("source content");
            when(subjectTemplate.apply(vars)).thenReturn("subject content");
            when(htmlTemplate.apply(vars)).thenReturn("html content");
            when(textTemplate.apply(vars)).thenReturn("text content");
            
            // Act
            EmailMessage result = emailSender.generateEmail(templateName, toEmail, toName, vars);
            
            // Assert
            assertThat(result)
                .satisfies(email -> {
                    assertThat(email.getToEmail()).containsExactly(toEmail);
                    assertThat(email.getSource()).isEqualTo("source content");
                    assertThat(email.getSubject()).isEqualTo("subject content");
                    assertThat(email.getContentHtml()).isEqualTo("html content");
                    assertThat(email.getContentText()).isEqualTo("text content");
                });
        }
        
        @Test
        void shouldHandleNullTemplateFields() {
            // Arrange
            String templateName = "test-template";
            HandlebarsEmailTemplate mockTemplate = mock(HandlebarsEmailTemplate.class);
            when(emailTemplatesLoader.getTemplate(templateName)).thenReturn(mockTemplate);
            when(mockTemplate.getSource()).thenReturn(null);
            when(mockTemplate.getSubject()).thenReturn(null);
            when(mockTemplate.getContentHtml()).thenReturn(null);
            when(mockTemplate.getContentText()).thenReturn(null);
            
            // Act
            EmailMessage result = emailSender.generateEmail(templateName, "test@example.com", "Test", new HashMap<>());
            
            // Assert
            assertThat(result.getSource()).isNull();
            assertThat(result.getSubject()).isNull();
            assertThat(result.getContentHtml()).isNull();
            assertThat(result.getContentText()).isNull();
        }
    }
    
    
    static Stream<Arguments> emailBatchesProvider() {
        return Stream.of(
            Arguments.of(generateEmails(20), 1),
            Arguments.of(generateEmails(41), 2),
            Arguments.of(generateEmails(80), 2),
            Arguments.of(generateEmails(120), 3)
        );
    }
    
    private static List<String> generateEmails(int count) {
        List<String> emails = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            emails.add("user" + i + "@example.com");
        }
        return emails;
    }
}