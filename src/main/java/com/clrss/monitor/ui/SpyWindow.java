package com.clrss.monitor.ui;


import com.clrss.monitor.grpc.SpyGrpcClient;
import com.clrss.monitor.socket.SpySocketServer;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class SpyWindow {

    private SpySocketServer socketServer;

    public void show() {
        Stage stage = new Stage();
        stage.setTitle("Espião (Servidor Socket + Cliente gRPC)");

        TextField socketPortField = new TextField("12345");
        socketPortField.setPrefWidth(70);

        TextField grpcHostField = new TextField("localhost");
        TextField grpcPortField = new TextField("50051");
        grpcPortField.setPrefWidth(70);

        Button startBtn = new Button("Iniciar Espião");
        startBtn.setStyle("-fx-background-color: #c62828; -fx-text-fill: white; -fx-font-weight: bold;");

        // Gerenciamento de palavras suspeitas
        ObservableList<String> wordsList = FXCollections.observableArrayList("bomba", "ataque", "senha");
        ListView<String> wordsView = new ListView<>(wordsList);
        wordsView.setPrefWidth(180);

        TextField newWordField = new TextField();
        newWordField.setPromptText("Nova palavra...");
        Button addWordBtn = new Button("Adicionar");
        Button removeWordBtn = new Button("Remover");

        TextArea logArea = new TextArea();
        logArea.setEditable(false);
        HBox.setHgrow(logArea, Priority.ALWAYS);

        addWordBtn.setOnAction(e -> {
            String word = newWordField.getText().trim().toLowerCase();
            if (!word.isBlank() && !wordsList.contains(word)) {
                wordsList.add(word);
                if (socketServer != null) socketServer.addSuspiciousWord(word);
                newWordField.clear();
            }
        });

        removeWordBtn.setOnAction(e -> {
            String selected = wordsView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                wordsList.remove(selected);
                if (socketServer != null) socketServer.removeSuspiciousWord(selected);
            }
        });

        startBtn.setOnAction(e -> {
            try {
                int socketPort = Integer.parseInt(socketPortField.getText().trim());
                String grpcHost = grpcHostField.getText().trim();
                int grpcPort = Integer.parseInt(grpcPortField.getText().trim());

                SpyGrpcClient grpcClient = new SpyGrpcClient(grpcHost, grpcPort);
                socketServer = new SpySocketServer(socketPort, grpcClient, msg ->
                        Platform.runLater(() -> logArea.appendText(msg + "\n"))
                );

                // Registra as palavras iniciais
                for (String w : wordsList) {
                    socketServer.addSuspiciousWord(w);
                }

                socketServer.start();
                startBtn.setDisable(true);
                socketPortField.setDisable(true);
                grpcHostField.setDisable(true);
                grpcPortField.setDisable(true);
            } catch (Exception ex) {
                logArea.appendText("Erro ao iniciar Espião: " + ex.getMessage() + "\n");
            }
        });

        stage.setOnCloseRequest(e -> {
            if (socketServer != null) {
                try {
                    socketServer.close();
                } catch (Exception ignored) {}
            }
        });

        HBox configBox = new HBox(8,
                new Label("Porta Socket:"), socketPortField,
                new Label("Gateway gRPC:"), grpcHostField, grpcPortField,
                startBtn
        );

        VBox wordsBox = new VBox(8,
                new Label("Palavras Suspeitas:"),
                wordsView,
                newWordField,
                new HBox(8, addWordBtn, removeWordBtn)
        );

        VBox logBox = new VBox(8, new Label("Mensagens Interceptadas e Alertas:"), logArea);
        HBox.setHgrow(logBox, Priority.ALWAYS);

        HBox contentBox = new HBox(15, wordsBox, logBox);
        VBox.setVgrow(contentBox, Priority.ALWAYS);

        VBox root = new VBox(12, configBox, contentBox);
        root.setPadding(new Insets(15));

        stage.setScene(new Scene(root, 760, 450));
        stage.show();
    }
}