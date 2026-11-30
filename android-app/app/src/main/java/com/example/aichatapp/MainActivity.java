package com.example.aichatapp;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.aichatapp.network.ApiClient;
import com.example.aichatapp.network.models.AudioTranscriptionResponse;
import com.example.aichatapp.network.models.ModerationRequest;
import com.example.aichatapp.network.models.ModerationResponse;
import com.example.aichatapp.network.models.RephraseRequest;
import com.example.aichatapp.network.models.RephraseResponse;
import com.example.aichatapp.network.models.ImageAnalysisResponse;

import com.google.android.material.appbar.MaterialToolbar;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "KindChatAI";
    private static final int MAX_AUDIO_SIZE = 8 * 1024 * 1024;

    // UI COMPONENTS
    private EditText messageInput;
    private Button sendBtn;
    private Button analyticsBtn;
    private Button logoutBtn;
    private ImageButton micBtn;
    private ImageButton attachBtn;
    private ListView chatListView;
    private ProgressBar loadingBar;

    // IMAGE PICKER
    private ActivityResultLauncher<PickVisualMediaRequest>
            imagePickerLauncher;

    // AUDIO RECORDING
    private AudioRecorder audioRecorder;
    private ActivityResultLauncher<String> audioPermissionLauncher;
    private boolean isUploadingAudio = false;

    // CHAT COMPONENTS
    private ArrayList<Message> messageList;
    private MessageAdapter adapter;

    // FIREBASE AUTHENTICATION AND CHAT
    private FirebaseAuth firebaseAuth;
    private FirebaseUser firebaseUser;
    private DatabaseReference databaseRef;
    private ValueEventListener messagesListener;

    private String currentUserUid;
    private String currentUserName;
    private String currentUserEmail;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Firebase persists the signed-in session automatically.
        firebaseAuth = FirebaseAuth.getInstance();
        firebaseUser = firebaseAuth.getCurrentUser();

        if (firebaseUser == null) {
            openLoginScreen();
            return;
        }

        currentUserUid = firebaseUser.getUid();
        currentUserEmail = firebaseUser.getEmail();
        currentUserName = getNameFromEmail(currentUserEmail);

        audioRecorder = new AudioRecorder();

        // IMAGE PICKER
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.PickVisualMedia(),
                uri -> {
                    if (uri != null) {
                        showImageActionDialog(uri);
                    }
                }
        );

        // MICROPHONE PERMISSION
        audioPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        startAudioRecording();
                    } else {
                        Toast.makeText(
                                MainActivity.this,
                                "Microphone permission is required.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );

        setContentView(R.layout.activity_main);

        getWindow().setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        );

        initializeViews();
        initializeFirebase();
        initializeChat();
        setupClickListeners();
        loadCurrentUserProfile();
        receiveMessages();
    }

    // INITIALIZE UI
    private void initializeViews() {

        messageInput = findViewById(R.id.messageInput);
        sendBtn = findViewById(R.id.sendBtn);
        micBtn = findViewById(R.id.micBtn);
        attachBtn = findViewById(R.id.attachBtn);
        chatListView = findViewById(R.id.chatListView);
        analyticsBtn = findViewById(R.id.analyticsBtn);
        loadingBar = findViewById(R.id.loadingBar);
        logoutBtn = findViewById(R.id.logoutBtn);

        MaterialToolbar toolbar = findViewById(R.id.topAppBar);
        setSupportActionBar(toolbar);
        toolbar.setTitle("KindChat AI");

        logoutBtn.setOnClickListener(v -> confirmLogout());
    }

    // INITIALIZE FIREBASE
    private void initializeFirebase() {

        databaseRef = FirebaseDatabase
                .getInstance()
                .getReference("messages");
    }

    // INITIALIZE CHAT
    private void initializeChat() {

        messageList = new ArrayList<>();

        adapter = new MessageAdapter(
                this,
                messageList,
                currentUserUid
        );

        chatListView.setAdapter(adapter);
    }

    // BUTTON LISTENERS
    private void setupClickListeners() {

        analyticsBtn.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    AnalyticsActivity.class
            );
            startActivity(intent);
        });

        sendBtn.setOnClickListener(v -> {

            String message = messageInput.getText()
                    .toString()
                    .trim();

            if (message.isEmpty()) {
                messageInput.setError("Enter a message");
                return;
            }

            analyzeWithAI(message);
        });

        // AUDIO RECORDING BUTTON
        micBtn.setOnClickListener(v -> toggleAudioRecording());

        attachBtn.setOnClickListener(v -> openImagePicker());
    }

    // ==========================================
    // AUDIO RECORDING AND TRANSCRIPTION
    // ==========================================

    private void toggleAudioRecording() {

        if (isUploadingAudio) {
            return;
        }

        if (audioRecorder.isRecording()) {
            stopAudioRecording();
        } else {
            checkAudioPermission();
        }
    }

    private void checkAudioPermission() {

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED) {

            startAudioRecording();

        } else {

            audioPermissionLauncher.launch(
                    Manifest.permission.RECORD_AUDIO
            );
        }
    }

    private void startAudioRecording() {

        try {

            audioRecorder.startRecording(this);

            micBtn.setImageResource(
                    android.R.drawable.ic_media_pause
            );

            micBtn.setContentDescription("Stop recording");

            Toast.makeText(
                    this,
                    "Recording started. Tap microphone to stop.",
                    Toast.LENGTH_LONG
            ).show();

        } catch (IOException e) {

            Log.e(TAG, "Audio recording failed", e);

            Toast.makeText(
                    this,
                    "Unable to start audio recording.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private void stopAudioRecording() {

        File audioFile = audioRecorder.stopRecording();

        micBtn.setImageResource(
                android.R.drawable.ic_btn_speak_now
        );

        micBtn.setContentDescription("Start recording");

        if (audioFile == null || !audioFile.exists()
                || audioFile.length() == 0) {

            Toast.makeText(
                    this,
                    "No audio was recorded. Please try again.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        if (audioFile.length() > MAX_AUDIO_SIZE) {

            Toast.makeText(
                    this,
                    "Audio exceeds the 8 MB limit.",
                    Toast.LENGTH_LONG
            ).show();

            audioFile.delete();
            return;
        }

        uploadAudioForTranscription(audioFile);
    }

    private void uploadAudioForTranscription(File audioFile) {

        isUploadingAudio = true;
        setAudioLoading(true);

        RequestBody audioBody = RequestBody.create(
                MediaType.parse("audio/mp4"),
                audioFile
        );

        MultipartBody.Part audioPart =
                MultipartBody.Part.createFormData(
                        "audio",
                        "kindchat_recording.m4a",
                        audioBody
                );

        ApiClient.getApiService()
                .transcribeAudio(audioPart)
                .enqueue(new Callback<AudioTranscriptionResponse>() {

                    @Override
                    public void onResponse(
                            Call<AudioTranscriptionResponse> call,
                            Response<AudioTranscriptionResponse> response
                    ) {

                        isUploadingAudio = false;
                        setAudioLoading(false);

                        audioFile.delete();

                        if (!response.isSuccessful()
                                || response.body() == null) {

                            String errorMessage =
                                    "Audio transcription failed. HTTP "
                                            + response.code();

                            if (response.code() == 413) {
                                errorMessage =
                                        "Audio file exceeds the upload limit.";
                            } else if (response.code() == 415) {
                                errorMessage =
                                        "Unsupported audio format.";
                            } else if (response.code() == 502) {
                                errorMessage =
                                        "Gemini audio transcription failed.";
                            } else if (response.code() == 503) {
                                errorMessage =
                                        "Audio transcription is not configured.";
                            }

                            Toast.makeText(
                                    MainActivity.this,
                                    errorMessage,
                                    Toast.LENGTH_LONG
                            ).show();

                            Log.e(TAG, errorMessage);
                            return;
                        }

                        AudioTranscriptionResponse result =
                                response.body();

                        if (!result.isSuccess()
                                || result.getTranscript() == null
                                || result.getTranscript().trim().isEmpty()) {

                            Toast.makeText(
                                    MainActivity.this,
                                    "No speech was detected.",
                                    Toast.LENGTH_LONG
                            ).show();

                            return;
                        }

                        showTranscriptionReview(
                                result.getTranscript().trim()
                        );
                    }

                    @Override
                    public void onFailure(
                            Call<AudioTranscriptionResponse> call,
                            Throwable t
                    ) {

                        isUploadingAudio = false;
                        setAudioLoading(false);

                        audioFile.delete();

                        Log.e(
                                TAG,
                                "Audio upload failed",
                                t
                        );

                        Toast.makeText(
                                MainActivity.this,
                                "Unable to connect to audio service.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // REVIEW TRANSCRIBED SPEECH BEFORE MODERATION
    private void showTranscriptionReview(String transcript) {

        EditText transcriptInput = new EditText(this);

        transcriptInput.setText(transcript);
        transcriptInput.setMinLines(4);
        transcriptInput.setMaxLines(10);
        transcriptInput.setGravity(
                android.view.Gravity.TOP
                        | android.view.Gravity.START
        );

        transcriptInput.setPadding(24, 20, 24, 20);

        new AlertDialog.Builder(this)
                .setTitle("Review Voice Transcription")
                .setMessage(
                        "Check or edit the recognized speech before sending."
                )
                .setView(transcriptInput)
                .setPositiveButton("Analyze and Send", (dialog, which) -> {

                    String reviewedText = transcriptInput
                            .getText()
                            .toString()
                            .trim();

                    if (reviewedText.isEmpty()) {
                        Toast.makeText(
                                MainActivity.this,
                                "Transcript cannot be empty.",
                                Toast.LENGTH_SHORT
                        ).show();
                        return;
                    }

                    messageInput.setText(reviewedText);
                    analyzeWithAI(reviewedText);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void setAudioLoading(boolean loading) {

        loadingBar.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );

        sendBtn.setEnabled(!loading);
        micBtn.setEnabled(!loading);
        attachBtn.setEnabled(!loading);
        analyticsBtn.setEnabled(!loading);
    }

    // ==========================================
    // IMAGE PICKER AND AI IMAGE ANALYSIS
    // ==========================================

    private void openImagePicker() {

        imagePickerLauncher.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(
                                ActivityResultContracts
                                        .PickVisualMedia
                                        .ImageOnly.INSTANCE
                        )
                        .build()
        );
    }

    private void showImageActionDialog(Uri imageUri) {

        String[] actions = {
                "AI Image Analysis",
                "Extract Text (OCR)"
        };

        new AlertDialog.Builder(this)
                .setTitle("Analyze Selected Image")
                .setItems(actions, (dialog, position) -> {

                    if (position == 0) {
                        analyzeImageWithAI(imageUri);
                    } else {
                        processSelectedImage(imageUri);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void analyzeImageWithAI(Uri imageUri) {

        setImageAnalysisLoading(true);

        new Thread(() -> {

            try {

                String mimeType =
                        getContentResolver().getType(imageUri);

                if (mimeType == null ||
                        !(mimeType.equals("image/jpeg")
                                || mimeType.equals("image/png")
                                || mimeType.equals("image/webp"))) {

                    runOnUiThread(() -> {
                        setImageAnalysisLoading(false);
                        Toast.makeText(
                                MainActivity.this,
                                "Please select a JPG, PNG, or WEBP image.",
                                Toast.LENGTH_LONG
                        ).show();
                    });

                    return;
                }

                byte[] imageBytes;

                try (InputStream inputStream =
                             getContentResolver().openInputStream(imageUri);
                     ByteArrayOutputStream outputStream =
                             new ByteArrayOutputStream()) {

                    if (inputStream == null) {
                        throw new IOException(
                                "Unable to open selected image."
                        );
                    }

                    byte[] buffer = new byte[8192];
                    int bytesRead;

                    while ((bytesRead = inputStream.read(buffer)) != -1) {

                        outputStream.write(buffer, 0, bytesRead);

                        if (outputStream.size() > 8 * 1024 * 1024) {
                            throw new IOException(
                                    "Image is larger than the 8 MB limit."
                            );
                        }
                    }

                    imageBytes = outputStream.toByteArray();
                }

                String extension = mimeType.equals("image/png")
                        ? ".png"
                        : mimeType.equals("image/webp")
                        ? ".webp"
                        : ".jpg";

                RequestBody requestBody = RequestBody.create(
                        MediaType.parse(mimeType),
                        imageBytes
                );

                MultipartBody.Part imagePart =
                        MultipartBody.Part.createFormData(
                                "image",
                                "kindchat_upload" + extension,
                                requestBody
                        );

                runOnUiThread(() ->
                        ApiClient.getApiService()
                                .analyzeImage(imagePart)
                                .enqueue(new Callback<ImageAnalysisResponse>() {

                                    @Override
                                    public void onResponse(
                                            Call<ImageAnalysisResponse> call,
                                            Response<ImageAnalysisResponse> response
                                    ) {

                                        setImageAnalysisLoading(false);

                                        if (!response.isSuccessful()
                                                || response.body() == null) {

                                            Toast.makeText(
                                                    MainActivity.this,
                                                    "Image analysis failed. HTTP "
                                                            + response.code(),
                                                    Toast.LENGTH_LONG
                                            ).show();

                                            return;
                                        }

                                        ImageAnalysisResponse result =
                                                response.body();

                                        if (!result.isSuccess()
                                                || result.getAnalysis() == null) {

                                            Toast.makeText(
                                                    MainActivity.this,
                                                    "Invalid image analysis response.",
                                                    Toast.LENGTH_LONG
                                            ).show();

                                            return;
                                        }

                                        showImageAnalysisResult(
                                                result.getAnalysis()
                                        );
                                    }

                                    @Override
                                    public void onFailure(
                                            Call<ImageAnalysisResponse> call,
                                            Throwable t
                                    ) {

                                        setImageAnalysisLoading(false);

                                        Log.e(
                                                TAG,
                                                "Image analysis failed",
                                                t
                                        );

                                        Toast.makeText(
                                                MainActivity.this,
                                                "Unable to connect to image service.",
                                                Toast.LENGTH_LONG
                                        ).show();
                                    }
                                })
                );

            } catch (Exception e) {

                Log.e(TAG, "Image processing failed", e);

                runOnUiThread(() -> {
                    setImageAnalysisLoading(false);

                    Toast.makeText(
                            MainActivity.this,
                            e.getMessage() == null
                                    ? "Unable to process image."
                                    : e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
            }

        }).start();
    }

    private void showImageAnalysisResult(
            ImageAnalysisResponse.Analysis analysis
    ) {

        StringBuilder details = new StringBuilder();

        details.append("Description:\n")
                .append(analysis.getDescription())
                .append("\n\nObjects:\n")
                .append(formatList(analysis.getObjects()))
                .append("\n\nActivities:\n")
                .append(formatList(analysis.getActivities()));

        ImageAnalysisResponse.SafetyAssessment assessment =
                analysis.getSafetyAssessment();

        if (assessment != null) {

            String status = assessment.getStatus();

            details.append("\n\nVisual Safety Assessment: ")
                    .append(status == null
                            ? "REVIEW"
                            : status.toUpperCase(Locale.US))
                    .append("\n\nConcerns:\n")
                    .append(formatList(assessment.getConcerns()))
                    .append("\n\nExplanation:\n")
                    .append(assessment.getExplanation());
        }

        details.append(
                "\n\nNote: AI image analysis can make mistakes. "
                        + "Review the image yourself before taking action."
        );

        new AlertDialog.Builder(this)
                .setTitle("KindChat AI — Image Analysis")
                .setMessage(details.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private String formatList(List<String> items) {

        if (items == null || items.isEmpty()) {
            return "None identified";
        }

        StringBuilder result = new StringBuilder();

        for (String item : items) {

            if (item != null && !item.trim().isEmpty()) {
                result.append("• ")
                        .append(item)
                        .append("\n");
            }
        }

        return result.length() == 0
                ? "None identified"
                : result.toString().trim();
    }

    private void setImageAnalysisLoading(boolean loading) {

        loadingBar.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );

        sendBtn.setEnabled(!loading);
        micBtn.setEnabled(!loading);
        attachBtn.setEnabled(!loading);
        analyticsBtn.setEnabled(!loading);
    }

    // ==========================================
    // OCR USING ML KIT
    // ==========================================

    private void processSelectedImage(Uri imageUri) {

        try {

            InputImage image = InputImage.fromFilePath(
                    this,
                    imageUri
            );

            TextRecognizer recognizer =
                    TextRecognition.getClient(
                            TextRecognizerOptions.DEFAULT_OPTIONS
                    );

            Toast.makeText(
                    this,
                    "Extracting text from image...",
                    Toast.LENGTH_SHORT
            ).show();

            recognizer.process(image)
                    .addOnSuccessListener(visionText -> {

                        recognizer.close();

                        String extractedText = visionText
                                .getText()
                                .trim();

                        if (extractedText.isEmpty()) {

                            Toast.makeText(
                                    MainActivity.this,
                                    "No readable text found.",
                                    Toast.LENGTH_LONG
                            ).show();

                            return;
                        }

                        showExtractedTextDialog(extractedText);
                    })
                    .addOnFailureListener(error -> {

                        recognizer.close();

                        Log.e(TAG, "OCR failed", error);

                        Toast.makeText(
                                MainActivity.this,
                                "OCR failed: " + error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    });

        } catch (IOException e) {

            Log.e(TAG, "Unable to open selected image", e);

            Toast.makeText(
                    this,
                    "Unable to open selected image.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void showExtractedTextDialog(String extractedText) {

        EditText extractedTextInput = new EditText(this);

        extractedTextInput.setText(extractedText);
        extractedTextInput.setMinLines(4);
        extractedTextInput.setMaxLines(10);
        extractedTextInput.setGravity(
                android.view.Gravity.TOP
                        | android.view.Gravity.START
        );

        extractedTextInput.setPadding(24, 20, 24, 20);

        new AlertDialog.Builder(this)
                .setTitle("Review Extracted Text")
                .setMessage(
                        "Check or edit the text extracted from your image."
                )
                .setView(extractedTextInput)
                .setPositiveButton("Analyze Text", (dialog, which) -> {

                    String reviewedText = extractedTextInput
                            .getText()
                            .toString()
                            .trim();

                    if (reviewedText.isEmpty()) {

                        Toast.makeText(
                                MainActivity.this,
                                "Please enter some text.",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    messageInput.setText(reviewedText);
                    analyzeWithAI(reviewedText);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ==========================================
    // FIREBASE CHAT
    // ==========================================

    private void receiveMessages() {

        if (databaseRef == null) {
            return;
        }

        if (messagesListener != null) {
            databaseRef.removeEventListener(messagesListener);
        }

        messagesListener = new ValueEventListener() {

            @Override
            public void onDataChange(DataSnapshot snapshot) {

                messageList.clear();

                for (DataSnapshot data : snapshot.getChildren()) {

                    Object rawValue = data.getValue();

                    // Support older messages stored as "name: message".
                    if (rawValue instanceof String) {

                        String fullMessage = (String) rawValue;
                        int separator = fullMessage.indexOf(':');

                        if (separator >= 0) {
                            String sender = fullMessage.substring(0, separator).trim();
                            String text = fullMessage.substring(separator + 1).trim();
                            messageList.add(new Message(text, sender));
                        } else {
                            messageList.add(new Message(fullMessage, "Unknown user"));
                        }

                        continue;
                    }

                    // New messages are stored as structured Message objects.
                    try {
                        Message message = data.getValue(Message.class);

                        if (message != null && message.text != null) {

                            if (message.senderName == null || message.senderName.trim().isEmpty()) {
                                message.senderName = message.sender;
                            }

                            if (message.senderEmail == null) {
                                message.senderEmail = "";
                            }

                            if (message.senderUid == null) {
                                message.senderUid = "";
                            }

                            messageList.add(message);
                        }

                    } catch (Exception e) {
                        Log.w(TAG, "Unable to parse chat message: " + data.getKey(), e);
                    }
                }

                adapter.notifyDataSetChanged();

                if (adapter.getCount() > 0) {
                    chatListView.post(() ->
                            chatListView.setSelection(adapter.getCount() - 1)
                    );
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Log.e(TAG, "Firebase listener failed", error.toException());
                Toast.makeText(
                        MainActivity.this,
                        "Unable to load chat messages.",
                        Toast.LENGTH_SHORT
                ).show();
            }
        };

        databaseRef.addValueEventListener(messagesListener);
    }

    // ==========================================
    // AI TOXICITY DETECTION
    // ==========================================

    private void analyzeWithAI(String message) {

        loadingBar.setVisibility(View.VISIBLE);

        sendBtn.setEnabled(false);
        micBtn.setEnabled(false);
        attachBtn.setEnabled(false);

        ModerationRequest request =
                new ModerationRequest(
                        message,
                        "private"
                );

        ApiClient.getApiService()
                .analyzeMessage(request)
                .enqueue(new Callback<ModerationResponse>() {

                    @Override
                    public void onResponse(
                            Call<ModerationResponse> call,
                            Response<ModerationResponse> response
                    ) {

                        hideLoading();

                        if (!response.isSuccessful()
                                || response.body() == null) {

                            Toast.makeText(
                                    MainActivity.this,
                                    "Moderation server error: "
                                            + response.code(),
                                    Toast.LENGTH_LONG
                            ).show();

                            return;
                        }

                        ModerationResponse result = response.body();

                        if (!result.isSuccess()
                                || result.getAnalysis() == null) {

                            Toast.makeText(
                                    MainActivity.this,
                                    "Invalid moderation response.",
                                    Toast.LENGTH_SHORT
                            ).show();

                            return;
                        }

                        ModerationResponse.Analysis analysis =
                                result.getAnalysis();

                        if (analysis.isFlagged()) {

                            showToxicityDialog(
                                    message,
                                    analysis
                            );

                        } else {

                            sendToFirebase(message);
                            messageInput.setText("");

                            Toast.makeText(
                                    MainActivity.this,
                                    "Message sent",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<ModerationResponse> call,
                            Throwable t
                    ) {

                        hideLoading();

                        Log.e(
                                TAG,
                                "Moderation connection failed",
                                t
                        );

                        Toast.makeText(
                                MainActivity.this,
                                "Cannot connect to AI server.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private void hideLoading() {

        loadingBar.setVisibility(View.GONE);

        sendBtn.setEnabled(true);
        micBtn.setEnabled(true);
        attachBtn.setEnabled(true);
        analyticsBtn.setEnabled(true);
    }

    // ==========================================
    // TOXICITY WARNING AND AI REPHRASING
    // ==========================================

    private void showToxicityDialog(
            String original,
            ModerationResponse.Analysis analysis
    ) {

        String details =
                "Severity: " + analysis.getSeverity()
                        + "\nCategory: " + analysis.getCategory()
                        + "\nConfidence: "
                        + String.format(
                        Locale.US,
                        "%.2f",
                        analysis.getConfidence()
                )
                        + "\n\nThis message may contain harmful language.";

        new AlertDialog.Builder(this)
                .setTitle("Potentially Harmful Message")
                .setMessage(details)
                .setPositiveButton(
                        "AI Rephrase",
                        (dialog, which) -> showToneSelection(original)
                )
                .setNegativeButton(
                        "Send Original",
                        (dialog, which) -> {

                            sendToFirebase(original);
                            messageInput.setText("");
                        }
                )
                .setNeutralButton("Cancel", null)
                .show();
    }

    private void showToneSelection(String original) {

        String[] tones = {
                "Polite",
                "Professional",
                "Friendly",
                "Empathetic",
                "Neutral",
                "Assertive",
                "Concise"
        };

        String[] toneValues = {
                "polite",
                "professional",
                "friendly",
                "empathetic",
                "neutral",
                "assertive",
                "concise"
        };

        new AlertDialog.Builder(this)
                .setTitle("Choose Rephrasing Tone")
                .setItems(tones, (dialog, position) -> {

                    rephraseMessage(
                            original,
                            toneValues[position]
                    );
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void rephraseMessage(String original, String tone) {

        loadingBar.setVisibility(View.VISIBLE);

        sendBtn.setEnabled(false);
        micBtn.setEnabled(false);
        attachBtn.setEnabled(false);

        RephraseRequest request =
                new RephraseRequest(
                        original,
                        tone,
                        3
                );

        ApiClient.getApiService()
                .rephraseMessage(request)
                .enqueue(new Callback<RephraseResponse>() {

                    @Override
                    public void onResponse(
                            Call<RephraseResponse> call,
                            Response<RephraseResponse> response
                    ) {

                        hideLoading();

                        if (!response.isSuccessful()
                                || response.body() == null) {

                            Toast.makeText(
                                    MainActivity.this,
                                    "Rephrasing failed. HTTP "
                                            + response.code(),
                                    Toast.LENGTH_LONG
                            ).show();

                            return;
                        }

                        RephraseResponse result = response.body();

                        if (!result.isSuccess()
                                || result.getAlternatives() == null
                                || result.getAlternatives().isEmpty()) {

                            Toast.makeText(
                                    MainActivity.this,
                                    "No AI suggestions received.",
                                    Toast.LENGTH_SHORT
                            ).show();

                            return;
                        }

                        showRephraseAlternatives(
                                result.getAlternatives()
                        );
                    }

                    @Override
                    public void onFailure(
                            Call<RephraseResponse> call,
                            Throwable t
                    ) {

                        hideLoading();

                        Log.e(TAG, "Rephrasing failed", t);

                        Toast.makeText(
                                MainActivity.this,
                                "Unable to connect to AI service.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private void showRephraseAlternatives(
            List<String> alternatives
    ) {

        String[] options = alternatives.toArray(new String[0]);

        new AlertDialog.Builder(this)
                .setTitle("AI Rephrasing Suggestions")
                .setItems(options, (dialog, position) -> {

                    String selectedMessage = options[position];

                    new AlertDialog.Builder(this)
                            .setTitle("Send This Message?")
                            .setMessage(selectedMessage)
                            .setPositiveButton("Send", (d, w) -> {

                                sendToFirebase(selectedMessage);
                                messageInput.setText("");

                                Toast.makeText(
                                        MainActivity.this,
                                        "AI-rephrased message sent",
                                        Toast.LENGTH_SHORT
                                ).show();
                            })
                            .setNegativeButton(
                                    "Back",
                                    (d, w) -> showRephraseAlternatives(
                                            alternatives
                                    )
                            )
                            .setNeutralButton("Cancel", null)
                            .show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ==========================================
    // SAVE MESSAGE TO FIREBASE
    // ==========================================

    private void sendToFirebase(String message) {

        if (firebaseAuth == null || firebaseAuth.getCurrentUser() == null) {
            Toast.makeText(this, "Please log in again.", Toast.LENGTH_SHORT).show();
            openLoginScreen();
            return;
        }

        if (message == null || message.trim().isEmpty()) {
            return;
        }

        FirebaseUser user = firebaseAuth.getCurrentUser();
        String email = user.getEmail();

        Message chatMessage = new Message(
                message.trim(),
                user.getUid(),
                currentUserName == null ? getNameFromEmail(email) : currentUserName,
                email == null ? "" : email,
                System.currentTimeMillis(),
                "unknown"
        );

        databaseRef.push()
                .setValue(chatMessage)
                .addOnSuccessListener(unused ->
                        Log.d(TAG, "Message saved successfully")
                )
                .addOnFailureListener(error -> {
                    Log.e(TAG, "Firebase message sending failed", error);
                    Toast.makeText(
                            MainActivity.this,
                            "Failed to send message: " + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // ==========================================
    // AUTHENTICATION SESSION AND LOGOUT
    // ==========================================

    private String getNameFromEmail(String email) {

        if (email == null || email.trim().isEmpty()) {
            return "User";
        }

        int atIndex = email.indexOf('@');
        if (atIndex > 0) {
            return email.substring(0, atIndex);
        }

        return email;
    }

    private void loadCurrentUserProfile() {

        if (currentUserUid == null) {
            return;
        }

        FirebaseDatabase.getInstance()
                .getReference("users")
                .child(currentUserUid)
                .child("displayName")
                .get()
                .addOnSuccessListener(snapshot -> {

                    String displayName = snapshot.getValue(String.class);

                    if (displayName != null && !displayName.trim().isEmpty()) {
                        currentUserName = displayName.trim();
                    }
                })
                .addOnFailureListener(error ->
                        Log.w(TAG, "Could not load user profile name", error)
                );
    }

    private void openLoginScreen() {

        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );
        startActivity(intent);
        finish();
    }

    private void confirmLogout() {

        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Yes", (dialog, which) -> {

                    if (messagesListener != null && databaseRef != null) {
                        databaseRef.removeEventListener(messagesListener);
                        messagesListener = null;
                    }

                    firebaseAuth.signOut();

                    Intent intent = new Intent(
                            MainActivity.this,
                            LoginActivity.class
                    );
                    intent.setFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK
                                    | Intent.FLAG_ACTIVITY_CLEAR_TASK
                    );
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ==========================================
    // CLEAN UP AUDIO RECORDER
    // ==========================================

    @Override
    protected void onDestroy() {

        if (databaseRef != null && messagesListener != null) {
            databaseRef.removeEventListener(messagesListener);
            messagesListener = null;
        }

        if (audioRecorder != null) {
            audioRecorder.release();
        }

        super.onDestroy();
    }
}
