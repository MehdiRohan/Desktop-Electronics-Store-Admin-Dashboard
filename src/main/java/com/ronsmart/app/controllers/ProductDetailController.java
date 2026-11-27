package com.ronsmart.app.controllers;

import com.ronsmart.app.config.SceneRouter;
import com.ronsmart.app.config.SessionManager;
import com.ronsmart.app.models.Product;
import com.ronsmart.app.services.CartService;
import com.ronsmart.app.utils.CurrencyFormatter;
import com.ronsmart.app.utils.ImageResolver;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;

public class ProductDetailController {

    @FXML private ImageView productImageView;
    @FXML private Label categoryBadge;
    @FXML private Label stockBadge;
    @FXML private Label nameLabel;
    @FXML private Label priceLabel;
    @FXML private Label descriptionLabel;
    @FXML private Spinner<Integer> qtySpinner;
    @FXML private Button addToCartButton;
    @FXML private Button buyNowButton;

    private final CartService cartService = new CartService();
    private Product product;
    private Runnable onCartUpdated;

    public void setProduct(Product product, Runnable onCartUpdated) {
        this.product = product;
        this.onCartUpdated = onCartUpdated;

        productImageView.setImage(ImageResolver.resolveProductImage(product.getImagePath()));
        categoryBadge.setText(product.getCategory());
        nameLabel.setText(product.getName());
        priceLabel.setText(CurrencyFormatter.format(product.getPrice()));

        String desc = product.getDescription();
        descriptionLabel.setText((desc == null || desc.isBlank())
                ? "Official warranty & authentic tech accessory from Ron's Mart (" + product.getCategory() + ")."
                : desc);

        int stock = product.getStock();
        stockBadge.getStyleClass().removeAll("badge-instock", "badge-lowstock", "badge-outstock");
        if (stock <= 0) {
            stockBadge.setText("Out of Stock");
            stockBadge.getStyleClass().add("badge-outstock");
            qtySpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 0, 0));
            qtySpinner.setDisable(true);
            addToCartButton.setDisable(true);
            buyNowButton.setDisable(true);
        } else {
            stockBadge.setText(stock <= 5 ? "Low Stock (" + stock + ")" : "In Stock (" + stock + ")");
            stockBadge.getStyleClass().add(stock <= 5 ? "badge-lowstock" : "badge-instock");
            qtySpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, stock, 1));
            qtySpinner.setDisable(false);
            addToCartButton.setDisable(false);
            buyNowButton.setDisable(false);
        }
    }

    @FXML
    private void handleAddToCart() {
        if (!SessionManager.isLoggedIn()) {
            closeWindow();
            SceneRouter.goTo("login");
            return;
        }
        int qty = qtySpinner.getValue() == null ? 1 : qtySpinner.getValue();
        boolean ok = cartService.addToCart(SessionManager.getCurrentUser().getId(), product.getId(), qty);
        if (!ok) {
            new Alert(Alert.AlertType.WARNING, "Cannot add requested quantity (check available stock).").showAndWait();
            return;
        }
        if (onCartUpdated != null) {
            onCartUpdated.run();
        }
        new Alert(Alert.AlertType.INFORMATION, "Added " + qty + " x " + product.getName() + " to cart!").showAndWait();
        closeWindow();
    }

    @FXML
    private void handleBuyNow() {
        if (!SessionManager.isLoggedIn()) {
            closeWindow();
            SceneRouter.goTo("login");
            return;
        }
        int qty = qtySpinner.getValue() == null ? 1 : qtySpinner.getValue();
        int userId = SessionManager.getCurrentUser().getId();
        cartService.clearCart(userId);
        if (!cartService.addToCart(userId, product.getId(), qty)) {
            new Alert(Alert.AlertType.WARNING, "Not enough stock available.").showAndWait();
            return;
        }
        closeWindow();
        SceneRouter.goTo("cart");
    }

    @FXML
    private void handleClose() {
        closeWindow();
    }

    private void closeWindow() {
        Stage stage = (Stage) nameLabel.getScene().getWindow();
        stage.close();
    }
}
