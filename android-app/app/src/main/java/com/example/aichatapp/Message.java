
package com.example.aichatapp;

public class Message {

    public String text;
    public String sender;
    public String senderUid;
    public String senderName;
    public String senderEmail;
    public long timestamp;
    public String toxicityStatus;

    // Required by Firebase
    public Message() {
    }

    // Legacy constructor
    public Message(String text, String sender) {
        this.text = text;
        this.sender = sender;
        this.senderName = sender;
        this.senderEmail = "";
        this.timestamp = System.currentTimeMillis();
        this.toxicityStatus = "unknown";
    }

    // Authenticated user constructor
    public Message(
            String text,
            String senderUid,
            String senderName,
            String senderEmail,
            long timestamp,
            String toxicityStatus
    ) {
        this.text = text;
        this.sender = senderName;
        this.senderUid = senderUid;
        this.senderName = senderName;
        this.senderEmail = senderEmail;
        this.timestamp = timestamp;
        this.toxicityStatus = toxicityStatus;
    }
}
