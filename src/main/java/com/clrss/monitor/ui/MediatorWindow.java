package com.clrss.monitor.ui;

import com.clrss.monitor.mom.AlertPayload;
import com.clrss.monitor.mom.MomSubscriber;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class MediatorWindow {

    private MomSubscriber subscriber;

    public void show() {
        Stage stage = new Stage();
        stage.setTitle("Mediador (Subscriber RabbitMQ)");

        TextField hostField = new TextField("localhost");
        TextField portField = new TextField("5672");
        portField.setPrefWidth(70);

        Button subscribeBtn = new Button("Assinar Tópico");
        subscribeBtn.setStyle("-fx-background-color: #ef6c00; -fx-text-fill: white; -fx-font-weight: bold;");

        Label statusLabel = new Label("Desconectado.");

        ObservableList<AlertPayload> alerts = FXCollections.observableArrayList();
        TableView<AlertPayload> table = new TableView<>(alerts);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<AlertPayload, String> timeCol = new TableColumn<>("Hora");
        timeCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().timestamp()));
        timeCol.setMaxWidth(90);

        TableColumn<AlertPayload, String> senderCol = new TableColumn<>("Remetente");
        senderCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().sender()));
        senderCol.setMaxWidth(130);

        TableColumn<AlertPayload, String> wordsCol = new TableColumn<>("Palavras Suspeitas");
        wordsCol.setCellValueFactory(d -> new SimpleStringProperty(String.join(", ", d.getValue().matchedWords())));

        TableColumn<AlertPayload, String> msgCol = new TableColumn<>("Mensagem Completa");
        msgCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().message()));

        table.getColumns().addAll(timeCol, senderCol, wordsCol, msgCol);

        subscribeBtn.setOnAction(e -> {
            try {
                String host = hostField.getText().trim();
                int port = Integer.parseInt(portField.getText().trim());

                subscriber = new MomSubscriber(host, port, "admin", "admin", alert ->
                        Platform.runLater(() -> {
                            alerts.add(0, alert); // Adiciona no topo da tabela
                            statusLabel.setText("Último alerta recebido às " + alert.timestamp() + " de " + alert.sender());
                        })
                );

                statusLabel.setText("Inscrito no tópico em " + host + ":" + port + ". Aguardando alertas...");
                subscribeBtn.setDisable(true);
                hostField.setDisable(true);
                portField.setDisable(true);
            } catch (Exception ex) {
                statusLabel.setText("Erro ao conectar ao RabbitMQ: " + ex.getMessage());
            }
        });

        stage.setOnCloseRequest(e -> {
            if (subscriber != null) {
                try {
                    subscriber.close();
                } catch (Exception ignored) {}
            }
        });

        HBox configBox = new HBox(8,
                new Label("RabbitMQ:"), hostField, portField,
                subscribeBtn
        );

        VBox root = new VBox(12, configBox, statusLabel, table);
        root.setPadding(new Insets(15));

        stage.setScene(new Scene(root, 720, 420));
        stage.show();
    }
}