package com.clrss.monitor.mom;

import com.google.gson.Gson;
import com.rabbitmq.client.BuiltinExchangeType;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeoutException;

public class MomPublisher implements AutoCloseable {

    public static final String EXCHANGE_NAME = "suspicious_alerts_topic";
    public static final String ROUTING_KEY = "alerts.suspicious";

    private final Connection connection;
    private final Channel channel;
    private final Gson gson = new Gson();

    public MomPublisher(String host, int port, String username, String password) throws IOException, TimeoutException {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost(host);
        factory.setPort(port);
        factory.setUsername(username);
        factory.setPassword(password);

        this.connection = factory.newConnection();
        this.channel = connection.createChannel();
        this.channel.exchangeDeclare(EXCHANGE_NAME, BuiltinExchangeType.TOPIC, true);
    }

    public synchronized void publish(AlertPayload payload) throws IOException {
        String json = gson.toJson(payload);
        channel.basicPublish(EXCHANGE_NAME, ROUTING_KEY, null, json.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public void close() throws Exception {
        if (channel != null && channel.isOpen()) channel.close();
        if (connection != null && connection.isOpen()) connection.close();
    }
}