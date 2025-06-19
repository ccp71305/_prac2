package com.inttra.mercury.cloudsdk.email.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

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
