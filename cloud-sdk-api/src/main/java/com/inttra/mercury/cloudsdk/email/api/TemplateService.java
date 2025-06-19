package com.inttra.mercury.cloudsdk.email.api;

import java.util.Map;

public interface TemplateService {
    String processTemplate(String templateName, Map<String, String> templateData);
}
