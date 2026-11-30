package portscanner;


public interface ResultListener {

    // called once each finished
    // it may be called from serval threads, so implementations must be thread safe
    void onResult(ScanResult result);
}