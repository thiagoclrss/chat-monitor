package com.clrss.monitor.socket;

import com.clrss.monitor.grpc.SpyGrpcClient;
import com.clrss.monitor.grpc.proto.AlertResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public class SpySocketServer implements AutoCloseable {

    private final int port;
    private final SpyGrpcClient grpcClient;
    private final Consumer<String> onLog;

    private final List<ClientHandler> clients = new CopyOnWriteArrayList<>();
    private final Set<String> suspiciousWords = ConcurrentHashMap.newKeySet();
    private final ExecutorService clientExecutor = Executors.newCachedThreadPool();
    private final ExecutorService rpcExecutor = Executors.newSingleThreadExecutor();

    private ServerSocket serverSocket;
    private volatile boolean running = false;

    public SpySocketServer(int port, SpyGrpcClient grpcClient, Consumer<String> onLog) {
        this.port = port;
        this.grpcClient = grpcClient;
        this.onLog = onLog;
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        running = true;
        log("Servidor Socket do Espião iniciado na porta " + port);

        Thread acceptThread = new Thread(() -> {
            while (running) {
                try {
                    Socket socket = serverSocket.accept();
                    ClientHandler handler = new ClientHandler(socket);
                    clients.add(handler);
                    clientExecutor.submit(handler);
                } catch (IOException e) {
                    if (running) {
                        log("Erro ao aceitar conexão: " + e.getMessage());
                    }
                }
            }
        }, "spy-accept-thread");
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    public void addSuspiciousWord(String word) {
        if (word != null && !word.isBlank()) {
            suspiciousWords.add(word.trim().toLowerCase());
        }
    }

    public void removeSuspiciousWord(String word) {
        if (word != null) {
            suspiciousWords.remove(word.trim().toLowerCase());
        }
    }

    private void broadcast(String formattedMessage) {
        for (ClientHandler client : clients) {
            client.send(formattedMessage);
        }
    }

    private void inspectAndReport(String sender, String message) {
        List<String> matched = new ArrayList<>();

        for (String word : suspiciousWords) {
            Pattern pattern = Pattern.compile("\\b" + Pattern.quote(word) + "\\b", Pattern.CASE_INSENSITIVE);
            if (pattern.matcher(message).find()) {
                matched.add(word);
            }
        }

        if (!matched.isEmpty()) {
            log("ALERTA! Palavras suspeitas " + matched + " detectadas na mensagem de " + sender);

            // Envia via gRPC em thread separada para não travar o fluxo do chat
            rpcExecutor.submit(() -> {
                try {
                    AlertResponse response = grpcClient.reportAlert(sender, message, matched);
                    log("gRPC -> MOM Gateway: " + response.getStatusMessage());
                } catch (Exception e) {
                    log("Erro ao enviar alerta via gRPC: " + e.getMessage());
                }
            });
        }
    }

    private void log(String text) {
        if (onLog != null) {
            onLog.accept(text);
        }
    }

    @Override
    public void close() throws IOException {
        running = false;
        if (serverSocket != null && !serverSocket.isClosed()) {
            serverSocket.close();
        }
        for (ClientHandler client : clients) {
            client.close();
        }
        clients.clear();
        clientExecutor.shutdownNow();
        rpcExecutor.shutdownNow();
        if (grpcClient != null) {
            grpcClient.close();
        }
    }

    private class ClientHandler implements Runnable {
        private final Socket socket;
        private PrintWriter out;
        private String username = "Desconhecido";

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try (
                    BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                    PrintWriter writer = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8)
            ) {
                this.out = writer;

                // Primeira linha enviada pelo cliente é o nome do usuário
                String firstLine = in.readLine();
                if (firstLine == null) return;
                this.username = firstLine.trim();

                log("Usuário conectado: " + username);
                broadcast("[SISTEMA] " + username + " entrou no chat.");

                String message;
                while ((message = in.readLine()) != null) {
                    String formatted = username + ": " + message;
                    log("Interceptado -> " + formatted);

                    // 1. Repassa a mensagem normalmente para todos no chat
                    broadcast(formatted);

                    // 2. Analisa se contém palavras suspeitas e aciona o gRPC
                    inspectAndReport(username, message);
                }
            } catch (IOException e) {
                if (running) {
                    log("Conexão encerrada com " + username);
                }
            } finally {
                clients.remove(this);
                broadcast("[SISTEMA] " + username + " saiu do chat.");
                close();
            }
        }

        void send(String message) {
            if (out != null) {
                out.println(message);
            }
        }

        void close() {
            try {
                if (!socket.isClosed()) socket.close();
            } catch (IOException ignored) {}
        }
    }
}
