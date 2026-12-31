# Reconstruct an incident without inventing causality

[Overview](README.md) · [First change](START_HERE.md) · [Event semantics](BLUEPRINT.md)

## Strict batch today

```mermaid
flowchart TD
  A["TSV observations"] --> B["Parse and group by trace"]
  B --> C["Index span IDs"]
  C --> D{"Consistent records?"}
  D -->|No| E["Reject batch"]
  D -->|Yes| F["Validate parents and time windows"]
  F -->|Invalid| E
  F -->|Valid| G["Sort and render timeline"]
```

The [Java implementation](TraceLens.java) buffers the batch. This permits a single validation decision before printing any trace. Synchronous calls on a common clock are the current input model. Equal timestamps use a stable ID tie-break. Ordering concurrent events on screen cannot prove which event caused another.

## Identity and failure boundaries

| Unit | Identity | Decision |
| --- | --- | --- |
| Observation | Input position | Keep receipt counts even when delivery repeats |
| Span | Trace ID and span ID | Collapse exact repeats. Report contradictory payloads. |
| Parent edge | Trace ID and parent span ID | A match in a different trace never repairs a gap |
| Operation, planned | Service and opaque operation ID | Link distinct retry attempts |
| Durable effect, planned | Owning service and committed effect ID | Require server evidence before reporting a duplicate reservation |

Java records and an in-memory index keep the replay deterministic and easy to inspect. Storage is linear in the input plus output. Sorting unique spans costs at most O(n log n). Keep the strict reader as an independent reference when adding an incremental path.

## Planned evolution

1. **Partial mode.** Hold unresolved edges and label incomplete snapshots. A late parent repairs a link. Expiry preserves a visible gap. Keep invalid records distinct from missing records.
2. **OpenTelemetry import.** Adapt a sanitized export at the input boundary. Keep parent edges, asynchronous links, event times and receive times separate. Retain a local immutable input so a reviewer can replay the incident.
3. **Reservation experiment.** Record a timeout after a committed write. Run with and without operation deduplication. Inspect the store to count durable effects. Replay reads captured events only.
4. **Scale decision.** Benchmark local files first. Consider partitioning by trace ID if peak memory or replay delay exceeds the measured budget.

## Proposed evaluation

Generate 1,000 traces with a known parent map, repeated IDs across traces and 10% duplicate deliveries. Remove one parent from every tenth trace, then restore it. Publish the seed, event counts, JVM, machine and fixture generator.

- Require zero cross-trace edges, zero fabricated parents and exact agreement with the parent map on complete traces. Compare with timestamp sorting alone.
- Run five warmups and 30 measured replays. Report median and p95 wall time, spans per second and peak memory. Start with a p95 budget of two seconds for 10,000 spans on the documented reference machine.
- Measure a late repair separately. The number of unrelated traces changed must be zero. Add parallel calls and clock skew as separate experiments before interpreting cross-host timing.

The [current tests](TraceLensTest.java) cover the small batch. These scale and partial-mode targets are future checks.
