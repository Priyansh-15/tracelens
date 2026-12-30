# TraceLens roadmap

[Overview](README.md) · [Replay model](BLUEPRINT.md)

## 0 · One trace

- [x] Reconstruct the timeout, backoff and retry from unordered records.
- [x] Exercise duplicate deliveries and invalid synchronous hierarchies.

## 1 · An incident you can open

- [x] Isolate two interleaved traces that reuse span IDs in a local TSV fixture.
- [ ] Version the input contract and compare a larger stream of traces against an independent reference.
- [ ] Import a sanitized OpenTelemetry trace and export a reproducible timeline.
- [ ] Show missing edges as incomplete. A late parent should resolve the gap on replay.

## 2 · A question the first trace cannot answer

Instrument a toy reservation service. Inject a timeout after the server commits. Compare retries with and without operation-level deduplication. Surface the number of durable effects, link every claim to a span or event and keep unknown results explicit.

## 3 · Investigate across services

Create a local timeline with links, filters, a replay cursor and a healthy comparison trace. Test parallel spans and skewed clocks. Measure ingestion and query latency on reproducible datasets before deciding whether streaming infrastructure or a separate storage service is useful.
