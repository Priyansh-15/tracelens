# Reconstructing an incident

[Overview](README.md) · [Milestones](ROADMAP.md)

## What happened, and what remains unknown?

The example models a caller-side timeout. Retrying may be safe if the server deduplicates operations. To verify that, capture a sanitized operation identifier and a durable result on the server. Two distinct transport attempts may describe one business operation. A repeated telemetry record is a third, separate concept.

| Signal | Identity | Treatment |
| --- | --- | --- |
| Delivery retry | Same trace, span and payload | Collapse exact duplicates |
| Conflicting telemetry | Same trace and span, different payload | Flag the disagreement |
| Request retry | Distinct spans for one operation | Keep each attempt |
| Repeated side effect | Distinct durable effects for one logical operation | Require evidence from the owning service |

## Local reconstruction

[TraceLens.java](TraceLens.java) builds an ID map for one trace, checks parent chains and sorts a copy of the unique spans by start and ID. Validated ancestry is reused to avoid walking the same path repeatedly. Sorting dominates at O(n log n) time with O(n) auxiliary space. Summing nested durations double-counts time.

## Batch contract

The [TSV reader](TraceLens.java) keeps a separate namespace for each trace. Field order is fixed. An empty parent denotes the root. Start and end times are nonnegative and the end may equal the start. Use a short nonempty identifier per span and one line per observation, with no quoting or embedded tabs. Headers, trace IDs and span IDs are case-sensitive. Records from other traces cannot repair missing parents.

The reader builds the complete result in memory before printing. That makes a failed import obvious and prevents a partial batch from looking complete. For large or continuously arriving traces, a strict all-or-nothing import would hide useful evidence. The next mode should preserve unresolved links explicitly.

## Moving to distributed traces

Import sanitized OpenTelemetry exports into an immutable local event log. Partition by trace ID. Build parent and link edges independently from arrival order. Preserve missing-parent placeholders and mark late arrivals. Keep source time, observation time and clock uncertainty separate. A stable display order cannot establish causality between concurrent spans.

Offer a timeline and a step-by-step replay with links to the original observations. Distinguish reported errors from inferred causes. Compare failed and healthy traces of the same operation. Keep payloads, tokens, query strings and customer identifiers out of saved fixtures. Do not execute recorded requests.

## Evaluation

Use a synthetic service graph with known outcomes. Vary delivery order, duplication, missing spans, skew and fan-out separately. Compare reconstruction with a simple timestamp sort. Measure incorrect causal edges, missing evidence, processing time and peak memory. Publish the generator seed and the failures as well as the successful examples.
