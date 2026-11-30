package com.example.aichatapp.network.models;

import com.google.gson.annotations.SerializedName;

public class RephraseRequest {

    @SerializedName("message")
    private final String message;

    @SerializedName("tone")
    private final String tone;

    @SerializedName("count")
    private final int count;

    public RephraseRequest(String message, String tone, int count) {
        this.message = message;
        this.tone = tone;
        this.count = count;
    }
}