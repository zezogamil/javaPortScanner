package portscanner;

/**
 * Checks for ScanRequest (FR-1.1, FR-1.2, FR-1.4, FR-1.7).
 * Rules: docs/decisions/scan-request.md, section 3.
 *
 * Thesis build: one target per run, TCP only (a UDP request is refused), and a forced IP version
 * (FR-1.7) is refused. The target and the port list are built with Target.parse and PortSpec.parse.
 * Message wording is not tested, only that a message exists.
 *
 * No test library is needed. Run from the project root:
 *   javac -d out src/portscanner/*.java test/portscanner/ScanRequestTest.java
 *   java -cp out portscanner.ScanRequestTest
 * Exit code 0 = all passed, 1 = at least one failed.
 */
public class ScanRequestTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        Target t1;
        Target t2;
        PortSpec p1;
        PortSpec p2;
        try {
            t1 = Target.parse("127.0.0.1");
            t2 = Target.parse("example.com");
            p1 = PortSpec.parse("80,443");
            p2 = PortSpec.parse("22");
        } catch (ScanException e) {
            System.out.println("FAIL  setup threw " + e.getMessage());
            System.exit(1);
            return;
        }

        // --- defaults and stored values ---
        try {
            ScanRequest d = ScanRequest.builder().target(t1).ports(p1).build();
            check("default protocol is TCP (FR-1.4)", d.getProtocol() == Protocol.TCP);
            check("default IP version is ANY", d.getIpVersion() == IpVersion.ANY);
            check("the target is stored (same object)", d.getTarget() == t1);
            check("the ports are stored (same object)", d.getPort() == p1);
        } catch (ScanException e) {
            check("defaults setup threw " + e.getMessage(), false);
        }

        // --- values given on purpose, same as the defaults ---
        try {
            ScanRequest e1 = ScanRequest.builder().target(t1).ports(p1)
                    .protocol(Protocol.TCP).ipVersion(IpVersion.ANY).build();
            check("protocol(TCP) and ipVersion(ANY) are accepted", e1.getProtocol() == Protocol.TCP
                    && e1.getIpVersion() == IpVersion.ANY);
        } catch (ScanException e) {
            check("explicit defaults threw " + e.getMessage(), false);
        }

        // --- a required part is missing (usage errors) ---
        usageError("nothing set", ScanRequest.builder());
        usageError("no target", ScanRequest.builder().ports(p1));
        usageError("no ports", ScanRequest.builder().target(t1));
        usageError("target(null)", ScanRequest.builder().target(null).ports(p1));
        usageError("ports(null)", ScanRequest.builder().target(t1).ports(null));

        // --- not supported in the thesis build (usage errors) ---
        usageError("UDP (FR-1.4: TCP only in the thesis)", ScanRequest.builder().target(t1).ports(p1).protocol(Protocol.UDP));
        usageError("forced IPv4 (FR-1.7 is outside the thesis)", ScanRequest.builder().target(t1).ports(p1).ipVersion(IpVersion.IPV4));
        usageError("forced IPv6 (FR-1.7 is outside the thesis)", ScanRequest.builder().target(t1).ports(p1).ipVersion(IpVersion.IPV6));
        usageError("protocol(null)", ScanRequest.builder().target(t1).ports(p1).protocol(null));
        usageError("ipVersion(null)", ScanRequest.builder().target(t1).ports(p1).ipVersion(null));

        // --- the order of the checks: the first fault is the one reported ---
        check("with nothing set, the missing target is reported first (not the missing ports)",
                message(ScanRequest.builder()).equals(message(ScanRequest.builder().ports(p1))));
        check("a missing target is reported before a UDP request",
                message(ScanRequest.builder().ports(p1)).equals(
                        message(ScanRequest.builder().ports(p1).protocol(Protocol.UDP))));
        check("a missing target is reported before a forced IP version",
                message(ScanRequest.builder().ports(p1)).equals(
                        message(ScanRequest.builder().ports(p1).ipVersion(IpVersion.IPV4))));
        check("missing ports are reported before a UDP request",
                message(ScanRequest.builder().target(t1)).equals(
                        message(ScanRequest.builder().target(t1).protocol(Protocol.UDP))));
        check("UDP is reported before a forced IP version",
                message(ScanRequest.builder().target(t1).ports(p1).protocol(Protocol.UDP)).equals(
                        message(ScanRequest.builder().target(t1).ports(p1).protocol(Protocol.UDP).ipVersion(IpVersion.IPV4))));
        check("the four faults give different messages",
                distinct(message(ScanRequest.builder().ports(p1)),
                        message(ScanRequest.builder().target(t1)),
                        message(ScanRequest.builder().target(t1).ports(p1).protocol(Protocol.UDP)),
                        message(ScanRequest.builder().target(t1).ports(p1).ipVersion(IpVersion.IPV4))));

        // --- the last call wins ---
        try {
            ScanRequest w = ScanRequest.builder().target(t1).target(t2).ports(p1).ports(p2).build();
            check("target: the last call wins", w.getTarget() == t2);
            check("ports: the last call wins", w.getPort() == p2);
            ScanRequest back = ScanRequest.builder().target(t1).ports(p1)
                    .protocol(Protocol.UDP).protocol(Protocol.TCP)
                    .ipVersion(IpVersion.IPV6).ipVersion(IpVersion.ANY).build();
            check("protocol and IP version: a later valid value replaces an earlier invalid one",
                    back.getProtocol() == Protocol.TCP && back.getIpVersion() == IpVersion.ANY);
        } catch (ScanException e) {
            check("last-call setup threw " + e.getMessage(), false);
        }

        // --- an object that was built does not change when the builder is used again ---
        try {
            ScanRequest.Builder b = ScanRequest.builder().target(t1).ports(p1);
            ScanRequest first = b.build();
            b.target(t2).ports(p2);
            ScanRequest second = b.build();
            check("builder reuse: the first object keeps its target and ports",
                    first.getTarget() == t1 && first.getPort() == p1);
            check("builder reuse: the second object has the new target and ports",
                    second.getTarget() == t2 && second.getPort() == p2);
        } catch (ScanException e) {
            check("builder reuse setup threw " + e.getMessage(), false);
        }

        // --- the kinds of target, as parsed, are all accepted (the request does not look inside) ---
        try {
            Target v6 = Target.parse("::1");
            Target host = Target.parse("localhost");
            check("an IPv6 target is accepted", ScanRequest.builder().target(v6).ports(p1).build().getTarget() == v6);
            check("a hostname target is accepted", ScanRequest.builder().target(host).ports(p1).build().getTarget() == host);
        } catch (ScanException e) {
            check("target kinds setup threw " + e.getMessage(), false);
        }

        System.out.println();
        System.out.println("passed: " + passed + ", failed: " + failed);
        System.exit(failed == 0 ? 0 : 1);
    }

    /** build() must throw ScanException of kind USAGE with a message that is not empty. */
    private static void usageError(String name, ScanRequest.Builder builder) {
        try {
            builder.build();
            check(name + " is refused (no exception thrown)", false);
        } catch (ScanException e) {
            boolean hasMessage = e.getMessage() != null && !e.getMessage().isBlank();
            check(name + " is refused (USAGE error with a message)",
                    e.getKind() == ScanException.Kind.USAGE && hasMessage);
        }
    }

    /** The message of the error that build() throws, or "no error" when it does not throw. */
    private static String message(ScanRequest.Builder builder) {
        try {
            builder.build();
            return "no error";
        } catch (ScanException e) {
            return String.valueOf(e.getMessage());
        }
    }

    private static boolean distinct(String a, String b, String c, String d) {
        return !a.equals(b) && !a.equals(c) && !a.equals(d) && !b.equals(c) && !b.equals(d) && !c.equals(d);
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
