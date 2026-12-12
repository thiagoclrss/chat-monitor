package br.com.clrss.monitor;

import br.com.clrss.mom.AlertPayload;
import br.com.clrss.mom.MomPublisher;
import com.google.gson.Gson;
import com.rabbitmq.client.BuiltinExchangeType;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.DeliverCallback;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;

public class MomSubscriber implements AutoCloseable {

    private final Connection connection;
    private final Channel channel;
    private final Gson gson = new Gson();

    public MomSubscriber(String host, int port, String username, String password, Consumer<AlertPayload> onAlert)
            throws IOException, TimeoutException {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost(host);
        factory.setPort(port);
        factory.setUsername(username);
        factory.setPassword(password);

        this.connection = factory.newConnection();
        this.channel = connection.createChannel();

        channel.exchangeDeclare(MomPublisher.EXCHANGE_NAME, BuiltinExchangeType.TOPIC, true);
        String queueName = channel.queueDeclare().getQueue();
        channel.queueBind(queueName, MomPublisher.EXCHANGE_NAME, "alerts.#");

        DeliverCallback deliverCallback = (consumerTag, delivery) -> {
            String json = new String(delivery.getBody(), StandardCharsets.UTF_8);
            AlertPayload payload = gson.fromJson(json, AlertPayload.class);
            if (onAlert != null) {
                onAlert.accept(payload);
            }
        };

        channel.basicConsume(queueName, true, deliverCallback, consumerTag -> {});
    }

    @Override
    public void close() throws Exception {
        if (channel != null && channel.isOpen()) channel.close();
        if (connection != null && connection.isOpen()) connection.close();
    }
}
