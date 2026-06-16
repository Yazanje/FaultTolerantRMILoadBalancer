package distributedlb;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

public class WorkerServer extends UnicastRemoteObject implements WorkerService {

    private final String serverName;
    private final int minDelayMs;
    private final int maxDelayMs;
    private final double failureRate;
    private final AtomicInteger activeRequests = new AtomicInteger(0);
    private final Random random = new Random();

    public WorkerServer(String serverName, int minDelayMs, int maxDelayMs, double failureRate)
            throws RemoteException {
        super();
        this.serverName = serverName;
        this.minDelayMs = minDelayMs;
        this.maxDelayMs = maxDelayMs;
        this.failureRate = failureRate;
    }

    @Override
    public String processRequest(String requestId, String payload) throws RemoteException {
        activeRequests.incrementAndGet();

        try {
            System.out.println("[" + serverName + "] Received request: " + requestId);

            int delay = minDelayMs + random.nextInt(maxDelayMs - minDelayMs + 1);
            Thread.sleep(delay);

            if (random.nextDouble() < failureRate) {
                System.out.println("[" + serverName + "] Simulated failure for request: " + requestId);
                throw new RemoteException("Simulated failure in " + serverName);
            }

            String result = "Request " + requestId + " processed by " + serverName
                    + " | payload = " + payload
                    + " | delay = " + delay + "ms";

            System.out.println("[" + serverName + "] Completed request: " + requestId);
            return result;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RemoteException("Server interrupted", e);
        } finally {
            activeRequests.decrementAndGet();
        }
    }

    @Override
    public boolean healthCheck() throws RemoteException {
        return true;
    }

    @Override
    public String getServerName() throws RemoteException {
        return serverName;
    }

    @Override
    public int getActiveRequests() throws RemoteException {
        return activeRequests.get();
    }
}