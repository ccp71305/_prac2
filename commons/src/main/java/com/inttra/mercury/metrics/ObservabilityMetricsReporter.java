package com.inttra.mercury.metrics;

import com.codahale.metrics.Counter;
import com.codahale.metrics.Gauge;
import com.codahale.metrics.Histogram;
import com.codahale.metrics.Meter;
import com.codahale.metrics.MetricFilter;
import com.codahale.metrics.MetricRegistry;
import com.codahale.metrics.ScheduledReporter;
import com.codahale.metrics.Timer;
import com.inttra.mercury.client.ExternalServiceSSLClient;
import com.inttra.mercury.util.JsonSupport;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.MultivaluedMap;
import lombok.extern.slf4j.Slf4j;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.stream.Collectors;


/**
 * ObservabilityMetricsReporter is a custom Dropwizard ScheduledReporter implementation that
 * periodically collects application metrics and reports them to an external observability API endpoint.
 * <p>
 * This reporter supports filtering metrics by name using configurable include and exclude regex patterns.
 * It builds a payload containing filtered metrics and relevant metadata (solution, environment, component, etc.),
 * and sends it as a JSON POST request to the configured endpoint using a secure HTTP client.
 * <p>
 * Usage:
 * <ul>
 *   <li>Configure include/exclude patterns, endpoint URL, and authentication in ObservabilityMetricsReporterConfig.</li>
 *   <li>Register this reporter with a Dropwizard MetricRegistry.</li>
 * </ul>
 *
 * Thread safety: This class is thread-safe as required by ScheduledReporter.
 */
@Slf4j
public class ObservabilityMetricsReporter extends ScheduledReporter {
    private final ExternalServiceSSLClient externalServiceClient;
    private final ObservabilityMetricsReporterConfig config;

    private final Set<Pattern> includePatterns;
    private final Set<Pattern> excludePatterns;

    private final MultivaluedMap<String, Object> HEADERS;

    /**
     * Constructs an ObservabilityMetricsReporter with the specified MetricRegistry and configuration.
     *
     * @param registry the MetricRegistry to report metrics from
     * @param config   the configuration for this reporter, including endpoint URL, authentication, and filtering patterns
     */
    public ObservabilityMetricsReporter(MetricRegistry registry, ObservabilityMetricsReporterConfig config) {
        super(registry, "observability-metrics-reporter", MetricFilter.ALL, TimeUnit.SECONDS, TimeUnit.SECONDS);
        this.config = config;
        this.externalServiceClient = config.getExternalServiceSSLClient();
        this.includePatterns = config.getIncludes() != null
                ? config.getIncludes().stream().map(Pattern::compile).collect(Collectors.toSet())
                : Set.of();
        this.excludePatterns = config.getExcludes() != null
                ? config.getExcludes().stream().map(Pattern::compile).collect(Collectors.toSet())
                : Set.of();
        HEADERS = getHeaders();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Override
    public void report(SortedMap<String, Gauge> gauges,
                       SortedMap<String, Counter> counters,
                       SortedMap<String, Histogram> histograms,
                       SortedMap<String, Meter> meters,
                       SortedMap<String, Timer> timers) {
        // Delegate to the parameterized method
        reportRaw((SortedMap<String, Gauge<?>>) (SortedMap) gauges, counters, histograms, meters, timers);
    }

    /**
     * Reports the provided metrics to an external observability API endpoint.
     * <p>
     * This method builds a payload containing filtered metrics (gauges, counters, histograms, meters, timers),
     * along with solution, environment, and component metadata. The payload is then sent as a JSON POST request
     * to the configured external service endpoint. If the request fails (non-200/201 status), an error is logged.
     * </p>
     *
     * @param gauges      the map of gauge metrics to report
     * @param counters    the map of counter metrics to report
     * @param histograms  the map of histogram metrics to report
     * @param meters      the map of meter metrics to report
     * @param timers      the map of timer metrics to report
     */
    // Parameterized implementation
    public void reportRaw(SortedMap<String, Gauge<?>> gauges,
                          SortedMap<String, Counter> counters,
                          SortedMap<String, Histogram> histograms,
                          SortedMap<String, Meter> meters,
                          SortedMap<String, Timer> timers) {
        try {
            // Build the metrics payload with metadata and filtered metrics
            ObservabilityMetrics payload = ObservabilityMetrics.withConfig(config)
                    .metrics(Map.of(
                            "gauges", filterMetrics(gauges),
                            "counters", filterMetrics(counters),
                            "histograms", filterMetrics(histograms),
                            "meters", filterMetrics(meters),
                            "timers", filterMetrics(timers)
                    ))
                    .build();

            log.debug("Observability Metrics Payload for component {} : {} ", config.getComponent(), JsonSupport.toJsonString(payload));
            // Send the payload as a POST request to the external service
            try (Response response = externalServiceClient.post(
                    config.getUrl(),
                    Entity.entity(payload, MediaType.APPLICATION_JSON),
                    null,
                    HEADERS,
                    Response.class)) {
                // Check for unsuccessful HTTP status codes and log errors
                if (response.getStatus() != 200 && response.getStatus() != 201) {
                    log.error("Failed to post metrics to external API HTTP status: {}, response: {}", response.getStatus(), response.readEntity(String.class));
                }
            }
        } catch (Exception e) {
            // Log any exceptions that occur during reporting
            log.error("Failed to report metrics to external API", e);
        }
    }

    /**
     * Builds and returns a MultivaluedMap containing HTTP headers for the metrics POST request.
     */
    private MultivaluedMap<String, Object> getHeaders() {
        MultivaluedMap<String, Object> headers = new MultivaluedHashMap<>();
        headers.add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON);
        headers.add(HttpHeaders.ACCEPT, "*/*");
        headers.add(HttpHeaders.ACCEPT_ENCODING, List.of("gzip", "deflate"));
        headers.add(HttpHeaders.ACCEPT_LANGUAGE, "en");
        return headers;
    }

    /**
     * Filters the provided metrics map based on include and exclude regex patterns.
     * <p>
     * Only metrics whose names match at least one pattern in {@code includePatterns} (if any are defined)
     * and do not match any pattern in {@code excludePatterns} will be included in the result.
     * </p>
     *
     * @param metrics the original metrics map to filter
     * @param <T>     the type of the metric value
     * @return a new SortedMap containing only the metrics that match the filter criteria
     */
    <T> SortedMap<String, T> filterMetrics(SortedMap<String, T> metrics) {
        // Stream over the entries of the metrics map
        return metrics.entrySet().stream()
                // If includePatterns is empty, include all; otherwise, include only if any pattern matches the key
                .filter(e -> includePatterns.isEmpty() || includePatterns.stream().anyMatch(p -> p.matcher(e.getKey()).matches()))
                // Exclude any entry whose key matches any pattern in excludePatterns
                .filter(e -> excludePatterns.stream().noneMatch(p -> p.matcher(e.getKey()).matches()))
                // Collect the filtered entries back into a new TreeMap to maintain sorted order
                .collect(Collectors.toMap(
                        Map.Entry::getKey, // key mapper
                        Map.Entry::getValue, // value mapper
                        (a, b) -> a, // merge function (should not occur)
                        java.util.TreeMap::new // map supplier
                ));
    }
}
