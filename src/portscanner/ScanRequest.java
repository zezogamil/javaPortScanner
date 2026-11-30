package portscanner;



public class ScanRequest {

    private final Target target;
    private final PortSpec port;
    private final Protocol protocol;
    private final IpVersion ipVersion;


    private ScanRequest(Builder b) {
        this.target = b.target;
        this.port = b.ports;
        this.protocol = b.protocol;
        this.ipVersion = b.ipVersion;
    }

    // GETTER
    public Target getTarget() {
        return target;
    }

    public PortSpec getPort() {
        return port;
    }
    public Protocol getProtocol() {
        return protocol;
    }

    public IpVersion getIpVersion() {
        return ipVersion;
    }


    public static Builder builder() {
        return new Builder();
    }

    //Builder with the setters
    public static class Builder {
        private Target target;
        private PortSpec ports;
        private Protocol protocol = Protocol.TCP;
        private IpVersion ipVersion = IpVersion.ANY;


        public Builder target(Target t) {
            this.target = t;
            return this;
        }

        public Builder ports(PortSpec ps) {
            this.ports = ps;
            return this;
        }

        public Builder protocol(Protocol p) {
            this.protocol = p;
            return this;
        }
        public Builder ipVersion(IpVersion ip) {
            this.ipVersion = ip;
            return this;
        }


        public ScanRequest build() throws ScanException {
            if (target == null) {
                throw new ScanException(ScanException.Kind.USAGE, "NO TARGET: Please give one target to test");
            } if (ports == null) {
                throw new ScanException(ScanException.Kind.USAGE, "NO PORTS: Please give the ports to test");
            }
            if (protocol != Protocol.TCP) {
                throw new ScanException(ScanException.Kind.USAGE, "UDP NOT SUPPORTED: This version tests TCP only");
            } if (ipVersion != IpVersion.ANY) {
                throw new ScanException(ScanException.Kind.USAGE, "FORCED IP VERSION NOT SUPPORTED: This version tests whichever version the target uses");
            }
            return new ScanRequest(this);
        }
    }
}