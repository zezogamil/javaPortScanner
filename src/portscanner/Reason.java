package portscanner;

public enum Reason {
    CONNECTED,
    REFUSED,
    TIMEOUT,
    DNS_FAILURE,
    NO_ROUTE,
    NETWORK_UNREACHABLE,
    ICMP_PROHIBITED,
    INVALID_INPUT,
    OTHER
}

