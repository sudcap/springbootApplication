# 🚀 Quick Start - Where Each Metric Comes From

## One-Minute Summary

```
✅ REAL Metrics (Collected in Spring Boot):
   • Latency ← System.currentTimeMillis() elapsed time
   • CPU ← OperatingSystemMXBean.getSystemCpuLoad()
   • Memory ← OperatingSystemMXBean.getTotalPhysicalMemorySize()
   • Pod ← System.getenv("POD_NAME")
   • Error ← try-catch exception tracking
   • Endpoint ← @GetMapping path
   • Service ← spring.application.name property
   
🟨 DUMMY Metrics (For POC):
   • request_count ← hardcoded 1
   • restart_count ← hardcoded 0
```

---

## Code Examples: Where Each Metric Comes From

### 1️⃣ LATENCY (REAL)

**In ApiController:**
```java
@GetMapping("/api/success")
public Map<String, Object> success() {
    long startTime = System.currentTimeMillis();  // ← Start
    
    Thread.sleep(50);  // Do work
    
    long latency = System.currentTimeMillis() - startTime;  // ← REAL latency
    telemetryService.recordTelemetry("/api/success", latency, false, startTime);
    
    return Map.of("latency_ms", latency);
}
```

**Produces:**
```json
{
  "latency": 127  // Real milliseconds
}
```

---

### 2️⃣ CPU (REAL - JVM Level)

**In SystemMetrics.java:**
```java
public static double getCpuUsage() {
    OperatingSystemMXBean osBean = 
        (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
    double cpu = osBean.getSystemCpuLoad() * 100;  // ← REAL CPU
    return Math.min(100, Math.max(0, cpu));
}
```

**Called from TelemetryService:**
```java
double cpu = SystemMetrics.getCpuUsage();
```

**Produces:**
```json
{
  "cpu": 45.32  // Real system CPU usage %
}
```

---

### 3️⃣ MEMORY (REAL - System Level)

**In SystemMetrics.java:**
```java
public static double getMemoryUsage() {
    OperatingSystemMXBean osBean = 
        (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
    
    long totalMemory = osBean.getTotalPhysicalMemorySize();
    long freeMemory = osBean.getFreePhysicalMemorySize();
    long usedMemory = totalMemory - freeMemory;
    
    double memory = (usedMemory * 100.0) / totalMemory;  // ← REAL memory
    return Math.min(100, Math.max(0, memory));
}
```

**Called from TelemetryService:**
```java
double memory = SystemMetrics.getMemoryUsage();
```

**Produces:**
```json
{
  "memory": 62.18  // Real system memory usage %
}
```

---

### 4️⃣ POD NAME (REAL in Kubernetes)

**In SystemMetrics.java:**
```java
public static String getPodName() {
    String podName = System.getenv("POD_NAME");      // ← From K8s
    if (podName == null || podName.isEmpty()) {
        podName = System.getenv("HOSTNAME");          // ← Docker fallback
    }
    if (podName == null || podName.isEmpty()) {
        podName = "local";                             // ← Local fallback
    }
    return podName;
}
```

**Set in Kubernetes deployment.yaml:**
```yaml
env:
- name: POD_NAME
  valueFrom:
    fieldRef:
      fieldPath: metadata.name  # ← K8s injects actual pod name
```

**Produces:**
```json
{
  "pod": "demo-app-5d7c4f-abc123"  // Actual pod name in K8s
}
```

---

### 5️⃣ ERROR (REAL)

**In ApiController:**
```java
@GetMapping("/api/fail")
public Map<String, Object> fail() {
    long startTime = System.currentTimeMillis();
    boolean error = true;  // ← Set to true for this endpoint
    
    try {
        Thread.sleep(300);
    } catch (Exception e) {
        error = true;  // ← Or auto-detect from exception
        logger.error("Error occurred", e);
    }
    
    long latency = System.currentTimeMillis() - startTime;
    telemetryService.recordTelemetry("/api/fail", latency, error, startTime);
    
    return Map.of("status", "fail");
}
```

**Produces:**
```json
{
  "error": true  // REAL error condition
}
```

---

### 6️⃣ EVENT_TYPE (CALCULATED - Based on error + latency)

**In SystemMetrics.java:**
```java
public static String determineEventType(boolean error, long latency) {
    if (error) {
        return "error";           // ← Error condition
    } else if (latency > 1000) {
        return "latency";         // ← High latency
    } else if (latency > 100) {
        return "warning";         // ← Medium latency
    } else {
        return "performance";     // ← Normal performance
    }
}
```

**Called from SRETelemetryEvent:**
```java
this.eventType = SystemMetrics.determineEventType(error, latency);
```

**Produces:**
```json
{
  "event_type": "error"        // If error=true
  "event_type": "latency"      // If latency > 1000ms
  "event_type": "warning"      // If latency > 100ms
  "event_type": "performance"  // If latency < 100ms
}
```

---

### 7️⃣ SERVICE (FROM CONFIG)

**In application.properties:**
```properties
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

**Produces:**
```json
{
  "service": "demo"  // From spring.application.name
}
```

---

### 8️⃣ ENDPOINT (FROM METHOD PARAMETER)

**In ApiController:**
```java
@GetMapping("/api/success")
public Map<String, Object> success() {
    telemetryService.recordTelemetry(
        "/api/success",  // ← Endpoint path
        latency, 
        error, 
        startTime
    );
}
```

**Produces:**
```json
{
  "endpoint": "/api/success"  // From @GetMapping path
}
```

---

### 9️⃣ REQUEST_COUNT (DUMMY - for POC)

**In SRETelemetryEvent.java:**
```java
this.requestCount = 1;  // ← Hardcoded for POC
```

**Produces:**
```json
{
  "request_count": 1  // Always 1 (dummy)
}
```

**Real implementation would need:**
```java
// In RequestAggregator service:
int count = requestCache.get("/api/success").incrementAndGet();
this.requestCount = count;
```

---

### 🔟 RESTART_COUNT (DUMMY - requires K8s API)

**In SRETelemetryEvent.java:**
```java
this.restartCount = 0;  // ← Hardcoded for POC
```

**Produces:**
```json
{
  "restart_count": 0  // Always 0 (dummy)
}
```

**Real implementation would need:**
```java
// Using Kubernetes client:
KubernetesClient k8sClient = new KubernetesClientBuilder().build();
Pod pod = k8sClient.pods().inNamespace("default").withName(podName).get();
int restarts = pod.getStatus().getContainerStatuses().get(0).getRestartCount();
this.restartCount = restarts;
```

---

## Complete Example: One API Call

### API Call:
```bash
curl http://localhost:8080/api/success
```

### What Happens Inside:

```java
@GetMapping("/api/success")
public Map<String, Object> success() {
    // 1. Start measuring latency
    long startTime = System.currentTimeMillis();
    boolean error = false;
    
    try {
        // 2. Do actual work
        Thread.sleep(50);
        
        // 3. Calculate REAL latency
        long latency = System.currentTimeMillis() - startTime;  // ≈ 50-60ms
        
        // 4. Call telemetryService with actual values
        telemetryService.recordTelemetry("/api/success", latency, error, startTime);
        
        return Map.of("status", "success", "latency_ms", latency);
    } catch (Exception e) {
        error = true;
        long latency = System.currentTimeMillis() - startTime;
        telemetryService.recordTelemetry("/api/success", latency, error, startTime);
        return Map.of("status", "error");
    }
}
```

### In TelemetryService:
```java
public void recordTelemetry(String endpoint, long latency, boolean error, long startTime) {
    // Collect REAL system metrics
    double cpu = SystemMetrics.getCpuUsage();           // ← REAL: 45.32%
    double memory = SystemMetrics.getMemoryUsage();     // ← REAL: 62.18%
    String podName = SystemMetrics.getPodName();        // ← REAL: "local" or "demo-app-xyz"
    
    // Create event
    SRETelemetryEvent event = new SRETelemetryEvent(
        "demo",              // ← From spring.application.name
        "/api/success",      // ← From endpoint parameter
        latency,             // ← REAL: 50ms
        error,               // ← REAL: false
        cpu,                 // ← REAL: 45.32
        memory,              // ← REAL: 62.18
        podName              // ← REAL: "local"
    );
    
    // Event type auto-calculated
    // event_type = "performance" (because error=false, latency < 100ms)
    
    // Send to Event Hub
    eventHubPublisher.publishEvent(event);
}
```

### Final Event Sent to ADX:
```json
{
  "timestamp": "2026-05-01T14:30:45.123Z",
  "service": "demo",
  "endpoint": "/api/success",
  "latency": 50,
  "cpu": 45.32,
  "memory": 62.18,
  "pod": "local",
  "error": false,
  "event_type": "performance",
  "request_count": 1,
  "restart_count": 0
}
```

---

## Files to Review

1. **[SystemMetrics.java](src/main/java/com/example/demo/SystemMetrics.java)** - Metric collection utilities
2. **[TelemetryService.java](src/main/java/com/example/demo/TelemetryService.java)** - Calls SystemMetrics
3. **[ApiController.java](src/main/java/com/example/demo/ApiController.java)** - Measures latency and calls TelemetryService
4. **[SRETelemetryEvent.java](src/main/java/com/example/demo/SRETelemetryEvent.java)** - Event model with auto-calculated event_type

---

## Testing

```bash
# Test 1: Real latency
curl http://localhost:8080/api/success

# Test 2: Real metrics
curl http://localhost:8080/api/metrics

# Test 3: Real error
curl http://localhost:8080/api/fail

# Test 4: High latency
curl http://localhost:8080/api/latency
```

Check logs to see actual telemetry:
```bash
tail -f application.log | grep "telemetry_recorded"
```
