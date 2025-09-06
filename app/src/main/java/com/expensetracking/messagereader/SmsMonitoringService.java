package com.expensetracking.messagereader;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.telephony.SmsMessage;
import android.util.Log;

import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

public class SmsMonitoringService extends BroadcastReceiver {
    private static final String TAG = "SmsMonitoringService";
    private static final String SMS_RECEIVED = "android.provider.Telephony.SMS_RECEIVED";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (SMS_RECEIVED.equals(intent.getAction())) {
            Bundle bundle = intent.getExtras();
            if (bundle != null) {
                try {
                    Object[] pdus = (Object[]) bundle.get("pdus");
                    if (pdus != null) {
                        for (Object pdu : pdus) {
                            SmsMessage smsMessage = SmsMessage.createFromPdu((byte[]) pdu);
                            String messageBody = smsMessage.getMessageBody();
                            String sender = smsMessage.getDisplayOriginatingAddress();
                            long timestamp = smsMessage.getTimestampMillis();
                            
                            Log.d(TAG, "New SMS received from: " + sender);
                            Log.d(TAG, "Message: " + messageBody);
                            
                            // Check if this is a banking transaction SMS
                            Message message = new Message(sender, messageBody, timestamp, "inbox");
                            TransactionMessage transaction = MessageFilter.parseTransactionMessage(message);
                            
                            if (transaction != null) {
                                Log.d(TAG, "Banking transaction detected, syncing to Google Drive");
                                
                                // Schedule background work to sync to Google Drive
                                Data inputData = new Data.Builder()
                                        .putString("transaction_data", serializeTransaction(transaction))
                                        .build();
                                
                                OneTimeWorkRequest syncWork = new OneTimeWorkRequest.Builder(DriveSyncWorker.class)
                                        .setInputData(inputData)
                                        .build();
                                
                                WorkManager.getInstance(context).enqueue(syncWork);
                            }
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error processing SMS", e);
                }
            }
        }
    }

    private String serializeTransaction(TransactionMessage transaction) {
        // Simple serialization - in production, use JSON or proper serialization
        return transaction.getOriginalMessage() + "|" +
               transaction.getType().name() + "|" +
               transaction.getAmount() + "|" +
               transaction.getDescription() + "|" +
               transaction.getDate() + "|" +
               transaction.getBalance() + "|" +
               (transaction.getAccountNumber() != null ? transaction.getAccountNumber() : "") + "|" +
               (transaction.getCardNumber() != null ? transaction.getCardNumber() : "") + "|" +
               transaction.getTimestamp();
    }
}
