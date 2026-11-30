package com.example.aichatapp.network;

public final class ApiConfig {

    private ApiConfig() {
        // Prevent object creation
    }

    // Android Emulator accesses the host computer through this address.
    public static final String BASE_URL = "http://10.0.2.2:5000/";

    public static final String API_VERSION = "api/v1/";
}