package portscanner;

import java.nio.file.Path;
import java.util.OptionalInt;

public class ScanOptions {

    //The timeout options
    public static final int DEFAULT_TIMEOUT_SECONDS = 3;
    public static final int MIN_TIMEOUT_SECONDS = 1;
    public static final int MAX_TIMEOUT_SECONDS = 30;

    //The retries options too
    public static final int DEFAULT_RETRIES_ATTEMPTS = 1;
    public static final int MIN_RETRIES_ATTEMPTS = 0;
    public static final int MAX_RETRIES_ATTEMPTS = 5;

    //The concurrency options too
    public static final int DEFAULT_CONCURRENCY = 20;
    public static final int MIN_CONCURRENCY = 1;
    public static final int MAX_CONCURRENCY = 100;

    //The rate options (probes per second)
    public static final int DEFAULT_RATE_PER_SECOND = 100;
    public static final int MIN_RATE_PER_SECOND = 1;
    public static final int MAX_RATE_PER_SECOND = 1000;

    //The control set
    public static final int MIN_CONTROL_PORT = 1;
    public static final int MAX_CONTROL_PORT = 65535;


    private final int timeoutSeconds;
    private final int retriesAttempts;
    private final int concurrency;
    private final int ratePerSecond;
    private final Integer controlPort;
    private final boolean allowLargeScan;
    private final Path scopeFile;

    private ScanOptions(Builder b) {
        this.timeoutSeconds = b.timeoutSeconds;
        this.retriesAttempts = b.retriesAttempts;
        this.concurrency = b.concurrency;
        this.ratePerSecond = b.ratePerSecond;
        this.controlPort = b.controlPort;
        this.allowLargeScan = b.allowLargeScan;
        this.scopeFile = b.scopeFile;
    }

    // ALL THE GETTERS
    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }
    public int getRetriesAttempts() {
        return retriesAttempts;
    }

    public int getConcurrency() {
        return concurrency;
    }

    public int getRatePerSecond() {
        return ratePerSecond;
    }

    public OptionalInt getControlPort() {
        if (controlPort == null) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(controlPort);
    }

    public boolean isAllowLargeScan() {
        return allowLargeScan;
    }

    public Path getScopeFile() {
        return scopeFile;
    }

    //THE BUILDER
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private int timeoutSeconds = DEFAULT_TIMEOUT_SECONDS;
        private int retriesAttempts = DEFAULT_RETRIES_ATTEMPTS;
        private int concurrency = DEFAULT_CONCURRENCY;
        private int ratePerSecond = DEFAULT_RATE_PER_SECOND;
        private Integer controlPort;
        private boolean allowLargeScan;
        private Path scopeFile;

        public Builder timeoutSeconds(int seconds) {
            this.timeoutSeconds = seconds;
            return this;
        }
        public Builder retriesAttempts(int attempts) {
            this.retriesAttempts = attempts;
            return this;
        }

        public Builder concurrency(int times) {
            this.concurrency = times;
            return this;
        }
        public Builder ratePerSecond(int rate) {
            this.ratePerSecond = rate;
            return this;
        }
        public Builder controlPort(int port) {
            this.controlPort = port;
            return this;
        }
        public Builder allowLargeScan(boolean allow) {
            this.allowLargeScan = allow;
            return this;
        }
        public Builder scopeFile(Path file) {
            this.scopeFile = file;
            return this;
        }

        public ScanOptions build() throws ScanException {
            if (scopeFile == null) {
                throw new ScanException(ScanException.Kind.USAGE,
                        "NO SCOPE FILE: Please give the path of a scope file. A scan cannot start without one");
            } if (timeoutSeconds < MIN_TIMEOUT_SECONDS || timeoutSeconds > MAX_TIMEOUT_SECONDS) {
                throw new ScanException(ScanException.Kind.USAGE,
                        "NOT A VALID TIMEOUT: Please enter a whole number of seconds from "
                                + MIN_TIMEOUT_SECONDS + " to " + MAX_TIMEOUT_SECONDS);
            } if (retriesAttempts <MIN_RETRIES_ATTEMPTS || retriesAttempts > MAX_RETRIES_ATTEMPTS) {
                throw new ScanException(ScanException.Kind.USAGE, "NOT VALID RETRIES: Please enter a whole number "
                        + MIN_RETRIES_ATTEMPTS + " to " + MAX_RETRIES_ATTEMPTS);
            } if (concurrency < MIN_CONCURRENCY || concurrency > MAX_CONCURRENCY) {
                throw new ScanException(ScanException.Kind.USAGE, "NOT A VALID CONCURRENCY VALUE: Please enter a whole number from "
                        + MIN_CONCURRENCY + " to " + MAX_CONCURRENCY);
            } if (ratePerSecond <MIN_RATE_PER_SECOND || ratePerSecond > MAX_RATE_PER_SECOND) {
                throw new ScanException(ScanException.Kind.USAGE, "NOT A VALID RATE VALUE: Please enter a whole number of probes per second from "
                       + MIN_RATE_PER_SECOND + " to " + MAX_RATE_PER_SECOND);
            } if (controlPort != null && (controlPort < MIN_CONTROL_PORT || controlPort > MAX_CONTROL_PORT)) {
                throw new ScanException(ScanException.Kind.USAGE, "NOT A VALID CONTROL PORT: Please enter a whole number from "
                       + MIN_CONTROL_PORT + " to " + MAX_CONTROL_PORT);
            }
            return new ScanOptions(this);
        }
    }
}
