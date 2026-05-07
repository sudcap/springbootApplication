# Real Telemetry Metrics - Source Reference

## Overview

Your Spring Boot application now collects **REAL telemetry metrics** instead of dummy values. Here's where each metric comes from:

---

## Metric Sources

### 1. ✅ **LATENCY** — REAL (from Spring Boot)

**Where it comes from:**
```java
long startTime = System.currentTimeMillis();
// ... do work ...
long latency = System.currentTimeMillis() - startTime;
```

**Example:**
```
Actual latency: 127 ms (real measurement)
```

**Calculation:**
- Start time captured at endpoint entry
- End time captured at endpoint exit
- Difference = actual request latency

**Implementation in ApiController:**
```java
@GetMapping("/api/success")
public Map<String, Object> success() {
    long startTime = System.currentTimeMillis();
    
    // Simulate processing
    Thread.sleep(50);
    
    long latency = System.currentTimeMillis() - startTime;
    telemetryService.recordTelemetry("/api/success", latency, false, startTime);
    
    return Map.of("latency_ms", latency);
}
```

---

### 2. ✅ **CPU Usage** — REAL (JVM/System level)

**Where it comes from:**
```java
import com.sun.management.OperatingSystemMXBean;
import java.lang.management.ManagementFactory;

OperatingSystemMXBean osBean = 
    (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
double cpu = osBean.getSystemCpuLoad() * 100;
```

**Example:**
```
CPU: 45.32% (real system CPU usage)
```

**Implementation location:** [SystemMetrics.java](src/main/java/com/example/demo/SystemMetrics.java#L18-L26)

**How it works:**
- JVM queries Operating System Management Bean
- Gets current system-wide CPU load
- Multiplies by 100 to get percentage
- Clamps between 0-100%

**Called from:**
```java
// In TelemetryService
double cpu = SystemMetrics.getCpuUsage();
```

---

### 3. ✅ **Memory Usage** — REAL (System level)

**Where it comes from:**
```java
OperatingSystemMXBean osBean = 
    (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();

long totalMemory = osBean.getTotalPhysicalMemorySize();
long freeMemory = osBean.getFreePhysicalMemorySize();
long usedMemory = totalMemory - freeMemory;

double memory = (usedMemory * 100.0) / totalMemory;
```

**Example:**
```
Memory: 62.18% (real system memory usage)
```

**Implementation location:** [SystemMetrics.java](src/main/java/com/example/demo/SystemMetrics.java#L28-L40)

**How it works:**
- JVM queries total physical memory available
- Calculates used memory = total - free
- Computes percentage: (used / total) * 100
- Clamps between 0-100%

---

### 4. ✅ **Pod Name** — REAL (in Kubernetes)

**Where it comes from:**
```java
String podName = System.getenv("POD_NAME");
if (podName == null || podName.isEmpty()) {
    podName = System.getenv("HOSTNAME");
}
if (podName == null || podName.isEmpty()) {
    podName = "local";
}
```

**Examples:**
```
• In Kubernetes: demo-app-5d7c4f-xyz (REAL pod name)
• In Docker: demo_app_1 (hostname)
• Locally: local (fallback)
```

**Implementation location:** [SystemMetrics.java](src/main/java/com/example/demo/SystemMetrics.java#L42-L53)

**How it gets set in Kubernetes:**
```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: demo-app
spec:
  template:
    spec:
      containers:
      - name: app
        env:
        - name: POD_NAME
          valueFrom:
            fieldRef:
              fieldPath: metadata.name  # ← Kubernetes injects actual pod name
```

**How it gets set in Docker:**
```dockerfile
ENV POD_NAME=demo_app_1
```

---

### 5. ✅ **Error Status** — REAL (detected by try-catch)

**Where it comes from:**
```java
boolean error = false;
try {
    // Process request
    Thread.sleep(50);
} catch (Exception e) {
    error = true;  // ← Exception sets error=true
    logger.error("Error occurred", e);
}
```

**Examples:**
```
error: false (request succeeded)
error: true  (exception was thrown)
```

**In ApiController:**
```java
@GetMapping("/api/fail")
public Map<String, Object> fail(@RequestParam(name = "DB") String db) {
    long startTime = System.currentTimeMillis();
    boolean error = true;  // ← We intentionally fail this endpoint
    
    try {
        Thread.sleep(300);  // Simulate processing
    } catch (Exception e) {
        error = true;  // ← Catch any unexpected errors too
    }
    
    long latency = System.currentTimeMillis() - startTime;
    telemetryService.recordTelemetry("/api/fail", latency, error, startTime);
    
    return Map.of("status", "fail", "code", 500);
}
```

---

### 6. ✅ **Event Type** — CALCULATED (from error + latency)

**Where it comes from:**
```java
String eventType = SystemMetrics.determineEventType(error, latency);
```

**Logic:**
```
if (error)
    eventType = "error"
else if (latency > 1000 ms)
    eventType = "latency"
else if (latency > 100 ms)
    eventType = "warning"
else
    eventType = "performance"
```

**Examples:**
```json
{
  "error": true,
  "latency": 500,
  "event_type": "error"        // because error=true
}

{
  "error": false,
  "latency": 1500,
  "event_type": "latency"      // because latency > 1000ms
}

{
  "error": false,
  "latency": 25,
  "event_type": "performance"  // because latency < 100ms
}
```

**Implementation location:** [SystemMetrics.java](src/main/java/com/example/demo/SystemMetrics.java#L55-L64)

---

### 7. ✅ **Service Name** — FROM CONFIG

**Where it comes from:**
```properties
# application.properties
spring.application.name=demo
```

**Injected into TelemetryService:**
```java
public TelemetryService(
    @Value("${spring.application.name:demo}") String serviceName,
    EventHubPublisher eventHubPublisher) {
    this.serviceName = serviceName;
}
```

**Example:**
```
service: "demo"
```

---

### 8. ✅ **Endpoint** — FROM METHOD PARAMETER

**Where it comes from:**
```java
telemetryService.recordTelemetry(
    "/api/success",  // ← Passed explicitly from endpoint
    latency, 
    error, 
    startTime
);
```

**Examples:**
```
endpoint: "/api/success"
endpoint: "/api/fail"
endpoint: "/api/health"
endpoint: "/api/latency"
endpoint: "/api/metrics"
```

---

### 9. 🟨 **Request Count** — DUMMY (for POC)

**Where it comes from:**
```java
this.requestCount = 1;  // ← Always 1 for POC
```

**Why dummy?**
- Would require request aggregation service to count
- For POC, each event is a single request

**Future enhancement:**
Could batch requests and increment counter:
```java
requestCount = batchService.getRequestCountForEndpoint("/api/success");
```

---

### 10. 🟨 **Restart Count** — DUMMY (Kubernetes only)

**Where it comes from:**
```java
this.restartCount = 0;  // ← Always 0 for POC
```

**Why dummy?**
- Spring Boot cannot access Kubernetes API directly
- Would require Kubernetes client library + service account

**In production (would need):**
```java
KubernetesClient k8sClient = new KubernetesClientBuilder().build();
Pod pod = k8sClient.pods().inNamespace("default").withName(podName).get();
int restarts = pod.getStatus().getContainerStatuses()
    .get(0).getRestartCount();
```

**Would require:**
```xml
<dependency>
    <groupId>io.fabric8</groupId>
    <artifactId>kubernetes-client</artifactId>
    <version>6.0.0</version>
</dependency>
```

---

## Data Collection Flow

```
┌─────────────────────────────────────────┐
│  API Endpoint Called (/api/success)    │
└────────────────┬────────────────────────┘
                 │
                 ▼
    ┌────────────────────────────────┐
    │ Record startTime               │
    │ startTime = System.currentTime()│
    └────────┬───────────────────────┘
             │
             ▼
    ┌────────────────────────────────┐
    │ Execute Business Logic         │
    │ Thread.sleep(50)               │
    └────────┬───────────────────────┘
             │
             ▼
    ┌────────────────────────────────┐
    │ Calculate REAL Latency         │
    │ latency = now() - startTime     │
    └────────┬───────────────────────┘
             │
             ▼
    ┌────────────────────────────────┐
    │ Collect REAL Metrics           │
    │ • CPU = SystemMetrics.getCpu() │
    │ • Memory = SystemMetrics.getMem()│
    │ • Pod = SystemMetrics.getPod() │
    │ • Error = false (or true)      │
    └────────┬───────────────────────┘
             │
             ▼
    ┌────────────────────────────────────────┐
    │ Create SRETelemetryEvent              │
    │ {                                      │
    │   "timestamp": "2026-04-30T...",      │
    │   "service": "demo",                  │
    │   "endpoint": "/api/success",         │
    │   "latency": 127,          ✔ REAL    │
    │   "cpu": 45.32,            ✔ REAL    │
    │   "memory": 62.18,         ✔ REAL    │
    │   "pod": "demo-app-xyz",   ✔ REAL    │
    │   "error": false,          ✔ REAL    │
    │   "event_type": "performance",        │
    │   "request_count": 1,      🟨 DUMMY  │
    │   "restart_count": 0       🟨 DUMMY  │
    │ }                                      │
    └────────┬───────────────────────────────┘
             │
             ▼
    ┌──────────────────────────┐
    │ Publish to Event Hub     │
    │ → Azure Event Hubs       │
    └────────┬─────────────────┘
             │
             ▼
    ┌──────────────────────────┐
    │ ADX Ingestion            │
    │ → SRETelemetry table     │
    └──────────────────────────┘
```

---

## Testing the Real Metrics

### Test 1: Check Real Latency
```bash
curl http://localhost:8080/api/success
# Response: { "latency_ms": 125 }
```

### Test 2: Check Real Metrics
```bash
curl http://localhost:8080/api/metrics
# Response:
# {
#   "cpu_usage_percent": "45.32",
#   "memory_usage_percent": "62.18",
#   "pod_name": "local",
#   "latency_ms": 2
# }
```

### Test 3: Check Logs
```bash
tail -f application.log | grep "telemetry_recorded"

# Output:
# telemetry_recorded endpoint=/api/success latency_ms=127 error=false cpu=45.32% memory=62.18% pod=local event_type=performance
```

### Test 4: Check Event Hub (ADX format)
Query in ADX:
```kusto
SRETelemetry
| where timestamp > ago(10m)
| project timestamp, endpoint, latency, cpu, memory, pod, error, event_type
| order by timestamp desc
```

---

## Summary

| Metric | Source | Type | Quality |
|--------|--------|------|---------|
| **timestamp** | ISO 8601 now | System | ✔ Real |
| **latency** | System.currentTimeMillis() | Code | ✔ Real |
| **cpu** | OperatingSystemMXBean | System | ✔ Real |
| **memory** | OperatingSystemMXBean | System | ✔ Real |
| **pod** | System.getenv("POD_NAME") | Config | ✔ Real (in K8s) |
| **error** | try-catch exception | Code | ✔ Real |
| **service** | spring.application.name | Config | ✔ Real |
| **endpoint** | @GetMapping path | Code | ✔ Real |
| **event_type** | Calculated from error+latency | Logic | ✔ Real |
| **request_count** | Hardcoded 1 | Code | 🟨 Dummy (POC) |
| **restart_count** | Hardcoded 0 | Code | 🟨 Dummy (POC) |

---

## Next Steps for Production

### To add request_count aggregation:
Create a RequestAggregator service that batches requests per endpoint.

### To add restart_count:
Add Kubernetes client library to read pod restart count from K8s API.

### To add more metrics:
- GC count, GC time
- Thread count, thread states
- Database connection pool usage
- HTTP request count per endpoint
