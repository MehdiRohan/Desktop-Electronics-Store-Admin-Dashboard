package com.ronsmart.app.config;

import com.ronsmart.app.utils.ConnectionSingleton;
import com.ronsmart.app.utils.PasswordUtil;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Idempotent database initializer that ensures required tables, upgraded columns,
 * default coupons, initial stock for unstocked products, and the default admin
 * credentials exist without disturbing existing records.
 */
public final class DatabaseBootstrap {

    public static final String DEFAULT_ADMIN_EMAIL = "admin@ronsmart.com";
    public static final String DEFAULT_ADMIN_PASSWORD = "Admin@123";

    private static volatile boolean initialized = false;

    private DatabaseBootstrap() {}

    public static synchronized void initialize() {
        if (initialized) {
            return;
        }
        try (Connection con = ConnectionSingleton.getConnection()) {
            if (con == null) {
                System.err.println("DatabaseBootstrap skipped: no database connection.");
                return;
            }
            ensureBaseTables(con);
            ensureUpgradedColumns(con);
            seedDefaultAdmin(con);
            seedDefaultCoupons(con);
            initializeEmptyStockAndFeatured(con);
            backfillCompletedTransactions(con);
            initialized = true;
        } catch (SQLException e) {
            System.err.println("DatabaseBootstrap error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void ensureBaseTables(Connection con) throws SQLException {
        try (Statement st = con.createStatement()) {
            st.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    name VARCHAR(50),
                    email VARCHAR(50) UNIQUE,
                    phone VARCHAR(20),
                    password VARCHAR(100),
                    role VARCHAR(10) DEFAULT 'USER'
                )
            """);
            st.execute("""
                CREATE TABLE IF NOT EXISTS products (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    name VARCHAR(100),
                    category VARCHAR(50),
                    price DOUBLE,
                    stock INT DEFAULT 0,
                    image_path VARCHAR(255)
                )
            """);
            st.execute("""
                CREATE TABLE IF NOT EXISTS cart (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    user_id INT,
                    product_id INT,
                    quantity INT NOT NULL DEFAULT 1
                )
            """);
            st.execute("""
                CREATE TABLE IF NOT EXISTS orders (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    user_id INT,
                    total_amount DOUBLE,
                    status VARCHAR(20) DEFAULT 'PENDING',
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
            """);
            st.execute("""
                CREATE TABLE IF NOT EXISTS order_items (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    order_id INT NOT NULL,
                    product_id INT NOT NULL,
                    quantity INT NOT NULL,
                    price DOUBLE NOT NULL
                )
            """);
            st.execute("""
                CREATE TABLE IF NOT EXISTS transactions (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    order_id INT,
                    amount DOUBLE
                )
            """);
            st.execute("""
                CREATE TABLE IF NOT EXISTS coupons (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    code VARCHAR(40) NOT NULL UNIQUE,
                    discount_percent DOUBLE NOT NULL,
                    min_order DOUBLE NOT NULL DEFAULT 0,
                    active TINYINT(1) NOT NULL DEFAULT 1,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
            """);
        }
    }

    private static void ensureUpgradedColumns(Connection con) throws SQLException {
        addColumnIfMissing(con, "products", "description", "VARCHAR(500) NULL");
        addColumnIfMissing(con, "products", "featured", "TINYINT(1) NOT NULL DEFAULT 0");

        addColumnIfMissing(con, "orders", "coupon_code", "VARCHAR(40) NULL");
        addColumnIfMissing(con, "orders", "discount_amount", "DOUBLE NOT NULL DEFAULT 0");
        addColumnIfMissing(con, "orders", "payment_method", "VARCHAR(40) NOT NULL DEFAULT 'Cash on Delivery'");
        addColumnIfMissing(con, "orders", "shipping_address", "VARCHAR(255) NULL");

        addColumnIfMissing(con, "transactions", "payment_method", "VARCHAR(40) NOT NULL DEFAULT 'Cash on Delivery'");
        addColumnIfMissing(con, "transactions", "created_at", "TIMESTAMP DEFAULT CURRENT_TIMESTAMP");
    }

    private static void addColumnIfMissing(Connection con, String table, String column, String definition) throws SQLException {
        DatabaseMetaData meta = con.getMetaData();
        try (ResultSet rs = meta.getColumns(con.getCatalog(), null, table, column)) {
            if (rs.next()) {
                return;
            }
        }
        try (Statement st = con.createStatement()) {
            st.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
        }
    }

    private static void seedDefaultAdmin(Connection con) throws SQLException {
        String checkSql = "SELECT id FROM users WHERE LOWER(email) = ?";
        try (PreparedStatement ps = con.prepareStatement(checkSql)) {
            ps.setString(1, DEFAULT_ADMIN_EMAIL);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String ensureRole = "UPDATE users SET role='ADMIN' WHERE id=?";
                    try (PreparedStatement up = con.prepareStatement(ensureRole)) {
                        up.setInt(1, rs.getInt("id"));
                        up.executeUpdate();
                    }
                    return;
                }
            }
        }

        String insertSql = "INSERT INTO users (name, email, phone, password, role) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(insertSql)) {
            ps.setString(1, "Ron's Mart Admin");
            ps.setString(2, DEFAULT_ADMIN_EMAIL);
            ps.setString(3, "01700000000");
            ps.setString(4, PasswordUtil.hash(DEFAULT_ADMIN_PASSWORD));
            ps.setString(5, "ADMIN");
            ps.executeUpdate();
        }
    }

    private static void seedDefaultCoupons(Connection con) throws SQLException {
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM coupons")) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }
        String sql = "INSERT INTO coupons (code, discount_percent, min_order, active) VALUES (?, ?, ?, 1)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            insertCoupon(ps, "RON10", 10, 500);
            insertCoupon(ps, "WELCOME15", 15, 1500);
            insertCoupon(ps, "MEGA20", 20, 50000);
        }
    }

    private static void insertCoupon(PreparedStatement ps, String code, double percent, double minOrder) throws SQLException {
        ps.setString(1, code);
        ps.setDouble(2, percent);
        ps.setDouble(3, minOrder);
        ps.executeUpdate();
    }

    private static void initializeEmptyStockAndFeatured(Connection con) throws SQLException {
        try (Statement st = con.createStatement()) {
            boolean hasAnyStocked = false;
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM products WHERE stock > 0")) {
                if (rs.next()) {
                    hasAnyStocked = rs.getInt(1) > 0;
                }
            }
            if (!hasAnyStocked) {
                st.executeUpdate("UPDATE products SET stock = 20 WHERE stock IS NULL OR stock <= 0");
            }

            boolean hasAnyFeatured = false;
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM products WHERE featured = 1")) {
                if (rs.next()) {
                    hasAnyFeatured = rs.getInt(1) > 0;
                }
            }
            if (!hasAnyFeatured) {
                st.executeUpdate("""
                    UPDATE products p
                    JOIN (SELECT id FROM products ORDER BY price DESC LIMIT 3) top_items
                      ON p.id = top_items.id
                    SET p.featured = 1
                """);
            }
        }
    }

    private static void backfillCompletedTransactions(Connection con) throws SQLException {
        try (Statement st = con.createStatement()) {
            st.executeUpdate("""
                INSERT INTO transactions (order_id, amount, payment_method)
                SELECT o.id, o.total_amount, COALESCE(NULLIF(o.payment_method, ''), 'Cash on Delivery')
                FROM orders o
                WHERE o.status = 'COMPLETED'
                  AND NOT EXISTS (SELECT 1 FROM transactions t WHERE t.order_id = o.id)
            """);
        }
    }
}
