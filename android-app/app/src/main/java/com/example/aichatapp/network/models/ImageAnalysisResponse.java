
package com.example.aichatapp.network.models;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class ImageAnalysisResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("analysis")
    private Analysis analysis;

    @SerializedName("provider")
    private String provider;

    public boolean isSuccess() {
        return success;
    }

    public Analysis getAnalysis() {
        return analysis;
    }

    public String getProvider() {
        return provider;
    }

    public static class Analysis {

        @SerializedName("description")
        private String description;

        @SerializedName("objects")
        private List<String> objects;

        @SerializedName("activities")
        private List<String> activities;

        @SerializedName("safety_assessment")
        private SafetyAssessment safetyAssessment;

        public String getDescription() {
            return description;
        }

        public List<String> getObjects() {
            return objects;
        }

        public List<String> getActivities() {
            return activities;
        }

        public SafetyAssessment getSafetyAssessment() {
            return safetyAssessment;
        }
    }

    public static class SafetyAssessment {

        @SerializedName("status")
        private String status;

        @SerializedName("concerns")
        private List<String> concerns;

        @SerializedName("explanation")
        private String explanation;

        public String getStatus() {
            return status;
        }

        public List<String> getConcerns() {
            return concerns;
        }

        public String getExplanation() {
            return explanation;
        }
    }
}
