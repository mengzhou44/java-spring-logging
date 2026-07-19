# Get Started: Test Logging with Loki, Grafana, and Optional Datadog

This guide shows how to run the stack and verify that Spring logs arrive in Loki and are searchable in Grafana.

## 1. Start observability services

From the project root, run:

```bash
docker compose up -d loki grafana otel-collector
```

Check status:

```bash
docker compose ps
```

Expected ports:

- Grafana: `3000`
- Loki: `3100`
- OpenTelemetry Collector (OTLP): `4317` (gRPC), `4318` (HTTP)

## 2. Start the Spring Boot app

In a separate terminal, from the same project root:

```bash
mvn spring-boot:run
```

The app should run on `http://localhost:8080`.

## 3. Generate test logs

Call the demo endpoint a few times:

```bash
curl "http://localhost:8080/api/hello"
curl "http://localhost:8080/api/hello"
curl "http://localhost:8080/api/hello"
```

This endpoint logs: `Handled /api/hello`.

## 4. Verify logs are reaching Loki (optional quick check)

```bash
docker compose logs --tail=100 otel-collector
docker compose logs --tail=100 loki
```

You should not see repeated push/export errors.

## 5. Search logs in Grafana

1. Open `http://localhost:3000`
2. Login:
	 - Username: `admin`
	 - Password: `admin`
3. Open **Explore**
4. Select datasource: **Loki**
5. Set time range to **Last 15 minutes**
6. Run query:

```logql
{service_name="java-spring-logging"}
```

To filter only your endpoint messages:

```logql
{service_name="java-spring-logging"} |= "Handled /api/hello"
```

## 6. Optional: Also send logs to Datadog

This project can fan out logs from the same collector pipeline to both Loki and Datadog.

1. Create local secrets file from the template:

```bash
cp .env.local.example .env.local
```

2. Edit `.env.local` and set:

```env
DD_SITE=us3.datadoghq.com
DD_API_KEY=your_real_datadog_api_key
```

3. Restart collector:

```bash
docker compose up -d otel-collector
```

4. Check collector logs:

```bash
docker compose logs --tail=100 otel-collector
```

If the key is missing, collector will report `api.key is not set`.

5. Generate app logs again:

```bash
curl "http://localhost:8080/api/hello"
curl "http://localhost:8080/api/hello"
```

6. Verify:

- Loki/Grafana still shows logs as before.
- Datadog account should now receive the same log stream.

## 7. Common issues

- No logs in Grafana:
	- Make sure the app is running and you called `/api/hello`.
	- Make sure datasource is Loki in Explore.
	- Widen time range to Last 1 hour.
- Collector connection issues:
	- Confirm app OTLP endpoint is `http://localhost:4317` in `src/main/resources/application.yml`.
	- Confirm collector container is up with `docker compose ps`.
- Datadog exporter not starting:
	- Confirm `.env.local` exists and includes `DD_API_KEY`.
	- Confirm `DD_SITE` matches your Datadog site.
	- Restart collector after editing `.env.local`.
- Port already in use:
	- Stop conflicting processes or adjust ports in `docker-compose.yml`.

## 8. Stop everything

```bash
docker compose down
```
