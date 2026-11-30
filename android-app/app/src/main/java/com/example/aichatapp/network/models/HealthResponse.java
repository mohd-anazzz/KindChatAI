
package com.example.aichatapp.network.models;

import com.google.gson.annotations.SerializedName;

public class HealthResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("status")
    private String status;

    @SerializedName("service")
    private String service;

    @SerializedName("api_version")
    private String apiVersion;

    public boolean isSuccess() {
        return success;
    }

    public String getStatus() {
        return status;
    }

    public String getService() {
        return service;
    }

    public String getApiVersion() {
        return apiVersion;
    }
}
