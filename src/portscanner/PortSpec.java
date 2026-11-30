package portscanner;
import java.util.List;
import java.util.ArrayList;


public class PortSpec {

    private final List<String> invalidPorts;
    private final List<Integer> validPorts;
    public PortSpec(List<Integer> validPorts, List<String> invalidPorts ){

        this.validPorts = List.copyOf(validPorts);
        this.invalidPorts = List.copyOf(invalidPorts);
    }

    public List<Integer> getValidPorts() {
        return validPorts;
    }

    public List<String> getInvalidPorts() {
        return invalidPorts;
    }

    public int size() {
        return validPorts.size();
    }

    public boolean contains(int port) {
        return validPorts.contains(port);
    }

    /**
     * Reads a port list typed by the user (FR-1.2, FR-1.3).
     *
     * Accepted pieces, separated by commas (spaces around a piece are ignored):
     *   - one port, such as 80
     *   - a range, such as 1-1024 (expanded to every port)
     *
     * A whole number from 1 to 65535 is a valid port. A whole number outside that
     * range, or a range with an end outside it, is not scanned. It is kept as typed
     * in the invalid list (FR-1.3: a per-port problem, the run continues).
     *
     * Each port is kept once, in the order first typed.
     *
     * Anything else is a usage error (ScanException, kind USAGE, FR-1.3): an empty
     * piece, a letter, a sign or symbol, a leading zero such as 080, a reversed
     * range such as 100-50, or an incomplete range such as 1-.
     * The first usage error stops the run.
     *
     * Rules and reasons: docs/decisions/portspec-parsing.md.
     */
    public static PortSpec parse(String text) throws ScanException{
        List<Integer> valid = new ArrayList<>();
        List<String> invalid = new ArrayList<>();

        String[] pieces = text.split(",", -1);

        for (String piece : pieces) {
            String p = piece.trim();

            if (p.isEmpty()) {
                throw new ScanException(ScanException.Kind.USAGE, "PORT IS REQUIRED: Please enter the correct Ports ");
            } else if (isAllDigits(p)) {
                if (p.length() > 1 && p.charAt(0) == '0') {
                    throw new ScanException(ScanException.Kind.USAGE, "IT NOT A VAILID PORT: Ports can not start With 0");
            } if (p.length() > 5) {
                if (!invalid.contains(p)) {
                    invalid.add(p);
                }
            } else {
                int n = Integer.parseInt(p);
                if (n >= 1 && n<= 65535) {
                    if (!valid.contains(n)) {
                        valid.add(n);
                    }
                }else {
                    if (!invalid.contains(p)) {
                        invalid.add(p);
                    }
                }
            }
        } else if (isRange(p)) {
                int dash = p.indexOf('-');
                String left = p.substring(0, dash);
                String right = p.substring(dash + 1);

                if (!inPortRange(left) || !inPortRange(right)) {
                    if (!invalid.contains(p)) {
                        invalid.add(p);
                    }
                } else {
                    int start = Integer.parseInt(left);
                    int end = Integer.parseInt(right);
                    if (start > end) {
                        throw new ScanException(ScanException.Kind.USAGE, "REVERSED RANGE: start is bigger than end");
                    }
                    for (int port = start; port <= end; port++) {
                        if (!valid.contains(port)) {
                            valid.add(port);
                        }
                    }
                }
            } else {
                throw new ScanException(ScanException.Kind.USAGE, "NOT A VALID PORT");
            }
        }
        return new PortSpec(valid, invalid);
    }

    private static boolean isAllDigits(String s) {
        if (s.isEmpty()){
            return false;
        }
        for (int i = 0; i < s.length(); i++){
            char c = s.charAt(i);
            if (c < '0' || c > '9'){
                return false;
            }
        }
        return true;
    }

    private static boolean isRange(String s) {
        int dash = s.indexOf('-');
        if (dash <= 0 || dash == s.length() - 1 || dash != s.lastIndexOf('-')) {
            return false;
        }
        return isAllDigits(s.substring(0, dash)) && isAllDigits(s.substring(dash + 1));
    }

    private static boolean inPortRange (String digits) {
        if (digits.length() > 5 ) {
            return false;
        }
        int n = Integer.parseInt(digits);
        return n >= 1 && n <= 65535;
    }
}