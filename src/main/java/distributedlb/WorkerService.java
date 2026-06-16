package distributedlb;

import java.rmi.Remote;
import java.rmi.RemoteException;

public interface WorkerService extends Remote {
    String processRequest(String requestId, String payload) throws RemoteException;

    boolean healthCheck() throws RemoteException;

    String getServerName() throws RemoteException;

    int getActiveRequests() throws RemoteException;
}