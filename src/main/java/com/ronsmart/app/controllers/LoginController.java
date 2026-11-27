package com.ronsmart.app.controllers;

import com.ronsmart.app.config.SceneRouter;
import com.ronsmart.app.config.SessionManager;
import com.ronsmart.app.models.User;
import com.ronsmart.app.services.UserService;
import com.ronsmart.app.utils.ImageResolver;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;

public class LoginController {

    @FXML private ImageView logoView;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private TextField passwordTextField;
    @FXML private Button togglePasswordBtn;
    @FXML private Label warningLabel;

    private final UserService userService = new UserService();

    @FXML
    public void initialize() {
        if (logoView != null) {
            logoView.setImage(ImageResolver.getLogoImage());
        }
    }

    @FXML
    public void loginAction(ActionEvent event) {
        String email = emailField.getText() == null ? "" : emailField.getText().trim().toLowerCase();
        String password = (passwordField.isVisible()
                ? passwordField.getText()
                : passwordTextField.getText());
        password = password == null ? "" : password.trim();

        if (email.isEmpty() || password.isEmpty()) {
            showError("Please enter both email and password.");
            return;
        }

        User user = userService.login(email, password);
        if (user == null) {
            showError("Invalid email or password!");
            return;
        }

        hideError();
        SessionManager.setCurrentUser(user);

        if (SessionManager.isAdmin()) {
            SceneRouter.goTo("dashboard");
        } else {
            SceneRouter.goTo("home-page");
        }
    }

    private void showError(String message) {
        warningLabel.setText(message);
        warningLabel.setVisible(true);
        warningLabel.setManaged(true);
    }

    private void hideError() {
        warningLabel.setVisible(false);
        warningLabel.setManaged(false);
    }

    @FXML
    public void togglePassword(ActionEvent event) {
        if (passwordField.isVisible()) {
            passwordTextField.setText(passwordField.getText());
            passwordField.setVisible(false);
            passwordField.setManaged(false);
            passwordTextField.setVisible(true);
            passwordTextField.setManaged(true);
            togglePasswordBtn.setText("Hide Password");
        } else {
            passwordField.setText(passwordTextField.getText());
            passwordTextField.setVisible(false);
            passwordTextField.setManaged(false);
            passwordField.setVisible(true);
            passwordField.setManaged(true);
            togglePasswordBtn.setText("Show Password");
        }
    }

    @FXML
    public void gotoRegister(ActionEvent event) {
        SceneRouter.goTo("registration");
    }

    @FXML
    public void backToStore(ActionEvent event) {
        SceneRouter.goTo("home-page");
    }
}
