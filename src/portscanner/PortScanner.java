package portscanner;

import java.io.IOException;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.NoRouteToHostException;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.file.Path;
import java.util.List;

public class PortScanner {

    public ScanReport run(ScanRequest request, ScanOptions options, ResultListener listener) throws ScanException {
        Instant startTime = Instant.now();
        List<ScanResult> results = new ArrayList<>();
        String address = request.getTarget().getInputText();

        // scope check before any connection (FR-9.4, FR-9.6)
        ScopeFile scope = ScopeFile.load(options.getScopeFile());
        String ip = null;
        Reason blocked = null;
        String note = null;

        if (!scope.allows(address)) {
            blocked = Reason.INVALID_INPUT;
            note = "out_of_scope";
        } else {
            try {
                ip = InetAddress.getByName(address).getHostAddress();
                if (request.getTarget().getKind() == Target.TargetKind.HOSTNAME && !scope.allows(ip)) {
                    blocked = Reason.INVALID_INPUT;
                    note = "out_of_scope";
                }
            } catch (UnknownHostException e) {
                blocked = Reason.DNS_FAILURE;
                note = "cannot resolve host";
            }
        }

        // audit record before any connection (FR-9.9)
        AuditLog.write(Path.of("audit.log"), options.getScopeFile(), startTime, address,
                "out_of_scope".equals(note),
                blocked == null ? request.getPort().getValidPorts() : List.of());

        // pause between ports (FR-9.2)
        int pauseMs = (int) Math.ceil(1000.0 / options.getRatePerSecond());

        // Valid-ports Loop
        for (int port : request.getPort().getValidPorts()) {
            ScanResult result;
            if (blocked == null) {
                result = testPort(address, ip, port, options.getTimeoutSeconds());
                try {
                    Thread.sleep(pauseMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            } else {
                result = ScanResult.builder()
                        .target(address)
                        .port(String.valueOf(port))
                        .protocol(Protocol.TCP)
                        .state(PortState.ERROR)
                        .reason(blocked)
                        .message(note)
                        .build();
            }
            listener.onResult(result);
            results.add(result);
        }

        // invalid-ports loop
        for (String invalidPort : request.getPort().getInvalidPorts()){
            ScanResult result = ScanResult.builder()
                    .target(address)
                    .port(invalidPort)
                    .protocol(Protocol.TCP)
                    .state(PortState.ERROR)
                    .reason(Reason.INVALID_INPUT)
                    .build();
            listener.onResult(result);
            results.add(result);
        }

        return new ScanReport(results, startTime, Duration.between(startTime, Instant.now()));
    }

    //TEST METHOD
    ScanResult testPort(String address, String ip, int port, int timeoutSeconds) {
        ScanResult.Builder builder = ScanResult.builder()
                .target(address)
                .resolvedAddress(ip)
                .port(String.valueOf(port))
                .protocol(Protocol.TCP);

        long start = System.nanoTime();

        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(ip, port), timeoutSeconds * 1000);
            builder.state(PortState.OPEN)
                    .reason(Reason.CONNECTED)
                    .connectTimeMs((System.nanoTime() - start) / 1_000_000);
        } catch (SocketTimeoutException e) {
            builder.state(PortState.FILTERED)
                    .reason(Reason.TIMEOUT);
        } catch (ConnectException e) {
            builder.state(PortState.CLOSED)
                    .reason(Reason.REFUSED)
                    .confidence(Confidence.UNVERIFIED);
        }catch (NoRouteToHostException e) {
            builder.state(PortState.ERROR)
                    .reason(Reason.NO_ROUTE)
                    .message(e.getMessage());
        } catch (IOException e) {
            builder.state(PortState.ERROR)
                    .reason(Reason.OTHER)
                    .message(e.getMessage());
        }
        return builder.build();
    }
}
