package com.expensetracking.messagereader;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.Telephony;

import java.util.ArrayList;
import java.util.List;

public class SmsUtils {
    private static final String SMS_URI_ALL = "content://sms/";
    private static final String SMS_URI_INBOX = "content://sms/inbox";
    private static final String SMS_URI_SENT = "content://sms/sent";

    public static List<Message> getAllMessages(Context context) {
        List<Message> messages = new ArrayList<>();
        
        try {
            ContentResolver contentResolver = context.getContentResolver();
            
            // Read inbox messages
            messages.addAll(getMessagesFromUri(contentResolver, SMS_URI_INBOX, "inbox"));
            
            // Read sent messages
            messages.addAll(getMessagesFromUri(contentResolver, SMS_URI_SENT, "sent"));
            
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        return messages;
    }

    public static List<TransactionMessage> getBankingTransactionMessages(Context context) {
        List<Message> allMessages = getAllMessages(context);
        return MessageFilter.filterBankingMessages(allMessages);
    }

    private static List<Message> getMessagesFromUri(ContentResolver contentResolver, String uriString, String type) {
        List<Message> messages = new ArrayList<>();
        
        try {
            Uri uri = Uri.parse(uriString);
            String[] projection = {
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE,
                Telephony.Sms.TYPE
            };
            
            String sortOrder = Telephony.Sms.DATE + " DESC";
            
            Cursor cursor = contentResolver.query(uri, projection, null, null, sortOrder);
            
            if (cursor != null) {
                try {
                    int addressIndex = cursor.getColumnIndex(Telephony.Sms.ADDRESS);
                    int bodyIndex = cursor.getColumnIndex(Telephony.Sms.BODY);
                    int dateIndex = cursor.getColumnIndex(Telephony.Sms.DATE);
                    int typeIndex = cursor.getColumnIndex(Telephony.Sms.TYPE);
                    
                    while (cursor.moveToNext()) {
                        String address = cursor.getString(addressIndex);
                        String body = cursor.getString(bodyIndex);
                        long date = cursor.getLong(dateIndex);
                        int messageType = cursor.getInt(typeIndex);
                        
                        if (body != null && !body.trim().isEmpty()) {
                            Message message = new Message(address, body, date, type);
                            messages.add(message);
                        }
                    }
                } finally {
                    cursor.close();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        return messages;
    }

    public static List<Message> getInboxMessages(Context context) {
        return getMessagesFromUri(context.getContentResolver(), SMS_URI_INBOX, "inbox");
    }

    public static List<Message> getSentMessages(Context context) {
        return getMessagesFromUri(context.getContentResolver(), SMS_URI_SENT, "sent");
    }
}

