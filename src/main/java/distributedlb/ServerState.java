package distributedlb;

public class ServerState {

    private int failureCount = 0;
    private long circuitOpenUntil = 0;

    public boolean isCircuitOpen() {
        return System.currentTimeMillis() < circuitOpenUntil;
    }

    public void recordSuccess() {
        failureCount = 0;
        circuitOpenUntil = 0;
    }

    public void recordFailure() {
        failureCount++;

        if (failureCount >= 3) {
            circuitOpenUntil = System.currentTimeMillis() + 7000;
            System.out.println("[Circuit Breaker] Circuit opened for 7 seconds");
        }
    }

    public int getFailureCount() {
        return failureCount;
    }

    public long getRemainingOpenTimeMs() {
        long remaining = circuitOpenUntil - System.currentTimeMillis();
        return Math.max(remaining, 0);
    }
}