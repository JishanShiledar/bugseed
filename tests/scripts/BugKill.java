import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Mutation run helper: decides whether the suite "killed" (caught) each seeded bug,
 * and writes the bug-kill report. Plain JDK only, so it runs without a build:
 *
 * <pre>
 *   java BugKill.java matrix &lt;bugs.ts&gt;                       JSON list for the GitHub matrix: NONE + every bug id
 *   java BugKill.java list   &lt;bugs.ts&gt;                       the same, one per line (for shell loops)
 *   java BugKill.java result &lt;bug|NONE&gt; &lt;bugs.ts&gt; &lt;testng-results.xml&gt; &lt;out.properties&gt;
 *   java BugKill.java report &lt;results dir&gt; &lt;bugs.ts&gt; &lt;out.md&gt;
 * </pre>
 *
 * The list of bugs is read from the app's own app/src/lib/bugs.ts, so it is never copied by hand.
 * A bug is KILLED when at least one test fails with it switched on. NONE is the baseline run
 * (no bug): it must pass completely, otherwise a "kill" would mean nothing.
 * Exit code 1 when a bug survives, the baseline fails, or the results are missing.
 */
public class BugKill {

    static final String BASELINE = "NONE";
    static final Pattern BUG_LINE =
            Pattern.compile("\\{\\s*id:\\s*\"([A-Z0-9_]+)\",\\s*rule:\\s*\"([^\"]+)\",\\s*title:\\s*\"([^\"]+)\"\\s*}");

    record Bug(String id, String rule, String title) {
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            usage();
        }
        switch (args[0]) {
            case "matrix" -> {
                need(args, 2);
                System.out.println(ids(args[1]).stream()
                        .map(id -> "\"" + id + "\"")
                        .collect(Collectors.joining(",", "[", "]")));
            }
            case "list" -> {
                need(args, 2);
                ids(args[1]).forEach(System.out::println);
            }
            case "result" -> {
                need(args, 5);
                System.exit(result(args[1], bugs(args[2]), Path.of(args[3]), Path.of(args[4])));
            }
            case "report" -> {
                need(args, 4);
                System.exit(report(Path.of(args[1]), bugs(args[2]), Path.of(args[3])));
            }
            default -> usage();
        }
    }

    /** The seeded bugs, in the order of bugs.ts (spec section 8). */
    static Map<String, Bug> bugs(String bugsTs) throws IOException {
        Map<String, Bug> bugs = new LinkedHashMap<>();
        Matcher matcher = BUG_LINE.matcher(Files.readString(Path.of(bugsTs)));
        while (matcher.find()) {
            bugs.put(matcher.group(1), new Bug(matcher.group(1), matcher.group(2), matcher.group(3)));
        }
        if (bugs.isEmpty()) {
            throw new IllegalStateException("No bugs found in " + bugsTs);
        }
        return bugs;
    }

    static List<String> ids(String bugsTs) throws IOException {
        List<String> ids = new ArrayList<>();
        ids.add(BASELINE);
        ids.addAll(bugs(bugsTs).keySet());
        return ids;
    }

    /** Reads one suite run and saves its verdict as a small properties file. */
    static int result(String bugId, Map<String, Bug> bugs, Path testngXml, Path out) throws Exception {
        boolean baseline = BASELINE.equals(bugId);
        if (!baseline && !bugs.containsKey(bugId)) {
            throw new IllegalArgumentException("Unknown bug id: " + bugId);
        }
        Properties result = new Properties();
        result.setProperty("bug", bugId);

        String verdict;
        if (!Files.exists(testngXml)) {
            verdict = "ERROR";
            result.setProperty("note", "no test results (the suite did not run, check the job log)");
        } else {
            int passed = 0;
            TreeSet<String> failedTests = new TreeSet<>();
            for (Element method : testMethods(testngXml)) {
                if ("true".equals(method.getAttribute("is-config"))) {
                    continue; // @BeforeMethod and friends are not tests
                }
                switch (method.getAttribute("status")) {
                    case "PASS" -> passed++;
                    case "FAIL" -> failedTests.add(testName(method));
                    default -> { } // SKIP
                }
            }
            int failedRuns = countFailedRuns(testngXml);
            result.setProperty("passed", String.valueOf(passed));
            result.setProperty("failed", String.valueOf(failedRuns));
            result.setProperty("tests", String.join(",", failedTests));

            if (passed + failedRuns == 0) {
                verdict = "ERROR";
                result.setProperty("note", "no test ran (setup failed?)");
            } else if (baseline) {
                verdict = failedRuns == 0 ? "PASSED" : "FAILED";
            } else {
                verdict = failedRuns > 0 ? "KILLED" : "SURVIVED";
            }
        }
        result.setProperty("verdict", verdict);

        Files.createDirectories(out.toAbsolutePath().getParent());
        try (Writer writer = Files.newBufferedWriter(out, StandardCharsets.UTF_8)) {
            result.store(writer, "BugSeed mutation result");
        }
        System.out.println(bugId + ": " + verdict + " (failed " + result.getProperty("failed", "-")
                + ", passed " + result.getProperty("passed", "-") + ") " + result.getProperty("tests", ""));
        return verdict.equals("KILLED") || verdict.equals("PASSED") ? 0 : 1;
    }

    /** Builds the Markdown bug-kill report from every result-*.properties file in a folder. */
    static int report(Path dir, Map<String, Bug> bugs, Path out) throws IOException {
        Map<String, Properties> results = new LinkedHashMap<>();
        if (Files.isDirectory(dir)) {
            try (Stream<Path> files = Files.walk(dir)) {
                for (Path file : files.filter(f -> f.getFileName().toString().endsWith(".properties")).toList()) {
                    Properties properties = new Properties();
                    try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                        properties.load(reader);
                    }
                    results.put(properties.getProperty("bug"), properties);
                }
            }
        }

        long killed = bugs.keySet().stream().filter(id -> "KILLED".equals(verdict(results, id))).count();
        String baseline = verdict(results, BASELINE);
        boolean allGood = killed == bugs.size() && "PASSED".equals(baseline);

        StringBuilder md = new StringBuilder();
        md.append("# BugSeed bug-kill report\n\n");
        md.append("Each seeded bug was switched on by itself and the whole suite was run. ")
                .append("A bug is **killed** when at least one test fails.\n\n");
        md.append("| | |\n|---|---|\n");
        md.append("| Date | ").append(LocalDate.now()).append(" |\n");
        String commit = System.getenv("GITHUB_SHA");
        if (commit != null) {
            md.append("| Commit | `").append(commit, 0, Math.min(7, commit.length())).append("` |\n");
        }
        md.append("| Baseline (no bug) | ").append(baselineText(results.get(BASELINE))).append(" |\n");
        md.append("| **Kill score** | **").append(killed).append(" of ").append(bugs.size()).append(" (")
                .append(Math.round(100.0 * killed / bugs.size())).append("%)** |\n\n");

        md.append("| # | Bug | Rule | What goes wrong | Result | Failed | Caught by |\n");
        md.append("|---|---|---|---|---|---|---|\n");
        int number = 1;
        for (Bug bug : bugs.values()) {
            Properties result = results.get(bug.id());
            String tests = result == null ? "" : result.getProperty("tests", "");
            md.append("| ").append(number++)
                    .append(" | `").append(bug.id()).append('`')
                    .append(" | ").append(bug.rule())
                    .append(" | ").append(bug.title())
                    .append(" | ").append(verdictText(verdict(results, bug.id())))
                    .append(" | ").append(result == null ? "-" : result.getProperty("failed", "-"))
                    .append(" | ").append(tests.isEmpty() ? "-" : "`" + tests.replace(",", "`, `") + "`")
                    .append(" |\n");
        }
        if (!allGood) {
            md.append("\nSomething needs attention: a surviving bug means a missing test; ")
                    .append("a failing baseline means the suite is broken on the correct app.\n");
        }

        Files.writeString(out, md.toString(), StandardCharsets.UTF_8);
        System.out.print(md);
        return allGood ? 0 : 1;
    }

    static String verdict(Map<String, Properties> results, String id) {
        Properties result = results.get(id);
        return result == null ? "MISSING" : result.getProperty("verdict", "ERROR");
    }

    static String verdictText(String verdict) {
        return switch (verdict) {
            case "KILLED" -> "✅ Killed";
            case "SURVIVED" -> "❌ Survived";
            case "MISSING" -> "⚠️ No result";
            default -> "⚠️ Error";
        };
    }

    static String baselineText(Properties baseline) {
        if (baseline == null) {
            return "⚠️ No result";
        }
        String counts = baseline.getProperty("passed", "0") + " passed, " + baseline.getProperty("failed", "0") + " failed";
        return switch (baseline.getProperty("verdict")) {
            case "PASSED" -> "✅ " + counts;
            case "FAILED" -> "❌ " + counts;
            default -> "⚠️ Error";
        };
    }

    // ---- TestNG XML ----

    static List<Element> testMethods(Path testngXml) throws Exception {
        Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(testngXml.toFile());
        NodeList nodes = document.getElementsByTagName("test-method");
        List<Element> methods = new ArrayList<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            methods.add((Element) nodes.item(i));
        }
        return methods;
    }

    /** Failed test runs (a data-provider test counts once per failing row), from the suite totals. */
    static int countFailedRuns(Path testngXml) throws Exception {
        Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(testngXml.toFile());
        return Integer.parseInt(document.getDocumentElement().getAttribute("failed"));
    }

    /** "AuthApiTest.wrongCredentialsAreRejected", or "BDD: <scenario name>" for a Cucumber scenario. */
    static String testName(Element method) {
        if ("runScenario".equals(method.getAttribute("name"))) {
            NodeList values = method.getElementsByTagName("value");
            if (values.getLength() > 0) {
                return "BDD: " + values.item(0).getTextContent().trim().replaceAll("^\"|\"$", "");
            }
        }
        String className = ((Element) method.getParentNode()).getAttribute("name");
        return className.substring(className.lastIndexOf('.') + 1) + "." + method.getAttribute("name");
    }

    static void need(String[] args, int count) {
        if (args.length < count) {
            usage();
        }
    }

    static void usage() {
        System.err.println("""
                Usage:
                  java BugKill.java matrix <bugs.ts>
                  java BugKill.java list   <bugs.ts>
                  java BugKill.java result <bug|NONE> <bugs.ts> <testng-results.xml> <out.properties>
                  java BugKill.java report <results dir> <bugs.ts> <out.md>""");
        System.exit(2);
    }
}
