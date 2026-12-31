# Replay a trace with a missing parent

[TraceLens](README.md) · [Architecture](ARCHITECTURE.md) · [Milestones](ROADMAP.md)

**Next change** — Add an explicit partial replay mode. When a client span arrives before its parent, show what is missing. When the parent arrives, the reconstructed trace must agree with a complete batch.

## Reproduce the original incident

Run from the repository root with a JDK 17 or newer.

```sh
javac --release 17 -encoding UTF-8 TraceLens.java TraceLensTest.java
java TraceLensTest
java TraceLens spans.tsv
```

Compare the two checkout timelines. The delayed trace contains five records and four unique spans. Its extra 140 ms is the timeout plus backoff. The client cannot establish whether the first reservation committed.

## First pull request

1. Write a failing test in [TraceLensTest.java](TraceLensTest.java). Start with `call-2` from [spans.tsv](spans.tsv) alone, then supply another trace's `api`, then the delayed trace's `api`. Keep the existing strict test unchanged.
2. Specify the current TSV header as v1 in [the batch contract](BLUEPRINT.md). Preserve the existing CLI and add `--partial` as an explicit option. Label incomplete traces and list unresolved parent IDs in stable order.
3. Extract a trace-local accumulator from [TraceLens.java](TraceLens.java). Store unique spans and unresolved links by trace. A late parent resolves only links in its own trace. Validate cycles, conflicting IDs and impossible time nesting even in partial mode.
4. Compare the final snapshot with the current batch reader using the same logical records. Include an example transcript before and after the late arrival.

## Acceptance cases

| Input | Strict batch | Proposed partial mode |
| --- | --- | --- |
| Child arrives alone | Reject | Show the child and one missing parent |
| Another trace supplies the same parent ID | Still reject | Remain incomplete |
| Correct parent arrives | Accept complete hierarchy | Resolve the gap without duplicating the child |
| Same span arrives twice | One span, two receipts | Same result |
| Parent creates a cycle or contradicts the child window | Reject | Flag invalid data and withhold a complete result |

**Exit** when all original tests still pass, all 100 seeded permutations converge and no incomplete snapshot is labelled complete. Next, translate a sanitized OpenTelemetry export into the versioned input. Save the reservation experiment for when server-side events can prove durable effects.
