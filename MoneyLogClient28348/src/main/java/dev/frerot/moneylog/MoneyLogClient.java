package dev.frerot.moneylog;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class MoneyLogClient {

    public static final String SERVER_HOST = "localhost";
    public static final int SERVER_PORT = 5050;

    public static void main(String[] args) {
        try {
            Registry registry = LocateRegistry.getRegistry(SERVER_HOST, SERVER_PORT);
            System.out.println("Connected to Money Log Server at " + SERVER_HOST + ":" + SERVER_PORT);
            System.out.println("Services: " + String.join(", ", registry.list()));
        } catch (Exception e) {
            System.out.println("Cannot reach Money Log Server at " + SERVER_HOST + ":" + SERVER_PORT
                    + ". Start MoneyLogServer28348 first.");
        }
    }
}
