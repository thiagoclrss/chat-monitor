package com.clrss.monitor.ui;

import com.clrss.monitor.grpc.MomGrpcServer;
import com.clrss.monitor.mom.MomPublisher;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class MomGatewayWindow {

    private MomGrpcServer grpcServer;

    public void show() {
        Stage stage = new Stage();
        stage.setTitle("MOM Gateway (Servidor gRPC -> RabbitMQ)");

        TextField grpcPortField = new TextField("50051");
        grpcPortField.setPrefWidth(70);

        TextField rabbitHostField = new TextField("localhost");
        TextField rabbitPortField = new TextField("5672");
        rabbitPortField.setPrefWidth(70);

        Button startBtn = new Button("Iniciar Gateway");
        startBtn.setStyle("-fx-background-color: #1565c0; -fx-text-fill: white; -fx-font-weight: bold;");

        TextArea logArea = new TextArea();
        logArea.setEditable(false);
        VBox.setVgrow(logArea, Priority.ALWAYS);

        startBtn.setOnAction(e -> {
            try {
                int grpcPort = Integer.parseInt(grpcPortField.getText().trim());
                String rabbitHost = rabbitHostField.getText().trim();
                int rabbitPort = Integer.parseInt(rabbitPortField.getText().trim());

                MomPublisher publisher = new MomPublisher(rabbitHost, rabbitPort, "admin", "admin");
                grpcServer = new MomGrpcServer(grpcPort, publisher, msg ->
                        Platform.runLater(() -> logArea.appendText(msg + "\n"))
                );
                grpcServer.start();

                logArea.appendText("MOM Gateway iniciado! gRPC porta " + grpcPort + " -> RabbitMQ " + rabbitHost + ":" + rabbitPort + "\n");
                startBtn.setDisable(true);
                grpcPortField.setDisable(true);
                rabbitHostField.setDisable(true);
                rabbitPortField.setDisable(true);
            } catch (Exception ex) {
                logArea.appendText("Erro ao iniciar: " + ex.getMessage() + "\n");
            }
        });

        stage.setOnCloseRequest(e -> {
            if (grpcServer != null) {
                try {
                    grpcServer.close();
                } catch (Exception ignored) {}
            }
        });

        HBox configBox = new HBox(8,
                new Label("Porta gRPC:"), grpcPortField,
                new Label("RabbitMQ:"), rabbitHostField, rabbitPortField,
                startBtn
        );

        VBox root = new VBox(12, configBox, new Label("Logs do Gateway:"), logArea);
        root.setPadding(new Insets(15));

        stage.setScene(new Scene(root, 650, 380));
        stage.show();
    }
}
