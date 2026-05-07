package com.example.demo;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.time.format.DateTimeFormatter;

/**
 * Model matching ADX SRETelemetry table schema for Event Hub ingestion
 * 
 * Produces JSON format:
 * {
 *   "timestamp":"2026-04-30T10:00:00Z",
 *   "service":"payment-service",
 *   "event_type":"latency",
 *   "cpu":85,
 *   "memory":78,
 *   "latency":1200,
 *   "error":false,
 *   "endpoint":"/api/pay",
 *   "pod":"pod-1",
 *   "request_count":1,
 *   "restart_count":0
 * }
 */
public class SRETelemetryEvent {
    
    @JsonProperty("timestamp")
    private String timestamp;
    
    @JsonProperty("service")
    private String service;
    
    @JsonProperty("event_type")
    private String eventType;
    
    @JsonProperty("cpu")
    private int cpu;  // Changed to int for clean JSON (0-100)
    
    @JsonProperty("memory")
    private int memory;  // Changed to int for clean JSON (0-100)
    
    @JsonProperty("latency")
    private long latency;
    
    @JsonProperty("error")
    private boolean error;
    
    @JsonProperty("endpoint")
    private String endpoint;
    
    @JsonProperty("pod")
    private String pod;
    
    @JsonProperty("request_count")
    private int requestCount;
    
    @JsonProperty("restart_count")
    private int restartCount;

    public SRETelemetryEvent() {}

    /**
     * Create a telemetry event with real metrics
     */
    public SRETelemetryEvent(String service, String endpoint, long latency, boolean error, 
                            double cpuPercentage, double memoryPercentage, String pod) {
        // Format timestamp as ISO 8601 (2026-04-30T10:00:00Z)
        this.timestamp = Instant.now().toString();
        
        this.service = service;
        this.endpoint = endpoint;
        this.latency = latency;
        this.error = error;
        this.eventType = SystemMetrics.determineEventType(error, latency);
        
        // Convert double percentages to int (0-100)
        this.cpu = (int) Math.round(Math.min(100, Math.max(0, cpuPercentage)));
        this.memory = (int) Math.round(Math.min(100, Math.max(0, memoryPercentage)));
        
        this.pod = pod != null ? pod : "unknown";
        this.requestCount = 1;
        this.restartCount = 0; // Dummy for now (would come from Kubernetes API)
    }

    // Getters and Setters
    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public String getService() {
        return service;
    }

    public void setService(String service) {
        this.service = service;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public int getCpu() {
        return cpu;
    }

    public void setCpu(int cpu) {
        this.cpu = cpu;
    }

    public int getMemory() {
        return memory;
    }

    public void setMemory(int memory) {
        this.memory = memory;
    }

    public long getLatency() {
        return latency;
    }

    public void setLatency(long latency) {
        this.latency = latency;
    }

    public boolean isError() {
        return error;
    }

    public void setError(boolean error) {
        this.error = error;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getPod() {
        return pod;
    }

    public void setPod(String pod) {
        this.pod = pod;
    }

    public int getRequestCount() {
        return requestCount;
    }

    public void setRequestCount(int requestCount) {
        this.requestCount = requestCount;
    }

    public int getRestartCount() {
        return restartCount;
    }

    public void setRestartCount(int restartCount) {
        this.restartCount = restartCount;
    }

    @Override
    public String toString() {
        return "SRETelemetryEvent{" +
                "timestamp='" + timestamp + '\'' +
                ", service='" + service + '\'' +
                ", event_type='" + eventType + '\'' +
                ", cpu=" + cpu +
                ", memory=" + memory +
                ", latency=" + latency +
                ", error=" + error +
                ", endpoint='" + endpoint + '\'' +
                ", pod='" + pod + '\'' +
                ", request_count=" + requestCount +
                ", restart_count=" + restartCount +
                '}';
    }
}
