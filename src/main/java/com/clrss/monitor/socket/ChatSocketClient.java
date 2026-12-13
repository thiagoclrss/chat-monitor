package com.clrss.monitor.socket;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

public class ChatSocketClient implements AutoCloseable {

    private final Socket socket;
    private final PrintWriter out;
    private final BufferedReader in;
    private volatile boolean running = true;

    public ChatSocketClient(String host, int port, String username, Consumer<String> onMessageReceived, Runnable onDisconnected)
            throws IOException {
        this.socket = new Socket(host, port);
        this.out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));

        // Envia o nome do usuário como primeira mensagem do protocolo
        out.println(username);

        Thread listenerThread = new Thread(() -> {
            try {
                String line;
                while (running && (line = in.readLine()) != null) {
                    if (onMessageReceived != null) {
                        onMessageReceived.accept(line);
                    }
                }
            } catch (IOException ignored) {
            } finally {
                if (onDisconnected != null) {
                    onDisconnected.run();
                }
            }
        }, "chat-client-listener");
        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    public void sendMessage(String text) {
        if (text != null && !text.isBlank()) {
            out.println(text);
        }
    }

    @Override
    public void close() throws IOException {
        running = false;
        if (socket != null && !socket.isClosed()) {
            socket.close();
        }
    }
}
