
package com.example.aichatapp.network;

import com.example.aichatapp.network.models.HealthResponse;
import com.example.aichatapp.network.models.ModerationRequest;
import com.example.aichatapp.network.models.ModerationResponse;
import com.example.aichatapp.network.models.RephraseRequest;
import com.example.aichatapp.network.models.RephraseResponse;
import com.example.aichatapp.network.models.AnalyticsResponse;
import com.example.aichatapp.network.models.ImageAnalysisResponse;
import com.example.aichatapp.network.models.AudioTranscriptionResponse;

import okhttp3.MultipartBody;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;

public interface ApiService {

    // Backend health check
    @GET("api/v1/health")
    Call<HealthResponse> checkHealth();


    // AI toxicity detection
    @POST("api/v1/moderation/analyze")
    Call<ModerationResponse> analyzeMessage(
            @Body ModerationRequest request
    );


    // AI message rephrasing
    @POST("api/v1/ai/rephrase")
    Call<RephraseResponse> rephraseMessage(
            @Body RephraseRequest request
    );


    // Analytics summary
    @GET("api/v1/analytics/summary")
    Call<AnalyticsResponse> getAnalyticsSummary();


    // AI image analysis
    @Multipart
    @POST("api/v1/image/analyze")
    Call<ImageAnalysisResponse> analyzeImage(
            @Part MultipartBody.Part image
    );


    // AI audio transcription
    @Multipart
    @POST("api/v1/audio/transcribe")
    Call<AudioTranscriptionResponse> transcribeAudio(
            @Part MultipartBody.Part audio
    );

}
