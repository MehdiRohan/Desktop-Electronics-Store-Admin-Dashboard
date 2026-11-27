package com.ronsmart.app.controllers;

import com.ronsmart.app.config.SceneRouter;
import com.ronsmart.app.config.SessionManager;
import com.ronsmart.app.models.Product;
import com.ronsmart.app.models.User;
import com.ronsmart.app.services.CartService;
import com.ronsmart.app.services.ProductService;
import com.ronsmart.app.utils.CurrencyFormatter;
import com.ronsmart.app.utils.ImageResolver;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;

public class HomeController {

    @FXML private ImageView brandLogo;
    @FXML private TextField searchField;
    @FXML private Label greetingLabel;
    @FXML private Button adminButton;
    @FXML private Button accountButton;
    @FXML private Button cartButton;
    @FXML private Button loginButton;
    @FXML private Button logoutButton;

    @FXML private VBox categoriesBox;
    @FXML private CheckBox inStockCheckBox;
    @FXML private ComboBox<String> sortComboBox;

    @FXML private Label catalogCountLabel;
    @FXML private Label activeCategoryLabel;
    @FXML private Label resultsHintLabel;
    @FXML private FlowPane productsFlowPane;
    @FXML private VBox emptyCatalogBox;

    private final ProductService productService = new ProductService();
    private final CartService cartService = new CartService();

    private String selectedCategory = "ALL";
    private boolean featuredFilterOnly = false;

    @FXML
    public void initialize() {
        if (brandLogo != null) {
            brandLogo.setImage(ImageResolver.getLogoImage());
        }
        setupSortOptions();
        setupUserUI();
        buildCategoryButtons();
        refreshCatalog();
    }

    private void setupSortOptions() {
        sortComboBox.getItems().setAll(
                "Featured First",
                "Price: Low to High",
                "Price: High to Low",
                "Name: A to Z",
                "Newest First"
        );
        sortComboBox.getSelectionModel().selectFirst();
    }

    private void setupUserUI() {
        User current = SessionManager.getCurrentUser();
        if (current != null) {
            greetingLabel.setText("Hi, " + current.getName());
            loginButton.setVisible(false);
            loginButton.setManaged(false);
            logoutButton.setVisible(true);
            logoutButton.setManaged(true);
            accountButton.setVisible(true);
            accountButton.setManaged(true);

            boolean isAdmin = SessionManager.isAdmin();
            adminButton.setVisible(isAdmin);
            adminButton.setManaged(isAdmin);

            int count = cartService.getCartItemCount(current.getId());
            cartButton.setText("Cart (" + count + ")");
        } else {
            greetingLabel.setText("Guest");
            loginButton.setVisible(true);
            loginButton.setManaged(true);
            logoutButton.setVisible(false);
            logoutButton.setManaged(false);
            accountButton.setVisible(false);
            accountButton.setManaged(false);
            adminButton.setVisible(false);
            adminButton.setManaged(false);
            cartButton.setText("Cart (0)");
        }
    }

    private void buildCategoryButtons() {
        categoriesBox.getChildren().clear();
        categoriesBox.getChildren().add(makeCategoryButton("All Products", "ALL"));

        for (String cat : productService.getDistinctCategories()) {
            categoriesBox.getChildren().add(makeCategoryButton(cat, cat));
        }
        highlightActiveCategory();
    }

    private Button makeCategoryButton(String label, String categoryKey) {
        Button btn = new Button(label);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setUserData(categoryKey);
        btn.setOnAction(e -> {
            selectedCategory = categoryKey;
            featuredFilterOnly = false;
            highlightActiveCategory();
            refreshCatalog();
        });
        return btn;
    }

    private void highlightActiveCategory() {
        for (var node : categoriesBox.getChildren()) {
            if (node instanceof Button btn) {
                String key = String.valueOf(btn.getUserData());
                btn.getStyleClass().removeAll("cat-btn", "cat-btn-active");
                btn.getStyleClass().add(key.equalsIgnoreCase(selectedCategory) && !featuredFilterOnly
                        ? "cat-btn-active"
                        : "cat-btn");
            }
        }
    }

    private String getSortCode() {
        String selected = sortComboBox.getValue();
        if ("Price: Low to High".equals(selected)) return "PRICE_ASC";
        if ("Price: High to Low".equals(selected)) return "PRICE_DESC";
        if ("Name: A to Z".equals(selected)) return "NAME_ASC";
        if ("Newest First".equals(selected)) return "NEWEST";
        return "FEATURED";
    }

    private void refreshCatalog() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim();
        boolean inStockOnly = inStockCheckBox.isSelected();
        List<Product> products = productService.searchAndFilter(query, selectedCategory, getSortCode(), inStockOnly);

        if (featuredFilterOnly) {
            products = products.stream().filter(Product::isFeatured).toList();
            activeCategoryLabel.setText("Featured Products");
        } else {
            activeCategoryLabel.setText("ALL".equalsIgnoreCase(selectedCategory) ? "All Products" : selectedCategory);
        }

        catalogCountLabel.setText(products.size() + (products.size() == 1 ? " Product" : " Products"));
        resultsHintLabel.setText(query.isEmpty() ? "" : "Filtered by \"" + query + "\"");

        productsFlowPane.getChildren().clear();
        boolean empty = products.isEmpty();
        emptyCatalogBox.setVisible(empty);
        emptyCatalogBox.setManaged(empty);

        for (Product p : products) {
            productsFlowPane.getChildren().add(createCard(p));
        }
    }

    private VBox createCard(Product p) {
        VBox card = new VBox(10);
        card.setPrefWidth(275);
        card.setMinWidth(275);
        card.setMaxWidth(275);
        card.getStyleClass().add("product-card");

        // Top badges row
        HBox badgesRow = new HBox(6);
        badgesRow.setAlignment(Pos.CENTER_LEFT);

        Label catBadge = new Label(p.getCategory());
        catBadge.getStyleClass().add("badge-category");
        badgesRow.getChildren().add(catBadge);

        if (p.isFeatured()) {
            Label featBadge = new Label("FEATURED");
            featBadge.getStyleClass().add("badge-featured");
            badgesRow.getChildren().add(featBadge);
        }

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        badgesRow.getChildren().add(spacer);

        Label stockBadge = new Label();
        if (p.getStock() <= 0) {
            stockBadge.setText("Out of Stock");
            stockBadge.getStyleClass().add("badge-outstock");
        } else if (p.getStock() <= 5) {
            stockBadge.setText("Low: " + p.getStock());
            stockBadge.getStyleClass().add("badge-lowstock");
        } else {
            stockBadge.setText("In Stock (" + p.getStock() + ")");
            stockBadge.getStyleClass().add("badge-instock");
        }
        badgesRow.getChildren().add(stockBadge);

        // Product image
        ImageView imageView = new ImageView(ImageResolver.resolveProductImage(p.getImagePath()));
        imageView.setFitHeight(140);
        imageView.setFitWidth(220);
        imageView.setPreserveRatio(true);

        HBox imageBox = new HBox(imageView);
        imageBox.setAlignment(Pos.CENTER);
        imageBox.setPrefHeight(150);
        imageBox.setStyle("-fx-background-color: #F8FAFC; -fx-background-radius: 10; -fx-padding: 8; -fx-cursor: hand;");
        imageBox.setOnMouseClicked(e -> openProductDetails(p));

        // Product title & price
        Label nameLabel = new Label(p.getName());
        nameLabel.getStyleClass().add("product-title");
        nameLabel.setWrapText(true);
        nameLabel.setPrefHeight(42);
        nameLabel.setAlignment(Pos.TOP_LEFT);
        nameLabel.setStyle("-fx-cursor: hand;");
        nameLabel.setOnMouseClicked(e -> openProductDetails(p));

        Label priceLabel = new Label(CurrencyFormatter.format(p.getPrice()));
        priceLabel.getStyleClass().add("price-text");

        // Action buttons
        Button detailsBtn = new Button("Details");
        detailsBtn.getStyleClass().add("btn-secondary");
        detailsBtn.setOnAction(e -> openProductDetails(p));

        Button addToCartBtn = new Button("Add");
        addToCartBtn.getStyleClass().add("btn-outline-primary");
        addToCartBtn.setDisable(p.getStock() <= 0);
        addToCartBtn.setOnAction(e -> addToCart(p, 1));

        Button buyNowBtn = new Button("Buy Now");
        buyNowBtn.getStyleClass().add("btn-primary");
        buyNowBtn.setDisable(p.getStock() <= 0);
        buyNowBtn.setOnAction(e -> buyNow(p));
        HBox.setHgrow(buyNowBtn, Priority.ALWAYS);
        buyNowBtn.setMaxWidth(Double.MAX_VALUE);

        HBox actions = new HBox(8, detailsBtn, addToCartBtn, buyNowBtn);
        actions.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().addAll(badgesRow, imageBox, nameLabel, priceLabel, actions);
        return card;
    }

    private void openProductDetails(Product p) {
        SceneRouter.openModal("product-detail-modal", p.getName(), (ProductDetailController controller) -> {
            controller.setProduct(p, this::setupUserUI);
        });
    }

    private void addToCart(Product p, int qty) {
        if (!SessionManager.isLoggedIn()) {
            SceneRouter.goTo("login");
            return;
        }
        int userId = SessionManager.getCurrentUser().getId();
        boolean ok = cartService.addToCart(userId, p.getId(), qty);
        if (!ok) {
            new Alert(Alert.AlertType.WARNING, "Not enough stock available for " + p.getName() + ".").showAndWait();
            return;
        }
        setupUserUI();
        new Alert(Alert.AlertType.INFORMATION, "Added \"" + p.getName() + "\" to your cart!").showAndWait();
    }

    private void buyNow(Product p) {
        if (!SessionManager.isLoggedIn()) {
            SceneRouter.goTo("login");
            return;
        }
        int userId = SessionManager.getCurrentUser().getId();
        if (p.getStock() <= 0) {
            new Alert(Alert.AlertType.WARNING, "Sorry, this product is out of stock.").showAndWait();
            return;
        }
        cartService.clearCart(userId);
        cartService.addToCart(userId, p.getId(), 1);
        SceneRouter.goTo("cart");
    }

    @FXML
    public void searchKey(KeyEvent e) {
        refreshCatalog();
    }

    @FXML
    public void applyFiltersAction(ActionEvent e) {
        refreshCatalog();
    }

    @FXML
    public void showFeaturedOnly(ActionEvent e) {
        featuredFilterOnly = true;
        selectedCategory = "ALL";
        highlightActiveCategory();
        refreshCatalog();
    }

    @FXML
    public void resetFilters(ActionEvent e) {
        searchField.clear();
        inStockCheckBox.setSelected(false);
        sortComboBox.getSelectionModel().selectFirst();
        selectedCategory = "ALL";
        featuredFilterOnly = false;
        highlightActiveCategory();
        refreshCatalog();
    }

    @FXML
    public void loginButtonAction(ActionEvent event) {
        SceneRouter.goTo("login");
    }

    @FXML
    public void logoutAction(ActionEvent event) {
        SessionManager.logout();
        SceneRouter.goTo("login");
    }

    @FXML
    public void cartButtonAction(ActionEvent event) {
        if (!SessionManager.isLoggedIn()) {
            new Alert(Alert.AlertType.WARNING, "Please login first to view your cart!").showAndWait();
            SceneRouter.goTo("login");
            return;
        }
        SceneRouter.goTo("cart");
    }

    @FXML
    public void openAccount(ActionEvent event) {
        if (!SessionManager.isLoggedIn()) {
            SceneRouter.goTo("login");
            return;
        }
        SceneRouter.goTo("account");
    }

    @FXML
    public void openAdminDashboard(ActionEvent event) {
        if (SessionManager.isAdmin()) {
            SceneRouter.goTo("dashboard");
        }
    }
}
