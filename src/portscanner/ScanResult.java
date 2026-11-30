package portscanner;

import java.time.Instant;

public class ScanResult {

    // The fields
    private final String target;
    private final String resolvedAddress;
    private final String port;
    private final Protocol protocol;
    private final PortState state;
    private final Reason reason;
    private final Confidence confidence;
    private final Long connectTimeMs;
    private final String message;
    private final Instant timestamp;


    // the contructor
    private ScanResult(Builder b) {
        this.target = b.target;
        this.resolvedAddress = b.resolvedAddress;
        this.port = b.port;
        this.protocol = b.protocol;
        this.state = b.state;
        this.reason = b.reason;
        this.confidence = b.confidence;
        this.connectTimeMs = b.connectTimeMs;
        this.message = b.message;
        this.timestamp = (b.timestamp != null) ? b.timestamp : Instant.now();
    }

    // Getters
    public String getTarget() {
        return target;
    }
    public String getResolvedAddress() {
        return resolvedAddress;
    }
    public String getPort() {
        return port;
    }
    public Protocol getProtocol() {
        return protocol;
    }
    public PortState getState() {
        return state;
    }
    public Reason getReason() {
        return reason;
    }
    public Confidence getConfidence() {
        return confidence;
    }
    public Long getConnectTimeMs() {
        return connectTimeMs;
    }
    public String getMessage() {
        return message;
    }
    public Instant getTimestamp() {
        return timestamp;
    }


    public static Builder builder() {
        return new Builder();
    }

    //The Builder with the setters
    public static class Builder {
        private String target;
        private String resolvedAddress;
        private String port;
        private Protocol protocol;
        private PortState state;
        private Reason reason;
        private Confidence confidence;
        private Long connectTimeMs;
        private String message;
        private Instant timestamp;

        public Builder target(String t) {
            this.target = t;
            return this;
        }
        public Builder resolvedAddress(String resAddress) {
            this.resolvedAddress = resAddress;
            return this;
        }
        public Builder port(String prt) {
            this.port = prt;
            return this;
        }
        public Builder protocol(Protocol ptcl) {
            this.protocol = ptcl;
            return this;
        }
        public Builder state(PortState pstate) {
            this.state = pstate;
            return this;
        }
        public Builder reason(Reason rsn) {
            this.reason = rsn;
            return this;
        }
        public Builder confidence(Confidence cfdnce) {
            this.confidence = cfdnce;
            return this;
        }
        public Builder connectTimeMs(long timeMs) {
            this.connectTimeMs = timeMs;
            return this;
        }
        public Builder message(String msg) {
            this.message = msg;
            return this;
        }
        public Builder timestamp(Instant tstmp) {
            this.timestamp = tstmp;
            return this;
        }


        public ScanResult build() {

            // REFUSE THE NULL
            if (target == null) {
                throw new IllegalArgumentException("Target is required");
            } if (port == null) {
                throw new IllegalArgumentException("Port is required");
            } if (protocol == null) {
                throw new IllegalArgumentException("Protocol is required");
            } if (state == null) {
                throw new IllegalArgumentException("State is required");
            } if (reason == null) {
                throw new IllegalArgumentException("Reason is required");
            }

            // REFUSE THE BLANKS
            if (target.isBlank()) {
                throw new IllegalArgumentException("Target must not be blank");
            } if (port.isBlank()) {
                throw new IllegalArgumentException("Port must not be blank");
            }
            // REFUSE DUE TO REASON
            if (reason == Reason.REFUSED && confidence == null) {
                throw new IllegalArgumentException("A refused result needs a confidence");
            } if (reason != Reason.REFUSED && confidence != null) {
                throw new IllegalArgumentException("Only a refused result can have a confidence");
            }

            // REFUSE BY TIME
            if (connectTimeMs != null && connectTimeMs < 0) {
                throw new IllegalArgumentException("Connect time must not be negative");
            }
            return new ScanResult(this);
        }
    }
}