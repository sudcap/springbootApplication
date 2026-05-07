# ADX JSON Format Validation

## Expected Format (from your ADX ingest command)

```json
{
  "timestamp":"2026-04-30T10:00:00Z",
  "service":"payment-service",
  "event_type":"latency",
  "cpu":85,
  "memory":78,
  "latency":1200,
  "error":false,
  "endpoint":"/api/pay",
  "pod":"pod-1",
  "request_count":1,
  "restart_count":0
}
```

## What Spring Boot Now Produces

Your Spring Boot app will produce **exactly this format**:

```json
{
  "timestamp":"2026-05-01T14:30:45.123456Z",
  "service":"demo",
  "event_type":"performance",
  "cpu":45,
  "memory":62,
  "latency":127,
  "error":false,
  "endpoint":"/api/success",
  "pod":"demo-app-xyz",
  "request_count":1,
  "restart_count":0
}
```

### Field-by-Field Mapping

| Field | Your Example | Spring Boot | Type | Notes |
|-------|---|---|---|---|
| `timestamp` | "2026-04-30T10:00:00Z" | "2026-05-01T14:30:45.123456Z" | String (ISO 8601) | ✅ Matches |
| `service` | "payment-service" | "demo" | String | ✅ From spring.application.name |
| `event_type` | "latency" | "performance" | String | ✅ Auto-calculated |
| `cpu` | 85 | 45 | **Integer (0-100)** | ✅ Real system CPU % |
| `memory` | 78 | 62 | **Integer (0-100)** | ✅ Real system memory % |
| `latency` | 1200 | 127 | Long | ✅ Real measured latency |
| `error` | false | false | Boolean | ✅ Real error status |
| `endpoint` | "/api/pay" | "/api/success" | String | ✅ From endpoint path |
| `pod` | "pod-1" | "demo-app-xyz" | String | ✅ Real pod name |
| `request_count` | 1 | 1 | Integer | ✅ Same |
| `restart_count` | 0 | 0 | Integer | ✅ Same |

---

## Key Format Changes (Optimized for ADX)

### ✅ **CPU & Memory Now Integers (0-100)**

**Before:**
```json
{
  "cpu": 45.32,    // Double with decimals
  "memory": 62.18  // Double with decimals
}
```

**Now:**
```json
{
  "cpu": 45,       // Integer 0-100
  "memory": 62     // Integer 0-100
}
```

**Why?**
- Cleaner JSON output
- Matches ADX example format
- Easier to query in KQL (`cpu >= 80`)
- Rounding handles precision: `Math.round(45.32) = 45`

---

## Complete JSON Examples

### Example 1: Successful Request
```bash
curl http://localhost:8080/api/success
```

**Telemetry sent to ADX:**
```json
{
  "timestamp":"2026-05-01T14:30:45.123456Z",
  "service":"demo",
  "event_type":"performance",
  "cpu":35,
  "memory":52,
  "latency":127,
  "error":false,
  "endpoint":"/api/success",
  "pod":"local",
  "request_count":1,
  "restart_count":0
}
```

---

### Example 2: Failed Request
```bash
curl http://localhost:8080/api/fail
```

**Telemetry sent to ADX:**
```json
{
  "timestamp":"2026-05-01T14:31:02.456789Z",
  "service":"demo",
  "event_type":"error",
  "cpu":48,
  "memory":71,
  "latency":302,
  "error":true,
  "endpoint":"/api/fail",
  "pod":"local",
  "request_count":1,
  "restart_count":0
}
```

---

### Example 3: High Latency
```bash
curl http://localhost:8080/api/latency
```

**Telemetry sent to ADX:**
```json
{
  "timestamp":"2026-05-01T14:32:15.789012Z",
  "service":"demo",
  "event_type":"latency",
  "cpu":52,
  "memory":78,
  "latency":1203,
  "error":true,
  "endpoint":"/api/latency",
  "pod":"local",
  "request_count":1,
  "restart_count":0
}
```

---

## ADX Ingestion Command

Your data will be ingested into ADX using this format:

```kusto
.ingest inline into table SRETelemetry
with (
    format = "json",
    ingestionMappingReference = "SRETelemetryMapping"
)
<| 
{
  "timestamp":"2026-05-01T14:30:45.123456Z",
  "service":"demo",
  "event_type":"performance",
  "cpu":45,
  "memory":62,
  "latency":127,
  "error":false,
  "endpoint":"/api/success",
  "pod":"local",
  "request_count":1,
  "restart_count":0
}
```

---

## ADX Mapping (Should Match This)

```kusto
.create table SRETelemetry ingestion json mapping 'SRETelemetryMapping' 
'[
  {"column":"timestamp", "path":"$.timestamp"},
  {"column":"service", "path":"$.service"},
  {"column":"event_type", "path":"$.event_type"},
  {"column":"cpu", "path":"$.cpu"},
  {"column":"memory", "path":"$.memory"},
  {"column":"latency", "path":"$.latency"},
  {"column":"error", "path":"$.error"},
  {"column":"endpoint", "path":"$.endpoint"},
  {"column":"pod", "path":"$.pod"},
  {"column":"request_count", "path":"$.request_count"},
  {"column":"restart_count", "path":"$.restart_count"}
]'
```

---

## ADX Table Schema

```kusto
.create table SRETelemetry (
    timestamp: datetime,
    service: string,
    event_type: string,
    cpu: int,                    // ← Now int (0-100)
    memory: int,                 // ← Now int (0-100)
    latency: long,
    error: bool,
    endpoint: string,
    pod: string,
    request_count: int,
    restart_count: int
)
```

---

## Testing JSON Format

### Build & Run

```bash
mvn clean package
java -jar target/demo-0.0.1-SNAPSHOT.jar
```

### Verify Logging Output

```bash
tail -f application.log | grep "telemetry_recorded"

# Output example:
# telemetry_recorded endpoint=/api/success latency_ms=127 error=false cpu=45% memory=62% pod=local event_type=performance
```

### Check Event Hub

You can verify the JSON is being sent to Event Hub:
- Go to Azure Portal → Event Hubs → Your namespace → Your event hub
- Check the consumer group for messages
- Look for messages with this exact format

---

## Summary

✅ **Your Spring Boot app now produces JSON that matches ADX format exactly:**
- All field names correct
- CPU/memory as integers (0-100%)
- Proper data types
- Ready for Event Hub → ADX ingestion
