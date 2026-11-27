package com.ronsmart.app.services;

import com.ronsmart.app.interfaces.ProductInterface;
import com.ronsmart.app.models.Product;
import com.ronsmart.app.utils.ConnectionSingleton;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ProductService implements ProductInterface {

    @Override
    public void addProduct(String name, String category, double price, int stock, String imagePath) {
        addProduct(name, category, price, stock, imagePath, "", false);
    }

    @Override
    public void addProduct(String name, String category, double price, int stock, String imagePath,
                           String description, boolean featured) {
        String sql = "INSERT INTO products (name, category, price, stock, image_path, description, featured) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name.trim());
            ps.setString(2, category.trim());
            ps.setDouble(3, price);
            ps.setInt(4, Math.max(0, stock));
            ps.setString(5, imagePath == null ? "" : imagePath.trim());
            ps.setString(6, description == null ? "" : description.trim());
            ps.setBoolean(7, featured);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("addProduct failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Override
    public void updateProduct(int productId, String name, double price, int stock) {
        Product old = getProductById(productId);
        if (old == null) return;
        updateProduct(productId, name, old.getCategory(), price, stock, old.getImagePath(), old.getDescription(), old.isFeatured());
    }

    public void updateProduct(int productId, String name, String category, double price, int stock, String imagePath) {
        Product old = getProductById(productId);
        String desc = old != null ? old.getDescription() : "";
        boolean feat = old != null && old.isFeatured();
        updateProduct(productId, name, category, price, stock, imagePath, desc, feat);
    }

    @Override
    public void updateProduct(int productId, String name, String category, double price, int stock,
                              String imagePath, String description, boolean featured) {
        String sql = "UPDATE products SET name=?, category=?, price=?, stock=?, image_path=?, description=?, featured=? WHERE id=?";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name.trim());
            ps.setString(2, category.trim());
            ps.setDouble(3, price);
            ps.setInt(4, Math.max(0, stock));
            ps.setString(5, imagePath == null ? "" : imagePath.trim());
            ps.setString(6, description == null ? "" : description.trim());
            ps.setBoolean(7, featured);
            ps.setInt(8, productId);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("updateProduct failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Override
    public void deleteProduct(int productId) {
        try (Connection con = ConnectionSingleton.openConnection()) {
            if (con == null) return;
            try (PreparedStatement cartPs = con.prepareStatement("DELETE FROM cart WHERE product_id=?")) {
                cartPs.setInt(1, productId);
                cartPs.executeUpdate();
            }
            try (PreparedStatement ps = con.prepareStatement("DELETE FROM products WHERE id=?")) {
                ps.setInt(1, productId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            System.err.println("deleteProduct failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Override
    public Product getProductById(int productId) {
        String sql = "SELECT * FROM products WHERE id=?";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            System.err.println("getProductById failed: " + e.getMessage());
            return null;
        }
    }

    @Override
    public List<Product> getAllProducts() {
        List<Product> list = new ArrayList<>();
        String sql = "SELECT * FROM products ORDER BY featured DESC, id DESC";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            System.err.println("getAllProducts failed: " + e.getMessage());
        }
        return list;
    }

    @Override
    public List<Product> getProductsByCategory(String category) {
        return searchAndFilter("", category, "FEATURED", false);
    }

    @Override
    public List<Product> searchAndFilter(String query, String category, String sortMode, boolean inStockOnly) {
        List<Product> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM products WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (query != null && !query.isBlank()) {
            sql.append(" AND (LOWER(name) LIKE ? OR LOWER(category) LIKE ? OR LOWER(COALESCE(description,'')) LIKE ?)");
            String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }

        if (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category)) {
            sql.append(" AND LOWER(TRIM(category)) = LOWER(?)");
            params.add(category.trim());
        }

        if (inStockOnly) {
            sql.append(" AND stock > 0");
        }

        switch (sortMode == null ? "FEATURED" : sortMode) {
            case "PRICE_ASC" -> sql.append(" ORDER BY price ASC, id DESC");
            case "PRICE_DESC" -> sql.append(" ORDER BY price DESC, id DESC");
            case "NAME_ASC" -> sql.append(" ORDER BY name ASC");
            case "NEWEST" -> sql.append(" ORDER BY id DESC");
            default -> sql.append(" ORDER BY featured DESC, id DESC");
        }

        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("searchAndFilter failed: " + e.getMessage());
        }
        return list;
    }

    @Override
    public List<String> getDistinctCategories() {
        Map<String, String> normalized = new LinkedHashMap<>();
        String sql = "SELECT DISTINCT TRIM(category) AS cat FROM products WHERE category IS NOT NULL AND TRIM(category) <> '' ORDER BY cat";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String raw = rs.getString("cat");
                String key = raw.toLowerCase(Locale.ROOT);
                normalized.putIfAbsent(key, toDisplayCategory(raw));
            }
        } catch (SQLException e) {
            System.err.println("getDistinctCategories failed: " + e.getMessage());
        }
        return new ArrayList<>(normalized.values());
    }

    @Override
    public int bulkRestockOutOfStock(int restockQty) {
        String sql = "UPDATE products SET stock = ? WHERE stock <= 0";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, restockQty));
            return ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("bulkRestockOutOfStock failed: " + e.getMessage());
            return 0;
        }
    }

    public int getTotalProductCount() {
        String sql = "SELECT COUNT(*) FROM products";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            return 0;
        }
    }

    public int getLowStockCount(int threshold) {
        String sql = "SELECT COUNT(*) FROM products WHERE stock <= ?";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, threshold);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            return 0;
        }
    }

    private Product mapRow(ResultSet rs) throws SQLException {
        return new Product(
                rs.getInt("id"),
                rs.getString("name"),
                toDisplayCategory(rs.getString("category")),
                rs.getDouble("price"),
                rs.getInt("stock"),
                rs.getString("image_path"),
                rs.getString("description"),
                rs.getBoolean("featured")
        );
    }

    private String toDisplayCategory(String raw) {
        if (raw == null || raw.isBlank()) {
            return "General";
        }
        String[] words = raw.trim().toLowerCase(Locale.ROOT).split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            if (words[i].isEmpty()) continue;
            if (i > 0) sb.append(' ');
            sb.append(Character.toUpperCase(words[i].charAt(0))).append(words[i].substring(1));
        }
        return sb.toString();
    }
}
