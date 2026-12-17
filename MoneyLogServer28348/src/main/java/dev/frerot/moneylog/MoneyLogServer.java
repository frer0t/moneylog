package dev.frerot.moneylog;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.concurrent.CountDownLatch;

import org.hibernate.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import dev.frerot.moneylog.util.Env;
import dev.frerot.moneylog.util.HibernateUtil;

public class MoneyLogServer {

    static {
        System.setProperty("org.jboss.logging.provider", "slf4j");
    }

    private static final Logger log = LoggerFactory.getLogger(MoneyLogServer.class);

    public static void main(String[] args) throws Exception {
        int rmiPort = Env.getInt("RMI_PORT", 5050);

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String version = session.createNativeQuery("select version()", String.class).getSingleResult();
            log.info("Database connected: {}", version);
        }

        Registry registry = LocateRegistry.createRegistry(rmiPort);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("Shutting down Money Log Server");
            try {
                UnicastRemoteObject.unexportObject(registry, true);
            } catch (Exception ignored) {
            }
            HibernateUtil.shutdown();
        }));

        log.info("Money Log Server ready on RMI port {}", rmiPort);
        new CountDownLatch(1).await();
    }
}
