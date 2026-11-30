
package com.example.aichatapp.network.models;

import com.google.gson.annotations.SerializedName;

public class AudioTranscriptionResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("transcript")
    private String transcript;

    @SerializedName("provider")
    private String provider;

    public boolean isSuccess() {
        return success;
    }

    public String getTranscript() {
        return transcript;
    }

    public String getProvider() {
        return provider;
    }
}
