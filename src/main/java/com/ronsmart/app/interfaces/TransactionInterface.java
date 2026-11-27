package com.ronsmart.app.interfaces;

import com.ronsmart.app.models.Transaction;
import java.util.List;

public interface TransactionInterface {
    void addTransaction(int orderId, double amount);
    void addTransactionIfAbsent(int orderId, double amount, String paymentMethod);
    List<Transaction> getAllTransactions();
    double getTotalIncome();
}
