module com.ronsmart.app {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;

    opens com.ronsmart.app.controllers to javafx.fxml;
    opens com.ronsmart.app.models to javafx.base;
    opens com.ronsmart.app.services to javafx.base;

    exports com.ronsmart.app;
    exports com.ronsmart.app.config;
    exports com.ronsmart.app.utils;
    exports com.ronsmart.app.models;
    exports com.ronsmart.app.services;
    exports com.ronsmart.app.interfaces;
}
