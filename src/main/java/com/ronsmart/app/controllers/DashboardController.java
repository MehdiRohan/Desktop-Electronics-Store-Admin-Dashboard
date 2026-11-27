package com.ronsmart.app.controllers;

import com.ronsmart.app.config.SceneRouter;
import com.ronsmart.app.config.SessionManager;
import com.ronsmart.app.models.Coupon;
import com.ronsmart.app.models.Order;
import com.ronsmart.app.models.OrderItem;
import com.ronsmart.app.models.Product;
import com.ronsmart.app.models.Transaction;
import com.ronsmart.app.models.User;
import com.ronsmart.app.services.CouponService;
import com.ronsmart.app.services.OrderService;
import com.ronsmart.app.services.OrderService.TopProductRow;
import com.ronsmart.app.services.ProductService;
import com.ronsmart.app.services.TransactionService;
import com.ronsmart.app.services.UserService;
import com.ronsmart.app.utils.CurrencyFormatter;
import com.ronsmart.app.utils.ImageResolver;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DashboardController {

    // Sidebar & KPIs
    @FXML private ImageView brandLogo;
    @FXML private Label adminNameLabel;
    @FXML private Button navOverviewBtn;
    @FXML private Button navProductsBtn;
    @FXML private Button navOrdersBtn;
    @FXML private Button navUsersBtn;
    @FXML private Button navCouponsBtn;

    @FXML private Label todaysSellLabel;
    @FXML private Label totalIncomeLabel;
    @FXML private Label totalSellLabel;
    @FXML private Label pendingOrdersLabel;
    @FXML private Label catalogStatsLabel;

    // Sections
    @FXML private VBox overviewSection;
    @FXML private VBox productSection;
    @FXML private VBox ordersSection;
    @FXML private VBox usersSection;
    @FXML private VBox couponsSection;

    // Overview section
    @FXML private BarChart<String, Number> categorySalesChart;
    @FXML private TableView<TopProductRow> topProductsTable;
    @FXML private TableColumn<TopProductRow, String> colTopProduct;
    @FXML private TableColumn<TopProductRow, Integer> colTopUnits;
    @FXML private TableColumn<TopProductRow, String> colTopRevenue;

    // Products section
    @FXML private TextField productSearchField;
    @FXML private TextField productNameField;
    @FXML private TextField productPriceField;
    @FXML private TextField productStockField;
    @FXML private ComboBox<String> productCategoryCombo;
    @FXML private TextField productDescriptionField;
    @FXML private CheckBox productFeaturedCheck;
    @FXML private TextField productImageField;
    @FXML private ImageView productImagePreview;
    @FXML private Button updateSelectedProductBtn;

    @FXML private TableView<Product> productsTable;
    @FXML private TableColumn<Product, Integer> colId;
    @FXML private TableColumn<Product, String> colName;
    @FXML private TableColumn<Product, String> colCategory;
    @FXML private TableColumn<Product, String> colPrice;
    @FXML private TableColumn<Product, Integer> colStock;
    @FXML private TableColumn<Product, String> colFeatured;
    @FXML private TableColumn<Product, Void> colDelete;

    // Orders section
    @FXML private TextField orderSearchField;
    @FXML private ComboBox<String> orderStatusFilterCombo;
    @FXML private TableView<Order> customerOrdersTable;
    @FXML private TableColumn<Order, Integer> colOrderId;
    @FXML private TableColumn<Order, String> colCustomer;
    @FXML private TableColumn<Order, String> colTotal;
    @FXML private TableColumn<Order, String> colPayment;
    @FXML private TableColumn<Order, String> colStatus;
    @FXML private TableColumn<Order, String> colCreated;

    @FXML private Label selectedOrderInfoLabel;
    @FXML private TableView<OrderItem> orderInspectorItemsTable;
    @FXML private TableColumn<OrderItem, String> colInspectItemName;
    @FXML private TableColumn<OrderItem, Integer> colInspectItemQty;
    @FXML private TableColumn<OrderItem, String> colInspectItemTotal;
    @FXML private Button btnStatusProcessing;
    @FXML private Button btnStatusShipped;
    @FXML private Button btnStatusCompleted;
    @FXML private Button btnStatusCancelled;

    // Users section
    @FXML private TextField newUserNameField;
    @FXML private TextField newUserEmailField;
    @FXML private TextField newUserPhoneField;
    @FXML private PasswordField newUserPasswordField;
    @FXML private ComboBox<String> newUserRoleCombo;
    @FXML private TextField userSearchField;
    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, Integer> colUserIdCol;
    @FXML private TableColumn<User, String> colUserName;
    @FXML private TableColumn<User, String> colUserEmail;
    @FXML private TableColumn<User, String> colUserPhone;
    @FXML private TableColumn<User, String> colUserRole;
    @FXML private TableColumn<User, Void> colUserToggleRole;
    @FXML private TableColumn<User, Void> colUserDelete;

    // Coupons & Transactions section
    @FXML private TextField couponCodeField;
    @FXML private TextField couponPercentField;
    @FXML private TextField couponMinOrderField;
    @FXML private TableView<Coupon> couponsTable;
    @FXML private TableColumn<Coupon, String> colCouponCode;
    @FXML private TableColumn<Coupon, String> colCouponPercent;
    @FXML private TableColumn<Coupon, String> colCouponMin;
    @FXML private TableColumn<Coupon, String> colCouponActive;
    @FXML private TableColumn<Coupon, Void> colCouponToggle;
    @FXML private TableColumn<Coupon, Void> colCouponDelete;

    @FXML private Label ledgerTotalLabel;
    @FXML private TableView<Transaction> transactionsTable;
    @FXML private TableColumn<Transaction, Integer> colTxId;
    @FXML private TableColumn<Transaction, Integer> colTxOrderId;
    @FXML private TableColumn<Transaction, String> colTxAmount;
    @FXML private TableColumn<Transaction, String> colTxPayment;
    @FXML private TableColumn<Transaction, String> colTxCreated;

    private final ProductService productService = new ProductService();
    private final OrderService orderService = new OrderService();
    private final UserService userService = new UserService();
    private final CouponService couponService = new CouponService();
    private final TransactionService transactionService = new TransactionService();

    private List<Product> cachedProducts = List.of();
    private List<Order> cachedOrders = List.of();
    private List<User> cachedUsers = List.of();
    private Product selectedProduct;
    private Order selectedOrder;

    @FXML
    public void initialize() {
        if (!SessionManager.isAdmin()) {
            SceneRouter.goTo("home-page");
            return;
        }
        if (brandLogo != null) {
            brandLogo.setImage(ImageResolver.getLogoImage());
        }
        adminNameLabel.setText("Signed in as " + SessionManager.getCurrentUser().getName());

        setupOverviewTables();
        setupProductsSection();
        setupOrdersSection();
        setupUsersSection();
        setupCouponsAndTransactions();

        refreshAllDashboard();
        showOverviewSection();
    }

    /* ==================== SECTION SWITCHING ==================== */

    private void switchSection(VBox target, Button activeBtn) {
        for (VBox sec : List.of(overviewSection, productSection, ordersSection, usersSection, couponsSection)) {
            boolean show = sec == target;
            sec.setVisible(show);
            sec.setManaged(show);
        }
        for (Button btn : List.of(navOverviewBtn, navProductsBtn, navOrdersBtn, navUsersBtn, navCouponsBtn)) {
            btn.getStyleClass().removeAll("admin-nav-btn", "admin-nav-btn-active");
            btn.getStyleClass().add(btn == activeBtn ? "admin-nav-btn-active" : "admin-nav-btn");
        }
    }

    @FXML
    public void showOverviewSection() {
        switchSection(overviewSection, navOverviewBtn);
        refreshAnalytics();
    }

    @FXML
    public void showProductsSection() {
        switchSection(productSection, navProductsBtn);
        loadProducts();
    }

    @FXML
    public void showOrdersSection() {
        switchSection(ordersSection, navOrdersBtn);
        loadOrders();
    }

    @FXML
    public void showUsersSection() {
        switchSection(usersSection, navUsersBtn);
        loadUsers();
    }

    @FXML
    public void showCouponsSection() {
        switchSection(couponsSection, navCouponsBtn);
        loadCoupons();
        loadTransactions();
    }

    @FXML
    public void refreshAllDashboard() {
        refreshKpis();
        refreshAnalytics();
        loadProducts();
        loadOrders();
        loadUsers();
        loadCoupons();
        loadTransactions();
    }

    private void refreshKpis() {
        todaysSellLabel.setText(CurrencyFormatter.format(orderService.getTodayIncomeCompleted()));
        totalIncomeLabel.setText(CurrencyFormatter.format(orderService.getTotalIncomeCompleted()));
        totalSellLabel.setText(String.valueOf(orderService.getTotalOrdersCompleted()));
        pendingOrdersLabel.setText(String.valueOf(orderService.getPendingOrdersCount()));
        int totalProd = productService.getTotalProductCount();
        int lowStock = productService.getLowStockCount(5);
        int totalUsers = userService.getTotalUserCount();
        catalogStatsLabel.setText(totalProd + " items (" + lowStock + " low) · " + totalUsers + " users");
    }

    /* ==================== 1. OVERVIEW & ANALYTICS ==================== */

    private void setupOverviewTables() {
        colTopProduct.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colTopUnits.setCellValueFactory(new PropertyValueFactory<>("unitsSold"));
        colTopRevenue.setCellValueFactory(cell -> new SimpleStringProperty(CurrencyFormatter.format(cell.getValue().getRevenue())));
    }

    private void refreshAnalytics() {
        refreshKpis();
        categorySalesChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        Map<String, Double> byCat = orderService.getRevenueByCategory();
        for (Map.Entry<String, Double> entry : byCat.entrySet()) {
            series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }
        categorySalesChart.getData().add(series);
        topProductsTable.setItems(FXCollections.observableArrayList(orderService.getTopSellingProducts(10)));
    }

    /* ==================== 2. PRODUCTS & INVENTORY ==================== */

    private void setupProductsSection() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colCategory.setCellValueFactory(new PropertyValueFactory<>("category"));
        colPrice.setCellValueFactory(cell -> new SimpleStringProperty(CurrencyFormatter.format(cell.getValue().getPrice())));
        colStock.setCellValueFactory(new PropertyValueFactory<>("stock"));
        colFeatured.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().isFeatured() ? "Yes" : "No"));

        colDelete.setCellFactory(tc -> new TableCell<>() {
            private final Button btn = new Button("Delete");
            {
                btn.getStyleClass().add("btn-danger-soft");
                btn.setOnAction(e -> {
                    Product p = getTableView().getItems().get(getIndex());
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete product \"" + p.getName() + "\"?");
                    if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
                    productService.deleteProduct(p.getId());
                    clearProductFormAction();
                    loadProducts();
                    refreshKpis();
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });

        productsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, p) -> {
            selectedProduct = p;
            updateSelectedProductBtn.setDisable(p == null);
            if (p == null) return;
            productNameField.setText(p.getName());
            productPriceField.setText(String.valueOf(p.getPrice()));
            productStockField.setText(String.valueOf(p.getStock()));
            productCategoryCombo.setValue(p.getCategory());
            productDescriptionField.setText(p.getDescription() == null ? "" : p.getDescription());
            productFeaturedCheck.setSelected(p.isFeatured());
            productImageField.setText(p.getImagePath() == null ? "" : p.getImagePath());
            productImagePreview.setImage(ImageResolver.resolveProductImage(p.getImagePath()));
        });
    }

    private void loadProducts() {
        cachedProducts = productService.getAllProducts();
        List<String> cats = productService.getDistinctCategories();
        String currentVal = productCategoryCombo.getValue();
        productCategoryCombo.setItems(FXCollections.observableArrayList(cats));
        if (currentVal != null && !currentVal.isBlank()) {
            productCategoryCombo.setValue(currentVal);
        } else if (!cats.isEmpty()) {
            productCategoryCombo.setValue(cats.get(0));
        }
        filterProductsTable();
    }

    @FXML
    private void filterProductsTable() {
        String q = productSearchField.getText() == null ? "" : productSearchField.getText().trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            productsTable.setItems(FXCollections.observableArrayList(cachedProducts));
            return;
        }
        List<Product> filtered = cachedProducts.stream()
                .filter(p -> (p.getName() != null && p.getName().toLowerCase(Locale.ROOT).contains(q))
                        || (p.getCategory() != null && p.getCategory().toLowerCase(Locale.ROOT).contains(q)))
                .toList();
        productsTable.setItems(FXCollections.observableArrayList(filtered));
    }

    @FXML
    public void chooseImage(ActionEvent event) {
        FileChooser chooser = new FileChooser();
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg"));
        File file = chooser.showOpenDialog(productsTable.getScene().getWindow());
        if (file == null) return;
        productImageField.setText(file.getAbsolutePath());
        productImagePreview.setImage(new Image(file.toURI().toString()));
    }

    @FXML
    public void addProductAction(ActionEvent event) {
        String name = productNameField.getText() == null ? "" : productNameField.getText().trim();
        String category = productCategoryCombo.getEditor().getText().trim();
        if (category.isEmpty() && productCategoryCombo.getValue() != null) {
            category = productCategoryCombo.getValue().trim();
        }
        String priceText = productPriceField.getText() == null ? "" : productPriceField.getText().trim();
        String stockText = productStockField.getText() == null ? "" : productStockField.getText().trim();
        String imagePath = productImageField.getText() == null ? "" : productImageField.getText().trim();
        String description = productDescriptionField.getText() == null ? "" : productDescriptionField.getText().trim();
        boolean featured = productFeaturedCheck.isSelected();

        if (name.isEmpty() || category.isEmpty() || priceText.isEmpty()) {
            new Alert(Alert.AlertType.ERROR, "Name, Category, and Price are required.").showAndWait();
            return;
        }
        double price;
        int stock;
        try {
            price = Double.parseDouble(priceText);
            stock = stockText.isEmpty() ? 20 : Integer.parseInt(stockText);
        } catch (NumberFormatException e) {
            new Alert(Alert.AlertType.ERROR, "Please enter valid numeric values for Price and Stock.").showAndWait();
            return;
        }

        productService.addProduct(name, category, price, stock, imagePath, description, featured);
        clearProductFormAction();
        loadProducts();
        refreshKpis();
        new Alert(Alert.AlertType.INFORMATION, "Product added successfully!").showAndWait();
    }

    @FXML
    private void updateSelectedProductAction() {
        if (selectedProduct == null) return;
        String name = productNameField.getText().trim();
        String category = productCategoryCombo.getEditor().getText().trim();
        if (category.isEmpty() && productCategoryCombo.getValue() != null) {
            category = productCategoryCombo.getValue().trim();
        }
        String priceText = productPriceField.getText().trim();
        String stockText = productStockField.getText().trim();
        String imagePath = productImageField.getText() == null ? "" : productImageField.getText().trim();
        String description = productDescriptionField.getText() == null ? "" : productDescriptionField.getText().trim();
        boolean featured = productFeaturedCheck.isSelected();

        if (name.isEmpty()) name = selectedProduct.getName();
        if (category.isEmpty()) category = selectedProduct.getCategory();
        if (imagePath.isEmpty()) imagePath = selectedProduct.getImagePath();

        double price;
        int stock;
        try {
            price = priceText.isEmpty() ? selectedProduct.getPrice() : Double.parseDouble(priceText);
            stock = stockText.isEmpty() ? selectedProduct.getStock() : Integer.parseInt(stockText);
        } catch (NumberFormatException e) {
            new Alert(Alert.AlertType.ERROR, "Invalid Price or Stock value.").showAndWait();
            return;
        }

        productService.updateProduct(selectedProduct.getId(), name, category, price, stock, imagePath, description, featured);
        clearProductFormAction();
        loadProducts();
        refreshKpis();
        new Alert(Alert.AlertType.INFORMATION, "Product updated!").showAndWait();
    }

    @FXML
    private void restockZeroAction() {
        int count = productService.bulkRestockOutOfStock(20);
        loadProducts();
        refreshKpis();
        new Alert(Alert.AlertType.INFORMATION, "Restocked " + count + " out-of-stock product(s) to 20 units.").showAndWait();
    }

    @FXML
    private void clearProductFormAction() {
        selectedProduct = null;
        productsTable.getSelectionModel().clearSelection();
        updateSelectedProductBtn.setDisable(true);
        productNameField.clear();
        productPriceField.clear();
        productStockField.clear();
        productDescriptionField.clear();
        productImageField.clear();
        productFeaturedCheck.setSelected(false);
        productImagePreview.setImage(null);
    }

    /* ==================== 3. ORDERS & FULFILLMENT ==================== */

    private void setupOrdersSection() {
        orderStatusFilterCombo.getItems().setAll("ALL", "PENDING", "PROCESSING", "SHIPPED", "COMPLETED", "CANCELLED");
        orderStatusFilterCombo.getSelectionModel().selectFirst();

        colOrderId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colCustomer.setCellValueFactory(cell -> {
            String name = cell.getValue().getCustomerName();
            return new SimpleStringProperty(name == null || name.isBlank() ? "User #" + cell.getValue().getUserId() : name);
        });
        colTotal.setCellValueFactory(cell -> new SimpleStringProperty(CurrencyFormatter.format(cell.getValue().getTotalAmount())));
        colPayment.setCellValueFactory(new PropertyValueFactory<>("paymentMethod"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colCreated.setCellValueFactory(new PropertyValueFactory<>("createdAt"));

        colInspectItemName.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colInspectItemQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colInspectItemTotal.setCellValueFactory(cell -> new SimpleStringProperty(CurrencyFormatter.format(cell.getValue().getLineTotal())));

        customerOrdersTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, order) -> {
            selectedOrder = order;
            boolean hasOrder = order != null;
            btnStatusProcessing.setDisable(!hasOrder);
            btnStatusShipped.setDisable(!hasOrder);
            btnStatusCompleted.setDisable(!hasOrder);
            btnStatusCancelled.setDisable(!hasOrder);

            if (!hasOrder) {
                selectedOrderInfoLabel.setText("Select an order to inspect items and update its fulfillment status.");
                orderInspectorItemsTable.getItems().clear();
                return;
            }

            String customer = (order.getCustomerName() == null ? "User #" + order.getUserId() : order.getCustomerName())
                    + (order.getCustomerEmail() != null ? " (" + order.getCustomerEmail() + ")" : "");
            String addr = (order.getShippingAddress() == null || order.getShippingAddress().isBlank())
                    ? "N/A"
                    : order.getShippingAddress();
            selectedOrderInfoLabel.setText("Order #" + order.getId() + " [" + order.getStatus() + "]\nCustomer: " + customer
                    + "\nAddress: " + addr + " · Payment: " + order.getPaymentMethod());
            orderInspectorItemsTable.setItems(FXCollections.observableArrayList(orderService.getOrderItems(order.getId())));
        });
    }

    @FXML
    private void loadOrders() {
        cachedOrders = orderService.getAllOrders();
        filterOrdersTable();
    }

    @FXML
    private void filterOrdersTable() {
        String q = orderSearchField.getText() == null ? "" : orderSearchField.getText().trim().toLowerCase(Locale.ROOT);
        String statusFilter = orderStatusFilterCombo.getValue();

        List<Order> filtered = cachedOrders.stream()
                .filter(o -> statusFilter == null || "ALL".equalsIgnoreCase(statusFilter)
                        || statusFilter.equalsIgnoreCase(o.getStatus()))
                .filter(o -> {
                    if (q.isEmpty()) return true;
                    boolean matchId = String.valueOf(o.getId()).contains(q);
                    boolean matchName = o.getCustomerName() != null && o.getCustomerName().toLowerCase(Locale.ROOT).contains(q);
                    boolean matchEmail = o.getCustomerEmail() != null && o.getCustomerEmail().toLowerCase(Locale.ROOT).contains(q);
                    return matchId || matchName || matchEmail;
                })
                .toList();
        customerOrdersTable.setItems(FXCollections.observableArrayList(filtered));
    }

    @FXML private void markOrderProcessing() { changeSelectedOrderStatus("PROCESSING"); }
    @FXML private void markOrderShipped() { changeSelectedOrderStatus("SHIPPED"); }
    @FXML private void markOrderCompleted() { changeSelectedOrderStatus("COMPLETED"); }
    @FXML private void markOrderCancelled() { changeSelectedOrderStatus("CANCELLED"); }

    private void changeSelectedOrderStatus(String status) {
        if (selectedOrder == null) return;
        if ("CANCELLED".equalsIgnoreCase(status)) {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Cancel Order #" + selectedOrder.getId() + " and restore product stock?");
            if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        }
        int orderId = selectedOrder.getId();
        orderService.updateOrderStatus(orderId, status);
        loadOrders();
        refreshKpis();
        loadProducts();
        loadTransactions();
        customerOrdersTable.getItems().stream()
                .filter(o -> o.getId() == orderId)
                .findFirst()
                .ifPresent(o -> customerOrdersTable.getSelectionModel().select(o));
    }

    /* ==================== 4. USERS & ROLES ==================== */

    private void setupUsersSection() {
        newUserRoleCombo.getItems().setAll("USER", "ADMIN");
        newUserRoleCombo.getSelectionModel().selectFirst();

        colUserIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        colUserName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colUserEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colUserPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colUserRole.setCellValueFactory(new PropertyValueFactory<>("role"));

        colUserToggleRole.setCellFactory(tc -> new TableCell<>() {
            private final Button btn = new Button("Switch Role");
            {
                btn.getStyleClass().add("btn-outline-primary");
                btn.setOnAction(e -> {
                    User target = getTableView().getItems().get(getIndex());
                    if (target.getId() == SessionManager.getCurrentUser().getId()) {
                        new Alert(Alert.AlertType.WARNING, "You cannot change your own active ADMIN role.").showAndWait();
                        return;
                    }
                    String nextRole = "ADMIN".equalsIgnoreCase(target.getRole()) ? "USER" : "ADMIN";
                    userService.updateUserRole(target.getId(), nextRole);
                    loadUsers();
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                    return;
                }
                User target = getTableView().getItems().get(getIndex());
                btn.setText("ADMIN".equalsIgnoreCase(target.getRole()) ? "Make USER" : "Make ADMIN");
                btn.setDisable(target.getId() == SessionManager.getCurrentUser().getId());
                setGraphic(btn);
            }
        });

        colUserDelete.setCellFactory(tc -> new TableCell<>() {
            private final Button btn = new Button("Delete");
            {
                btn.getStyleClass().add("btn-danger-soft");
                btn.setOnAction(e -> {
                    User target = getTableView().getItems().get(getIndex());
                    if (target.getId() == SessionManager.getCurrentUser().getId()) {
                        new Alert(Alert.AlertType.WARNING, "You cannot delete your own account.").showAndWait();
                        return;
                    }
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete user \"" + target.getEmail() + "\"?");
                    if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
                    userService.deleteUser(target.getId());
                    loadUsers();
                    refreshKpis();
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                    return;
                }
                User target = getTableView().getItems().get(getIndex());
                btn.setDisable(target.getId() == SessionManager.getCurrentUser().getId());
                setGraphic(btn);
            }
        });
    }

    private void loadUsers() {
        cachedUsers = userService.getAllUsers();
        filterUsersTable();
    }

    @FXML
    private void filterUsersTable() {
        String q = userSearchField.getText() == null ? "" : userSearchField.getText().trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            usersTable.setItems(FXCollections.observableArrayList(cachedUsers));
            return;
        }
        List<User> filtered = cachedUsers.stream()
                .filter(u -> (u.getName() != null && u.getName().toLowerCase(Locale.ROOT).contains(q))
                        || (u.getEmail() != null && u.getEmail().toLowerCase(Locale.ROOT).contains(q)))
                .toList();
        usersTable.setItems(FXCollections.observableArrayList(filtered));
    }

    @FXML
    private void createUserAction() {
        String name = newUserNameField.getText() == null ? "" : newUserNameField.getText().trim();
        String email = newUserEmailField.getText() == null ? "" : newUserEmailField.getText().trim().toLowerCase();
        String phone = newUserPhoneField.getText() == null ? "" : newUserPhoneField.getText().trim();
        String pass = newUserPasswordField.getText() == null ? "" : newUserPasswordField.getText().trim();
        String role = newUserRoleCombo.getValue() == null ? "USER" : newUserRoleCombo.getValue();

        if (name.isEmpty() || email.isEmpty() || phone.isEmpty() || pass.length() < 6) {
            new Alert(Alert.AlertType.ERROR, "Provide name, email, phone, and a password (6+ chars).").showAndWait();
            return;
        }
        if (!userService.register(name, email, phone, pass)) {
            new Alert(Alert.AlertType.ERROR, "Account creation failed (email may already exist).").showAndWait();
            return;
        }
        if ("ADMIN".equalsIgnoreCase(role)) {
            User created = userService.getUserByEmail(email);
            if (created != null) {
                userService.updateUserRole(created.getId(), "ADMIN");
            }
        }
        newUserNameField.clear();
        newUserEmailField.clear();
        newUserPhoneField.clear();
        newUserPasswordField.clear();
        loadUsers();
        refreshKpis();
        new Alert(Alert.AlertType.INFORMATION, "Account created with role " + role + "!").showAndWait();
    }

    /* ==================== 5. COUPONS & TRANSACTIONS ==================== */

    private void setupCouponsAndTransactions() {
        colCouponCode.setCellValueFactory(new PropertyValueFactory<>("code"));
        colCouponPercent.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getDiscountPercent() + "%"));
        colCouponMin.setCellValueFactory(cell -> new SimpleStringProperty(CurrencyFormatter.format(cell.getValue().getMinOrder())));
        colCouponActive.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().isActive() ? "Active" : "Paused"));

        colCouponToggle.setCellFactory(tc -> new TableCell<>() {
            private final Button btn = new Button("Toggle");
            {
                btn.getStyleClass().add("btn-secondary");
                btn.setOnAction(e -> {
                    Coupon c = getTableView().getItems().get(getIndex());
                    couponService.setCouponActive(c.getId(), !c.isActive());
                    loadCoupons();
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });

        colCouponDelete.setCellFactory(tc -> new TableCell<>() {
            private final Button btn = new Button("Del");
            {
                btn.getStyleClass().add("btn-danger-soft");
                btn.setOnAction(e -> {
                    Coupon c = getTableView().getItems().get(getIndex());
                    couponService.deleteCoupon(c.getId());
                    loadCoupons();
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });

        colTxId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colTxOrderId.setCellValueFactory(new PropertyValueFactory<>("orderId"));
        colTxAmount.setCellValueFactory(cell -> new SimpleStringProperty(CurrencyFormatter.format(cell.getValue().getAmount())));
        colTxPayment.setCellValueFactory(new PropertyValueFactory<>("paymentMethod"));
        colTxCreated.setCellValueFactory(new PropertyValueFactory<>("createdAt"));
    }

    private void loadCoupons() {
        couponsTable.setItems(FXCollections.observableArrayList(couponService.getAllCoupons()));
    }

    private void loadTransactions() {
        transactionsTable.setItems(FXCollections.observableArrayList(transactionService.getAllTransactions()));
        ledgerTotalLabel.setText("Recorded: " + CurrencyFormatter.format(transactionService.getTotalIncome()));
    }

    @FXML
    private void createCouponAction() {
        String code = couponCodeField.getText() == null ? "" : couponCodeField.getText().trim().toUpperCase();
        String pctText = couponPercentField.getText() == null ? "" : couponPercentField.getText().trim();
        String minText = couponMinOrderField.getText() == null ? "" : couponMinOrderField.getText().trim();

        if (code.isEmpty() || pctText.isEmpty()) {
            new Alert(Alert.AlertType.ERROR, "Enter coupon code and discount percentage.").showAndWait();
            return;
        }
        try {
            double pct = Double.parseDouble(pctText);
            double minOrder = minText.isEmpty() ? 0 : Double.parseDouble(minText);
            if (!couponService.createCoupon(code, pct, minOrder)) {
                new Alert(Alert.AlertType.ERROR, "Could not create coupon (code may exist or % invalid).").showAndWait();
                return;
            }
            couponCodeField.clear();
            couponPercentField.clear();
            couponMinOrderField.clear();
            loadCoupons();
        } catch (NumberFormatException e) {
            new Alert(Alert.AlertType.ERROR, "Invalid number format for discount or minimum order.").showAndWait();
        }
    }

    /* ==================== NAVIGATION ==================== */

    @FXML
    public void openStorefrontAction(ActionEvent event) {
        SceneRouter.goTo("home-page");
    }

    @FXML
    public void logoutAction(ActionEvent event) {
        SessionManager.logout();
        SceneRouter.goTo("login");
    }
}
