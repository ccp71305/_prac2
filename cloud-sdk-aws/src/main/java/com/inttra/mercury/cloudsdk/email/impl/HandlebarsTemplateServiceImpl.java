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
public class HandlebarsTemplateServiceImpl implements TemplateService {
    private final Handlebars handlebars;
    private final Map<String, Template> templateCache;

    public HandlebarsTemplateServiceImpl() {
        this.handlebars = new Handlebars();
        this.templateCache = new ConcurrentHashMap<>();
    }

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

    private Template compileTemplate(String templateName) {
        try {
            return handlebars.compile(templateName);
        } catch (IOException e) {
            log.error("Failed to compile template: {}", templateName, e);
            throw new TemplateProcessingException("Template compilation failed", e);
        }
    }
}