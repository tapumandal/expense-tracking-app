package com.expensetracking.messagereader;

import android.content.Context;
import android.util.Log;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.api.client.extensions.android.http.AndroidHttp;
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.sheets.v4.Sheets;
import com.google.api.services.sheets.v4.SheetsScopes;
import com.google.api.services.sheets.v4.model.*;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class GoogleSheetsService {
    private static final String TAG = "GoogleSheetsService";
    private static final String EXPENSE_SHEET_NAME = "ExpenseTracker_Data";
    private static final String APPLICATION_NAME = "Expense Tracker";
    
    private Sheets sheetsService;
    private Context context;
    private ExecutorService executor;
    
    public interface SheetsOperationCallback {
        void onSuccess(String result);
        void onError(String error);
    }
    
    public interface TransactionDataCallback {
        void onDataLoaded(List<TransactionMessage> transactions);
        void onError(String error);
    }

    public GoogleSheetsService(Context context) {
        this.context = context;
        this.executor = Executors.newSingleThreadExecutor();
        initializeSheetsService();
    }

    private void initializeSheetsService() {
        GoogleSignInAccount account = GoogleSignIn.getLastSignedInAccount(context);
        if (account != null) {
            GoogleAccountCredential credential = GoogleAccountCredential.usingOAuth2(
                    context, Collections.singleton(SheetsScopes.SPREADSHEETS));
            credential.setSelectedAccount(account.getAccount());
            
            sheetsService = new Sheets.Builder(
                    AndroidHttp.newCompatibleTransport(),
                    GsonFactory.getDefaultInstance(),
                    credential)
                    .setApplicationName(APPLICATION_NAME)
                    .build();
        }
    }

    public void uploadTransactionsToSheets(List<TransactionMessage> transactions, SheetsOperationCallback callback) {
        executor.execute(() -> {
            try {
                // Find or create spreadsheet
                String spreadsheetId = findOrCreateSpreadsheet();
                
                // Clear existing data
                clearSheet(spreadsheetId, "Transactions");
                clearSheet(spreadsheetId, "Summary");
                
                // Add transaction data
                addTransactionData(spreadsheetId, transactions);
                
                // Add summary data
                addSummaryData(spreadsheetId, transactions);
                
                if (callback != null) {
                    callback.onSuccess("Data uploaded successfully. Spreadsheet ID: " + spreadsheetId);
                }
                
            } catch (Exception e) {
                Log.e(TAG, "Error uploading to Sheets", e);
                if (callback != null) {
                    callback.onError("Failed to upload data: " + e.getMessage());
                }
            }
        });
    }

    public void addNewTransactionToSheets(TransactionMessage transaction, SheetsOperationCallback callback) {
        executor.execute(() -> {
            try {
                String spreadsheetId = findOrCreateSpreadsheet();
                
                // Add single transaction row
                List<List<Object>> values = Arrays.asList(
                    Arrays.asList(
                        transaction.getFormattedDate(),
                        transaction.getTypeDisplayName(),
                        transaction.getAmount(),
                        transaction.getDescription(),
                        transaction.getBalance(),
                        transaction.getAccountNumber() != null ? transaction.getAccountNumber() : "",
                        transaction.getCardNumber() != null ? transaction.getCardNumber() : "",
                        new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date(transaction.getTimestamp()))
                    )
                );
                
                ValueRange body = new ValueRange().setValues(values);
                sheetsService.spreadsheets().values()
                    .append(spreadsheetId, "Transactions!A:H", body)
                    .setValueInputOption("RAW")
                    .execute();
                
                // Update summary sheet
                updateSummarySheet(spreadsheetId);
                
                if (callback != null) {
                    callback.onSuccess("Transaction added successfully");
                }
                
            } catch (Exception e) {
                Log.e(TAG, "Error adding transaction to Sheets", e);
                if (callback != null) {
                    callback.onError("Failed to add transaction: " + e.getMessage());
                }
            }
        });
    }

    private String findOrCreateSpreadsheet() throws IOException {
        // For simplicity, create a new spreadsheet each time
        // In production, you might want to search for existing ones
        return createNewSpreadsheet();
    }

    private String createNewSpreadsheet() throws IOException {
        Spreadsheet spreadsheet = new Spreadsheet()
            .setProperties(new SpreadsheetProperties()
                .setTitle(EXPENSE_SHEET_NAME + "_" + new SimpleDateFormat("yyyy_MM_dd", Locale.getDefault()).format(new Date())));
        
        // Create sheets
        List<Sheet> sheets = Arrays.asList(
            new Sheet().setProperties(new SheetProperties().setTitle("Transactions")),
            new Sheet().setProperties(new SheetProperties().setTitle("Summary"))
        );
        spreadsheet.setSheets(sheets);
        
        spreadsheet = sheetsService.spreadsheets().create(spreadsheet).execute();
        return spreadsheet.getSpreadsheetId();
    }

    private void clearSheet(String spreadsheetId, String sheetName) throws IOException {
        ClearValuesRequest clearRequest = new ClearValuesRequest();
        sheetsService.spreadsheets().values()
            .clear(spreadsheetId, sheetName + "!A:Z", clearRequest)
            .execute();
    }

    private void addTransactionData(String spreadsheetId, List<TransactionMessage> transactions) throws IOException {
        List<List<Object>> values = new ArrayList<>();
        
        // Add headers
        values.add(Arrays.asList(
            "Date", "Type", "Amount", "Description", "Balance", 
            "Account Number", "Card Number", "Timestamp"
        ));
        
        // Add transaction data
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        for (TransactionMessage transaction : transactions) {
            values.add(Arrays.asList(
                transaction.getFormattedDate(),
                transaction.getTypeDisplayName(),
                transaction.getAmount(),
                transaction.getDescription(),
                transaction.getBalance(),
                transaction.getAccountNumber() != null ? transaction.getAccountNumber() : "",
                transaction.getCardNumber() != null ? transaction.getCardNumber() : "",
                dateFormat.format(new Date(transaction.getTimestamp()))
            ));
        }
        
        ValueRange body = new ValueRange().setValues(values);
        sheetsService.spreadsheets().values()
            .update(spreadsheetId, "Transactions!A1", body)
            .setValueInputOption("RAW")
            .execute();
    }

    private void addSummaryData(String spreadsheetId, List<TransactionMessage> transactions) throws IOException {
        // Calculate summary
        double totalCredits = 0;
        double totalDebits = 0;
        int creditCount = 0;
        int debitCount = 0;
        
        for (TransactionMessage transaction : transactions) {
            if (transaction.isCredit()) {
                totalCredits += transaction.getAmount();
                creditCount++;
            } else if (transaction.isDebit()) {
                totalDebits += transaction.getAmount();
                debitCount++;
            }
        }
        
        List<List<Object>> values = Arrays.asList(
            Arrays.asList("Expense Summary Report"),
            Arrays.asList(""),
            Arrays.asList("Generated on:", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date())),
            Arrays.asList(""),
            Arrays.asList("CREDITS"),
            Arrays.asList("Total Credit Transactions:", creditCount),
            Arrays.asList("Total Credit Amount:", String.format("BDT %.2f", totalCredits)),
            Arrays.asList(""),
            Arrays.asList("DEBITS"),
            Arrays.asList("Total Debit Transactions:", debitCount),
            Arrays.asList("Total Debit Amount:", String.format("BDT %.2f", totalDebits)),
            Arrays.asList(""),
            Arrays.asList("NET SUMMARY"),
            Arrays.asList("Net Amount (Credits - Debits):", String.format("BDT %.2f", (totalCredits - totalDebits)))
        );
        
        ValueRange body = new ValueRange().setValues(values);
        sheetsService.spreadsheets().values()
            .update(spreadsheetId, "Summary!A1", body)
            .setValueInputOption("RAW")
            .execute();
    }

    private void updateSummarySheet(String spreadsheetId) throws IOException {
        // Get all transactions from the sheet
        ValueRange response = sheetsService.spreadsheets().values()
            .get(spreadsheetId, "Transactions!A2:H")
            .execute();
        
        List<List<Object>> values = response.getValues();
        if (values == null || values.isEmpty()) {
            return;
        }
        
        // Convert to TransactionMessage objects for summary calculation
        List<TransactionMessage> transactions = new ArrayList<>();
        for (List<Object> row : values) {
            if (row.size() >= 8) {
                try {
                    String type = row.get(1).toString();
                    double amount = Double.parseDouble(row.get(2).toString());
                    TransactionMessage.TransactionType transactionType = getTransactionTypeFromDisplay(type);
                    
                    TransactionMessage transaction = new TransactionMessage(
                        "", transactionType, amount, "", "", 0, "", "", 0
                    );
                    transactions.add(transaction);
                } catch (Exception e) {
                    Log.w(TAG, "Error parsing transaction row", e);
                }
            }
        }
        
        // Update summary
        addSummaryData(spreadsheetId, transactions);
    }

    private TransactionMessage.TransactionType getTransactionTypeFromDisplay(String displayName) {
        switch (displayName) {
            case "Credit Transaction":
                return TransactionMessage.TransactionType.CREDIT;
            case "Cash Withdrawal":
                return TransactionMessage.TransactionType.CASH_WITHDRAWAL;
            case "Purchase":
                return TransactionMessage.TransactionType.PURCHASE;
            case "Fund Transfer":
                return TransactionMessage.TransactionType.FUND_TRANSFER_OUT;
            default:
                return TransactionMessage.TransactionType.CREDIT;
        }
    }

    public void shutdown() {
        if (executor != null) {
            executor.shutdown();
        }
    }
}
