package com.inttra.mercury.metrics;

import com.codahale.metrics.MetricRegistry;
import com.codahale.metrics.ScheduledReporter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonTypeName;
import com.inttra.mercury.client.ExternalServiceClient;
import com.inttra.mercury.client.ExternalServiceSSLClient;
import io.dropwizard.metrics.common.BaseReporterFactory;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@JsonTypeName("observability-metrics")
public class ObservabilityMetricsReporterConfig extends BaseReporterFactory {

    @Valid
    @NotEmpty
    private String url;

    @Valid
    @NotEmpty
    private String certPassword;

    @Valid
    @NotEmpty
    private String certContent;

    @Valid
    @NotEmpty
    private String keyContent;

    @Builder.Default
    private int connectTimeout = 5000; // 5 seconds

    @Builder.Default
    private int readTimeout = 5000; // 5 seconds

    @Builder.Default
    private String solution = "aws-inttra"; // do not change this.  Used for Observability routing.

    @Builder.Default
    private String cn = "observability-monitoring-inttra"; // do not change this.  Used for Observability routing.

    @Builder.Default
    private String messageType = "metrics"; // do not change this.  Used for Observability routing.

    @Builder.Default
    private String environment = "integration";

    @Builder.Default
    private String component = "networks";

    private List<String> tags;

    @JsonIgnore
    @Override
    public ScheduledReporter build(MetricRegistry registry) {
        return new ObservabilityMetricsReporter(registry, this);
    }

    @JsonIgnore
    public ExternalServiceSSLClient getExternalServiceSSLClient() {
        return new ExternalServiceSSLClient(certContent, keyContent, certPassword, connectTimeout, readTimeout);
    }
}
