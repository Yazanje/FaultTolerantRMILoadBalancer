package distributedlb;

import java.rmi.Remote;
import java.rmi.RemoteException;

public interface LoadBalancerService extends Remote {
    String handleRequest(String requestId, String payload) throws RemoteException;

    String getStatus() throws RemoteException;
}