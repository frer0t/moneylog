package dev.frerot.moneylog;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.concurrent.CountDownLatch;

import org.hibernate.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import dev.frerot.moneylog.service.impl.AccountServiceImpl;
import dev.frerot.moneylog.service.impl.AuthServiceImpl;
import dev.frerot.moneylog.service.impl.BudgetServiceImpl;
import dev.frerot.moneylog.service.impl.CategoryServiceImpl;
import dev.frerot.moneylog.service.impl.TransactionServiceImpl;
import dev.frerot.moneylog.service.impl.UserServiceImpl;
import dev.frerot.moneylog.util.Env;
import dev.frerot.moneylog.util.HibernateUtil;

public class MoneyLogServer {

    static {
        System.setProperty("org.jboss.logging.provider", "slf4j");
    }

    private static final Logger log = LoggerFactory.getLogger(MoneyLogServer.class);

    public static void main(String[] args) throws Exception {
        int rmiPort = Env.getInt("RMI_PORT", 5050);
        String rmiHost = Env.get("RMI_HOST", "localhost");
        System.setProperty("java.rmi.server.hostname", rmiHost);

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String version = session.createNativeQuery("select version()", String.class).getSingleResult();
            log.info("Database connected: {}", version);
        }

        Registry registry = LocateRegistry.createRegistry(rmiPort);
        registry.rebind("AuthService", new AuthServiceImpl(rmiPort));
        registry.rebind("UserService", new UserServiceImpl(rmiPort));
        registry.rebind("AccountService", new AccountServiceImpl(rmiPort));
        registry.rebind("CategoryService", new CategoryServiceImpl(rmiPort));
        registry.rebind("TransactionService", new TransactionServiceImpl(rmiPort));
        registry.rebind("BudgetService", new BudgetServiceImpl(rmiPort));

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("Shutting down Money Log Server");
            try {
                UnicastRemoteObject.unexportObject(registry, true);
            } catch (Exception ignored) {
            }
            HibernateUtil.shutdown();
        }));

        log.info("Money Log Server ready on {}:{} with services {}", rmiHost, rmiPort, String.join(", ", registry.list()));
        new CountDownLatch(1).await();
    }
}
