# Observability architecture

Three data flows (metrics, logs, traces) end up in Grafana.

## Diagram

```text
LOGS     Services --stdout--> Docker --socket--> Alloy --push--> Loki -------+
                                                                             |
TRACES   Services --OTLP HTTP :4318---------------------------> Tempo -------+--> Grafana
                                                                             |
METRICS  Services <--scrape /actuator/prometheus-- Prometheus ---------------+
         postgres-exporter, kafka-exporter <--scrape /metrics-- Prometheus
```

Arrow direction shows who sends data. `<--scrape` means Prometheus pulls from the target.

## Data flows

### 1. Metrics

- Prometheus pulls metrics itself from each service's `/actuator/prometheus` endpoint.
- The list of services comes from Eureka (`eureka_sd_configs`).
- `postgres-exporter` and `kafka-exporter` are scraped the same way, with static targets.
- Nothing is pushed through Alloy: OTLP metric export is turned off in the services.

### 2. Logs

- The services write JSON logs to the console (stdout).
- Docker stores the container output.
- Alloy reads it through the Docker socket (`discovery.docker` + `loki.source.docker`) and pushes it to Loki.
- The applications know nothing about Loki.

### 3. Traces

- The services send traces over OTLP HTTP (port `4318`).
- In this setup they go straight to Tempo: `OTLP_EXPORTER_ENDPOINT=http://tempo:4318`.
- If you set `OTLP_EXPORTER_ENDPOINT=http://alloy:4318`, Alloy sits between the services and Tempo; nothing else changes.

## Components

| Component | Role | Who initiates |
|---|---|---|
| Prometheus | Stores metrics | Prometheus pulls from services and exporters |
| Alloy | Collects Docker logs and forwards them to Loki | Alloy pulls from Docker |
| Loki | Stores logs | Alloy pushes |
| Tempo | Stores traces, receives OTLP on `:4318` | Services push |
| Grafana | Dashboards and Explore | Reads Prometheus, Loki and Tempo |

## Linking logs and traces in Grafana

The links between logs and traces are configured in the data source settings, not in the applications.

**Log to trace** (Loki data source, *Derived fields*):

| Field | Value |
|---|---|
| Name | `trace_id` |
| Regex | `"trace_id":\s*"(\w+)"` |
| Internal link | Tempo |
| Query | `${__value.raw}` |

**Trace to logs** (Tempo data source, *Trace to logs*, custom query):

```
{job="docker"} |= "${__trace.traceId}"
```

The link from a log line only appears when `trace_id` is not empty, and each log record must be a single line.
