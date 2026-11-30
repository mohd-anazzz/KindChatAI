package com.example.aichatapp.network.models;

import com.google.gson.annotations.SerializedName;

public class ModerationResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("analysis")
    private Analysis analysis;

    public boolean isSuccess() {
        return success;
    }

    public Analysis getAnalysis() {
        return analysis;
    }

    public static class Analysis {

        @SerializedName("flagged")
        private boolean flagged;

        @SerializedName("severity")
        private String severity;

        @SerializedName("category")
        private String category;

        @SerializedName("confidence")
        private double confidence;

        @SerializedName("model")
        private String model;

        public boolean isFlagged() {
            return flagged;
        }

        public String getSeverity() {
            return severity;
        }

        public String getCategory() {
            return category;
        }

        public double getConfidence() {
            return confidence;
        }

        public String getModel() {
            return model;
        }
    }
}