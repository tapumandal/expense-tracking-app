package com.expensetracking.messagereader;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MessageFilter {
    
    // Regex patterns for different transaction types
    private static final String CREDIT_PATTERN = 
        "AC \\d+\\*+\\d+ is credited with BDT (\\d+(?:\\.\\d+)?) as (.+?) on (\\d{2}-[A-Z]{3}-\\d{2} \\d{2}:\\d{2}:\\d{2} [AP]M) Balance is BDT (\\d+(?:\\.\\d+)?)";
    
    private static final String CASH_WITHDRAWAL_PATTERN = 
        "Cash WD BDT(\\d+(?:\\.\\d+)?) from (.+?) Card \\d+\\*+\\d+ on (\\d{2}-[A-Za-z]{3}-\\d{2} \\d{2}:\\d{2}:\\d{2} [AP]M) BST.*Balance BDT (\\d+(?:\\.\\d+)?)";
    
    private static final String PURCHASE_PATTERN = 
        "Purchase txn BDT (\\d+(?:\\.\\d+)?) from (.+?)\\.Card \\d+\\*+\\d+ on (\\d{2}-[A-Za-z]{3}-\\d{2} \\d{2}:\\d{2}:\\d{2} [AP]M) BST.*Balance BDT (\\d+(?:\\.\\d+)?)";
    
    private static final String FUND_TRANSFER_PATTERN = 
        "EBL CARDS: NPSB Fund Transfer BDT (\\d+(?:\\.\\d+)?) using Card \\d+\\*+\\d+ on (\\d{2}-[A-Za-z]{3}-\\d{2} \\d{2}:\\d{2}:\\d{2} [AP]M).*Balance BDT (\\d+(?:\\.\\d+)?)";

    // Compiled patterns
    private static final Pattern creditPattern = Pattern.compile(CREDIT_PATTERN, Pattern.CASE_INSENSITIVE);
    private static final Pattern cashWithdrawalPattern = Pattern.compile(CASH_WITHDRAWAL_PATTERN, Pattern.CASE_INSENSITIVE);
    private static final Pattern purchasePattern = Pattern.compile(PURCHASE_PATTERN, Pattern.CASE_INSENSITIVE);
    private static final Pattern fundTransferPattern = Pattern.compile(FUND_TRANSFER_PATTERN, Pattern.CASE_INSENSITIVE);

    public static List<TransactionMessage> filterBankingMessages(List<Message> allMessages) {
        List<TransactionMessage> transactionMessages = new ArrayList<>();
        
        for (Message message : allMessages) {
            TransactionMessage transaction = parseTransactionMessage(message);
            if (transaction != null) {
                transactionMessages.add(transaction);
            }
        }
        
        return transactionMessages;
    }

    public static TransactionMessage parseTransactionMessage(Message message) {
        String messageBody = message.getBody();
        
        // Try to match credit transaction
        Matcher creditMatcher = creditPattern.matcher(messageBody);
        if (creditMatcher.find()) {
            double amount = Double.parseDouble(creditMatcher.group(1));
            String description = creditMatcher.group(2);
            String date = creditMatcher.group(3);
            double balance = Double.parseDouble(creditMatcher.group(4));
            
            return new TransactionMessage(
                messageBody,
                TransactionMessage.TransactionType.CREDIT,
                amount,
                description,
                date,
                balance,
                extractAccountNumber(messageBody),
                null,
                message.getTimestamp()
            );
        }
        
        // Try to match cash withdrawal
        Matcher cashMatcher = cashWithdrawalPattern.matcher(messageBody);
        if (cashMatcher.find()) {
            double amount = Double.parseDouble(cashMatcher.group(1));
            String description = cashMatcher.group(2);
            String date = cashMatcher.group(3);
            double balance = Double.parseDouble(cashMatcher.group(4));
            
            return new TransactionMessage(
                messageBody,
                TransactionMessage.TransactionType.CASH_WITHDRAWAL,
                amount,
                description,
                date,
                balance,
                extractAccountNumber(messageBody),
                extractCardNumber(messageBody),
                message.getTimestamp()
            );
        }
        
        // Try to match purchase
        Matcher purchaseMatcher = purchasePattern.matcher(messageBody);
        if (purchaseMatcher.find()) {
            double amount = Double.parseDouble(purchaseMatcher.group(1));
            String description = purchaseMatcher.group(2);
            String date = purchaseMatcher.group(3);
            double balance = Double.parseDouble(purchaseMatcher.group(4));
            
            return new TransactionMessage(
                messageBody,
                TransactionMessage.TransactionType.PURCHASE,
                amount,
                description,
                date,
                balance,
                extractAccountNumber(messageBody),
                extractCardNumber(messageBody),
                message.getTimestamp()
            );
        }
        
        // Try to match fund transfer
        Matcher fundMatcher = fundTransferPattern.matcher(messageBody);
        if (fundMatcher.find()) {
            double amount = Double.parseDouble(fundMatcher.group(1));
            String description = "NPSB Fund Transfer";
            String date = fundMatcher.group(2);
            double balance = Double.parseDouble(fundMatcher.group(3));
            
            return new TransactionMessage(
                messageBody,
                TransactionMessage.TransactionType.FUND_TRANSFER_OUT,
                amount,
                description,
                date,
                balance,
                extractAccountNumber(messageBody),
                extractCardNumber(messageBody),
                message.getTimestamp()
            );
        }
        
        return null; // No match found
    }

    private static String extractAccountNumber(String message) {
        // Extract account number pattern like 115**0576
        Pattern accountPattern = Pattern.compile("A/C (\\d+\\*+\\d+)");
        Matcher matcher = accountPattern.matcher(message);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    private static String extractCardNumber(String message) {
        // Extract card number pattern like 452017**3825
        Pattern cardPattern = Pattern.compile("Card (\\d+\\*+\\d+)");
        Matcher matcher = cardPattern.matcher(message);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }
}
