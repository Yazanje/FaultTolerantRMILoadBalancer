package distributedlb;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.Arrays;
import java.util.List;

public class LoadBalancerLauncher {

    public static void main(String[] args) {
        try {
            Registry registry = createOrGetRegistry();

            List<String> servers = Arrays.asList("ServerA", "ServerB", "ServerC");

            LoadBalancerImpl loadBalancer = new LoadBalancerImpl(servers);
            registry.rebind("LoadBalancer", loadBalancer);

            System.out.println("==================================");
            System.out.println("Load Balancer is running...");
            System.out.println("Registered as: LoadBalancer");
            System.out.println("Servers: " + servers);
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