package portscanner;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;



public class ScopeFile {

    private final List<String> entries;

    private ScopeFile(List<String> entries) {
        this.entries = List.copyOf(entries);
    }

    public static ScopeFile load(Path path) throws ScanException {
        List<String> lines;
        try {
            lines = Files.readAllLines(path);
        } catch (IOException e) {
            throw new ScanException(ScanException.Kind.SCOPE, "Cannot read scope file: " + path);
        }
        List<String> found = new ArrayList<>();
        int number = 0;

        for (String raw : lines) {
            number++;
            String line = raw.trim();

            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            try {
                Target.parse(line);
            } catch (ScanException e) {
                throw new ScanException(ScanException.Kind.SCOPE, "Bad scope file line " + number);
            }
            found.add(line);
        }

        if (found.isEmpty()) {
            throw new ScanException(ScanException.Kind.SCOPE, "Scope file is empty");
        }
        return new ScopeFile(found);
    }

    public boolean allows(String address) {
        for (String entry : entries) {
            if (entry.equalsIgnoreCase(address)) {
                return true;
            }
        }
        return false;
    }
}