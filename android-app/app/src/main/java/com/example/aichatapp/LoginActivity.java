
package com.example.aichatapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class LoginActivity extends AppCompatActivity {

    // Firebase
    private FirebaseAuth firebaseAuth;

    // UI components
    private EditText emailInput;
    private EditText passwordInput;
    private Button loginBtn;
    private TextView registerLink;
    private TextView forgotPasswordLink;
    private ProgressBar authProgress;

    private boolean isRedirecting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_login);

        // Initialize Firebase Authentication
        firebaseAuth = FirebaseAuth.getInstance();

        // Initialize views
        initializeViews();

        // Set click listeners
        setupClickListeners();
    }

    // ==========================================
    // CHECK EXISTING LOGIN SESSION
    // ==========================================

    @Override
    protected void onStart() {
        super.onStart();

        FirebaseUser currentUser =
                FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser != null) {

            // Already authenticated. Skip login screen.
            openMainActivity();
        }
    }

    // ==========================================
    // INITIALIZE UI
    // ==========================================

    private void initializeViews() {

        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);

        loginBtn = findViewById(R.id.loginBtn);

        registerLink = findViewById(R.id.registerLink);

        forgotPasswordLink =
                findViewById(R.id.forgotPasswordLink);

        authProgress = findViewById(R.id.authProgress);
    }

    // ==========================================
    // CLICK LISTENERS
    // ==========================================

    private void setupClickListeners() {

        loginBtn.setOnClickListener(v -> loginUser());

        registerLink.setOnClickListener(v -> {

            Intent intent = new Intent(
                    LoginActivity.this,
                    RegisterActivity.class
            );

            startActivity(intent);
        });

        forgotPasswordLink.setOnClickListener(v -> {

            Intent intent = new Intent(
                    LoginActivity.this,
                    ForgotPasswordActivity.class
            );

            startActivity(intent);
        });
    }

    // ==========================================
    // EMAIL AND PASSWORD LOGIN
    // ==========================================

    private void loginUser() {

        String email = emailInput.getText()
                .toString()
                .trim();

        String password = passwordInput.getText()
                .toString();

        // Validate email
        if (TextUtils.isEmpty(email)) {

            emailInput.setError("Enter your email");
            emailInput.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

            emailInput.setError("Enter a valid email address");
            emailInput.requestFocus();
            return;
        }

        // Validate password
        if (TextUtils.isEmpty(password)) {

            passwordInput.setError("Enter your password");
            passwordInput.requestFocus();
            return;
        }

        setLoading(true);

        firebaseAuth.signInWithEmailAndPassword(
                email,
                password
        ).addOnCompleteListener(this, task -> {

            setLoading(false);

            if (task.isSuccessful()) {

                FirebaseUser user = firebaseAuth.getCurrentUser();

                if (user != null) {

                    Toast.makeText(
                            LoginActivity.this,
                            "Welcome back!",
                            Toast.LENGTH_SHORT
                    ).show();

                    openMainActivity();

                } else {

                    Toast.makeText(
                            LoginActivity.this,
                            "Unable to retrieve your account.",
                            Toast.LENGTH_LONG
                    ).show();
                }

            } else {

                String errorMessage = "Login failed. Please try again.";

                if (task.getException() != null) {

                    errorMessage = task.getException().getMessage();
                }

                Toast.makeText(
                        LoginActivity.this,
                        errorMessage,
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    // ==========================================
    // OPEN MAIN ACTIVITY
    // ==========================================

    private void openMainActivity() {

        if (isRedirecting || isFinishing()) {
            return;
        }

        isRedirecting = true;

        Intent intent = new Intent(
                LoginActivity.this,
                MainActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);

        finish();
    }

    // ==========================================
    // LOADING INDICATOR
    // ==========================================

    private void setLoading(boolean loading) {

        if (authProgress != null) {

            authProgress.setVisibility(
                    loading ? View.VISIBLE : View.GONE
            );
        }

        loginBtn.setEnabled(!loading);
        registerLink.setEnabled(!loading);
        forgotPasswordLink.setEnabled(!loading);
    }

}
