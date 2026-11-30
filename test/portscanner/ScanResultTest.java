package portscanner;

import java.time.Instant;

/**
 * Checks for ScanResult (FR-1.3, FR-3.1, FR-8.1 in part).
 * Rules: docs/design/ScanResult-douc.md, section 4.
 *
 * Not checked on purpose: state and reason pairs (for example OPEN with TIMEOUT) and a missing connect
 * time on an OPEN result. ScanResult does not enforce them.
 *
 * No test library is needed. Run from the project root:
 *   javac -d out src/portscanner/*.java test/portscanner/ScanResultTest.java
 *   java -cp out portscanner.ScanResultTest
 * Exit code 0 = all passed, 1 = at least one failed.
 */
public class ScanResultTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {

        // --- every field set is stored ---
        Instant when = Instant.parse("2026-11-28T10:00:00Z");
        ScanResult all = ScanResult.builder()
                .target("example.com").resolvedAddress("192.0.2.1").port("443")
                .protocol(Protocol.TCP).state(PortState.CLOSED).reason(Reason.REFUSED)
                .confidence(Confidence.UNVERIFIED).connectTimeMs(41).message("note").timestamp(when)
                .build();
        check("target is stored", "example.com".equals(all.getTarget()));
        check("resolved address is stored", "192.0.2.1".equals(all.getResolvedAddress()));
        check("port is stored", "443".equals(all.getPort()));
        check("protocol is stored", all.getProtocol() == Protocol.TCP);
        check("state is stored", all.getState() == PortState.CLOSED);
        check("reason is stored", all.getReason() == Reason.REFUSED);
        check("confidence is stored", all.getConfidence() == Confidence.UNVERIFIED);
        check("connect time is stored", all.getConnectTimeMs() != null && all.getConnectTimeMs() == 41L);
        check("message is stored", "note".equals(all.getMessage()));
        check("timestamp is stored", when.equals(all.getTimestamp()));

        // --- only the required fields ---
        Instant before = Instant.now();
        ScanResult min = valid().build();
        Instant after = Instant.now();
        check("resolved address is null when not set", min.getResolvedAddress() == null);
        check("confidence is null when not set", min.getConfidence() == null);
        check("connect time is null when not set", min.getConnectTimeMs() == null);
        check("message is null when not set", min.getMessage() == null);
        check("timestamp defaults to the time of building",
                min.getTimestamp() != null && !min.getTimestamp().isBefore(before) && !min.getTimestamp().isAfter(after));

        // --- required fields ---
        refused("no target", ScanResult.builder().port("80").protocol(Protocol.TCP)
                .state(PortState.OPEN).reason(Reason.CONNECTED), "Target is required");
        refused("port(null)", valid().port(null), "Port is required");
        refused("protocol(null)", valid().protocol(null), "Protocol is required");
        refused("state(null)", valid().state(null), "State is required");
        refused("reason(null)", valid().reason(null), "Reason is required");
        refused("nothing set (the target is reported first)", ScanResult.builder(), "Target is required");

        // --- blank text ---
        refused("empty target", valid().target(""), "Target must not be blank");
        refused("target of spaces", valid().target("   "), "Target must not be blank");
        refused("empty port", valid().port(""), "Port must not be blank");
        refused("port of spaces", valid().port("  "), "Port must not be blank");

        // --- confidence exactly when the reason is REFUSED (FR-3.1) ---
        refused("REFUSED without confidence",
                valid().state(PortState.CLOSED).reason(Reason.REFUSED), "A refused result needs a confidence");
        for (Confidence c : Confidence.values()) {
            accepted("REFUSED with " + c, valid().state(PortState.CLOSED).reason(Reason.REFUSED).confidence(c));
        }
        for (Reason r : Reason.values()) {
            if (r != Reason.REFUSED) {
                accepted(r + " without confidence", valid().reason(r));
                refused(r + " with confidence", valid().reason(r).confidence(Confidence.UNVERIFIED),
                        "Only a refused result can have a confidence");
            }
        }

        // --- connect time ---
        accepted("connect time 0", valid().connectTimeMs(0));
        accepted("connect time Long.MAX_VALUE", valid().connectTimeMs(Long.MAX_VALUE));
        refused("connect time -1", valid().connectTimeMs(-1), "Connect time must not be negative");
        refused("connect time Long.MIN_VALUE", valid().connectTimeMs(Long.MIN_VALUE),
                "Connect time must not be negative");

        // --- an out-of-range port stays as text (FR-1.3) ---
        ScanResult bad = valid().port("70000").state(PortState.ERROR).reason(Reason.INVALID_INPUT).build();
        check("port 70000 is kept as text", "70000".equals(bad.getPort()));

        // --- the builder: last call wins, and reuse ---
        check("the last call wins", "81".equals(valid().port("80").port("81").build().getPort()));
        ScanResult.Builder b = valid();
        ScanResult first = b.build();
        pause();
        b.port("22");
        ScanResult second = b.build();
        check("builder reuse: the first result keeps its port", "80".equals(first.getPort()));
        check("builder reuse: the second result has the new port", "22".equals(second.getPort()));
        check("builder reuse: each result gets its own timestamp",
                second.getTimestamp().isAfter(first.getTimestamp()));

        System.out.println();
        System.out.println("passed: " + passed + ", failed: " + failed);
        System.exit(failed == 0 ? 0 : 1);
    }

    /** A builder with only the required fields: an OPEN result for port 80. */
    private static ScanResult.Builder valid() {
        return ScanResult.builder().target("127.0.0.1").port("80").protocol(Protocol.TCP)
                .state(PortState.OPEN).reason(Reason.CONNECTED);
    }

    /** build() must throw IllegalArgumentException with exactly this message. */
    private static void refused(String name, ScanResult.Builder builder, String expected) {
        try {
            builder.build();
            check(name + " is refused (no exception thrown)", false);
        } catch (IllegalArgumentException e) {
            check(name + " is refused: " + expected, expected.equals(e.getMessage()));
        }
    }

    private static void accepted(String name, ScanResult.Builder builder) {
        try {
            builder.build();
            check(name + " is accepted", true);
        } catch (IllegalArgumentException e) {
            check(name + " is accepted (threw " + e.getMessage() + ")", false);
        }
    }

    /** Lets the clock move, so two timestamps can differ. */
    private static void pause() {
        try {
            Thread.sleep(20);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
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
