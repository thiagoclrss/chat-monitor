package com.clrss.monitor;


import com.clrss.monitor.ui.ChatUserWindow;
import com.clrss.monitor.ui.MediatorWindow;
import com.clrss.monitor.ui.MomGatewayWindow;
import com.clrss.monitor.ui.SpyWindow;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class MainMenuApp extends Application {

    private int userCounter = 1;

    @Override
    public void start(Stage primaryStage) {
        Label title = new Label("Sistema de Monitoramento de Chat");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        Button gatewayBtn = createButton("1. Abrir MOM Gateway (gRPC -> RabbitMQ)", "#1565c0");
        gatewayBtn.setOnAction(e -> new MomGatewayWindow().show());

        Button mediatorBtn = createButton("2. Abrir Mediador (Subscriber MOM)", "#ef6c00");
        mediatorBtn.setOnAction(e -> new MediatorWindow().show());

        Button spyBtn = createButton("3. Abrir Espião (Socket Server + gRPC)", "#c62828");
        spyBtn.setOnAction(e -> new SpyWindow().show());

        Button userBtn = createButton("4. Abrir Usuário do Chat (Socket Client)", "#2e7d32");
        userBtn.setOnAction(e -> new ChatUserWindow().show("Usuário " + (userCounter++)));

        VBox root = new VBox(12, title, gatewayBtn, mediatorBtn, spyBtn, userBtn);
        root.setPadding(new Insets(25));
        root.setAlignment(Pos.CENTER);

        primaryStage.setScene(new Scene(root, 380, 280));
        primaryStage.setTitle("Projeto Final PPD - Launcher");
        primaryStage.show();
    }

    private Button createButton(String text, String colorHex) {
        Button btn = new Button(text);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setStyle("-fx-background-color: " + colorHex + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10;");
        return btn;
    }
}