package com.espritwallet.utils;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * SceneSwitcher – Utility to switch FXML scenes with CSS and fade animation.
 */
public class SceneSwitcher {

    private static final String CSS_PATH = "/com/espritwallet/css/style.css";

    /**
     * Switch the stage to a different FXML view.
     */
    public static void switchScene(Stage stage, String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    SceneSwitcher.class.getResource(fxmlPath));
            Parent root = loader.load();

            Scene scene = new Scene(root);
            String cssUrl = SceneSwitcher.class.getResource(CSS_PATH).toExternalForm();
            scene.getStylesheets().add(cssUrl);

            stage.setScene(scene);
            stage.show();

            // Entrance animation
            AnimationUtil.fadeIn(root, 400);

        } catch (Exception e) {
            System.err.println("❌ Failed to switch scene to: " + fxmlPath);
            e.printStackTrace();
        }
    }
}
