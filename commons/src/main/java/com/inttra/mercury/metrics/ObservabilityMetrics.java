package com.inttra.mercury.metrics;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Builder
@AllArgsConstructor
@NoArgsConstructor
@Data
public class ObservabilityMetrics {

    @NotNull
    @NotEmpty
    private String solution;

    @NotNull
    @NotEmpty
    @JsonProperty("CN")
    private String cn;

    @NotNull
    @NotEmpty
    @JsonProperty("Env")
    private String environment;

    @NotNull
    @NotEmpty
    @JsonProperty("type")
    private String type;

    @NotNull
    @NotEmpty
    private String component;

    private List<String> tags;

    @JsonProperty("Message")
    private Map<String, Object> metrics;


    public static ObservabilityMetricsBuilder withConfig(ObservabilityMetricsReporterConfig config) {
        return ObservabilityMetrics.builder()
                .solution(config.getSolution())
                .cn(config.getCn())
                .environment(config.getEnvironment())
                .type(config.getMessageType())
                .component(config.getComponent())
                .tags(config.getTags());
    }
}
