package com.inttra.mercury.cloudsdk.email.legacy.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.inject.Singleton;
import com.inttra.mercury.cloudsdk.email.model.AwsJsonEmailTemplate;
import com.inttra.mercury.cloudsdk.email.model.HandlebarsEmailTemplate;
import lombok.extern.slf4j.Slf4j;

import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Existing implementation used in Inttra applications from email-sender library 
 * 
 * A loader class for managing email templates.
 *
 * <p>This class is responsible for loading email templates from JSON files located in the classpath
 * under the "templates" directory. It provides functionality to retrieve specific templates by name
 * and caches the loaded templates for efficient access.</p>
 *
 * <p>Key features:</p>
 * <ul>
 *   <li>Loads email templates from predefined or provided file names.</li>
 *   <li>Caches templates in a map for quick retrieval.</li>
 *   <li>Provides methods to retrieve templates by name.</li>
 *   <li>Logs warnings if a template file is missing or cannot be loaded.</li>
 * </ul>
 *
 * <p>Usage:</p>
 * <pre>
 * EmailTemplatesLoader loader = new EmailTemplatesLoader(List.of("Template1.json", "Template2.json"));
 * HandlebarsEmailTemplate template = loader.getTemplate("Template1");
 * </pre>
 */
@Slf4j
@Singleton
public class EmailTemplatesLoader {

    private Map<String, HandlebarsEmailTemplate> templates = new HashMap<>();

    public EmailTemplatesLoader() {
        loadEmailTemplates("ExampleTemplate.json");
        loadEmailTemplates("RequestAmendTemplate.json");
        loadEmailTemplates("PendingConfirmTemplate.json");
        loadEmailTemplates("DeclineReplaceTemplate.json");
        loadEmailTemplates("CancelTemplate.json");
        loadEmailTemplates("ResetPasswordEmailTemplate.json");
        loadEmailTemplates("ActivateUserEmailTemplate.json");
        loadEmailTemplates("MigrateUserEmailTemplate.json");
        loadEmailTemplates("ChangePasswordConfirmationEmailTemplate.json");
        loadEmailTemplates("MigrationConfirmationEmailTemplate.json");
        loadEmailTemplates("ValidationErrorTemplate.json");
        loadEmailTemplates("InternalErrorTemplate.json");
    }


    public EmailTemplatesLoader(final List<String> templates) {
        if(templates != null && !templates.isEmpty()) {
            templates.forEach(template -> loadEmailTemplates(template));
        }
    }

    public HandlebarsEmailTemplate getTemplate(String templateName) {
        HandlebarsEmailTemplate handlebarsEmailTemplate = templates.get(templateName);
        if (handlebarsEmailTemplate == null) {
            throw new IllegalArgumentException("Template not found: " + templateName);
        }
        return handlebarsEmailTemplate;
    }

    private void loadEmailTemplates(String fileName) {
        log.info("Loading templates from /templates under classpath {}", fileName);

        try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream("templates/" + fileName)) {
            ObjectMapper mapper = new ObjectMapper();
            AwsJsonEmailTemplate awsJsonEmailTemplate = mapper.readValue(inputStream, AwsJsonEmailTemplate.class);
            AwsJsonEmailTemplate.TemplateDefinition templateDefinition = awsJsonEmailTemplate.getTemplate();
            log.info("Adding template {} into template cache", fileName);
            addTemplate(HandlebarsEmailTemplate.builder()
                .templateName(templateDefinition.getTemplateName())
                .sourceTemplateExpression(awsJsonEmailTemplate.getSource())
                .subjectTemplateExpression(templateDefinition.getSubjectPart())
                .contentHtmlTemplateExpression(templateDefinition.getHtmlPart())
                .contentTextTemplateExpression(templateDefinition.getTextPart())
                .build());
        } catch (Exception e) {
            log.warn("Unable to find template {}", fileName);
        }
    }

    private void addTemplate(HandlebarsEmailTemplate template) {
        templates.put(template.getTemplateName(), template);
    }

}
