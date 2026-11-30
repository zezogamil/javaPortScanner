import java.nio.file.Path;
import portscanner.*;

public class Main {

    public static void main(String[] args) {

        if (args.length != 2) {
            System.out.println("Usage: Main <host> <ports>");
            System.exit(2);
        }

        // authorization notice (FR-9.1)
        System.out.println("Warning: only scan systems you own or are authorized to test. "
                + "Unauthorized testing may violate policy or law.");

        try {
            ScanRequest request = ScanRequest.builder()
                    .target(Target.parse(args[0]))
                    .ports(PortSpec.parse(args[1]))
                    .build();

            ScanOptions options = ScanOptions.builder()
                    .scopeFile(Path.of("scope.txt"))
                    .build();

            ScanReport report = new PortScanner().run(request, options,
                    result -> System.out.println(
                            result.getPort() + " " + result.getState() + " " + result.getReason()
                            + (result.getConfidence() == null ? ""
                                    : " (" + result.getConfidence().name().toLowerCase() + ")")
                            + (result.getMessage() == null ? "" : " " + result.getMessage())));

            // Write thee summary
            System.out.println("--- Summary ---");
            System.out.println("Open:     " + report.count(PortState.OPEN));
            System.out.println("Closed:   " + report.count(PortState.CLOSED));
            System.out.println("Filtered: " + report.count(PortState.FILTERED));
            System.out.println("Error:    " + report.count(PortState.ERROR));
            System.out.println("Time:     " + report.getDuration().toMillis() + " ms");

            // explain an unverified refusal (FR-2.2, FR-2.10)
            if (report.count(PortState.CLOSED) > 0) {
                System.out.println("Note: 'unverified' means no control port available. The refusal is consistent with "
                        + "a closed port, but a firewall or other middlebox may have sent it.");
            }

            System.exit(report.hasErrors() ? 1 : 0);

        } catch (ScanException e) {
            System.out.println(e.getMessage());
            System.exit(2);
        }
    }
}
