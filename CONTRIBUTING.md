# Working on TraceLens

[First task](START_HERE.md) · [Design](ARCHITECTURE.md) · [Roadmap](ROADMAP.md)

## Report a case

Send a tiny TSV example where arrival order changes the answer. State which trace owns each span and whether any data is missing.

## Reproduce the baseline

Use a JDK 17 or newer from the repository root. The example runs offline.

```sh
javac --release 17 -encoding UTF-8 TraceLens.java TraceLensTest.java
java TraceLensTest
java TraceLens spans.tsv
```

## Review the change

Extend the [replay tests](TraceLensTest.java) with a case that fails before the change. Compare the original order, a shuffled copy and an exact duplicate. Add a negative test for conflicting evidence. A causal claim needs the exact event that supports it. Include the trace ID, expected timeline and actual output.

Use fictional trace IDs, service names and outcomes. Strip user data, headers, tokens and request bodies. Keep real traces outside the checkout.

## Participation

No open-source license has been selected. For now, please use issues for fictional reproductions and design feedback. Discuss reuse terms before submitting code.
