package com.example.demo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;
import java.time.Instant;
/**
 * API Controller with real telemetry collection
 * 
 * Each endpoint measures:
 * ✔ REAL Latency (System.currentTimeMillis)
 * ✔ REAL CPU Usage (JVM/System level)
 * ✔ REAL Memory Usage (System level)
 * ✔ REAL Pod Name (from environment)
 * ✔ REAL Error status (actual exceptions/failures)
 */
@RestController
public class ApiController {

    private static final Logger logger = LoggerFactory.getLogger(ApiController.class);
    private final TelemetryService telemetryService;

    public ApiController(TelemetryService telemetryService) {
        this.telemetryService = telemetryService;
    }

    @GetMapping("/api/success")
    public Map<String, Object> success() {
        long startTime = System.currentTimeMillis();
        boolean error = false;

        try {
            // Simulate some processing
            Thread.sleep(50);

            logger.info("API /api/success called - operation completed successfully");

            long latency = System.currentTimeMillis() - startTime;
            telemetryService.recordTelemetry("/api/success", latency, error, startTime);

            double cpu = SystemMetrics.getCpuUsage();
            double memory = SystemMetrics.getMemoryUsage();
            String pod = SystemMetrics.getPodName();
            String eventType = SystemMetrics.determineEventType(error, latency);

            Map<String, Object> response = new LinkedHashMap<>();
           // response.put("timestamp", System.currentTimeMillis());
           response.put("timestamp", Instant.now().toString()); 
           response.put("service", "demo");
            response.put("event_type", eventType);
            response.put("cpu", (int) Math.round(cpu));
            response.put("memory", (int) Math.round(memory));
            response.put("latency", latency);
            response.put("error", error);
            response.put("endpoint", "/api/success");
            response.put("pod", pod);
            response.put("request_count", 1);
            response.put("restart_count", 0);
            return response;
        } catch (Exception e) {
            error = true;
            long latency = System.currentTimeMillis() - startTime;
            telemetryService.recordTelemetry("/api/success", latency, error, startTime);
            logger.error("Error in /api/success", e);
            return Map.of(
                "status", "error",
                "message", "Internal server error",
                "code", 500
            );
        }
    }

    @GetMapping("/api/fail")
    public Map<String, Object> fail(@RequestParam(name = "DB", required = false) String db) {
        long startTime = System.currentTimeMillis();
        boolean error = true;

        try {
            // Simulate database delay
            Thread.sleep(300);

            logger.warn("API /api/fail called - operation failed intentionally, DB param: {}", 
                db != null ? db : "not provided");

            long latency = System.currentTimeMillis() - startTime;
            telemetryService.recordTelemetry("/api/fail", latency, error, startTime);

            double cpu = SystemMetrics.getCpuUsage();
            double memory = SystemMetrics.getMemoryUsage();
            String pod = SystemMetrics.getPodName();
            String eventType = SystemMetrics.determineEventType(error, latency);

            Map<String, Object> response = new LinkedHashMap<>();
           // response.put("timestamp", System.currentTimeMillis());
           response.put("timestamp", Instant.now().toString());
            response.put("service", "demo");
            response.put("event_type", eventType);
            response.put("cpu", (int) Math.round(cpu));
            response.put("memory", (int) Math.round(memory));
            response.put("latency", latency);
            response.put("error", error);
            response.put("endpoint", "/api/fail");
            response.put("pod", pod);
            response.put("request_count", 1);
            response.put("restart_count", 0);
            return response;
        } catch (Exception e) {
            long latency = System.currentTimeMillis() - startTime;
            telemetryService.recordTelemetry("/api/fail", latency, error, startTime);
            logger.error("Error in /api/fail", e);
            return Map.of(
                "status", "error",
                "message", "Internal server error",
                "code", 500
            );
        }
    }

    @GetMapping("/api/health")
    public Map<String, Object> health() {
        long startTime = System.currentTimeMillis();
        boolean error = false;

        try {
            // Quick health check
            Thread.sleep(5);

            logger.debug("API /api/health called - health check performed");

            long latency = System.currentTimeMillis() - startTime;
            telemetryService.recordTelemetry("/api/health", latency, error, startTime);

            double cpu = SystemMetrics.getCpuUsage();
            double memory = SystemMetrics.getMemoryUsage();
            String pod = SystemMetrics.getPodName();
            String eventType = SystemMetrics.determineEventType(error, latency);

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("timestamp", Instant.now().toString());
           // response.put("timestamp", System.currentTimeMillis());
            response.put("service", "demo");
            response.put("event_type", eventType);
            response.put("cpu", (int) Math.round(cpu));
            response.put("memory", (int) Math.round(memory));
            response.put("latency", latency);
            response.put("error", error);
            response.put("endpoint", "/api/health");
            response.put("pod", pod);
            response.put("request_count", 1);
            response.put("restart_count", 0);
            return response;
        } catch (Exception e) {
            error = true;
            long latency = System.currentTimeMillis() - startTime;
            telemetryService.recordTelemetry("/api/health", latency, error, startTime);
            logger.error("Error in /api/health", e);
            return Map.of(
                "status", "error",
                "message", "Health check failed",
                "code", 500
            );
        }
    }

    @GetMapping("/api/latency")
    public Map<String, Object> latency() {
        long startTime = System.currentTimeMillis();
        boolean error = true;

        try {
            // Simulate high latency operation
            Thread.sleep(1200);

            logger.warn("API /api/latency called - high latency operation completed");

            long latency = System.currentTimeMillis() - startTime;
            telemetryService.recordTelemetry("/api/latency", latency, error, startTime);

            double cpu = SystemMetrics.getCpuUsage();
            double memory = SystemMetrics.getMemoryUsage();
            String pod = SystemMetrics.getPodName();
            String eventType = SystemMetrics.determineEventType(error, latency);

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("timestamp", Instant.now().toString());
          //  response.put("timestamp", System.currentTimeMillis());
            response.put("service", "demo");
            response.put("event_type", eventType);
            response.put("cpu", (int) Math.round(cpu));
            response.put("memory", (int) Math.round(memory));
            response.put("latency", latency);
            response.put("error", error);
            response.put("endpoint", "/api/latency");
            response.put("pod", pod);
            response.put("request_count", 1);
            response.put("restart_count", 0);
            return response;
        } catch (Exception e) {
            long latency = System.currentTimeMillis() - startTime;
            telemetryService.recordTelemetry("/api/latency", latency, error, startTime);
            logger.error("Error in /api/latency", e);
            return Map.of(
                "status", "error",
                "message", "Internal server error",
                "code", 500
            );
        }
    }

    /**
     * Test endpoint to show system metrics in real time
     */
    @GetMapping("/api/metrics")
    public Map<String, Object> metrics() {
        long startTime = System.currentTimeMillis();

        try {
            double cpu = SystemMetrics.getCpuUsage();
            double memory = SystemMetrics.getMemoryUsage();
            String pod = SystemMetrics.getPodName();

            long latency = System.currentTimeMillis() - startTime;
            telemetryService.recordTelemetry("/api/metrics", latency, false, startTime);

            return Map.of(
                "cpu_usage_percent", String.format("%.2f", cpu),
                "memory_usage_percent", String.format("%.2f", memory),
                "pod_name", pod,
                "latency_ms", latency,
                "timestamp", Instant.now().toString()
                //"timestamp", System.currentTimeMillis()
            );
        } catch (Exception e) {
            logger.error("Error in /api/metrics", e);
            return Map.of(
                "status", "error",
                "message", "Failed to retrieve metrics",
                "code", 500
            );
        }
    }
}