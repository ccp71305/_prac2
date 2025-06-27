package com.inttra.mercury.metrics;

import com.codahale.metrics.*;
import com.codahale.metrics.Timer;
import com.inttra.mercury.client.ExternalServiceSSLClient;
import com.inttra.mercury.util.ResourceHelper;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;
import org.junit.Before;
import org.junit.Test;
import java.io.IOException;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.List;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;


public class ObservabilityMetricsReporterTest {
    private MetricRegistry registry;
    private ObservabilityMetricsReporterConfig config;
    private ExternalServiceSSLClient externalServiceSSLClient;
    private ObservabilityMetricsReporter reporter;

    @Before
    public void setUp() throws IOException {
        registry = new MetricRegistry();
        config = mock(ObservabilityMetricsReporterConfig.class);
        externalServiceSSLClient = mock(ExternalServiceSSLClient.class);

        when(config.getSolution()).thenReturn("solution");
        when(config.getCn()).thenReturn("cn");
        when(config.getEnvironment()).thenReturn("env");
        when(config.getMessageType()).thenReturn("messageType");
        when(config.getComponent()).thenReturn("component");
        when(config.getTags()).thenReturn(List.of("tag1", "value1"));
        when(config.getIncludes()).thenReturn((List.of(".*").stream().collect(Collectors.toSet())));
        when(config.getUrl()).thenReturn("http://localhost");
        when(config.getCertContent()).thenReturn(ResourceHelper.getResourceAsString("ssl/test-cert.pem"));
        when(config.getKeyContent()).thenReturn(ResourceHelper.getResourceAsString("ssl/test-key.pem"));
        when(config.getCertPassword()).thenReturn("testpassword");
        when(config.getConnectTimeout()).thenReturn(1000);
        when(config.getReadTimeout()).thenReturn(1000);
        when(config.getExternalServiceSSLClient()).thenReturn(externalServiceSSLClient);

        reporter = new ObservabilityMetricsReporter(registry, config);

    }

    @Test
    public void testReportRaw_SuccessfulPost() {
        // Prepare metrics
        SortedMap<String, Gauge<?>> gauges = new TreeMap<>();
        gauges.put("gauge1", () -> 1);
        SortedMap<String, Counter> counters = new TreeMap<>();
        counters.put("counter1", new Counter());
        SortedMap<String, Histogram> histograms = new TreeMap<>();
        histograms.put("hist1", new Histogram(new ExponentiallyDecayingReservoir()));
        SortedMap<String, Meter> meters = new TreeMap<>();
        meters.put("meter1", new Meter());
        SortedMap<String, Timer> timers = new TreeMap<>();
        timers.put("timer1", new Timer());

        Response response = mock(Response.class);
        when(response.getStatus()).thenReturn(200);
        when(externalServiceSSLClient.post(anyString(), any(), any(), any(MultivaluedMap.class), eq(Response.class))).thenReturn(response);

        reporter.reportRaw(gauges, counters, histograms, meters, timers);
        verify(externalServiceSSLClient, times(1)).post(anyString(), any(), any(), any(MultivaluedMap.class), eq(Response.class));
    }

    @Test
    public void testReportRaw_FailedPost_LogsError() {
        SortedMap<String, Gauge<?>> gauges = new TreeMap<>();
        SortedMap<String, Counter> counters = new TreeMap<>();
        SortedMap<String, Histogram> histograms = new TreeMap<>();
        SortedMap<String, Meter> meters = new TreeMap<>();
        SortedMap<String, Timer> timers = new TreeMap<>();

        Response response = mock(Response.class);
        when(response.getStatus()).thenReturn(500);
        when(response.readEntity(String.class)).thenReturn("error");
        when(externalServiceSSLClient.post(anyString(), any(), any(), any(MultivaluedMap.class), eq(Response.class))).thenReturn(response);

        reporter.reportRaw(gauges, counters, histograms, meters, timers);
        verify(externalServiceSSLClient, times(1)).post(anyString(), any(), any(), any(MultivaluedMap.class), eq(Response.class));
    }

    @Test
    public void testFilterMetrics_IncludeExcludePatterns() {
        // Setup include/exclude
        when(config.getIncludes()).thenReturn((List.of("^keep.*").stream().collect(Collectors.toSet())));
        when(config.getExcludes()).thenReturn((List.of(".*ignore$").stream().collect(Collectors.toSet())));
        ObservabilityMetricsReporter localReporter = new ObservabilityMetricsReporter(registry, config);

        SortedMap<String, Integer> metrics = new TreeMap<>();
        metrics.put("keepMetric", 1);
        metrics.put("ignoreMetric", 2);
        metrics.put("keepAndIgnore", 3);
        metrics.put("other", 4);

        // Only "keepMetric" should match include and not match exclude
        SortedMap<String, Integer> filtered = localReporter.filterMetrics(metrics);
        assertTrue(filtered.containsKey("keepMetric"));
        assertFalse(filtered.containsKey("ignoreMetric"));
        assertTrue(filtered.containsKey("keepAndIgnore"));
        assertFalse(filtered.containsKey("other"));
    }

    @Test
    public void testConstructor_InitializesFields() {
        ObservabilityMetricsReporter localReporter = new ObservabilityMetricsReporter(registry, config);
        assertNotNull(localReporter);
    }
}

