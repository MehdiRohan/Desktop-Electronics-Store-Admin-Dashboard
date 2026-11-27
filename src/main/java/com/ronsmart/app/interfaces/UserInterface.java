package com.ronsmart.app.interfaces;

import com.ronsmart.app.models.User;
import java.util.List;

public interface UserInterface {

    boolean register(String name, String email, String phone, String password);

    User login(String email, String password);

    User getUserByEmail(String email);

    boolean updateProfile(int userId, String name, String email, String phone);

    boolean updatePassword(int userId, String newPassword);

    List<User> getAllUsers();

    boolean updateUserRole(int userId, String role);

    boolean deleteUser(int userId);
}
