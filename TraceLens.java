import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Reconstruct one trace from an unordered bag of completed spans. Java 17+. */
public final class TraceLens {
    record Span(String id, String parent, String operation, long start, long end, String outcome) {
        Span {
            if (id == null || id.isBlank() || operation == null || operation.isBlank()
                    || outcome == null || outcome.isBlank() || start < 0 || end < start) {
                throw new IllegalArgumentException("Invalid span " + id);
            }
        }
    }

    // A synchronized clock and synchronous, nested calls are explicit assumptions here.
    static List<String> replay(Collection<Span> spans) {
        Map<String, Span> unique = new HashMap<>();
        for (Span span : spans) {
            Span previous = unique.putIfAbsent(span.id(), span);
            if (previous != null && !previous.equals(span)) {
                throw new IllegalArgumentException("Conflicting span " + span.id());
            }
        }
        List<Span> ordered = new ArrayList<>(unique.values());
        ordered.sort(Comparator.comparingLong(Span::start).thenComparing(Span::id));
        List<String> lines = new ArrayList<>();
        int roots = 0;
        Set<String> settled = new HashSet<>();
        for (Span span : ordered) {
            if (span.parent() == null) roots++;
            Span cursor = span;
            Set<String> path = new HashSet<>();
            while (!settled.contains(cursor.id()) && cursor.parent() != null) {
                if (!path.add(cursor.id())) throw new IllegalArgumentException("Cycle at " + cursor.id());
                Span parent = unique.get(cursor.parent());
                if (parent == null) throw new IllegalArgumentException("Missing parent " + cursor.parent());
                if (parent.start() > cursor.start() || cursor.end() > parent.end()) {
                    throw new IllegalArgumentException("Outside parent window " + cursor.id());
                }
                cursor = parent;
            }
            settled.addAll(path);
            lines.add(String.format(Locale.ROOT, "%3d–%3d ms  %-8s  %-18s %s",
                    span.start(), span.end(), span.id(), span.operation(), span.outcome()));
        }
        if (roots != 1) throw new IllegalArgumentException("Expected one root");
        return List.copyOf(lines);
    }

    static List<Span> incident() {
        Span first = new Span("call-1", "api", "reserve", 10, 110, "TIMEOUT");
        return List.of(
                new Span("call-2", "api", "reserve", 150, 185, "OK"),
                first, new Span("api", null, "checkout", 0, 200, "OK"),
                first, new Span("pause", "api", "backoff", 110, 150, "WAIT"));
    }

    // Strict batch mode: a span ID identifies a record only inside its trace.
    static List<String> readTraces(BufferedReader reader) throws IOException {
        String header = "trace\tspan\tparent\toperation\tstart_ms\tend_ms\toutcome";
        if (!header.equals(reader.readLine())) throw new IllegalArgumentException("Invalid TSV header");
        Map<String, List<Span>> traces = new TreeMap<>();
        int lineNumber = 1;
        for (String line; (line = reader.readLine()) != null; ) {
            lineNumber++;
            String[] cells = line.split("\t", -1);
            if (cells.length != 7 || cells[0].isBlank() || line.chars().anyMatch(
                    c -> c != '\t' && Character.isISOControl(c))) {
                throw new IllegalArgumentException("Invalid fields on line " + lineNumber);
            }
            try {
                Span span = new Span(cells[1], cells[2].isEmpty() ? null : cells[2], cells[3],
                        Long.parseLong(cells[4]), Long.parseLong(cells[5]), cells[6]);
                traces.computeIfAbsent(cells[0], key -> new ArrayList<>()).add(span);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Line " + lineNumber + ": " + e.getMessage(), e);
            }
        }
        if (traces.isEmpty()) throw new IllegalArgumentException("Expected at least one trace");
        List<String> output = new ArrayList<>();
        for (var entry : traces.entrySet()) {
            String trace = entry.getKey();
            try {
                var spans = replay(entry.getValue());
                output.add("Trace " + trace + " | " + entry.getValue().size()
                        + " records | " + spans.size() + " unique spans");
                output.addAll(spans);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Trace " + trace + ": " + e.getMessage(), e);
            }
        }
        return List.copyOf(output);
    }

    public static void main(String[] args) {
        if (args.length == 0) {
            replay(incident()).forEach(System.out::println);
            return;
        }
        if (args.length != 1) {
            System.err.println("Usage: java TraceLens.java [spans.tsv]");
            System.exit(2);
        }
        try (var input = Files.newBufferedReader(Path.of(args[0]))) {
            readTraces(input).forEach(System.out::println);
        } catch (IOException | IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.exit(1);
        }
    }
}
