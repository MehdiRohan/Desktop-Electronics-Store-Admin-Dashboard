package com.ronsmart.app.services;

import com.ronsmart.app.interfaces.CouponInterface;
import com.ronsmart.app.models.Coupon;
import com.ronsmart.app.utils.ConnectionSingleton;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CouponService implements CouponInterface {

    @Override
    public Coupon validateCoupon(String code, double subtotal) {
        if (code == null || code.isBlank()) return null;
        String sql = "SELECT id, code, discount_percent, min_order, active FROM coupons WHERE UPPER(code)=? AND active=1";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, code.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                double minOrder = rs.getDouble("min_order");
                if (subtotal < minOrder) return null;
                return new Coupon(
                        rs.getInt("id"),
                        rs.getString("code"),
                        rs.getDouble("discount_percent"),
                        minOrder,
                        rs.getBoolean("active")
                );
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    @Override
    public List<Coupon> getAllCoupons() {
        List<Coupon> list = new ArrayList<>();
        String sql = "SELECT id, code, discount_percent, min_order, active FROM coupons ORDER BY id DESC";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Coupon(
                        rs.getInt("id"),
                        rs.getString("code"),
                        rs.getDouble("discount_percent"),
                        rs.getDouble("min_order"),
                        rs.getBoolean("active")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public boolean createCoupon(String code, double discountPercent, double minOrder) {
        if (code == null || code.isBlank() || discountPercent <= 0 || discountPercent > 90) {
            return false;
        }
        String sql = "INSERT INTO coupons (code, discount_percent, min_order, active) VALUES (?, ?, ?, 1)";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, code.trim().toUpperCase());
            ps.setDouble(2, discountPercent);
            ps.setDouble(3, Math.max(0, minOrder));
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            return false;
        }
    }

    @Override
    public boolean setCouponActive(int couponId, boolean active) {
        String sql = "UPDATE coupons SET active=? WHERE id=?";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, couponId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            return false;
        }
    }

    @Override
    public boolean deleteCoupon(int couponId) {
        String sql = "DELETE FROM coupons WHERE id=?";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, couponId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            return false;
        }
    }
}
