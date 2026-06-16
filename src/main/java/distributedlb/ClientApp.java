package distributedlb;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class ClientApp {

    public static void main(String[] args) {
        try {
            Registry registry = LocateRegistry.getRegistry("localhost", 1099);
            LoadBalancerService loadBalancer =
                    (LoadBalancerService) registry.lookup("LoadBalancer");

            System.out.println("Client started.");
            System.out.println("Sending requests to Load Balancer...\n");

            for (int i = 1; i <= 25; i++) {
                String requestId = "REQ-" + i;
                String payload = "Important data " + i;

                String response = loadBalancer.handleRequest(requestId, payload);

                System.out.println("[Client] Response: " + response);

                if (i % 5 == 0) {
                    System.out.println(loadBalancer.getStatus());
                }

                Thread.sleep(700);
            }

            System.out.println("\nClient finished.");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}