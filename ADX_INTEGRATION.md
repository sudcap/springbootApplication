# Azure ADX Integration Guide

## Overview

This Spring Boot application now sends telemetry data to Azure Event Hubs in a format compatible with Azure Data Explorer (ADX) ingestion. The data flows through: **Spring Boot → Event Hub → ADX**

## Architecture

```
┌─────────────────────┐
│  Spring Boot App    │
│  (TelemetryService) │
└──────────┬──────────┘
           │
           ▼
┌─────────────────────┐
│  Azure Event Hubs   │
│  (sre-telemetry)    │
└──────────┬──────────┘
           │
           ▼
┌─────────────────────┐
│  Azure Data Explorer│
│  (SRETelemetry)     │
└─────────────────────┘
```

## Configuration

### 1. Environment Variables

Set the Event Hub connection string as an environment variable:

```bash
export AZURE_EVENTHUB_CONNECTION_STRING="Endpoint=sb://[namespace].servicebus.windows.net/;SharedAccessKeyName=RootManageSharedAccessKey;SharedAccessKey=[key]"
```

Or add to your Docker/K8s deployment:

```yaml
env:
  - name: AZURE_EVENTHUB_CONNECTION_STRING
    valueFrom:
      secretKeyRef:
        name: eventhub-secret
        key: connection-string
```

### 2. application.properties

The following properties are already configured in `src/main/resources/application.properties`:

```properties
# Azure Event Hubs Configuration
azure.eventhub.connection-string=${AZURE_EVENTHUB_CONNECTION_STRING:}
azure.eventhub.event-hub-name=sre-telemetry
```

## Data Format

The telemetry events are sent to Event Hub in the following JSON format, compatible with ADX:

```json
{
  "timestamp": "2026-04-30T10:00:00Z",
  "service": "demo",
  "event_type": "latency",
  "cpu": 85,
  "memory": 78,
  "latency": 1200,
  "error": false,
  "endpoint": "/api/pay",
  "pod": "pod-1",
  "request_count": 1,
  "restart_count": 0
}
```

### Field Definitions

| Field | Type | Description |
|-------|------|-------------|
| `timestamp` | ISO 8601 | Event timestamp (UTC) |
| `service` | string | Service name (from `spring.application.name`) |
| `event_type` | string | Event classification: `error`, `latency`, or `performance` |
| `cpu` | int | CPU usage percentage |
| `memory` | int | Memory usage percentage |
| `latency` | int | Request latency in milliseconds |
| `error` | boolean | Whether the request failed |
| `endpoint` | string | API endpoint path |
| `pod` | string | Pod name (from `POD_NAME` env var) |
| `request_count` | int | Request count (currently hardcoded to 1) |
| `restart_count` | int | Restart count (currently hardcoded to 0) |

## ADX Setup

### 1. Create Event Hub Data Connection in ADX

In Azure Data Explorer, create a new Data Connection:

1. Go to your ADX cluster → Database → Data connections
2. Click "New data connection" → "Event Hub"
3. Configure:
   - **Connection name**: `sre-telemetry-connection`
   - **Event Hub namespace**: Your Event Hub namespace
   - **Event Hub**: `sre-telemetry`
   - **Consumer group**: `$Default`
   - **Data format**: `JSON`

### 2. Create Ingestion Mapping

Create a JSON mapping in ADX to match your data format:

```kusto
.create table SRETelemetry ingestion json mapping 'SRETelemetryMapping' 
'['
  '{"column":"timestamp", "path":"$.timestamp"},'
  '{"column":"service", "path":"$.service"},'
  '{"column":"event_type", "path":"$.event_type"},'
  '{"column":"cpu", "path":"$.cpu"},'
  '{"column":"memory", "path":"$.memory"},'
  '{"column":"latency", "path":"$.latency"},'
  '{"column":"error", "path":"$.error"},'
  '{"column":"endpoint", "path":"$.endpoint"},'
  '{"column":"pod", "path":"$.pod"},'
  '{"column":"request_count", "path":"$.request_count"},'
  '{"column":"restart_count", "path":"$.restart_count"}'
']'
```

### 3. Create SRETelemetry Table

Create the target table in ADX:

```kusto
.create table SRETelemetry (
    timestamp: datetime,
    service: string,
    event_type: string,
    cpu: int,
    memory: int,
    latency: int,
    error: bool,
    endpoint: string,
    pod: string,
    request_count: int,
    restart_count: int
)
```

### 4. Set Up Ingestion Policy

```kusto
.alter table SRETelemetry policy ingestionbatching @'{"MaximumBatchingTimeoutInSeconds": 30, "MaximumNumberOfItems": 500, "MaximumRawDataSizeMB": 1024}'
```

## Testing

### 1. Build the application

```bash
mvn clean package
```

### 2. Run the application

```bash
export AZURE_EVENTHUB_CONNECTION_STRING="your-connection-string"
java -jar target/demo-0.0.1-SNAPSHOT.jar
```

### 3. Trigger telemetry events

```bash
# Success event
curl http://localhost:8080/api/success

# Failed event with latency
curl http://localhost:8080/api/fail

# Health check
curl http://localhost:8080/api/health

# Latency simulation
curl http://localhost:8080/api/latency
```

### 4. Verify in ADX

Query the telemetry data in ADX:

```kusto
SRETelemetry
| where timestamp > ago(10m)
| order by timestamp desc
```

## Key Components

### SRETelemetryEvent.java
POJO representing the ADX-compatible telemetry event structure.

### EventHubPublisher.java
Service that publishes `SRETelemetryEvent` objects to Azure Event Hubs as JSON.

### TelemetryService.java
Enhanced to create `SRETelemetryEvent` instances and send them via `EventHubPublisher`.

## Debugging

### Check Event Hub Connection

If telemetry is not reaching ADX:

1. Verify the Event Hub connection string is correct
2. Check Event Hub access policies and credentials
3. Review application logs:
   ```bash
   tail -f application.log | grep -i "event"
   ```

### Enable Debug Logging

Add to `application.properties`:

```properties
logging.level.com.azure.messaging.eventhubs=DEBUG
logging.level.com.example.demo=DEBUG
```

## Production Deployment

### Docker Environment Variables

Add to your Dockerfile or deployment manifests:

```yaml
env:
  - name: AZURE_EVENTHUB_CONNECTION_STRING
    valueFrom:
      secretKeyRef:
        name: azure-secrets
        key: eventhub-connection-string
  - name: POD_NAME
    valueFrom:
      fieldRef:
        fieldPath: metadata.name
  - name: spring.application.name
    value: "payment-service"
```

### Kubernetes Example

```yaml
apiVersion: v1
kind: Secret
metadata:
  name: azure-secrets
type: Opaque
stringData:
  eventhub-connection-string: "Endpoint=sb://..."

---
apiVersion: apps/v1
kind: Deployment
metadata:
  name: demo-app
spec:
  template:
    spec:
      containers:
      - name: app
        image: demo:latest
        env:
        - name: AZURE_EVENTHUB_CONNECTION_STRING
          valueFrom:
            secretKeyRef:
              name: azure-secrets
              key: eventhub-connection-string
        - name: POD_NAME
          valueFrom:
            fieldRef:
              fieldPath: metadata.name
```

## References

- [Azure Event Hubs Java Client](https://github.com/Azure/azure-sdk-for-java/tree/main/sdk/eventhubs/azure-messaging-eventhubs)
- [Azure Data Explorer JSON Mapping](https://learn.microsoft.com/en-us/azure/data-explorer/kusto/management/mappings#json-mapping)
- [ADX Ingestion Overview](https://learn.microsoft.com/en-us/azure/data-explorer/ingest-data-overview)
