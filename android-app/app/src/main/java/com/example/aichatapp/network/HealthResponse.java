package com.example.aichatapp.network;

import com.google.gson.annotations.SerializedName;

public class HealthResponse {

    @SerializedName("success")
    private boolean success;

    public boolean isSuccess() {
        return success;
    }
}