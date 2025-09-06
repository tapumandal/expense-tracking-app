package com.expensetracking.messagereader;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Message {
    private String sender;
    private String body;
    private long timestamp;
    private String type;

    public Message(String sender, String body, long timestamp, String type) {
        this.sender = sender;
        this.body = body;
        this.timestamp = timestamp;
        this.type = type;
    }

    public String getSender() {
        return sender;
    }

    public void setSender(String sender) {
        this.sender = sender;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getFormattedDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }

    public String getFormattedSender() {
        if (sender == null || sender.isEmpty()) {
            return "Unknown";
        }
        
        // Format phone numbers
        if (sender.matches("\\+?\\d{10,}")) {
            return formatPhoneNumber(sender);
        }
        
        return sender;
    }

    private String formatPhoneNumber(String phoneNumber) {
        // Remove all non-digit characters
        String digits = phoneNumber.replaceAll("\\D", "");
        
        // Format based on length
        if (digits.length() == 10) {
            return String.format("(%s) %s-%s", 
                digits.substring(0, 3),
                digits.substring(3, 6),
                digits.substring(6));
        } else if (digits.length() == 11 && digits.startsWith("1")) {
            return String.format("+1 (%s) %s-%s", 
                digits.substring(1, 4),
                digits.substring(4, 7),
                digits.substring(7));
        }
        
        return phoneNumber;
    }
}
