package com.clrss.monitor.ui;

import com.clrss.monitor.socket.ChatSocketClient;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class ChatUserWindow {

    private ChatSocketClient client;

    public void show(String defaultName) {
        Stage stage = new Stage();
        stage.setTitle("Chat - " + defaultName);

        TextField nameField = new TextField(defaultName);
        nameField.setPrefWidth(110);

        TextField hostField = new TextField("localhost");
        hostField.setPrefWidth(100);

        TextField portField = new TextField("12345");
        portField.setPrefWidth(65);

        Button connectBtn = new Button("Conectar");
        connectBtn.setStyle("-fx-background-color: #2e7d32; -fx-text-fill: white; -fx-font-weight: bold;");

        TextArea chatArea = new TextArea();
        chatArea.setEditable(false);
        VBox.setVgrow(chatArea, Priority.ALWAYS);

        TextField messageField = new TextField();
        messageField.setPromptText("Digite sua mensagem...");
        messageField.setDisable(true);
        HBox.setHgrow(messageField, Priority.ALWAYS);

        Button sendBtn = new Button("Enviar");
        sendBtn.setDisable(true);

        Runnable sendAction = () -> {
            String text = messageField.getText();
            if (client != null && text != null && !text.isBlank()) {
                client.sendMessage(text);
                messageField.clear();
            }
        };

        sendBtn.setOnAction(e -> sendAction.run());
        messageField.setOnAction(e -> sendAction.run());

        connectBtn.setOnAction(e -> {
            try {
                String username = nameField.getText().trim();
                String host = hostField.getText().trim();
                int port = Integer.parseInt(portField.getText().trim());

                client = new ChatSocketClient(
                        host,
                        port,
                        username,
                        msg -> Platform.runLater(() -> chatArea.appendText(msg + "\n")),
                        () -> Platform.runLater(() -> {
                            chatArea.appendText("[SISTEMA] Desconectado do servidor.\n");
                            messageField.setDisable(true);
                            sendBtn.setDisable(true);
                        })
                );

                stage.setTitle("Chat - " + username);
                connectBtn.setDisable(true);
                nameField.setDisable(true);
                hostField.setDisable(true);
                portField.setDisable(true);
                messageField.setDisable(false);
                sendBtn.setDisable(false);
                messageField.requestFocus();
            } catch (Exception ex) {
                chatArea.appendText("Erro ao conectar: " + ex.getMessage() + "\n");
            }
        });

        stage.setOnCloseRequest(e -> {
            if (client != null) {
                try {
                    client.close();
                } catch (Exception ignored) {}
            }
        });

        HBox topBox = new HBox(8,
                new Label("Nome:"), nameField,
                new Label("Espião:"), hostField, portField,
                connectBtn
        );

        HBox bottomBox = new HBox(8, messageField, sendBtn);

        VBox root = new VBox(12, topBox, chatArea, bottomBox);
        root.setPadding(new Insets(15));

        stage.setScene(new Scene(root, 540, 400));
        stage.show();
    }
}
