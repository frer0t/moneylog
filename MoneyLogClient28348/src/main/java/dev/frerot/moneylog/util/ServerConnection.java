package dev.frerot.moneylog.util;

import java.rmi.NotBoundException;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.util.HashMap;
import java.util.Map;

import dev.frerot.moneylog.service.AccountService;
import dev.frerot.moneylog.service.AiService;
import dev.frerot.moneylog.service.AuthService;
import dev.frerot.moneylog.service.BudgetService;
import dev.frerot.moneylog.service.CategoryService;
import dev.frerot.moneylog.service.ReportService;
import dev.frerot.moneylog.service.TransactionService;
import dev.frerot.moneylog.service.UserService;

public final class ServerConnection {

    public static final String HOST = System.getProperty("moneylog.host", "localhost");
    public static final int PORT = Integer.getInteger("moneylog.port", 5050);

    private static final Map<String, Remote> SERVICES = new HashMap<>();

    private ServerConnection() {
    }

    public static AuthService auth() throws RemoteException, NotBoundException {
        return lookup("AuthService", AuthService.class);
    }

    public static UserService users() throws RemoteException, NotBoundException {
        return lookup("UserService", UserService.class);
    }

    public static AccountService accounts() throws RemoteException, NotBoundException {
        return lookup("AccountService", AccountService.class);
    }

    public static CategoryService categories() throws RemoteException, NotBoundException {
        return lookup("CategoryService", CategoryService.class);
    }

    public static TransactionService transactions() throws RemoteException, NotBoundException {
        return lookup("TransactionService", TransactionService.class);
    }

    public static BudgetService budgets() throws RemoteException, NotBoundException {
        return lookup("BudgetService", BudgetService.class);
    }

    public static ReportService reports() throws RemoteException, NotBoundException {
        return lookup("ReportService", ReportService.class);
    }

    public static AiService ai() throws RemoteException, NotBoundException {
        return lookup("AiService", AiService.class);
    }

    public static synchronized void reset() {
        SERVICES.clear();
    }

    private static synchronized <T extends Remote> T lookup(String name, Class<T> type)
            throws RemoteException, NotBoundException {
        Remote service = SERVICES.get(name);
        if (service == null) {
            service = LocateRegistry.getRegistry(HOST, PORT).lookup(name);
            SERVICES.put(name, service);
        }
        return type.cast(service);
    }
}
