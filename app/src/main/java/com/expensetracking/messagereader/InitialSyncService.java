package com.expensetracking.messagereader;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import java.util.List;

public class InitialSyncService {
    private static final String TAG = "InitialSyncService";
    private static final String PREFS_NAME = "ExpenseTrackerPrefs";
    private static final String KEY_INITIAL_SYNC_DONE = "initial_sync_done";
    
    public static void performInitialSyncIfNeeded(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        boolean syncDone = prefs.getBoolean(KEY_INITIAL_SYNC_DONE, false);
        
        if (!syncDone) {
            Log.d(TAG, "Performing initial SMS sync to Google Drive");
            performInitialSync(context);
        } else {
            Log.d(TAG, "Initial sync already completed");
        }
    }
    
    private static void performInitialSync(Context context) {
        // Schedule background work for initial sync
        OneTimeWorkRequest initialSyncWork = new OneTimeWorkRequest.Builder(InitialSyncWorker.class)
                .build();
        
        WorkManager.getInstance(context).enqueue(initialSyncWork);
    }
    
    public static void markInitialSyncComplete(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putBoolean(KEY_INITIAL_SYNC_DONE, true).apply();
        Log.d(TAG, "Initial sync marked as complete");
    }
    
    public static boolean isInitialSyncComplete(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(KEY_INITIAL_SYNC_DONE, false);
    }
}
