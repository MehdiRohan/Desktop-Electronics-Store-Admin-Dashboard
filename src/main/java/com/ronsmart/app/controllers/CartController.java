package com.ronsmart.app.controllers;

import com.ronsmart.app.config.SceneRouter;
import com.ronsmart.app.config.SessionManager;
import com.ronsmart.app.models.Coupon;
import com.ronsmart.app.services.CartService;
import com.ronsmart.app.services.CartService.CartRow;
import com.ronsmart.app.services.CouponService;
import com.ronsmart.app.services.OrderService;
import com.ronsmart.app.utils.CurrencyFormatter;
import com.ronsmart.app.utils.ImageResolver;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;

public class CartController {

    @FXML private ImageView brandLogo;
    @FXML private Label cartHeaderCountLabel;
    @FXML private Button clearCartBtn;
    @FXML private VBox emptyCartBox;
    @FXML private ScrollPane cartScrollPane;
    @FXML private VBox cartItemsBox;

    @FXML private TextField couponField;
    @FXML private Label couponStatusLabel;
    @FXML private TextField addressField;
    @FXML private ComboBox<String> paymentComboBox;
    @FXML private Label subtotalLabel;
    @FXML private Label discountLabel;
    @FXML private Label totalLabel;
    @FXML private Button checkoutButton;

    private final CartService cartService = new CartService();
    private final OrderService orderService = new OrderService();
    private final CouponService couponService = new CouponService();

    private List<CartRow> currentRows = List.of();
    private Coupon appliedCoupon;
    private double currentSubtotal;

    @FXML
    public void initialize() {
        if (brandLogo != null) {
            brandLogo.setImage(ImageResolver.getLogoImage());
        }
        paymentComboBox.getItems().setAll("Cash on Delivery", "bKash", "Nagad", "Debit / Credit Card");
        paymentComboBox.getSelectionModel().selectFirst();
        loadCart();
    }

    private void loadCart() {
        if (!SessionManager.isLoggedIn()) {
            SceneRouter.goTo("login");
            return;
        }

        int userId = SessionManager.getCurrentUser().getId();
        currentRows = cartService.getCartRows(userId);
        cartItemsBox.getChildren().clear();

        int totalItems = currentRows.stream().mapToInt(CartRow::getQuantity).sum();
        cartHeaderCountLabel.setText(totalItems + (totalItems == 1 ? " item in your cart" : " items in your cart"));

        boolean empty = currentRows.isEmpty();
        emptyCartBox.setVisible(empty);
        emptyCartBox.setManaged(empty);
        cartScrollPane.setVisible(!empty);
        cartScrollPane.setManaged(!empty);
        clearCartBtn.setDisable(empty);
        checkoutButton.setDisable(empty);

        if (empty) {
            appliedCoupon = null;
            couponStatusLabel.setVisible(false);
            couponStatusLabel.setManaged(false);
            recalculateTotals(0);
            return;
        }

        double subtotal = 0;
        for (CartRow r : currentRows) {
            subtotal += r.getLineTotal();
            cartItemsBox.getChildren().add(createCartRowCard(userId, r));
        }
        recalculateTotals(subtotal);
    }

    private HBox createCartRowCard(int userId, CartRow r) {
        HBox row = new HBox(14);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: #F8FAFC; -fx-background-radius: 12; -fx-border-color: #E2E8F0; -fx-border-radius: 12; -fx-padding: 12;");

        ImageView thumb = new ImageView(ImageResolver.resolveProductImage(r.getImagePath()));
        thumb.setFitWidth(64);
        thumb.setFitHeight(64);
        thumb.setPreserveRatio(true);

        VBox info = new VBox(4);
        HBox.setHgrow(info, Priority.ALWAYS);
        Label nameLbl = new Label(r.getName());
        nameLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        nameLbl.setWrapText(true);

        Label unitLbl = new Label(CurrencyFormatter.format(r.getPrice()) + " each  ·  Stock: " + r.getStock());
        unitLbl.getStyleClass().add("muted-text");
        info.getChildren().addAll(nameLbl, unitLbl);

        // Quantity stepper
        Button minusBtn = new Button("-");
        minusBtn.getStyleClass().add("btn-secondary");
        minusBtn.setOnAction(e -> {
            cartService.updateQuantity(userId, r.getProductId(), r.getQuantity() - 1);
            loadCart();
        });

        Label qtyLbl = new Label(String.valueOf(r.getQuantity()));
        qtyLbl.setMinWidth(28);
        qtyLbl.setAlignment(Pos.CENTER);
        qtyLbl.setStyle("-fx-font-weight: bold;");

        Button plusBtn = new Button("+");
        plusBtn.getStyleClass().add("btn-secondary");
        plusBtn.setDisable(r.getQuantity() >= r.getStock());
        plusBtn.setOnAction(e -> {
            boolean ok = cartService.updateQuantity(userId, r.getProductId(), r.getQuantity() + 1);
            if (!ok) {
                new Alert(Alert.AlertType.WARNING, "Reached maximum available stock (" + r.getStock() + ").").showAndWait();
            }
            loadCart();
        });

        HBox stepper = new HBox(6, minusBtn, qtyLbl, plusBtn);
        stepper.setAlignment(Pos.CENTER);

        Label lineTotalLbl = new Label(CurrencyFormatter.format(r.getLineTotal()));
        lineTotalLbl.setMinWidth(100);
        lineTotalLbl.setAlignment(Pos.CENTER_RIGHT);
        lineTotalLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #4F46E5;");

        Button removeBtn = new Button("Remove");
        removeBtn.getStyleClass().add("btn-danger-soft");
        removeBtn.setOnAction(e -> {
            cartService.removeFromCart(userId, r.getProductId());
            loadCart();
        });

        row.getChildren().addAll(thumb, info, stepper, lineTotalLbl, removeBtn);
        return row;
    }

    private void recalculateTotals(double subtotal) {
        currentSubtotal = subtotal;
        double discount = 0;

        if (appliedCoupon != null) {
            if (subtotal >= appliedCoupon.getMinOrder()) {
                discount = Math.round(subtotal * (appliedCoupon.getDiscountPercent() / 100.0));
            } else {
                appliedCoupon = null;
                couponStatusLabel.setText("Coupon removed: order below minimum spend.");
                couponStatusLabel.setStyle("-fx-text-fill: #B45309;");
                couponStatusLabel.setVisible(true);
                couponStatusLabel.setManaged(true);
            }
        }

        double total = Math.max(0, subtotal - discount);
        subtotalLabel.setText(CurrencyFormatter.format(subtotal));
        discountLabel.setText("- " + CurrencyFormatter.format(discount));
        totalLabel.setText(CurrencyFormatter.format(total));
    }

    @FXML
    private void applyCouponAction() {
        String code = couponField.getText() == null ? "" : couponField.getText().trim().toUpperCase();
        if (code.isEmpty()) {
            appliedCoupon = null;
            couponStatusLabel.setVisible(false);
            couponStatusLabel.setManaged(false);
            recalculateTotals(currentSubtotal);
            return;
        }

        Coupon coupon = couponService.validateCoupon(code, currentSubtotal);
        couponStatusLabel.setVisible(true);
        couponStatusLabel.setManaged(true);

        if (coupon == null) {
            appliedCoupon = null;
            couponStatusLabel.setText("Invalid/inactive coupon or minimum order not met.");
            couponStatusLabel.setStyle("-fx-text-fill: #B91C1C;");
        } else {
            appliedCoupon = coupon;
            couponStatusLabel.setText("Applied " + coupon.getCode() + " (" + coupon.getDiscountPercent() + "% off)");
            couponStatusLabel.setStyle("-fx-text-fill: #15803D; -fx-font-weight: bold;");
        }
        recalculateTotals(currentSubtotal);
    }

    @FXML
    private void clearCartAction() {
        if (!SessionManager.isLoggedIn()) return;
        cartService.clearCart(SessionManager.getCurrentUser().getId());
        loadCart();
    }

    @FXML
    private void proceedToCheckout() {
        if (!SessionManager.isLoggedIn()) {
            SceneRouter.goTo("login");
            return;
        }
        if (currentRows.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Your cart is empty!").showAndWait();
            return;
        }
        String address = addressField.getText() == null ? "" : addressField.getText().trim();
        if (address.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Please enter a delivery address before placing your order.").showAndWait();
            return;
        }

        double discount = 0;
        String couponCode = null;
        if (appliedCoupon != null && currentSubtotal >= appliedCoupon.getMinOrder()) {
            discount = Math.round(currentSubtotal * (appliedCoupon.getDiscountPercent() / 100.0));
            couponCode = appliedCoupon.getCode();
        }

        String paymentMethod = paymentComboBox.getValue() == null ? "Cash on Delivery" : paymentComboBox.getValue();
        int userId = SessionManager.getCurrentUser().getId();

        int orderId = orderService.placeOrder(userId, currentRows, couponCode, discount, paymentMethod, address);
        if (orderId == -1) {
            new Alert(Alert.AlertType.ERROR, "One or more items do not have enough stock. Please review your cart.").showAndWait();
            loadCart();
            return;
        }
        if (orderId <= 0) {
            new Alert(Alert.AlertType.ERROR, "Order failed. Please try again.").showAndWait();
            return;
        }

        appliedCoupon = null;
        couponField.clear();
        addressField.clear();
        loadCart();

        new Alert(Alert.AlertType.INFORMATION,
                "Order #" + orderId + " placed successfully! Status: PENDING.\nTrack it anytime in My Orders.").showAndWait();
        SceneRouter.goTo("account");
    }

    @FXML
    private void openAccount() {
        SceneRouter.goTo("account");
    }

    @FXML
    private void continueShopButton() {
        SceneRouter.goTo("home-page");
    }
}
