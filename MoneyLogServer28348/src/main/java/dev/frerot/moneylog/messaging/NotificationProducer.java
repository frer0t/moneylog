package dev.frerot.moneylog.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;

public final class NotificationProducer {

    private static final Logger log = LoggerFactory.getLogger(NotificationProducer.class);
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final AMQP.BasicProperties PERSISTENT_JSON = new AMQP.BasicProperties.Builder()
            .contentType("application/json")
            .deliveryMode(2)
            .build();

    private static Connection connection;
    private static Channel channel;
    private static String queue;

    private NotificationProducer() {
    }

    public static synchronized void start(String amqpUrl, String queueName) throws Exception {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setUri(amqpUrl);
        factory.setAutomaticRecoveryEnabled(true);
        connection = factory.newConnection("money-log-producer");
        channel = connection.createChannel();
        channel.queueDeclare(queueName, true, false, false, null);
        queue = queueName;
    }

    public static void publish(NotificationEvent event) {
        if (!send(event)) {
            NotificationDelivery.deliver(event);
        }
    }

    private static synchronized boolean send(NotificationEvent event) {
        if (channel == null || !channel.isOpen()) {
            return false;
        }
        try {
            channel.basicPublish("", queue, PERSISTENT_JSON, JSON.writeValueAsBytes(event));
            return true;
        } catch (Exception e) {
            log.warn("Could not publish {} notification, delivering directly: {}", event.type(), e.getMessage());
            return false;
        }
    }

    public static synchronized void stop() {
        try {
            if (connection != null && connection.isOpen()) {
                connection.close();
            }
        } catch (Exception ignored) {
        }
        connection = null;
        channel = null;
    }
}
