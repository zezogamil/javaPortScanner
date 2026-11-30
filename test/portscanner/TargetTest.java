package portscanner;

import portscanner.Target.TargetKind;

/**
 * Checks for Target.parse (FR-1.1, FR-1.3).
 * Rules: docs/decisions/target-parsing.md, sections 4.2 to 4.4 and the test list in section 6.
 *
 * Format only: no DNS and no network. A well-formed name that does not exist passes parse.
 * parse(null) is a USAGE error, the same as an empty text (decided by the author 2026-11-21).
 *
 * No test library is needed. Run from the project root:
 *   javac -d out src/portscanner/*.java test/portscanner/TargetTest.java
 *   java -cp out portscanner.TargetTest
 * Exit code 0 = all passed, 1 = at least one failed.
 */
public class TargetTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        String label63 = "a".repeat(63);
        String label64 = "a".repeat(64);
        // 63 + 1 + 63 + 1 + 63 + 1 + 61 = 253 characters, and one more makes 254
        String name253 = label63 + "." + label63 + "." + label63 + "." + "a".repeat(61);
        String name254 = name253 + "a";

        // --- IPv4 valid (4.2 a, b) ---
        kind("10.0.0.1", TargetKind.IPV4);
        kind("192.168.1.5", TargetKind.IPV4);
        kind("0.0.0.0", TargetKind.IPV4);          // special but well formed: parse accepts (4.3 b)
        kind("127.0.0.1", TargetKind.IPV4);
        kind("224.0.0.1", TargetKind.IPV4);
        kind("255.255.255.255", TargetKind.IPV4);

        // --- IPv4 invalid: a usage error, never a hostname (4.2 a, b) ---
        usageError("256.1.1.1");
        usageError("1.2.3.256");
        usageError("999.1.1.1");
        usageError("127.1");                       // short form
        usageError("192.168.1");                   // short form
        usageError("1.2.3.4.5");
        usageError("192.168.001.005");             // leading zeros
        usageError("01.2.3.4");
        usageError("1..2.3");
        usageError("1.2.3.");
        usageError(".1.2.3");
        usageError("...");
        usageError("1.2.3.99999999999");

        // --- IPv6 valid (4.2 c) ---
        kind("::1", TargetKind.IPV6);
        kind("::", TargetKind.IPV6);
        kind("fe80::1", TargetKind.IPV6);
        kind("2001:db8:0:0:0:0:0:1", TargetKind.IPV6);
        kind("2001:DB8::ff00:42:8329", TargetKind.IPV6);
        kind("1::", TargetKind.IPV6);
        kind("FFFF:ffff:FFFF:ffff:FFFF:ffff:FFFF:ffff", TargetKind.IPV6);

        // --- IPv6 invalid, refused by decision 4.2 (c) ---
        usageError("fe80::1%eth0");                // zone id
        usageError("[::1]");                       // brackets
        usageError("::ffff:1.2.3.4");              // IPv4 tail
        usageError("12345::1");                    // group longer than 4
        usageError("1::2::3");                     // two "::"
        usageError(":::");
        usageError("1:::2");
        usageError("g::1");                        // not a hex digit

        // --- IPv6 group count (JUDGMENT, not in the decision record: 8 groups without "::",
        //     at most 7 written groups with "::"; RFC 4291 not read, unconfirmed) ---
        kind("1:2:3:4:5:6:7::", TargetKind.IPV6);
        kind("::2:3:4:5:6:7:8", TargetKind.IPV6);
        usageError("1:2:3");
        usageError("1:2:3:4:5:6:7:8:9");
        usageError("1:2:3:4:5:6:7:8::");
        usageError("::1:2:3:4:5:6:7:8");
        usageError("1:2:3:4:5:6:7:");              // single colon at the end
        usageError(":1:2:3:4:5:6:7");              // single colon at the start

        // --- IPv6: full list of accepted forms (added 2026-11-22; RFC 4291 2.2, RFC 5952 2.1 to 2.3) ---
        kind("2001:db8:aaaa:bbbb:cccc:dddd:eeee:ffff", TargetKind.IPV6);   // full form, lowercase
        kind("ABCD:EF01:2345:6789:ABCD:EF01:2345:6789", TargetKind.IPV6);  // full form, uppercase
        kind("2001:DB8:0:0:8:800:200C:417A", TargetKind.IPV6);             // shortened groups
        kind("2001:db8:aaaa:bbbb:cccc:dddd:eeee:0001", TargetKind.IPV6);   // leading zeros kept
        kind("0:0:0:0:0:0:0:0", TargetKind.IPV6);                          // all zeros, full form
        kind("0:0:0:0:0:0:0:1", TargetKind.IPV6);                          // loopback, full form
        kind("::ffff:1", TargetKind.IPV6);                                 // "::" at the start, short
        kind("2001:db8::", TargetKind.IPV6);                               // "::" at the end
        kind("2001:db8::1", TargetKind.IPV6);                              // "::" in the middle
        kind("ff02::1", TargetKind.IPV6);                                  // multicast
        kind("1:2:3:4:5:6::8", TargetKind.IPV6);                           // 7 written groups, "::" in the middle
        kind("2001:db8::aaaa:0:0:1", TargetKind.IPV6);                     // "::" for several zero groups
        text("\t2001:db8::1\t", "2001:db8::1");                            // tab around, trimmed

        // --- IPv6: full list of refused forms (added 2026-11-22) ---
        usageError("1:2:3:4:5:6:7:12345");         // last group over 4 digits
        usageError("0x1::1");                      // 0x prefix
        usageError("1:2:3:4:5:6:7");               // 7 groups and no "::" (boundary)
        usageError("1:2:3:4::5:6:7:8");            // 8 written groups, "::" in the middle
        usageError("1:2:3:4:5::6:7:8:9");          // 9 written groups, "::" in the middle
        usageError("1:2::3:");                     // empty group at the end
        usageError("0:0:0:0:0:ffff:1.2.3.4");      // IPv4 tail, full form
        usageError("[2001:db8::1]:80");            // address with a port (brackets)
        usageError("2001:db8::1#80");              // address with a port (#)
        usageError("2001:db8::/64");               // prefix length
        usageError("1: 2::3");                     // space inside
        usageError("::1 ::2");                     // two addresses
        usageError("::1,::2");                     // comma inside
        usageError("::١");                    // non-ASCII digit (Arabic-Indic one)
        usageError("1：：2");              // fullwidth colons
        usageError(":");                           // a lone colon

        // --- hostname valid (4.2 rule: letters, digits, "-", dots) ---
        kind("example.com", TargetKind.HOSTNAME);
        kind("localhost", TargetKind.HOSTNAME);    // no dot is valid
        kind("My-Host.Example.COM", TargetKind.HOSTNAME);  // case kept as typed
        kind("a-b.c1.d", TargetKind.HOSTNAME);
        kind("1abc.com", TargetKind.HOSTNAME);
        kind("1.2.3.4a", TargetKind.HOSTNAME);     // not only digits and dots
        kind(label63 + ".com", TargetKind.HOSTNAME);
        kind(name253, TargetKind.HOSTNAME);        // length limits are a judgment (4.2 d)

        // --- hostname invalid (4.2, 4.3) ---
        usageError("-host.com");
        usageError("host-.com");
        usageError("host.-name.com");
        usageError("-");
        usageError("host..name");
        usageError("host_name");
        usageError("host name");
        usageError("host.example.");               // trailing dot (4.3 c)
        usageError(".example.com");
        usageError("münchen.de");             // non-ASCII (4.3 d)
        usageError("例え.jp");
        usageError("a,b");
        usageError("a@b.com");
        usageError(label64 + ".com");              // label over 63 (judgment)
        usageError(name254);                       // total over 253 (judgment)

        // --- null, empty, CIDR, several targets (4.1, 4.4) ---
        usageError(null);
        usageError("");
        usageError("   ");
        usageError("192.168.1.0/24");
        usageError("10.0.0.0/8");
        usageError("example.com/24");
        usageError("192.168.1.5, 10.0.0.1");
        usageError("192.168.1.5 10.0.0.1");

        // --- trimming: the stored text is the trimmed text ---
        text("  10.0.0.1  ", "10.0.0.1");
        text("\texample.com ", "example.com");
        text(" ::1 ", "::1");

        System.out.println();
        System.out.println("passed: " + passed + ", failed: " + failed);
        System.exit(failed == 0 ? 0 : 1);
    }

    /** Input is accepted and gets exactly this kind. */
    private static void kind(String input, TargetKind expected) {
        String name = "parse(\"" + shorten(input) + "\") is " + expected;
        try {
            Target t = Target.parse(input);
            check(name, t.getKind() == expected);
        } catch (ScanException e) {
            check(name + " but threw: " + e.getMessage(), false);
        }
    }

    /** Input must throw ScanException of kind USAGE. */
    private static void usageError(String input) {
        String name = "parse(\"" + shorten(input) + "\") is a USAGE error";
        try {
            Target.parse(input);
            check(name + " (no exception thrown)", false);
        } catch (ScanException e) {
            check(name, e.getKind() == ScanException.Kind.USAGE);
        }
    }

    /** Input is accepted and the stored text equals the expected (trimmed) text. */
    private static void text(String input, String expectedText) {
        String name = "parse(\"" + shorten(input) + "\") keeps text \"" + expectedText + "\"";
        try {
            check(name, Target.parse(input).getInputText().equals(expectedText));
        } catch (ScanException e) {
            check(name + " but threw: " + e.getMessage(), false);
        }
    }

    private static String shorten(String s) {
        if (s == null) {
            return "null";
        }
        return s.length() > 30 ? s.substring(0, 27) + "...(" + s.length() + ")" : s;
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
