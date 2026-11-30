
package com.example.aichatapp.network;

public final class ApiConfig {

    // Public Render backend URL
    public static final String BASE_URL =
            "https://ai-toxic-server.onrender.com/";

    // API endpoints
    public static final String HEALTH_ENDPOINT =
            "api/v1/health";

    public static final String MODERATION_ENDPOINT =
            "api/v1/moderation/analyze";

    public static final String REPHRASE_ENDPOINT =
            "api/v1/ai/rephrase";

    public static final String ANALYTICS_ENDPOINT =
            "api/v1/analytics/summary";

    public static final String IMAGE_ANALYSIS_ENDPOINT =
            "api/v1/image/analyze";

    public static final String AUDIO_TRANSCRIPTION_ENDPOINT =
            "api/v1/audio/transcribe";

    private ApiConfig() {
        // Prevent object creation
    }
}
