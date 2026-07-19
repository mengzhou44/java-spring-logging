# Architecture: Logging Flow (Spring -> OTEL Collector -> Loki -> Grafana)

This document explains how logging works in this project and how data moves between services.

## High-Level Architecture

PNG reference for the same view: [DOCUMENTS/diagram.png](DOCUMENTS/diagram.png)

```mermaid
flowchart LR
    A[Spring Boot App\nport 8080] -->|OTLP gRPC :4317| B[OpenTelemetry Collector]
    B -->|Loki Push API| C[Loki\nport 3100]
    D[Grafana\nport 3000] -->|LogQL query| C

    subgraph App Runtime
      A1[DemoController\nlogs: Handled /api/hello]
      A2[Logback OpenTelemetryAppender]
      A1 --> A2
      A2 --> A
    end
```

## Components in This Repository

- Spring Boot app
  - HTTP endpoint: `/api/hello`
  - Code: `src/main/java/com/example/javaspringlogs/web/DemoController.java`
- Logback + OpenTelemetry appender
  - Config: `src/main/resources/logback-spring.xml`
- OpenTelemetry SDK wiring
  - Config class: `src/main/java/com/example/javaspringlogs/otel/OpenTelemetryLogsConfiguration.java`
  - OTLP endpoint setting: `src/main/resources/application.yml`
- OpenTelemetry Collector
  - Pipeline config: `otel-collector-config.yaml`
- Loki
  - Storage/server config: `loki/config.yaml`
- Grafana
  - Provisioned Loki datasource: `grafana/provisioning/datasources/loki.yaml`

## Behind the Scenes (Mental Model)

This project is easiest to understand as 5 layers:

1. **SLF4J API (in app code)**
  - Your controller logs through `org.slf4j.Logger`.
2. **Logback backend (in app process)**
  - `logback-spring.xml` defines appenders.
  - One appender writes to console, another forwards to OpenTelemetry.
3. **OpenTelemetry SDK (in app process)**
  - Builds structured log records and exports over OTLP.
4. **OpenTelemetry Collector (separate service)**
  - Receives OTLP and routes logs to backend(s).
5. **Loki + Grafana (storage + query UI)**
  - Loki stores logs; Grafana queries Loki with LogQL.

Important: `logback-spring.xml` is not an external agent. It is configuration for the in-process logging engine.

## Sequence: What Happens on Each Request

```mermaid
sequenceDiagram
    participant U as User / curl
    participant APP as Spring App
    participant LGB as Logback + OTEL Appender
    participant COL as OTEL Collector
    participant LOKI as Loki
    participant GRAF as Grafana Explore

    U->>APP: GET /api/hello
    APP->>LGB: log.info("Handled /api/hello")
    LGB->>COL: OTLP log record (gRPC 4317)
    COL->>LOKI: Push log to /loki/api/v1/push
    GRAF->>LOKI: Query logs with LogQL
    LOKI-->>GRAF: Matching log lines
```

## Labels and Search

Current Loki stream labels in this setup include:

- `service_name`
- `job`
- `level`
- `exporter`

Example query in Grafana Explore:

```logql
{service_name="java-spring-logging"} |= "Handled /api/hello"
```

Instrumentation scope note:

- `instrumentation_scope.name` is part of each log line JSON payload, not a top-level Loki label in this setup.
- To filter by instrumentation scope, parse JSON in query mode:

```logql
{service_name="java-spring-logging"} | json | instrumentation_scope_name="com.example.javaspringlogs.web.DemoController"
```

## Why There Are Three Services

- Collector: receives OTLP and routes/normalizes telemetry.
- Loki: stores logs and serves queries.
- Grafana: UI for searching and visualizing logs.

This separation is common in real systems because it keeps ingestion, storage, and visualization independent.

## Other Choices for Collection and Monitoring

Your current local demo path is:

- App -> OTEL Collector -> Loki -> Grafana

In real projects, the same app instrumentation can send to different backends by changing collector exporters.

### Collection Layer Options

- OpenTelemetry Collector (recommended default)
  - Best for routing, retries, filtering, enrichment, and multi-destination export.
- Vendor agents or direct SDK-to-backend export
  - Possible, but often less portable and harder to switch later.

### Logging/Monitoring Backend Options

- Open-source stack
  - Logs: Loki
  - Metrics: Prometheus
  - Traces: Tempo or Jaeger
  - UI: Grafana
- AWS-centric stack
  - Logs/metrics: CloudWatch
  - Traces: X-Ray
  - Dashboards/alerts: CloudWatch + optional Amazon Managed Grafana
- Azure-centric stack
  - Logs/metrics/traces: Azure Monitor + Application Insights + Log Analytics
  - Dashboards/alerts: Azure Monitor workbooks/alerts + optional Managed Grafana
- Other vendor observability platforms
  - Examples: Datadog, New Relic, Splunk Observability

### Common Enterprise Pattern

- Keep OpenTelemetry in apps.
- Keep collector in the middle.
- Route to one or more approved backends (cloud-native, open-source, or both).

This lets teams change destinations without rewriting application logging code.

## Ports Summary

- App: `8080`
- OTEL Collector: `4317` (gRPC), `4318` (HTTP)
- Loki: `3100`
- Grafana: `3000`

## Quick Validation Path

1. Start services: `docker compose up -d loki grafana otel-collector`
2. Start app: `mvn spring-boot:run`
3. Generate logs: `curl "http://localhost:8080/api/hello"`
4. Open Grafana Explore and query by `service_name`.
