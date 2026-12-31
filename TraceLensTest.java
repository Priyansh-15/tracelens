import java.io.*;
import java.util.*;

public final class TraceLensTest {
    static void reject(List<TraceLens.Span> input, String reason) {
        try {
            TraceLens.replay(input);
            throw new AssertionError("Expected " + reason);
        } catch (IllegalArgumentException e) {
            if (!e.getMessage().startsWith(reason)) throw e;
        }
    }

    static TraceLens.Span call(String id, String parent) {
        return new TraceLens.Span(id, parent, "call", 0, 10, "OK");
    }

    static List<String> parse(String rows) throws IOException {
        String header = "trace\tspan\tparent\toperation\tstart_ms\tend_ms\toutcome\n";
        return TraceLens.readTraces(new BufferedReader(new StringReader(header + rows)));
    }

    static void checkImport() throws IOException {
        String first = "A\troot\t\tcheckout\t0\t30\tOK\n";
        String second = "B\troot\t\tcheckout\t0\t60\tERROR\n";
        var output = parse(first + second + first);
        if (!output.equals(parse(second + first + first)) || output.size() != 4
                || !output.get(0).startsWith("Trace A | 2 records | 1 unique")
                || !output.get(3).endsWith("ERROR")) throw new AssertionError(output);
        for (String bad : List.of("", "truncated", first.replace("30", "-1"),
                first.replace("30", "x"), first + "B\tchild\troot\twork\t1\t20\tOK\n")) {
            try {
                parse(bad);
                throw new AssertionError("Unexpected import: " + bad);
            } catch (IllegalArgumentException expected) {
                // The whole batch must fail before any partial timeline is returned.
            }
        }
    }

    static void checkLateParentInBatch() throws IOException {
        String child = "A\tchild\tapi\tcall\t5\t15\tOK\n";
        String unrelated = "B\tapi\t\tcheckout\t0\t20\tOK\n";
        String parent = "A\tapi\t\tcheckout\t0\t20\tOK\n";
        try {
            parse(child + unrelated);
            throw new AssertionError("Trace B repaired a missing edge in A");
        } catch (IllegalArgumentException expected) {
            if (!expected.getMessage().startsWith("Trace A: Missing parent")) throw expected;
        }
        var late = parse(child + unrelated + parent);
        var early = parse(parent + unrelated + child);
        if (!late.equals(early) || late.size() != 5) throw new AssertionError(late);
    }

    public static void main(String[] args) throws IOException {
        checkImport();
        checkLateParentInBatch();
        var data = new ArrayList<>(TraceLens.incident());
        var baseline = TraceLens.replay(data);
        if (baseline.size() != 4 || !baseline.get(1).contains("TIMEOUT")
                || !baseline.get(3).contains("call-2")) throw new AssertionError(baseline);
        for (int seed = 0; seed < 100; seed++) {
            Collections.shuffle(data, new Random(seed));
            if (!baseline.equals(TraceLens.replay(data))) throw new AssertionError(seed);
        }
        reject(List.of(call("x", "missing")), "Missing parent");
        reject(List.of(call("x", "y"), call("y", "x")), "Cycle");
        reject(List.of(call("x", null), call("x", "y")), "Conflicting span");
        reject(List.of(call("x", null), call("y", null)), "Expected one root");
        reject(List.of(call("x", null), new TraceLens.Span("y", "x", "call", 1, 12, "OK")),
                "Outside parent window");
        System.out.println("Passed TSV checks, 100 shuffled deliveries and 5 invalid hierarchies.");
    }
}
