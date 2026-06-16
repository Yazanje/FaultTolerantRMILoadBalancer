package distributedlb;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class WorkerServerLauncher {

    public static void main(String[] args) {
        try {
            String serverName = args.length > 0 ? args[0] : "ServerA";
            int minDelay = args.length > 1 ? Integer.parseInt(args[1]) : 500;
            int maxDelay = args.length > 2 ? Integer.parseInt(args[2]) : 1500;
            double failureRate = args.length > 3 ? Double.parseDouble(args[3]) : 0.10;

            Registry registry = createOrGetRegistry();

            WorkerServer server = new WorkerServer(serverName, minDelay, maxDelay, failureRate);
            registry.rebind(serverName, server);

            System.out.println("==================================");
            System.out.println(serverName + " is running...");
            System.out.println("Delay: " + minDelay + "ms - " + maxDelay + "ms");
            System.out.println("Failure rate: " + failureRate);
            System.out.println("Bound in RMI registry as: " + serverName);
            System.out.println("==================================");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static Registry createOrGetRegistry() throws Exception {
        try {
            Registry registry = LocateRegistry.createRegistry(1099);
            System.out.println("RMI Registry created on port 1099");
            return registry;
        } catch (Exception e) {
            System.out.println("RMI Registry already exists. Using existing registry.");
            return LocateRegistry.getRegistry("localhost", 1099);
        }
    }
}