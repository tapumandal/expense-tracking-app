package com.expensetracking.messagereader;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class TransactionMessage {
    public enum TransactionType {
        CREDIT,
        CASH_WITHDRAWAL,
        PURCHASE,
        FUND_TRANSFER_OUT
    }

    private String originalMessage;
    private TransactionType type;
    private double amount;
    private String description;
    private String date;
    private double balance;
    private String accountNumber;
    private String cardNumber;
    private long timestamp;

    public TransactionMessage(String originalMessage, TransactionType type, double amount, 
                           String description, String date, double balance, 
                           String accountNumber, String cardNumber, long timestamp) {
        this.originalMessage = originalMessage;
        this.type = type;
        this.amount = amount;
        this.description = description;
        this.date = date;
        this.balance = balance;
        this.accountNumber = accountNumber;
        this.cardNumber = cardNumber;
        this.timestamp = timestamp;
    }

    // Getters
    public String getOriginalMessage() { return originalMessage; }
    public TransactionType getType() { return type; }
    public double getAmount() { return amount; }
    public String getDescription() { return description; }
    public String getDate() { return date; }
    public double getBalance() { return balance; }
    public String getAccountNumber() { return accountNumber; }
    public String getCardNumber() { return cardNumber; }
    public long getTimestamp() { return timestamp; }

    public String getFormattedAmount() {
        return String.format("BDT %.2f", amount);
    }

    public String getFormattedBalance() {
        return String.format("BDT %.2f", balance);
    }

    public String getFormattedDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }

    public String getTypeDisplayName() {
        switch (type) {
            case CREDIT:
                return "Credit Transaction";
            case CASH_WITHDRAWAL:
                return "Cash Withdrawal";
            case PURCHASE:
                return "Purchase";
            case FUND_TRANSFER_OUT:
                return "Fund Transfer";
            default:
                return "Transaction";
        }
    }

    public String getTypeIcon() {
        switch (type) {
            case CREDIT:
                return "💰"; // Money with wings
            case CASH_WITHDRAWAL:
                return "💸"; // Money with wings
            case PURCHASE:
                return "🛒"; // Shopping cart
            case FUND_TRANSFER_OUT:
                return "💳"; // Credit card
            default:
                return "💵"; // Money
        }
    }

    public boolean isDebit() {
        return type == TransactionType.CASH_WITHDRAWAL || 
               type == TransactionType.PURCHASE || 
               type == TransactionType.FUND_TRANSFER_OUT;
    }

    public boolean isCredit() {
        return type == TransactionType.CREDIT;
    }
}
