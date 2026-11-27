package com.ronsmart.app.controllers;

import com.ronsmart.app.config.SceneRouter;
import com.ronsmart.app.config.SessionManager;
import com.ronsmart.app.models.Order;
import com.ronsmart.app.models.OrderItem;
import com.ronsmart.app.models.User;
import com.ronsmart.app.services.OrderService;
import com.ronsmart.app.services.UserService;
import com.ronsmart.app.utils.CurrencyFormatter;
import com.ronsmart.app.utils.ImageResolver;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.ImageView;

public class AccountController {

    @FXML private ImageView brandLogo;
    @FXML private Label accountSubLabel;

    @FXML private TableView<Order> ordersTable;
    @FXML private TableColumn<Order, Integer> colOrderId;
    @FXML private TableColumn<Order, String> colTotal;
    @FXML private TableColumn<Order, String> colPayment;
    @FXML private TableColumn<Order, String> colStatus;
    @FXML private TableColumn<Order, String> colDate;
    @FXML private Button cancelOrderButton;

    @FXML private Label orderDetailMetaLabel;
    @FXML private TableView<OrderItem> orderItemsTable;
    @FXML private TableColumn<OrderItem, String> colItemName;
    @FXML private TableColumn<OrderItem, Integer> colItemQty;
    @FXML private TableColumn<OrderItem, String> colItemPrice;

    @FXML private TextField nameField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private PasswordField currentPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;

    private final OrderService orderService = new OrderService();
    private final UserService userService = new UserService();

    @FXML
    public void initialize() {
        if (!SessionManager.isLoggedIn()) {
            SceneRouter.goTo("login");
            return;
        }
        if (brandLogo != null) {
            brandLogo.setImage(ImageResolver.getLogoImage());
        }

        User u = SessionManager.getCurrentUser();
        accountSubLabel.setText(u.getName() + " (" + u.getEmail() + ")");
        nameField.setText(u.getName());
        emailField.setText(u.getEmail());
        phoneField.setText(u.getPhone());

        setupTables();
        loadOrders();
    }

    private void setupTables() {
        colOrderId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colTotal.setCellValueFactory(cell -> new SimpleStringProperty(CurrencyFormatter.format(cell.getValue().getTotalAmount())));
        colPayment.setCellValueFactory(new PropertyValueFactory<>("paymentMethod"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colDate.setCellValueFactory(new PropertyValueFactory<>("createdAt"));

        colItemName.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colItemQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colItemPrice.setCellValueFactory(cell -> new SimpleStringProperty(CurrencyFormatter.format(cell.getValue().getLineTotal())));

        ordersTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, order) -> {
            if (order == null) {
                cancelOrderButton.setDisable(true);
                orderItemsTable.getItems().clear();
                orderDetailMetaLabel.setText("Select an order to inspect purchased items and delivery details.");
                return;
            }
            cancelOrderButton.setDisable(!"PENDING".equalsIgnoreCase(order.getStatus()));
            String couponPart = (order.getCouponCode() != null && !order.getCouponCode().isBlank())
                    ? "  |  Coupon: " + order.getCouponCode() + " (-" + CurrencyFormatter.format(order.getDiscountAmount()) + ")"
                    : "";
            String addr = (order.getShippingAddress() != null && !order.getShippingAddress().isBlank())
                    ? order.getShippingAddress()
                    : "Not specified";
            orderDetailMetaLabel.setText("Order #" + order.getId() + " · Address: " + addr + couponPart);
            orderItemsTable.setItems(FXCollections.observableArrayList(orderService.getOrderItems(order.getId())));
        });
    }

    private void loadOrders() {
        int userId = SessionManager.getCurrentUser().getId();
        ordersTable.setItems(FXCollections.observableArrayList(orderService.getOrdersByUser(userId)));
    }

    @FXML
    private void cancelSelectedOrder() {
        Order selected = ordersTable.getSelectionModel().getSelectedItem();
        if (selected == null || !"PENDING".equalsIgnoreCase(selected.getStatus())) return;

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Cancel Order #" + selected.getId() + "? Stock will be restored.");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        if (orderService.updateOrderStatus(selected.getId(), "CANCELLED")) {
            loadOrders();
            new Alert(Alert.AlertType.INFORMATION, "Order #" + selected.getId() + " cancelled.").showAndWait();
        }
    }

    @FXML
    private void saveProfileAction() {
        User u = SessionManager.getCurrentUser();
        String name = nameField.getText() == null ? "" : nameField.getText().trim();
        String email = emailField.getText() == null ? "" : emailField.getText().trim().toLowerCase();
        String phone = phoneField.getText() == null ? "" : phoneField.getText().trim();

        if (name.isEmpty() || email.isEmpty() || phone.isEmpty()) {
            new Alert(Alert.AlertType.ERROR, "All profile fields are required.").showAndWait();
            return;
        }
        if (userService.updateProfile(u.getId(), name, email, phone)) {
            u.setName(name);
            u.setEmail(email);
            u.setPhone(phone);
            accountSubLabel.setText(u.getName() + " (" + u.getEmail() + ")");
            new Alert(Alert.AlertType.INFORMATION, "Profile updated successfully!").showAndWait();
        } else {
            new Alert(Alert.AlertType.ERROR, "Could not update profile (email may already be in use).").showAndWait();
        }
    }

    @FXML
    private void changePasswordAction() {
        User u = SessionManager.getCurrentUser();
        String current = currentPasswordField.getText() == null ? "" : currentPasswordField.getText().trim();
        String next = newPasswordField.getText() == null ? "" : newPasswordField.getText().trim();
        String confirm = confirmPasswordField.getText() == null ? "" : confirmPasswordField.getText().trim();

        if (current.isEmpty() || next.isEmpty()) {
            new Alert(Alert.AlertType.ERROR, "Please fill in current and new passwords.").showAndWait();
            return;
        }
        if (next.length() < 6) {
            new Alert(Alert.AlertType.ERROR, "New password must be at least 6 characters.").showAndWait();
            return;
        }
        if (!next.equals(confirm)) {
            new Alert(Alert.AlertType.ERROR, "New passwords do not match.").showAndWait();
            return;
        }
        if (userService.login(u.getEmail(), current) == null) {
            new Alert(Alert.AlertType.ERROR, "Current password is incorrect.").showAndWait();
            return;
        }

        if (userService.updatePassword(u.getId(), next)) {
            currentPasswordField.clear();
            newPasswordField.clear();
            confirmPasswordField.clear();
            new Alert(Alert.AlertType.INFORMATION, "Password changed successfully!").showAndWait();
        } else {
            new Alert(Alert.AlertType.ERROR, "Failed to update password.").showAndWait();
        }
    }

    @FXML
    private void backToStore() {
        SceneRouter.goTo("home-page");
    }

    @FXML
    private void openCart() {
        SceneRouter.goTo("cart");
    }

    @FXML
    private void logoutAction() {
        SessionManager.logout();
        SceneRouter.goTo("login");
    }
}
