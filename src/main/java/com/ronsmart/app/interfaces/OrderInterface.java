package com.ronsmart.app.interfaces;

import com.ronsmart.app.models.Order;
import com.ronsmart.app.models.OrderItem;
import com.ronsmart.app.services.CartService.CartRow;
import java.util.List;

public interface OrderInterface {

    int createOrder(int userId, double totalAmount);

    int placeOrder(int userId, List<CartRow> items, String couponCode, double discountAmount,
                   String paymentMethod, String shippingAddress);

    void addOrderItem(int orderId, int productId, int quantity, double price);

    List<Order> getOrdersByUser(int userId);

    List<Order> getAllOrders();

    List<OrderItem> getOrderItems(int orderId);

    boolean updateOrderStatus(int orderId, String status);
}
