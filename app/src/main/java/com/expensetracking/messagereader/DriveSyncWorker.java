package com.expensetracking.messagereader;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

public class DriveSyncWorker extends Worker {
    private static final String TAG = "DriveSyncWorker";

    public DriveSyncWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            String transactionData = getInputData().getString("transaction_data");
            if (transactionData == null) {
                return Result.failure();
            }

            // Deserialize transaction
            TransactionMessage transaction = deserializeTransaction(transactionData);
            if (transaction == null) {
                return Result.failure();
            }

            // Initialize Google Sheets service
            GoogleSheetsService sheetsService = new GoogleSheetsService(getApplicationContext());
            
            // Add transaction to Sheets
            final boolean[] success = {false};
            final Object lock = new Object();
            
            sheetsService.addNewTransactionToSheets(transaction, new GoogleSheetsService.SheetsOperationCallback() {
                @Override
                public void onSuccess(String result) {
                    Log.d(TAG, "Transaction synced successfully: " + result);
                    synchronized (lock) {
                        success[0] = true;
                        lock.notify();
                    }
                }

                @Override
                public void onError(String error) {
                    Log.e(TAG, "Failed to sync transaction: " + error);
                    synchronized (lock) {
                        success[0] = false;
                        lock.notify();
                    }
                }
            });

            // Wait for operation to complete
            synchronized (lock) {
                try {
                    lock.wait(30000); // 30 second timeout
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return Result.failure();
                }
            }

            sheetsService.shutdown();
            
            return success[0] ? Result.success() : Result.failure();
            
        } catch (Exception e) {
            Log.e(TAG, "Error in background sync", e);
            return Result.failure();
        }
    }

    private TransactionMessage deserializeTransaction(String data) {
        try {
            String[] parts = data.split("\\|");
            if (parts.length != 9) {
                return null;
            }

            String originalMessage = parts[0];
            TransactionMessage.TransactionType type = TransactionMessage.TransactionType.valueOf(parts[1]);
            double amount = Double.parseDouble(parts[2]);
            String description = parts[3];
            String date = parts[4];
            double balance = Double.parseDouble(parts[5]);
            String accountNumber = parts[6].isEmpty() ? null : parts[6];
            String cardNumber = parts[7].isEmpty() ? null : parts[7];
            long timestamp = Long.parseLong(parts[8]);

            return new TransactionMessage(originalMessage, type, amount, description, 
                    date, balance, accountNumber, cardNumber, timestamp);
        } catch (Exception e) {
            Log.e(TAG, "Error deserializing transaction", e);
            return null;
        }
    }
}
