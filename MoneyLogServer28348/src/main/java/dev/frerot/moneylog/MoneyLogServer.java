package dev.frerot.moneylog;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.concurrent.CountDownLatch;

import org.hibernate.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import dev.frerot.moneylog.ai.AiGatewayClient;
import dev.frerot.moneylog.messaging.EmailSender;
import dev.frerot.moneylog.messaging.NotificationConsumer;
import dev.frerot.moneylog.messaging.NotificationDelivery;
import dev.frerot.moneylog.messaging.NotificationProducer;
import dev.frerot.moneylog.service.impl.AccountServiceImpl;
import dev.frerot.moneylog.service.impl.AiServiceImpl;
import dev.frerot.moneylog.service.impl.AuthServiceImpl;
import dev.frerot.moneylog.service.impl.BudgetServiceImpl;
import dev.frerot.moneylog.service.impl.CategoryServiceImpl;
import dev.frerot.moneylog.service.impl.ReportServiceImpl;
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

        startNotifications();

        Registry registry = LocateRegistry.createRegistry(rmiPort);
        AccountServiceImpl accounts = new AccountServiceImpl(rmiPort);
        CategoryServiceImpl categories = new CategoryServiceImpl(rmiPort);
        TransactionServiceImpl transactions = new TransactionServiceImpl(rmiPort);
        BudgetServiceImpl budgets = new BudgetServiceImpl(rmiPort);
        ReportServiceImpl reports = new ReportServiceImpl(rmiPort);
        registry.rebind("AuthService", new AuthServiceImpl(rmiPort));
        registry.rebind("UserService", new UserServiceImpl(rmiPort));
        registry.rebind("AccountService", accounts);
        registry.rebind("CategoryService", categories);
        registry.rebind("TransactionService", transactions);
        registry.rebind("BudgetService", budgets);
        registry.rebind("ReportService", reports);
        registry.rebind("AiService",
                new AiServiceImpl(rmiPort, aiClient(), accounts, categories, transactions, budgets, reports));

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("Shutting down Money Log Server");
            try {
                UnicastRemoteObject.unexportObject(registry, true);
            } catch (Exception ignored) {
            }
            NotificationConsumer.stop();
            NotificationProducer.stop();
            HibernateUtil.shutdown();
        }));

        log.info("Money Log Server ready on {}:{} with services {}", rmiHost, rmiPort, String.join(", ", registry.list()));
        new CountDownLatch(1).await();
    }

    private static AiGatewayClient aiClient() {
        String apiKey = Env.get("AI_GATEWAY_API_KEY");
        if (apiKey == null) {
            log.warn("AI: AI_GATEWAY_API_KEY not set, the assistant is disabled");
            return null;
        }
        String model = Env.get("AI_MODEL", "google/gemini-2.5-flash");
        log.info("AI: Vercel AI Gateway enabled, model '{}'", model);
        return new AiGatewayClient(apiKey, model, Env.get("AI_GATEWAY_URL", AiGatewayClient.DEFAULT_BASE_URL));
    }

    private static void startNotifications() {
        String apiKey = Env.get("RESEND_API_KEY");
        if (apiKey != null) {
            NotificationDelivery.init(new EmailSender(apiKey, Env.get("MAIL_FROM", "Money Log <onboarding@resend.dev>")));
            log.info("Email: Resend enabled");
        } else {
            log.warn("Email: RESEND_API_KEY not set, OTP codes will be written to logs/otp.log");
        }

        String amqpUrl = Env.get("AMQP_URL");
        String queue = Env.get("AMQP_QUEUE", "moneylog.notifications");
        if (amqpUrl == null) {
            log.warn("RabbitMQ: AMQP_URL not set, notifications will be delivered directly");
            return;
        }
        try {
            NotificationProducer.start(amqpUrl, queue);
            NotificationConsumer.start(amqpUrl, queue);
            log.info("RabbitMQ: connected, queue '{}'", queue);
        } catch (Exception e) {
            NotificationProducer.stop();
            NotificationConsumer.stop();
            log.warn("RabbitMQ: unavailable ({}), notifications will be delivered directly", e.getMessage());
        }
    }
}
