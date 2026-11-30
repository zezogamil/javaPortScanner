package portscanner;

import java.nio.file.Path;
import java.util.OptionalInt;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;

/**
 * Checks for ScanOptions (FR-1.8, FR-2.9, FR-2.10, FR-9.2, FR-9.3, FR-9.4).
 * Rules: docs/decisions/scan-options.md, section 3. Numbers other than the timeout and the
 * retries default are judgments (no value in the SRS).
 *
 * ScanOptions only stores and checks values. It does not open the scope file (FR-9.8 is the
 * scope-file loader's job), so a path to a missing file is accepted here.
 *
 * No test library is needed. Run from the project root:
 *   javac -d out src/portscanner/*.java test/portscanner/ScanOptionsTest.java
 *   java -cp out portscanner.ScanOptionsTest
 * Exit code 0 = all passed, 1 = at least one failed.
 */
public class ScanOptionsTest {

    private static int passed = 0;
    private static int failed = 0;

    private static final Path SCOPE = Path.of("scope.txt");

    /** A builder that already has the required scope file (FR-9.4). */
    private static ScanOptions.Builder base() {
        return ScanOptions.builder().scopeFile(SCOPE);
    }

    public static void main(String[] args) {
        // --- the constants hold the decided numbers ---
        check("DEFAULT_TIMEOUT_SECONDS is 3", ScanOptions.DEFAULT_TIMEOUT_SECONDS == 3);
        check("timeout range is 1 to 30", ScanOptions.MIN_TIMEOUT_SECONDS == 1 && ScanOptions.MAX_TIMEOUT_SECONDS == 30);
        check("retries default 1, range 0 to 5", ScanOptions.DEFAULT_RETRIES_ATTEMPTS == 1
                && ScanOptions.MIN_RETRIES_ATTEMPTS == 0 && ScanOptions.MAX_RETRIES_ATTEMPTS == 5);
        check("concurrency default 20, range 1 to 100", ScanOptions.DEFAULT_CONCURRENCY == 20
                && ScanOptions.MIN_CONCURRENCY == 1 && ScanOptions.MAX_CONCURRENCY == 100);
        check("rate default 100, range 1 to 1000", ScanOptions.DEFAULT_RATE_PER_SECOND == 100
                && ScanOptions.MIN_RATE_PER_SECOND == 1 && ScanOptions.MAX_RATE_PER_SECOND == 1000);
        check("control port range is 1 to 65535", ScanOptions.MIN_CONTROL_PORT == 1 && ScanOptions.MAX_CONTROL_PORT == 65535);

        // --- the scope file is required (FR-9.4) ---
        usageError("scope file not set", ScanOptions.builder());
        usageError("scope file set to null", ScanOptions.builder().scopeFile(null));
        usageError("good values but no scope file", ScanOptions.builder().timeoutSeconds(5).retriesAttempts(2));
        try {
            ScanOptions o = ScanOptions.builder().scopeFile(SCOPE).build();
            check("scope file path is stored", o.getScopeFile() == SCOPE);
            check("a path to a missing file is accepted (the loader checks the file later)",
                    ScanOptions.builder().scopeFile(Path.of("/no/such/file.txt")).build().getScopeFile() != null);
            check("scope file: the last call wins", ScanOptions.builder().scopeFile(Path.of("a.txt"))
                    .scopeFile(Path.of("b.txt")).build().getScopeFile().equals(Path.of("b.txt")));
        } catch (ScanException e) {
            check("scope file setup threw " + e.getMessage(), false);
        }

        // --- defaults, with only the scope file set ---
        try {
            ScanOptions d = base().build();
            check("default timeout is 3", d.getTimeoutSeconds() == 3);
            check("default retries is 1", d.getRetriesAttempts() == 1);
            check("default concurrency is 20", d.getConcurrency() == 20);
            check("default rate is 100", d.getRatePerSecond() == 100);
            check("default control port is none", !d.getControlPort().isPresent());
            check("default allowLargeScan is false", !d.isAllowLargeScan());
        } catch (ScanException e) {
            check("defaults setup threw " + e.getMessage(), false);
        }

        // --- timeout (FR-1.8): whole seconds, 1 to 30 ---
        accepted("timeout", v -> base().timeoutSeconds(v), ScanOptions::getTimeoutSeconds, 1, 2, 3, 29, 30);
        refused("timeout", v -> base().timeoutSeconds(v), 0, 31, -1, 100, Integer.MAX_VALUE, Integer.MIN_VALUE);

        // --- retries (FR-2.9): 0 to 5 (range is a judgment) ---
        accepted("retries", v -> base().retriesAttempts(v), ScanOptions::getRetriesAttempts, 0, 1, 2, 5);
        refused("retries", v -> base().retriesAttempts(v), -1, 6, 100, Integer.MAX_VALUE, Integer.MIN_VALUE);

        // --- concurrency (FR-9.2): 1 to 100 (judgment) ---
        accepted("concurrency", v -> base().concurrency(v), ScanOptions::getConcurrency, 1, 2, 20, 99, 100);
        refused("concurrency", v -> base().concurrency(v), 0, 101, -1, 1000, Integer.MAX_VALUE, Integer.MIN_VALUE);

        // --- rate in probes per second (FR-9.2): 1 to 1000 (judgment) ---
        accepted("rate", v -> base().ratePerSecond(v), ScanOptions::getRatePerSecond, 1, 2, 100, 999, 1000);
        refused("rate", v -> base().ratePerSecond(v), 0, 1001, -1, 5000, Integer.MAX_VALUE, Integer.MIN_VALUE);

        // --- control port (FR-2.10): none, or 1 to 65535 ---
        accepted("control port", v -> base().controlPort(v), o -> o.getControlPort().getAsInt(), 1, 80, 443, 49152, 65535);
        refused("control port", v -> base().controlPort(v), 0, 65536, -1, 100000, Integer.MAX_VALUE, Integer.MIN_VALUE);

        // --- allowLargeScan (FR-9.3): a boolean, nothing to refuse ---
        try {
            check("allowLargeScan(true) is true", base().allowLargeScan(true).build().isAllowLargeScan());
            check("allowLargeScan(false) is false", !base().allowLargeScan(false).build().isAllowLargeScan());
            check("allowLargeScan: true then false gives false (last call wins)",
                    !base().allowLargeScan(true).allowLargeScan(false).build().isAllowLargeScan());
            check("allowLargeScan: false then true gives true",
                    base().allowLargeScan(false).allowLargeScan(true).build().isAllowLargeScan());
        } catch (ScanException e) {
            check("allowLargeScan setup threw " + e.getMessage(), false);
        }

        // --- last call wins, for a number ---
        try {
            check("timeout: the last call wins", base().timeoutSeconds(5).timeoutSeconds(10).build().getTimeoutSeconds() == 10);
            check("control port: the last call wins", base().controlPort(1).controlPort(9000).build().getControlPort().getAsInt() == 9000);
        } catch (ScanException e) {
            check("last-call setup threw " + e.getMessage(), false);
        }

        // --- all seven settings together ---
        try {
            ScanOptions all = ScanOptions.builder().scopeFile(SCOPE).timeoutSeconds(10).retriesAttempts(4)
                    .concurrency(50).ratePerSecond(250).controlPort(8080).allowLargeScan(true).build();
            OptionalInt cp = all.getControlPort();
            check("all seven settings are stored", all.getTimeoutSeconds() == 10 && all.getRetriesAttempts() == 4
                    && all.getConcurrency() == 50 && all.getRatePerSecond() == 250 && cp.isPresent()
                    && cp.getAsInt() == 8080 && all.isAllowLargeScan() && all.getScopeFile() == SCOPE);
        } catch (ScanException e) {
            check("all-settings setup threw " + e.getMessage(), false);
        }

        // --- one bad value is refused even when everything else is good ---
        usageError("bad timeout, rest good", base().timeoutSeconds(99).retriesAttempts(2).concurrency(5));
        usageError("bad retries, rest good", base().timeoutSeconds(5).retriesAttempts(9));
        usageError("bad concurrency, rest good", base().timeoutSeconds(5).concurrency(200));
        usageError("bad rate, rest good", base().timeoutSeconds(5).ratePerSecond(2000));
        usageError("bad control port, rest good", base().timeoutSeconds(5).controlPort(70000));
        usageError("allowLargeScan(true) does not hide a bad timeout", base().allowLargeScan(true).timeoutSeconds(99));

        // --- an object that was built does not change when the builder is used again ---
        try {
            ScanOptions.Builder b = base().timeoutSeconds(7).controlPort(22);
            ScanOptions first = b.build();
            b.timeoutSeconds(9).controlPort(23).allowLargeScan(true);
            ScanOptions second = b.build();
            check("builder reuse: the first object keeps its values", first.getTimeoutSeconds() == 7
                    && first.getControlPort().getAsInt() == 22 && !first.isAllowLargeScan());
            check("builder reuse: the second object has the new values", second.getTimeoutSeconds() == 9
                    && second.getControlPort().getAsInt() == 23 && second.isAllowLargeScan());
        } catch (ScanException e) {
            check("builder reuse setup threw " + e.getMessage(), false);
        }

        System.out.println();
        System.out.println("passed: " + passed + ", failed: " + failed);
        System.exit(failed == 0 ? 0 : 1);
    }

    /** Each value is accepted and read back unchanged. */
    private static void accepted(String field, IntFunction<ScanOptions.Builder> setter,
                                 ToIntFunction<ScanOptions> reader, int... values) {
        for (int v : values) {
            String name = field + " " + v + " is accepted";
            try {
                ScanOptions o = setter.apply(v).build();
                check(name + " and stored", reader.applyAsInt(o) == v);
            } catch (ScanException e) {
                check(name + " but threw: " + e.getMessage(), false);
            }
        }
    }

    /** Each value must throw ScanException of kind USAGE, with a message. */
    private static void refused(String field, IntFunction<ScanOptions.Builder> setter, int... values) {
        for (int v : values) {
            usageError(field + " " + v + " is refused", setter.apply(v));
        }
    }

    /** build() must throw ScanException of kind USAGE with a message that is not empty. */
    private static void usageError(String name, ScanOptions.Builder builder) {
        try {
            builder.build();
            check(name + " (no exception thrown)", false);
        } catch (ScanException e) {
            boolean hasMessage = e.getMessage() != null && !e.getMessage().isBlank();
            check(name + " (USAGE error with a message)", e.getKind() == ScanException.Kind.USAGE && hasMessage);
        }
    }

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("PASS  " + name);
        } else {
            failed++;
            System.out.println("FAIL  " + name);
        }
    }
}
