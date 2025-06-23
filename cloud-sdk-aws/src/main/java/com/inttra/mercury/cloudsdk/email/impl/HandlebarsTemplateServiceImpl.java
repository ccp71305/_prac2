package com.inttra.mercury.cloudsdk.email.impl;

import com.github.jknack.handlebars.Handlebars;
import com.github.jknack.handlebars.Template;
import com.google.inject.Singleton;
import com.inttra.mercury.cloudsdk.email.api.TemplateService;
import com.inttra.mercury.cloudsdk.email.exception.TemplateProcessingException;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


@Slf4j
@Singleton
/**
 * Implementation of the {@link TemplateService} interface using Handlebars for template processing.
 *
 * <p>This class provides functionality to process templates with dynamic data using the Handlebars library.
 * It includes caching of compiled templates to improve performance and reduce redundant compilation.</p>
 *
 * <p>Key features:</p>
 * <ul>
 *   <li>Processes templates with dynamic data.</li>
 *   <li>Caches compiled templates for reuse.</li>
 *   <li>Handles exceptions during template compilation and processing.</li>
 * </ul>
 *
 * <p>Usage:</p>
 * <pre>
 * TemplateService templateService = new HandlebarsTemplateServiceImpl();
 * String result = templateService.processTemplate("templateName", templateData);
 * </pre>
 *
 * <p>Note: This class is annotated with {@link Singleton} to ensure a single instance is used throughout the application.</p>
 */
public class HandlebarsTemplateServiceImpl implements TemplateService {
    private final Handlebars handlebars;
    private final Map<String, Template> templateCache;

    public HandlebarsTemplateServiceImpl() {
        this.handlebars = new Handlebars();
        this.templateCache = new ConcurrentHashMap<>();
    }

    /**
     * Processes a template by applying the provided data to it and returns the rendered content as a string.
     * The method uses a caching mechanism for compiled templates to enhance performance and reduce redundant compilations.
     *
     * @param templateName the name of the template to be processed
     * @param templateData a map containing key-value pairs of data to be applied to the template
     * @return the processed template content as a string
     * @throws TemplateProcessingException if the template processing or compilation fails
     */
    @Override
    public String processTemplate(String templateName, Map<String, String> templateData) {
        try {
            Template template = templateCache.computeIfAbsent(templateName, this::compileTemplate);
            return template.apply(templateData);
        } catch (IOException e) {
            log.error("Failed to process template: {}", templateName, e);
            throw new TemplateProcessingException("Failed to process template", e);
        }
    }

    /**
     * Compiles a Handlebars template given its name.
     *
     * @param templateName the name of the template to be compiled
     * @return the compiled template as a {@link Template} instance
     * @throws TemplateProcessingException if an error occurs during template compilation
     */
    private Template compileTemplate(String templateName) {
        try {
            return handlebars.compile(templateName);
        } catch (IOException e) {
            log.error("Failed to compile template: {}", templateName, e);
            throw new TemplateProcessingException("Template compilation failed", e);
        }
    }
}