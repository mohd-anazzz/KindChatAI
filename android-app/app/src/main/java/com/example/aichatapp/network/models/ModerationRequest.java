package com.example.aichatapp.network.models;

import com.google.gson.annotations.SerializedName;

public class ModerationRequest {

    @SerializedName("message")
    private final String message;

    @SerializedName("conversation_type")
    private final String conversationType;

    public ModerationRequest(String message, String conversationType) {
        this.message = message;
        this.conversationType = conversationType;
    }
}