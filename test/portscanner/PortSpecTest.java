package portscanner;

import java.util.List;

/**
 * Checks for PortSpec.parse (FR-1.2, FR-1.3), size() and contains().
 * Rules: docs/decisions/portspec-parsing.md, section 4.
 *
 * No test library is needed. Run from the project root:
 *   javac -d out src/portscanner/*.java test/portscanner/PortSpecTest.java
 *   java -cp out portscanner.PortSpecTest
 * Exit code 0 = all passed, 1 = at least one failed.
 */
public class PortSpecTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        // --- single ports ---
        valid("80", List.of(80));
        valid("65535", List.of(65535));
        valid("1", List.of(1));
        valid(" 80 , 443 ", List.of(80, 443));

        // --- duplicates: kept once, first-typed order ---
        valid("80,80", List.of(80));
        valid("443,80,443", List.of(443, 80));
        result("70000,70000", List.of(), List.of("70000"));

        // --- out of range: kept as typed, run continues ---
        result("0", List.of(), List.of("0"));
        result("65536", List.of(), List.of("65536"));
        result("700000", List.of(), List.of("700000"));
        result("99999999999", List.of(), List.of("99999999999"));
        result("80,70000", List.of(80), List.of("70000"));

        // --- ranges ---
        valid("1-3", List.of(1, 2, 3));
        valid("80-80", List.of(80));
        valid("1-3,2", List.of(1, 2, 3));
        valid("443,1-3,80", List.of(443, 1, 2, 3, 80));
        valid("65535-65535", List.of(65535));
        result("1-70000", List.of(), List.of("1-70000"));
        result("70000-50", List.of(), List.of("70000-50"));
        result("0-5", List.of(), List.of("0-5"));
        result("99999999999-5", List.of(), List.of("99999999999-5"));

        // --- usage errors (the whole run stops) ---
        usageError("");
        usageError("80,");
        usageError(",80");
        usageError("abc");
        usageError("80,abc");
        usageError("080");
        usageError("100-50");
        usageError("3-1,5");
        usageError("1-");
        usageError("5-");
        usageError("-");
        usageError("--5");
        usageError("1-2-3");
        usageError("1 - 100");
        usageError("1-2_3");

        // --- signs and symbols (docs/decisions/portspec-parsing.md, 2.8) ---
        usageError("-5");
        usageError("+80");
        usageError("=80");
        usageError("80?");
        usageError("8!0");
        usageError("//80");
        usageError(".5");
        usageError("8.0");
        usageError("0x50");

        // --- size() and contains() ---
        try {
            PortSpec ps = PortSpec.parse("1-3,80,70000");
            check("size counts valid ports only", ps.size() == 4);
            check("contains(80) is true", ps.contains(80));
            check("contains(443) is false", !ps.contains(443));
            check("contains(70000) is false (invalid, not valid)", !ps.contains(70000));
        } catch (ScanException e) {
            check("size/contains setup threw " + e.getMessage(), false);
        }

        // --- returned lists cannot be changed ---
        try {
            PortSpec ps = PortSpec.parse("80");
            boolean blocked = false;
            try {
                ps.getValidPorts().add(1);
            } catch (UnsupportedOperationException e) {
                blocked = true;
            }
            check("getValidPorts() list is read-only", blocked);
        } catch (ScanException e) {
            check("immutability setup threw " + e.getMessage(), false);
        }

        System.out.println();
        System.out.println("passed: " + passed + ", failed: " + failed);
        System.exit(failed == 0 ? 0 : 1);
    }

    /** Input gives exactly these valid ports (in order) and no invalid ones. */
    private static void valid(String input, List<Integer> expected) {
        result(input, expected, List.of());
    }

    /** Input gives exactly these valid and invalid entries (in order). */
    private static void result(String input, List<Integer> expectedValid, List<String> expectedInvalid) {
        String name = "parse(\"" + input + "\")";
        try {
            PortSpec ps = PortSpec.parse(input);
            check(name + " valid " + expectedValid, ps.getValidPorts().equals(expectedValid));
            check(name + " invalid " + expectedInvalid, ps.getInvalidPorts().equals(expectedInvalid));
        } catch (ScanException e) {
            check(name + " should not throw, but threw: " + e.getMessage(), false);
        }
    }

    /** Input must throw ScanException of kind USAGE. */
    private static void usageError(String input) {
        String name = "parse(\"" + input + "\") is a USAGE error";
        try {
            PortSpec.parse(input);
            check(name + " (no exception thrown)", false);
        } catch (ScanException e) {
            check(name, e.getKind() == ScanException.Kind.USAGE);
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
