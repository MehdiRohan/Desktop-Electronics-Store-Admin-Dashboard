package com.ronsmart.app;

import com.ronsmart.app.config.DatabaseBootstrap;
import com.ronsmart.app.config.SceneRouter;
import com.ronsmart.app.models.User;
import javafx.application.Application;
import javafx.stage.Stage;

public class HelloApplication extends Application {
    public static User currentUser;

    @Override
    public void start(Stage stage) {
        DatabaseBootstrap.initialize();
        SceneRouter.init(stage);
        stage.setTitle("Ron's Mart — Tech Store & Management");
        stage.setMinWidth(1080);
        stage.setMinHeight(700);
        SceneRouter.goTo("home-page");
        stage.show();
    }

    public static void changeScene(String fileName) {
        SceneRouter.goTo(fileName);
    }
}
