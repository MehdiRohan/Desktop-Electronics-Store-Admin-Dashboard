package com.ronsmart.app.services;

import com.ronsmart.app.interfaces.OrderInterface;
import com.ronsmart.app.models.Order;
import com.ronsmart.app.models.OrderItem;
import com.ronsmart.app.services.CartService.CartRow;
import com.ronsmart.app.utils.ConnectionSingleton;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class OrderService implements OrderInterface {

    private final TransactionService transactionService = new TransactionService();

    @Override
    public int createOrder(int userId, double totalAmount) {
        String sql = "INSERT INTO orders (user_id, total_amount, status) VALUES (?, ?, 'PENDING')";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setDouble(2, totalAmount);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    @Override
    public int placeOrder(int userId, List<CartRow> items, String couponCode, double discountAmount,
                          String paymentMethod, String shippingAddress) {
        if (items == null || items.isEmpty()) {
            return 0;
        }
        double subtotal = items.stream().mapToDouble(CartRow::getLineTotal).sum();
        double finalTotal = Math.max(0, subtotal - discountAmount);

        String insertOrderSql = """
            INSERT INTO orders (user_id, total_amount, discount_amount, coupon_code, payment_method, shipping_address, status)
            VALUES (?, ?, ?, ?, ?, ?, 'PENDING')
        """;
        String deductStockSql = "UPDATE products SET stock = stock - ? WHERE id = ? AND stock >= ?";
        String insertItemSql = "INSERT INTO order_items (order_id, product_id, quantity, price) VALUES (?, ?, ?, ?)";
        String clearCartSql = "DELETE FROM cart WHERE user_id = ?";

        try (Connection con = ConnectionSingleton.openConnection()) {
            if (con == null) return 0;
            con.setAutoCommit(false);
            try {
                for (CartRow item : items) {
                    try (PreparedStatement stockPs = con.prepareStatement(deductStockSql)) {
                        stockPs.setInt(1, item.getQuantity());
                        stockPs.setInt(2, item.getProductId());
                        stockPs.setInt(3, item.getQuantity());
                        if (stockPs.executeUpdate() == 0) {
                            con.rollback();
                            return -1; // insufficient stock
                        }
                    }
                }

                int orderId = 0;
                try (PreparedStatement orderPs = con.prepareStatement(insertOrderSql, Statement.RETURN_GENERATED_KEYS)) {
                    orderPs.setInt(1, userId);
                    orderPs.setDouble(2, finalTotal);
                    orderPs.setDouble(3, discountAmount);
                    orderPs.setString(4, couponCode == null || couponCode.isBlank() ? null : couponCode.trim().toUpperCase());
                    orderPs.setString(5, paymentMethod == null || paymentMethod.isBlank() ? "Cash on Delivery" : paymentMethod);
                    orderPs.setString(6, shippingAddress == null ? "" : shippingAddress.trim());
                    orderPs.executeUpdate();
                    try (ResultSet keys = orderPs.getGeneratedKeys()) {
                        if (keys.next()) {
                            orderId = keys.getInt(1);
                        }
                    }
                }

                if (orderId <= 0) {
                    con.rollback();
                    return 0;
                }

                try (PreparedStatement itemPs = con.prepareStatement(insertItemSql)) {
                    for (CartRow item : items) {
                        itemPs.setInt(1, orderId);
                        itemPs.setInt(2, item.getProductId());
                        itemPs.setInt(3, item.getQuantity());
                        itemPs.setDouble(4, item.getPrice());
                        itemPs.addBatch();
                    }
                    itemPs.executeBatch();
                }

                try (PreparedStatement clearPs = con.prepareStatement(clearCartSql)) {
                    clearPs.setInt(1, userId);
                    clearPs.executeUpdate();
                }

                con.commit();
                return orderId;
            } catch (SQLException e) {
                con.rollback();
                e.printStackTrace();
                return 0;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        }
    }

    @Override
    public void addOrderItem(int orderId, int productId, int quantity, double price) {
        String sql = "INSERT INTO order_items (order_id, product_id, quantity, price) VALUES (?, ?, ?, ?)";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ps.setInt(2, productId);
            ps.setInt(3, quantity);
            ps.setDouble(4, price);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public List<Order> getOrdersByUser(int userId) {
        List<Order> list = new ArrayList<>();
        String sql = """
            SELECT o.*, u.name AS customer_name, u.email AS customer_email
            FROM orders o
            LEFT JOIN users u ON u.id = o.user_id
            WHERE o.user_id = ?
            ORDER BY o.id DESC
        """;
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapOrder(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<Order> getAllOrders() {
        List<Order> list = new ArrayList<>();
        String sql = """
            SELECT o.*, u.name AS customer_name, u.email AS customer_email
            FROM orders o
            LEFT JOIN users u ON u.id = o.user_id
            ORDER BY o.id DESC
        """;
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapOrder(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<OrderItem> getOrderItems(int orderId) {
        List<OrderItem> list = new ArrayList<>();
        String sql = """
            SELECT oi.*, COALESCE(p.name, CONCAT('Product #', oi.product_id)) AS product_name
            FROM order_items oi
            LEFT JOIN products p ON p.id = oi.product_id
            WHERE oi.order_id = ?
        """;
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new OrderItem(
                            rs.getInt("id"),
                            rs.getInt("order_id"),
                            rs.getInt("product_id"),
                            rs.getString("product_name"),
                            rs.getInt("quantity"),
                            rs.getDouble("price")
                    ));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public boolean updateOrderStatus(int orderId, String newStatus) {
        String normalized = newStatus == null ? "" : newStatus.trim().toUpperCase();
        String fetchSql = "SELECT status, total_amount, payment_method FROM orders WHERE id=?";
        String updateSql = "UPDATE orders SET status=? WHERE id=?";
        String restoreStockSql = """
            UPDATE products p
            JOIN order_items oi ON oi.product_id = p.id
            SET p.stock = p.stock + oi.quantity
            WHERE oi.order_id = ?
        """;

        try (Connection con = ConnectionSingleton.openConnection()) {
            if (con == null) return false;
            String oldStatus = null;
            double totalAmount = 0;
            String paymentMethod = "Cash on Delivery";

            try (PreparedStatement fetchPs = con.prepareStatement(fetchSql)) {
                fetchPs.setInt(1, orderId);
                try (ResultSet rs = fetchPs.executeQuery()) {
                    if (!rs.next()) return false;
                    oldStatus = rs.getString("status");
                    totalAmount = rs.getDouble("total_amount");
                    paymentMethod = rs.getString("payment_method");
                }
            }

            if (normalized.equalsIgnoreCase(oldStatus)) {
                return true;
            }

            try (PreparedStatement upPs = con.prepareStatement(updateSql)) {
                upPs.setString(1, normalized);
                upPs.setInt(2, orderId);
                upPs.executeUpdate();
            }

            if ("COMPLETED".equalsIgnoreCase(normalized)) {
                transactionService.addTransactionIfAbsent(orderId, totalAmount, paymentMethod);
            } else if ("CANCELLED".equalsIgnoreCase(normalized) && !"CANCELLED".equalsIgnoreCase(oldStatus)) {
                try (PreparedStatement restockPs = con.prepareStatement(restoreStockSql)) {
                    restockPs.setInt(1, orderId);
                    restockPs.executeUpdate();
                }
            }
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public double getTotalIncomeCompleted() {
        return queryDouble("SELECT COALESCE(SUM(total_amount),0) FROM orders WHERE status='COMPLETED'");
    }

    public double getTodayIncomeCompleted() {
        return queryDouble("SELECT COALESCE(SUM(total_amount),0) FROM orders WHERE status='COMPLETED' AND DATE(created_at)=CURDATE()");
    }

    public int getTotalOrdersCompleted() {
        return queryInt("SELECT COUNT(*) FROM orders WHERE status='COMPLETED'");
    }

    public int getPendingOrdersCount() {
        return queryInt("SELECT COUNT(*) FROM orders WHERE status IN ('PENDING','PROCESSING','SHIPPED')");
    }

    public int getTotalOrdersCount() {
        return queryInt("SELECT COUNT(*) FROM orders");
    }

    public Map<String, Double> getRevenueByCategory() {
        Map<String, Double> map = new LinkedHashMap<>();
        String sql = """
            SELECT COALESCE(NULLIF(TRIM(p.category),''), 'Other') AS category,
                   SUM(oi.quantity * oi.price) AS revenue
            FROM order_items oi
            JOIN orders o ON o.id = oi.order_id
            LEFT JOIN products p ON p.id = oi.product_id
            WHERE o.status = 'COMPLETED'
            GROUP BY category
            ORDER BY revenue DESC
        """;
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("category"), rs.getDouble("revenue"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return map;
    }

    public List<TopProductRow> getTopSellingProducts(int limit) {
        List<TopProductRow> rows = new ArrayList<>();
        String sql = """
            SELECT COALESCE(p.name, CONCAT('Product #', oi.product_id)) AS product_name,
                   SUM(oi.quantity) AS units_sold,
                   SUM(oi.quantity * oi.price) AS revenue
            FROM order_items oi
            JOIN orders o ON o.id = oi.order_id
            LEFT JOIN products p ON p.id = oi.product_id
            WHERE o.status = 'COMPLETED'
            GROUP BY oi.product_id, product_name
            ORDER BY units_sold DESC, revenue DESC
            LIMIT ?
        """;
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new TopProductRow(
                            rs.getString("product_name"),
                            rs.getInt("units_sold"),
                            rs.getDouble("revenue")
                    ));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return rows;
    }

    private Order mapOrder(ResultSet rs) throws SQLException {
        Order order = new Order(
                rs.getInt("id"),
                rs.getInt("user_id"),
                rs.getDouble("total_amount"),
                rs.getString("status"),
                String.valueOf(rs.getTimestamp("created_at"))
        );
        order.setCustomerName(rs.getString("customer_name"));
        order.setCustomerEmail(rs.getString("customer_email"));
        order.setDiscountAmount(rs.getDouble("discount_amount"));
        order.setCouponCode(rs.getString("coupon_code"));
        order.setPaymentMethod(rs.getString("payment_method"));
        order.setShippingAddress(rs.getString("shipping_address"));
        return order;
    }

    private double queryDouble(String sql) {
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0;
        } catch (SQLException e) {
            return 0;
        }
    }

    private int queryInt(String sql) {
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            return 0;
        }
    }

    public static class TopProductRow {
        private final String productName;
        private final int unitsSold;
        private final double revenue;

        public TopProductRow(String productName, int unitsSold, double revenue) {
            this.productName = productName;
            this.unitsSold = unitsSold;
            this.revenue = revenue;
        }

        public String getProductName() { return productName; }
        public int getUnitsSold() { return unitsSold; }
        public double getRevenue() { return revenue; }
    }
}
