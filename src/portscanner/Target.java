package portscanner;


public class Target {


   public enum TargetKind {
       IPV4,
       IPV6,
       HOSTNAME
   }

   private final TargetKind kind;
   private final String inputText;

   private Target(TargetKind kind, String inputText) {
       this.kind = kind;
       this.inputText = inputText;
   }


   public TargetKind getKind(){
       return kind;
   }

   public String getInputText() {
       return inputText;
   }


   public static Target parse(String text) throws ScanException {
       if (text == null) {
           throw new ScanException(ScanException.Kind.USAGE, "Please add a target to test");
       }
       String t = text.trim();

       if (t.isEmpty()) {
           throw new ScanException(ScanException.Kind.USAGE, "Please add a target to test");
       } else if (t.contains("/")){
           throw new ScanException(ScanException.Kind.USAGE, "CIDR RANGE NOT SUPPORTED: Please Enter one target");
       } if (t.contains(":")){
           if(isIpv6(t)) {
               return new Target(TargetKind.IPV6, t);}
           throw new ScanException(ScanException.Kind.USAGE, "NOT VALID IPV6 ADDRESS: Please enter a correct IPv6 Address");
       } if (onlyDigitsAndDots(t)) {
           if (isIpv4(t)) {
               return new Target(TargetKind.IPV4, t);
           }
           throw new ScanException(ScanException.Kind.USAGE, "NOT VALID IPV4 ADDRESS: Please enter a correct IPv4 Address");
       }
       if (isHostname(t)) {
           return new Target(TargetKind.HOSTNAME, t);
       }
       throw new ScanException(ScanException.Kind.USAGE, "NOT VALID HOSTNAME: Please enter a correct Hostname");
   }

       private static boolean isIpv4(String s){

       String[] octets = s.split("\\.", -1);
           if (octets.length != 4) {
               return false;
           } for (String o : octets){
               if (o.isEmpty()) {
                   return false;
               }
               for (char c : o.toCharArray()) {
                   if (c < '0' || c > '9') {
                       return false;
                   }
               } if (o.length() > 3) {
                   return false;
               } if (o.length() > 1 && o.charAt(0) == '0') {
                   return false;
               }
               int octetNumber = Integer.parseInt(o);
               if (octetNumber > 255) {
                   return false;
               }
           }
           return true;
       }

       private static boolean isIpv6(String s) {
       for (char c : s.toCharArray()) {
           if (!isHexDigit(c) && c != ':') {
               return false;
           }
       }
       int doubleColon = s.indexOf("::");
       if (doubleColon == -1) {
           String[] groups = s.split(":", -1);
           return groups.length == 8 && allGroupsValid(groups);
       }
       if (s.indexOf("::", doubleColon + 1) != -1) {
           return false;
       }
       String left = s.substring(0, doubleColon);
       String right = s.substring(doubleColon + 2);
       String[] leftGroups = left.isEmpty() ? new String[0] : left.split(":", -1);
       String[] rightGroups = right.isEmpty() ? new String[0] : right.split(":", -1);
       return leftGroups.length + rightGroups.length <= 7
               && allGroupsValid(leftGroups) && allGroupsValid(rightGroups);
       }

       private static boolean allGroupsValid(String[] groups) {
       for (String g : groups) {
           if (g.isEmpty() || g.length() > 4) {
               return false;
           }
       }
       return true;
       }

       private static boolean isHostname(String s) {
       if (s.length() > 253) {
           return false;
       }
       String[] labels = s.split("\\.", -1);
       for (String label : labels) {
           if (label.isEmpty() || label.length() > 63) {
               return false;
           }
           if (label.charAt(0) == '-' || label.charAt(label.length() - 1) == '-') {
               return false;
           }
           for (char c : label.toCharArray()) {
               if (!isAsciiLetter(c) && !isDigit(c) && c != '-') {
                   return false;
               }
           }
       }
       return true;
       }

       private static boolean onlyDigitsAndDots(String s) {
       for (char c : s.toCharArray()) {
           if (!isDigit(c) && c != '.') {
               return false;
           }
       }
       return true;
   }

       private static boolean isDigit(char c) {
       return c >= '0' && c <= '9';
       }

       private static boolean isAsciiLetter(char c) {
       return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
       }

       private static boolean isHexDigit(char c) {
       return isDigit(c) || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
       }
}
