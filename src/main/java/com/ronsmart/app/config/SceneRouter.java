package com.ronsmart.app.config;

import com.ronsmart.app.HelloApplication;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.function.Consumer;

/**
 * Central FXML navigation and modal dialog router that automatically applies
 * the application's modern CSS theme to every scene.
 */
public final class SceneRouter {

    private static final String FXML_BASE = "/com/ronsmart/app/";
    private static final String THEME_CSS = "/com/ronsmart/styles/theme.css";

    private static Stage primaryStage;

    private SceneRouter() {}

    public static void init(Stage stage) {
        primaryStage = stage;
    }

    public static Stage getPrimaryStage() {
        return primaryStage;
    }

    public static void goTo(String fxmlName) {
        if (primaryStage == null) {
            throw new IllegalStateException("SceneRouter primary stage is not initialized");
        }
        try {
            FXMLLoader loader = createLoader(fxmlName);
            Parent root = loader.load();
            Scene scene = new Scene(root);
            applyTheme(scene);
            primaryStage.setScene(scene);
        } catch (IOException e) {
            System.err.println("Failed to load scene: " + fxmlName);
            e.printStackTrace();
        }
    }

    public static FXMLLoader createLoader(String fxmlName) {
        return new FXMLLoader(HelloApplication.class.getResource(FXML_BASE + fxmlName + ".fxml"));
    }

    public static <T> void openModal(String fxmlName, String title, Consumer<T> controllerSetup) {
        try {
            FXMLLoader loader = new FXMLLoader(HelloApplication.class.getResource(FXML_BASE + fxmlName + ".fxml"));
            Parent root = loader.load();
            T controller = loader.getController();
            if (controllerSetup != null) {
                controllerSetup.accept(controller);
            }
            Stage dialog = new Stage();
            if (primaryStage != null) {
                dialog.initOwner(primaryStage);
            }
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setTitle(title);
            dialog.setResizable(false);
            Scene scene = new Scene(root);
            applyTheme(scene);
            dialog.setScene(scene);
            dialog.showAndWait();
        } catch (IOException e) {
            System.err.println("Failed to open modal: " + fxmlName);
            e.printStackTrace();
        }
    }

    public static void applyTheme(Scene scene) {
        URL cssUrl = SceneRouter.class.getResource(THEME_CSS);
        if (cssUrl != null) {
            String css = cssUrl.toExternalForm();
            if (!scene.getStylesheets().contains(css)) {
                scene.getStylesheets().add(css);
            }
        }
    }
}
