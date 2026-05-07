package com.example.demo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Service for recording telemetry with real metrics and sending to Event Hub
 */
@Service
public class TelemetryService {

    private static final Logger logger = LoggerFactory.getLogger(TelemetryService.class);

    private final String serviceName;
    private final EventHubPublisher eventHubPublisher;

    public TelemetryService(
            @Value("${spring.application.name:demo}") String serviceName,
            EventHubPublisher eventHubPublisher) {
        this.serviceName = serviceName;
        this.eventHubPublisher = eventHubPublisher;
    }

    /**
     * Record telemetry with real metrics
     * @param endpoint API endpoint that was called
     * @param latency Request latency in milliseconds (REAL)
     * @param error Whether the request failed (REAL)
     * @param startTime System time when request started (used to verify latency calculation)
     */
    public void recordTelemetry(String endpoint, long latency, boolean error, long startTime) {
        // Collect real system metrics
        double cpu = SystemMetrics.getCpuUsage();
        double memory = SystemMetrics.getMemoryUsage();
        String podName = SystemMetrics.getPodName();

        // Verify latency calculation
        if (startTime > 0) {
            long actualLatency = System.currentTimeMillis() - startTime;
            logger.debug("Latency: measured={} ms", actualLatency);
        }

        // Create ADX-compatible telemetry event
        SRETelemetryEvent event = new SRETelemetryEvent(
                serviceName,
                endpoint,
                latency,
                error,
                cpu,
                memory,
                podName
        );

        // Send to Event Hub for ADX ingestion
        eventHubPublisher.publishEvent(event);

        // Log the telemetry event
        logger.info(
            "telemetry_recorded endpoint={} latency_ms={} error={} cpu={:.2f}% memory={:.2f}% pod={} event_type={}",
            endpoint,
            latency,
            error,
            cpu,
            memory,
            podName,
            event.getEventType()
        );

        // Severity-based alerting
        if (error) {
            logger.error("❌ ERROR on endpoint {} - latency: {} ms, cpu: {:.2f}%, memory: {:.2f}%", 
                endpoint, latency, cpu, memory);
        } else if (latency > 1000) {
            logger.warn("⚠️  HIGH LATENCY on endpoint {} - {} ms (cpu: {:.2f}%, memory: {:.2f}%)", 
                endpoint, latency, cpu, memory);
        }
    }

    /**
     * Record telemetry with custom metrics (for testing)
     */
    public void recordTelemetryWithMetrics(String endpoint, long latency, boolean error, 
                                          double customCpu, double customMemory) {
        String podName = SystemMetrics.getPodName();

        SRETelemetryEvent event = new SRETelemetryEvent(
                serviceName,
                endpoint,
                latency,
                error,
                customCpu,
                customMemory,
                podName
        );

        eventHubPublisher.publishEvent(event);

        logger.info(
            "telemetry_recorded endpoint={} latency_ms={} error={} cpu={:.2f}% memory={:.2f}% pod={} event_type={}",
            endpoint,
            latency,
            error,
            customCpu,
            customMemory,
            podName,
            event.getEventType()
        );
    }
}