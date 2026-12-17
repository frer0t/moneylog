package dev.frerot.moneylog.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.DeliverCallback;

public final class NotificationConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationConsumer.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    private static Connection connection;

    private NotificationConsumer() {
    }

    public static synchronized void start(String amqpUrl, String queueName) throws Exception {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setUri(amqpUrl);
        factory.setAutomaticRecoveryEnabled(true);
        connection = factory.newConnection("money-log-consumer");
        Channel channel = connection.createChannel();
        channel.queueDeclare(queueName, true, false, false, null);
        channel.basicQos(5);

        DeliverCallback onMessage = (consumerTag, delivery) -> {
            try {
                NotificationEvent event = JSON.readValue(delivery.getBody(), NotificationEvent.class);
                log.info("Received {} notification for {}", event.type(), event.username());
                NotificationDelivery.deliver(event);
            } catch (Exception e) {
                log.error("Dropped an unreadable notification message: {}", e.getMessage());
            } finally {
                channel.basicAck(delivery.getEnvelope().getDeliveryTag(), false);
            }
        };
        channel.basicConsume(queueName, false, onMessage, consumerTag -> {
        });
    }

    public static synchronized void stop() {
        try {
            if (connection != null && connection.isOpen()) {
                connection.close();
            }
        } catch (Exception ignored) {
        }
        connection = null;
    }
}
