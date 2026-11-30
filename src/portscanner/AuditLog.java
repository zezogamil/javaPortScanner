package portscanner;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;


class AuditLog {
    static void write(Path logFile, Path scopeFile, Instant startTime, String target,
                      boolean outOfScope, List<Integer> ports) throws ScanException {
        try {
            String record = "start=" + startTime
                    + " user=" + System.getProperty("user.name")
                    + " scopeFileSha256=" + sha256(scopeFile)
                    + " targets=" + target
                    + " outOfScope=" + (outOfScope ? target : "none")
                    + " testedPorts=" + join(ports)
                    + " ftpCheck=not_run tlsOverride=none resultFile=none"
                    + System.lineSeparator();

            Set<PosixFilePermission> ownerOnly = PosixFilePermissions.fromString("rw-------");
            if (Files.notExists(logFile)) {
                Files.createFile(logFile, PosixFilePermissions.asFileAttribute(ownerOnly));
            }
            Files.setPosixFilePermissions(logFile, ownerOnly);
            Files.writeString(logFile, record, StandardOpenOption.APPEND);
        } catch (IOException | UnsupportedOperationException e) {
            throw new ScanException(ScanException.Kind.AUDIT, "Cannot write audit log: " + logFile);
        }
    }


    private static String sha256(Path file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(Files.readAllBytes(file)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }


    private static String join(List<Integer> ports) {
        if (ports.isEmpty()) {
            return "none";
        }
        StringBuilder text = new StringBuilder();
        for (int port : ports) {
            if (text.length() > 0) {
                text.append(',');
            }
            text.append(port);
        }
        return text.toString();
    }
}
