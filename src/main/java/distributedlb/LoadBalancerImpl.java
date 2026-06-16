package distributedlb;

import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LoadBalancerImpl extends UnicastRemoteObject implements LoadBalancerService {

    private final List<String> serverNames;
    private final Map<String, ServerState> states = new HashMap<>();
    private final Registry registry;
    private int currentIndex = 0;

    public LoadBalancerImpl(List<String> serverNames) throws RemoteException {
        super();
        this.serverNames = serverNames;

        try {
            this.registry = LocateRegistry.getRegistry("localhost", 1099);
        } catch (Exception e) {
            throw new RemoteException("Could not connect to RMI Registry", e);
        }

        for (String name : serverNames) {
            states.put(name, new ServerState());
        }
    }

    @Override
    public synchronized String handleRequest(String requestId, String payload) throws RemoteException {
        System.out.println("\n[LoadBalancer] New request: " + requestId);

        int maxAttempts = serverNames.size();

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            String selectedServer = selectNextHealthyServer();

            if (selectedServer == null) {
                System.out.println("[LoadBalancer] No healthy server available.");
                return fallbackResponse(requestId);
            }

            try {
                WorkerService worker = (WorkerService) registry.lookup(selectedServer);

                System.out.println("[LoadBalancer] Routing request " + requestId
                        + " to " + selectedServer
                        + " | attempt " + attempt);

                String result = worker.processRequest(requestId, payload);

                states.get(selectedServer).recordSuccess();

                return "[SUCCESS] " + result;

            } catch (Exception e) {
                System.out.println("[LoadBalancer] Failure from " + selectedServer
                        + " | reason: " + e.getMessage());

                states.get(selectedServer).recordFailure();

                long backoff = attempt * 1000L;
                System.out.println("[LoadBalancer] Retrying after " + backoff + "ms...");

                sleep(backoff);
            }
        }

        return fallbackResponse(requestId);
    }

    private String selectNextHealthyServer() {
        int checked = 0;

        while (checked < serverNames.size()) {
            String serverName = serverNames.get(currentIndex);
            currentIndex = (currentIndex + 1) % serverNames.size();
            checked++;

            ServerState state = states.get(serverName);

            if (state.isCircuitOpen()) {
                System.out.println("[LoadBalancer] Skipping " + serverName
                        + " because circuit is OPEN. Remaining: "
                        + state.getRemainingOpenTimeMs() + "ms");
                continue;
            }

            try {
                WorkerService worker = (WorkerService) registry.lookup(serverName);

                if (worker.healthCheck()) {
                    System.out.println("[HealthCheck] " + serverName + " is healthy.");
                    return serverName;
                }

            } catch (Exception e) {
                System.out.println("[HealthCheck] " + serverName + " is DOWN.");
                state.recordFailure();
            }
        }

        return null;
    }

    private String fallbackResponse(String requestId) {
        System.out.println("[Fallback] Returning fallback response for request " + requestId);

        return "[FALLBACK] Request " + requestId
                + " could not be processed now. Please try again later.";
    }

    @Override
    public synchronized String getStatus() throws RemoteException {
        StringBuilder sb = new StringBuilder();
        sb.append("\n========== Load Balancer Status ==========\n");

        for (String serverName : serverNames) {
            ServerState state = states.get(serverName);

            sb.append(serverName)
                    .append(" | failures = ")
                    .append(state.getFailureCount())
                    .append(" | circuitOpen = ")
                    .append(state.isCircuitOpen())
                    .append(" | remainingOpenTimeMs = ")
                    .append(state.getRemainingOpenTimeMs())
                    .append("\n");
        }

        sb.append("==========================================\n");

        return sb.toString();
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}