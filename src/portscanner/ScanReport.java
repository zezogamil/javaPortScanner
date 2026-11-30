

package portscanner;

import java.time.Duration;
import java.time.Instant;
import java.util.List;


public class ScanReport {
    private final List<ScanResult> results;
    private final Instant startTime;
    private final Duration duration;


    // ScanReport Constructor

    public ScanReport (List<ScanResult> results, Instant startTime, Duration duration) {
        this.results = List.copyOf(results);
        this.startTime = startTime;
        this.duration = duration;
    }

    // GETTERS
    public List<ScanResult> getResults() {
        return results;
    }
    public Duration getDuration() {
        return duration;
    }
    public Instant getStartTime() {
        return startTime;
    }


    //The Count method
    public int count (PortState state) {
       int number = 0;

       for (ScanResult r : results) {
           if (r.getState() == state) {
               number++;
           }
       }
       return number;
    }

    // Error Method
    public boolean hasErrors() {
        return count(PortState.ERROR) > 0;
    }
}
