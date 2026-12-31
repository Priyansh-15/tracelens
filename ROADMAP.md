# TraceLens roadmap

[Overview](README.md) · [Replay model](BLUEPRINT.md) · [Start here](START_HERE.md) · [Architecture and targets](ARCHITECTURE.md)

## Requirements and acceptance criteria

| User need | What must be true | Evidence or next check |
| --- | --- | --- |
| TL1 · Separate traces | A repeated span ID in another trace never satisfies a missing edge. The original order of rows cannot change a complete timeline. | [Java suite](TraceLensTest.java) |
| TL2 · Count attempts | Two copies of the same delivery produce one span. A real retry needs its own span. Reject contradictory copies. | [Example input](spans.tsv) and tests |
| TL3 · Preserve gaps | Mark incomplete observations explicitly, then resolve only the affected trace when its parent arrives. | Next · [late-parent experiment](START_HERE.md) |
| TL4 · Explain effects | Compare request attempts with independent durable effects after a timeout. Missing server evidence leaves the result unknown. | Planned · reservation experiment |
| TL5 · Scale replay | Compare the recovered graph with the generated reference. Publish incorrect edges, gaps, input size and measured cost. | Planned · [benchmark design](ARCHITECTURE.md) |

## Build order

### 0 · One trace

- [x] Reconstruct the timeout, backoff and retry from unordered records.
- [x] Exercise duplicate deliveries and invalid synchronous hierarchies.

### 1 · An incident you can open

- [x] Isolate two interleaved traces that reuse span IDs in a local TSV fixture.
- [ ] Version the input contract and compare a larger stream of traces against an independent reference.
- [ ] Show missing edges as incomplete. A late parent should resolve the gap on replay.
- [ ] Import a sanitized OpenTelemetry trace and export a reproducible timeline.

### 2 · A question the first trace cannot answer

Instrument a toy reservation service. Inject a timeout after the server commits. Compare retries with and without operation-level deduplication. Surface the number of durable effects, link every claim to a span or event and keep unknown results explicit.

### 3 · Investigate across services

Create a local timeline with links, filters, a replay cursor and a healthy comparison trace. Test parallel spans and skewed clocks. Measure ingestion and query latency on reproducible datasets before deciding whether streaming infrastructure or a separate storage service is useful.
