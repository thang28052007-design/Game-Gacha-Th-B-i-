package com.gacha.client;

import com.gacha.client.network.NetworkManager;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * MainApp launches the JavaFX Gacha game client GUI.
 * Starts with the Login screen — after successful authentication,
 * transitions to the Main game interface.
 */
public class MainApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        try {
            // Start with Login View (not Main View)
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/gacha/client/login_view.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root);

            // Load custom theme stylesheet
            String cssPath = getClass().getResource("/com/gacha/client/css/theme.css").toExternalForm();
            scene.getStylesheets().add(cssPath);

            primaryStage.setTitle("Anime Gacha Realm — Đăng nhập");
            primaryStage.setScene(scene);
            primaryStage.setResizable(true);
            primaryStage.show();
        } catch (Exception e) {
            System.err.println("Failed to load GUI: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Override
    public void stop() throws Exception {
        // Gracefully shutdown network client socket
        NetworkManager.getInstance().disconnect();
        super.stop();
        System.exit(0);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
