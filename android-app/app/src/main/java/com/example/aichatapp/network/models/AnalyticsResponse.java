
package com.example.aichatapp.network.models;

import com.google.gson.annotations.SerializedName;
import java.util.Map;

public class AnalyticsResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("summary")
    private Summary summary;

    public boolean isSuccess() {
        return success;
    }

    public Summary getSummary() {
        return summary;
    }

    public static class Summary {

        @SerializedName("total_analyzed")
        private int totalAnalyzed;

        @SerializedName("flagged_messages")
        private int flaggedMessages;

        @SerializedName("flagged_percentage")
        private double flaggedPercentage;

        @SerializedName("severity_distribution")
        private Map<String, Integer> severityDistribution;

        public int getTotalAnalyzed() {
            return totalAnalyzed;
        }

        public int getFlaggedMessages() {
            return flaggedMessages;
        }

        public double getFlaggedPercentage() {
            return flaggedPercentage;
        }

        public Map<String, Integer> getSeverityDistribution() {
            return severityDistribution;
        }
    }
}
