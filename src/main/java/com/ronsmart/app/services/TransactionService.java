package com.ronsmart.app.services;

import com.ronsmart.app.interfaces.TransactionInterface;
import com.ronsmart.app.models.Transaction;
import com.ronsmart.app.utils.ConnectionSingleton;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TransactionService implements TransactionInterface {

    @Override
    public void addTransaction(int orderId, double amount) {
        addTransactionIfAbsent(orderId, amount, "Cash on Delivery");
    }

    @Override
    public void addTransactionIfAbsent(int orderId, double amount, String paymentMethod) {
        String checkSql = "SELECT 1 FROM transactions WHERE order_id=?";
        String insertSql = "INSERT INTO transactions (order_id, amount, payment_method) VALUES (?, ?, ?)";
        try (Connection con = ConnectionSingleton.openConnection()) {
            if (con == null) return;
            try (PreparedStatement checkPs = con.prepareStatement(checkSql)) {
                checkPs.setInt(1, orderId);
                try (ResultSet rs = checkPs.executeQuery()) {
                    if (rs.next()) return;
                }
            }
            try (PreparedStatement ps = con.prepareStatement(insertSql)) {
                ps.setInt(1, orderId);
                ps.setDouble(2, amount);
                ps.setString(3, paymentMethod == null || paymentMethod.isBlank() ? "Cash on Delivery" : paymentMethod);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public List<Transaction> getAllTransactions() {
        List<Transaction> list = new ArrayList<>();
        String sql = "SELECT id, order_id, amount, payment_method, created_at FROM transactions ORDER BY id DESC";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Transaction(
                        rs.getInt("id"),
                        rs.getInt("order_id"),
                        rs.getDouble("amount"),
                        rs.getString("payment_method"),
                        String.valueOf(rs.getTimestamp("created_at"))
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public double getTotalIncome() {
        String sql = "SELECT COALESCE(SUM(amount), 0) FROM transactions";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getDouble(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }
}
