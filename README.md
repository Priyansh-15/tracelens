# TraceLens

[![TraceLens checks](https://github.com/Priyansh-15/tracelens/actions/workflows/test.yml/badge.svg?branch=main)](https://github.com/Priyansh-15/tracelens/actions/workflows/test.yml)

[Start here](START_HERE.md) · [Architecture](ARCHITECTURE.md) · [Requirements and roadmap](ROADMAP.md) · [Contributing](CONTRIBUTING.md)

**The checkout succeeded. Where did the extra 140 milliseconds go?**

One checkout took 60 ms. Another took 200 ms. Both callers saw success. TraceLens replays out-of-order spans to show how one timeout and a retry account for the difference.

> **Working now** · Offline Java trace replay
>
> **Next build** · [Resolve a late parent without crossing traces](START_HERE.md)

![A successful 200 ms checkout contains a 100 ms timeout, 40 ms backoff and 35 ms successful retry.](timeline.svg)

[Java implementation](TraceLens.java) · [Input spans](spans.tsv) · [Replay model](BLUEPRINT.md)

## Replay two requests

Use a JDK 17+ from the repository root. No build tool or external service is required.

```sh
java TraceLens.java spans.tsv
```

The [synthetic input](spans.tsv) interleaves two traces. Both reuse span IDs. One record is delivered twice.

| Observation | Normal checkout | Delayed checkout |
| --- | ---: | ---: |
| Records → unique spans | 2 → 2 | 5 → 4 |
| Time spent on a timed-out call | 0 ms | 100 ms |
| Backoff | 0 ms | 40 ms |
| Successful reservation call | 35 ms | 35 ms |
| End-to-end duration | 60 ms | 200 ms |

The caller waited an extra 140 ms. Adding up the parent and child durations would count the same time twice.

**Did the server reserve two items?** There is no server-side evidence in these spans. A duplicated telemetry record, a second attempt and a second durable reservation mean three different things. The [next experiment](ROADMAP.md) follows the operation across that boundary.

## Bring a small trace

Use the exact tab-separated header in [spans.tsv](spans.tsv). Give each trace one root with an empty parent field. Times are integer milliseconds on one clock. The program groups by trace, collapses exact duplicates, checks synchronous parent relationships and sorts by start time and span ID. It prints a timeline only after the entire input passes validation.

```sh
java TraceLens.java
javac -encoding UTF-8 TraceLens.java TraceLensTest.java
java TraceLensTest
```

The command without arguments runs the single delayed example. The [test suite](TraceLensTest.java) shuffles delivery order 100 times, checks trace isolation and exercises malformed rows, contradictory IDs, missing parents, cycles, multiple roots and children outside their parent window.

This is an offline reconstruction tool. It never sends recorded requests. Partial traces, clock skew, asynchronous links and OpenTelemetry ingestion remain open work.
