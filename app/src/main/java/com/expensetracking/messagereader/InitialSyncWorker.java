package com.expensetracking.messagereader;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.List;

public class InitialSyncWorker extends Worker {
    private static final String TAG = "InitialSyncWorker";

    public InitialSyncWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            Log.d(TAG, "Starting initial SMS sync to Google Drive");
            
            // Get all banking transaction messages
            List<TransactionMessage> transactions = SmsUtils.getBankingTransactionMessages(getApplicationContext());
            
            if (transactions == null || transactions.isEmpty()) {
                Log.d(TAG, "No banking transactions found for initial sync");
                InitialSyncService.markInitialSyncComplete(getApplicationContext());
                return Result.success();
            }
            
            Log.d(TAG, "Found " + transactions.size() + " banking transactions for initial sync");
            
            // Initialize Google Sheets service
            GoogleSheetsService sheetsService = new GoogleSheetsService(getApplicationContext());
            
            // Upload all transactions to Sheets
            final boolean[] success = {false};
            final Object lock = new Object();
            
            sheetsService.uploadTransactionsToSheets(transactions, new GoogleSheetsService.SheetsOperationCallback() {
                @Override
                public void onSuccess(String result) {
                    Log.d(TAG, "Initial sync completed successfully: " + result);
                    synchronized (lock) {
                        success[0] = true;
                        lock.notify();
                    }
                }

                @Override
                public void onError(String error) {
                    Log.e(TAG, "Initial sync failed: " + error);
                    synchronized (lock) {
                        success[0] = false;
                        lock.notify();
                    }
                }
            });

            // Wait for operation to complete
            synchronized (lock) {
                try {
                    lock.wait(60000); // 60 second timeout for initial sync
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return Result.failure();
                }
            }

            sheetsService.shutdown();
            
            if (success[0]) {
                InitialSyncService.markInitialSyncComplete(getApplicationContext());
                return Result.success();
            } else {
                return Result.retry(); // Retry on failure
            }
            
        } catch (Exception e) {
            Log.e(TAG, "Error in initial sync", e);
            return Result.failure();
        }
    }
}
