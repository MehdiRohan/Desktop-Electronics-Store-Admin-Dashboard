package com.ronsmart.app.interfaces;

import com.ronsmart.app.models.Product;
import java.util.List;

public interface ProductInterface {

    void addProduct(String name, String category, double price, int stock, String imagePath);

    void addProduct(String name, String category, double price, int stock, String imagePath, String description, boolean featured);

    void updateProduct(int productId, String name, double price, int stock);

    void updateProduct(int productId, String name, String category, double price, int stock, String imagePath, String description, boolean featured);

    void deleteProduct(int productId);

    Product getProductById(int productId);

    List<Product> getAllProducts();

    List<Product> getProductsByCategory(String category);

    List<Product> searchAndFilter(String query, String category, String sortMode, boolean inStockOnly);

    List<String> getDistinctCategories();

    int bulkRestockOutOfStock(int restockQty);
}
