package com.ronsmart.app.controllers;

import com.ronsmart.app.config.SceneRouter;
import com.ronsmart.app.services.UserService;
import com.ronsmart.app.utils.ImageResolver;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;

public class RegistrationController {

    @FXML private ImageView logoView;
    @FXML private TextField nameField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Label errorLabel;

    private final UserService userService = new UserService();

    @FXML
    public void initialize() {
        if (logoView != null) {
            logoView.setImage(ImageResolver.getLogoImage());
        }
    }

    @FXML
    public void backToLogin(ActionEvent event) {
        SceneRouter.goTo("login");
    }

    @FXML
    public void registerButtonAction(ActionEvent event) {
        String name = nameField.getText() == null ? "" : nameField.getText().trim();
        String email = emailField.getText() == null ? "" : emailField.getText().trim().toLowerCase();
        String phone = phoneField.getText() == null ? "" : phoneField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText().trim();
        String confirm = confirmPasswordField.getText() == null ? "" : confirmPasswordField.getText().trim();

        if (name.isEmpty() || email.isEmpty() || phone.isEmpty() || password.isEmpty()) {
            showError("Please fill in all fields.");
            return;
        }
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            showError("Please enter a valid email address.");
            return;
        }
        if (phone.replaceAll("\\D", "").length() < 7) {
            showError("Please enter a valid phone number.");
            return;
        }
        if (password.length() < 6) {
            showError("Password must be at least 6 characters long.");
            return;
        }
        if (!password.equals(confirm)) {
            showError("Passwords do not match.");
            return;
        }

        if (userService.getUserByEmail(email) != null) {
            showError("An account with this email already exists.");
            return;
        }

        boolean ok = userService.register(name, email, phone, password);
        if (!ok) {
            showError("Registration failed. Please check your input or database connection.");
            return;
        }

        hideError();
        nameField.clear();
        emailField.clear();
        phoneField.clear();
        passwordField.clear();
        confirmPasswordField.clear();

        new Alert(Alert.AlertType.INFORMATION, "Registration successful! Please sign in.").showAndWait();
        SceneRouter.goTo("login");
    }

    private void showError(String msg) {
        errorLabel.setText(msg);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
