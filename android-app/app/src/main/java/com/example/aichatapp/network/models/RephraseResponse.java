package com.example.aichatapp.network.models;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class RephraseResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("alternatives")
    private List<String> alternatives;

    @SerializedName("provider")
    private String provider;

    public boolean isSuccess() {
        return success;
    }

    public List<String> getAlternatives() {
        return alternatives;
    }

    public String getProvider() {
        return provider;
    }
}