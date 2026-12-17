package dev.frerot.moneylog.server;

import dev.frerot.moneylog.util.Env;

public class MoneyLogServer {

    public static void main(String[] args) {
        int rmiPort = Env.getInt("RMI_PORT", 5050);
        System.out.println("MoneyLogServer28348 ready");
        System.out.println("RMI port: " + rmiPort);
        System.out.println("Database: " + Env.get("DB_URL", "(not set)"));
        System.out.println("RabbitMQ: " + (Env.get("AMQP_URL") != null ? "configured" : "not set"));
        System.out.println("Resend:   " + (Env.get("RESEND_API_KEY") != null ? "configured" : "not set"));
    }
}
