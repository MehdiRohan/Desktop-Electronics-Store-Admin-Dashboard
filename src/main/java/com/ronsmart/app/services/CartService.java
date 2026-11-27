package com.ronsmart.app.services;

import com.ronsmart.app.interfaces.CartInterface;
import com.ronsmart.app.utils.ConnectionSingleton;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CartService implements CartInterface {

    public void addToCart(int userId, int productId) {
        addToCart(userId, productId, 1);
    }

    @Override
    public boolean addToCart(int userId, int productId, int quantity) {
        if (quantity <= 0) return false;

        String stockSql = "SELECT stock FROM products WHERE id=?";
        String checkSql = "SELECT quantity FROM cart WHERE user_id=? AND product_id=?";
        String updateSql = "UPDATE cart SET quantity = ? WHERE user_id=? AND product_id=?";
        String insertSql = "INSERT INTO cart (user_id, product_id, quantity) VALUES (?, ?, ?)";

        try (Connection con = ConnectionSingleton.openConnection()) {
            if (con == null) return false;

            int availableStock = 0;
            try (PreparedStatement stockPs = con.prepareStatement(stockSql)) {
                stockPs.setInt(1, productId);
                try (ResultSet rs = stockPs.executeQuery()) {
                    if (!rs.next()) return false;
                    availableStock = rs.getInt("stock");
                }
            }
            if (availableStock <= 0) {
                return false;
            }

            Integer existingQty = null;
            try (PreparedStatement checkPs = con.prepareStatement(checkSql)) {
                checkPs.setInt(1, userId);
                checkPs.setInt(2, productId);
                try (ResultSet rs = checkPs.executeQuery()) {
                    if (rs.next()) {
                        existingQty = rs.getInt("quantity");
                    }
                }
            }

            if (existingQty != null) {
                int targetQty = existingQty + quantity;
                if (targetQty > availableStock) {
                    return false;
                }
                try (PreparedStatement up = con.prepareStatement(updateSql)) {
                    up.setInt(1, targetQty);
                    up.setInt(2, userId);
                    up.setInt(3, productId);
                    return up.executeUpdate() > 0;
                }
            }

            int insertQty = Math.min(quantity, availableStock);
            try (PreparedStatement ins = con.prepareStatement(insertSql)) {
                ins.setInt(1, userId);
                ins.setInt(2, productId);
                ins.setInt(3, insertQty);
                return ins.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            System.err.println("addToCart failed: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean updateQuantity(int userId, int productId, int quantity) {
        if (quantity <= 0) {
            removeFromCart(userId, productId);
            return true;
        }
        String stockSql = "SELECT stock FROM products WHERE id=?";
        String updateSql = "UPDATE cart SET quantity=? WHERE user_id=? AND product_id=?";
        try (Connection con = ConnectionSingleton.openConnection()) {
            if (con == null) return false;
            int stock = 0;
            try (PreparedStatement st = con.prepareStatement(stockSql)) {
                st.setInt(1, productId);
                try (ResultSet rs = st.executeQuery()) {
                    if (rs.next()) stock = rs.getInt("stock");
                }
            }
            if (quantity > stock) {
                return false;
            }
            try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                ps.setInt(1, quantity);
                ps.setInt(2, userId);
                ps.setInt(3, productId);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            System.err.println("updateQuantity failed: " + e.getMessage());
            return false;
        }
    }

    @Override
    public void removeFromCart(int userId, int productId) {
        String sql = "DELETE FROM cart WHERE user_id=? AND product_id=?";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("removeFromCart failed: " + e.getMessage());
        }
    }

    @Override
    public List<CartRow> getCartRows(int userId) {
        List<CartRow> list = new ArrayList<>();
        String sql = """
            SELECT c.product_id, c.quantity, p.name, p.category, p.price, p.stock, p.image_path
            FROM cart c
            JOIN products p ON p.id = c.product_id
            WHERE c.user_id = ?
            ORDER BY c.id DESC
        """;

        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new CartRow(
                            rs.getInt("product_id"),
                            rs.getString("name"),
                            rs.getString("category"),
                            rs.getDouble("price"),
                            rs.getInt("quantity"),
                            rs.getInt("stock"),
                            rs.getString("image_path")
                    ));
                }
            }
        } catch (SQLException e) {
            System.err.println("getCartRows failed: " + e.getMessage());
        }
        return list;
    }

    @Override
    public int getCartItemCount(int userId) {
        String sql = "SELECT COALESCE(SUM(quantity), 0) FROM cart WHERE user_id=?";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            return 0;
        }
    }

    @Override
    public void clearCart(int userId) {
        String sql = "DELETE FROM cart WHERE user_id=?";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("clearCart failed: " + e.getMessage());
        }
    }

    public static class CartRow {
        private final int productId;
        private final String name;
        private final String category;
        private final double price;
        private final int quantity;
        private final int stock;
        private final String imagePath;

        public CartRow(int productId, String name, double price, int quantity, String imagePath) {
            this(productId, name, "", price, quantity, 99, imagePath);
        }

        public CartRow(int productId, String name, String category, double price, int quantity, int stock, String imagePath) {
            this.productId = productId;
            this.name = name;
            this.category = category;
            this.price = price;
            this.quantity = quantity;
            this.stock = stock;
            this.imagePath = imagePath;
        }

        public int getProductId() { return productId; }
        public String getName() { return name; }
        public String getCategory() { return category; }
        public double getPrice() { return price; }
        public int getQuantity() { return quantity; }
        public int getStock() { return stock; }
        public String getImagePath() { return imagePath; }
        public double getLineTotal() { return price * quantity; }
    }
}
