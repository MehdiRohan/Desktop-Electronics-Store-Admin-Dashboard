package com.ronsmart.app.services;

import com.ronsmart.app.interfaces.UserInterface;
import com.ronsmart.app.models.User;
import com.ronsmart.app.utils.ConnectionSingleton;
import com.ronsmart.app.utils.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class UserService implements UserInterface {

    @Override
    public boolean register(String name, String email, String phone, String password) {
        String normalizedEmail = email.trim().toLowerCase();
        if (getUserByEmail(normalizedEmail) != null) {
            return false;
        }
        String sql = "INSERT INTO users (name, email, phone, password, role) VALUES (?, ?, ?, ?, ?)";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name.trim());
            ps.setString(2, normalizedEmail);
            ps.setString(3, phone.trim());
            ps.setString(4, PasswordUtil.hash(password.trim()));
            ps.setString(5, "USER");
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Failed to register user: " + e.getMessage());
            return false;
        }
    }

    @Override
    public User login(String email, String password) {
        String sql = "SELECT id, name, email, phone, password, role FROM users WHERE LOWER(email)=?";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                String storedPassword = rs.getString("password");
                String rawPassword = password.trim();
                if (!PasswordUtil.verify(rawPassword, storedPassword)) {
                    return null;
                }

                int id = rs.getInt("id");
                if (PasswordUtil.needsRehash(storedPassword)) {
                    updatePassword(id, rawPassword);
                }

                User user = new User();
                user.setId(id);
                user.setName(rs.getString("name"));
                user.setEmail(rs.getString("email"));
                user.setPhone(rs.getString("phone"));
                user.setRole(rs.getString("role"));
                return user;
            }
        } catch (SQLException e) {
            System.err.println("Failed to login: " + e.getMessage());
            return null;
        }
    }

    @Override
    public User getUserByEmail(String email) {
        String sql = "SELECT id, name, email, phone, role FROM users WHERE LOWER(email)=?";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                User user = new User();
                user.setId(rs.getInt("id"));
                user.setName(rs.getString("name"));
                user.setEmail(rs.getString("email"));
                user.setPhone(rs.getString("phone"));
                user.setRole(rs.getString("role"));
                return user;
            }
        } catch (SQLException e) {
            System.err.println("getUserByEmail failed: " + e.getMessage());
            return null;
        }
    }

    @Override
    public boolean updateProfile(int userId, String name, String email, String phone) {
        String normalizedEmail = email.trim().toLowerCase();
        User existing = getUserByEmail(normalizedEmail);
        if (existing != null && existing.getId() != userId) {
            return false;
        }
        String sql = "UPDATE users SET name=?, email=?, phone=? WHERE id=?";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name.trim());
            ps.setString(2, normalizedEmail);
            ps.setString(3, phone.trim());
            ps.setInt(4, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("updateProfile failed: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean updatePassword(int userId, String newPassword) {
        String sql = "UPDATE users SET password=? WHERE id=?";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, PasswordUtil.hash(newPassword.trim()));
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("updatePassword failed: " + e.getMessage());
            return false;
        }
    }

    @Override
    public List<User> getAllUsers() {
        List<User> list = new ArrayList<>();
        String sql = "SELECT id, name, email, phone, role FROM users ORDER BY id DESC";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                User user = new User();
                user.setId(rs.getInt("id"));
                user.setName(rs.getString("name"));
                user.setEmail(rs.getString("email"));
                user.setPhone(rs.getString("phone"));
                user.setRole(rs.getString("role"));
                list.add(user);
            }
        } catch (SQLException e) {
            System.err.println("getAllUsers failed: " + e.getMessage());
        }
        return list;
    }

    @Override
    public boolean updateUserRole(int userId, String role) {
        String sql = "UPDATE users SET role=? WHERE id=?";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, role.trim().toUpperCase());
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("updateUserRole failed: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean deleteUser(int userId) {
        try (Connection con = ConnectionSingleton.openConnection()) {
            if (con == null) {
                return false;
            }
            try (PreparedStatement clearCart = con.prepareStatement("DELETE FROM cart WHERE user_id=?")) {
                clearCart.setInt(1, userId);
                clearCart.executeUpdate();
            }
            try (PreparedStatement delUser = con.prepareStatement("DELETE FROM users WHERE id=?")) {
                delUser.setInt(1, userId);
                return delUser.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            System.err.println("deleteUser failed: " + e.getMessage());
            return false;
        }
    }

    public int getTotalUserCount() {
        String sql = "SELECT COUNT(*) FROM users";
        try (Connection con = ConnectionSingleton.openConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            return 0;
        }
    }
}
