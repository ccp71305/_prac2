package com.inttra.mercury.cloudsdk.email.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * Represents an AWS JSON email template.
 *
 * <p>This class is used to model the structure of an email template in AWS SES (Simple Email Service).
 * It includes the source email address and the template definition, which contains the template name,
 * subject, HTML content, and plain text content.</p>
 *
 * <p>Key features:</p>
 * <ul>
 *   <li>Defines the source email address for the template.</li>
 *   <li>Encapsulates the template details such as name, subject, HTML part, and text part.</li>
 *   <li>Uses Jackson annotations for JSON serialization and deserialization.</li>
 * </ul>
 *
 * <p>Usage:</p>
 * <pre>
 * AwsJsonEmailTemplate emailTemplate = new AwsJsonEmailTemplate();
 * emailTemplate.setSource("example@example.com");
 * AwsJsonEmailTemplate.TemplateDefinition definition = new AwsJsonEmailTemplate.TemplateDefinition();
 * definition.setTemplateName("WelcomeTemplate");
 * definition.setSubjectPart("Welcome to our service!");
 * definition.setHtmlPart("<h1>Welcome!</h1>");
 * definition.setTextPart("Welcome to our service!");
 * emailTemplate.setTemplate(definition);
 * </pre>
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties
public class AwsJsonEmailTemplate {

    @JsonProperty("Source")
    private String source;

    @JsonProperty("Template")
    private TemplateDefinition template;

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TemplateDefinition {

        @JsonProperty("TemplateName")
        private String templateName;

        @JsonProperty("SubjectPart")
        private String subjectPart;

        @JsonProperty("HtmlPart")
        private String htmlPart;

        @JsonProperty("TextPart")
        private String textPart;
    }
}
