package portscanner;


public class ScanException extends Exception {

    public enum Kind {USAGE, SCOPE, AUDIT}

    private final Kind kind;

    public ScanException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public Kind getKind() {
        return kind;
    }
}