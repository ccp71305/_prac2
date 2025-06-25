package com.inttra.mercury.cloudsdk.email.api;

import java.util.Map;

/**
 * Interface for processing templates with dynamic data.
 *
 * <p>This interface defines a method for processing templates by substituting
 * placeholders with corresponding values from a data map. It is designed to
 * be implemented by classes that provide specific template processing logic.</p>
 *
 * <p>Key features:</p>
 * <ul>
 *   <li>Processes templates identified by a name.</li>
 *   <li>Substitutes placeholders in the template with values from a data map.</li>
 * </ul>
 *
 * <p>Usage:</p>
 * <pre>
 * TemplateService templateService = new HandlebarsTemplateServiceImpl();
 * String result = templateService.processTemplate("templateName", templateData);
 * </pre>
 */
public interface TemplateService {
    /**
     * Processes a template by substituting placeholders with the provided data.
     *
     * This method takes the name of a template and a map of key-value pairs,
     * where the keys correspond to placeholders in the template, and the values
     * are the replacements for those placeholders. The processed template string
     * is returned.
     *
     * @param templateName The name of the template to process. Must not be null or empty.
     * @param templateData A map of placeholder keys and their corresponding replacement values. Can be null or empty.
     * @return A string representing the processed template with placeholders substituted by the provided data.
     *         Returns null or an empty string if the template or processed data is unavailable.
     */
    String processTemplate(String templateName, Map<String, String> templateData);
}
