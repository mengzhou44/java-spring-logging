# Java Spring Logging with OpenTelemetry + Loki + Grafana

This project sends Spring Boot logs to Grafana Loki through the OpenTelemetry Collector, then lets you search logs in Grafana.

## What this project includes

- Spring Boot app on port `8080`
- OpenTelemetry Collector (`otlp` receiver on `4317` and `4318`)
- Loki (log storage) on `3100`
- Grafana (UI) on `3000`

## Data flow

1. Spring app writes logs through Logback.
2. `OpenTelemetryAppender` sends logs via OTLP to the collector.
3. Collector exports logs to Loki.
4. Grafana queries Loki for log search and dashboards.

## Prerequisites

- Docker Desktop
- Java 21+
- Maven 3.9+

## Run the stack

Start observability services:

```bash
docker compose up -d loki grafana otel-collector
```

Verify containers:

```bash
docker compose ps
```

## Run the Spring app

From the project root:

```bash
mvn spring-boot:run
```

Generate some logs:

```bash
curl "http://localhost:8080/api/hello"
curl "http://localhost:8080/api/hello"
```

## Open Grafana and search logs

1. Open `http://localhost:3000`
2. Login with:
   - user: `admin`
   - password: `admin`
3. Go to **Explore**.
4. Select datasource **Loki**.
5. Run a simple query:

```logql
{service_name="java-spring-logging"}
```

Optional text filter:

```logql
{service_name="java-spring-logging"} |= "Hello"
```

## Key config files

- `docker-compose.yml`: runs collector, Loki, and Grafana
- `otel-collector-config.yaml`: receives OTLP logs and exports to Loki
- `src/main/resources/application.yml`: OTLP exporter endpoint for app telemetry
- `src/main/resources/logback-spring.xml`: enables OpenTelemetry Logback appender
- `grafana/provisioning/datasources/loki.yaml`: preconfigures Loki datasource
- `loki/config.yaml`: Loki local filesystem storage config

## Troubleshooting

Collector not receiving logs:

- Ensure app OTLP endpoint is `http://localhost:4317`.
- Ensure collector is running: `docker compose ps`.
- Check collector logs: `docker compose logs -f otel-collector`.

No logs in Grafana Explore:

- Confirm datasource is Loki.
- Expand time range to last 15 minutes.
- Check Loki logs: `docker compose logs -f loki`.
- Re-run app requests to generate fresh log lines.

Port conflicts:

- `3000` (Grafana), `3100` (Loki), `4317/4318` (collector), `8080` (app).
- Stop conflicting processes or change ports in `docker-compose.yml` and app config.
