package com.ronsmart.app.interfaces;

import com.ronsmart.app.services.CartService.CartRow;
import java.util.List;

public interface CartInterface {

    boolean addToCart(int userId, int productId, int quantity);

    boolean updateQuantity(int userId, int productId, int quantity);

    void removeFromCart(int userId, int productId);

    List<CartRow> getCartRows(int userId);

    int getCartItemCount(int userId);

    void clearCart(int userId);
}
