
package com.example.aichatapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private EditText nameInput, emailInput;
    private EditText passwordInput, confirmPasswordInput;
    private Button registerBtn;
    private ProgressBar authProgress;

    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        mAuth = FirebaseAuth.getInstance();

        nameInput = findViewById(R.id.nameInput);
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        confirmPasswordInput = findViewById(R.id.confirmPasswordInput);
        registerBtn = findViewById(R.id.registerBtn);
        authProgress = findViewById(R.id.authProgress);

        registerBtn.setOnClickListener(v -> registerUser());
    }

    private void registerUser() {

        String name = nameInput.getText().toString().trim();
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();
        String confirmPassword = confirmPasswordInput.getText().toString();

        if (name.isEmpty()) {
            nameInput.setError("Enter your full name");
            return;
        }

        if (email.isEmpty() ||
                !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError("Enter a valid email");
            return;
        }

        if (password.length() < 6) {
            passwordInput.setError("Password must contain at least 6 characters");
            return;
        }

        if (!password.equals(confirmPassword)) {
            confirmPasswordInput.setError("Passwords do not match");
            return;
        }

        setLoading(true);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    if (!task.isSuccessful()) {
                        setLoading(false);

                        String error = task.getException() != null
                                ? task.getException().getMessage()
                                : "Registration failed";

                        Toast.makeText(this, error,
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    if (mAuth.getCurrentUser() == null) {
                        setLoading(false);
                        Toast.makeText(this,
                                "Account created, but user session is unavailable",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    String uid = mAuth.getCurrentUser().getUid();

                    Map<String, Object> userProfile = new HashMap<>();
                    userProfile.put("uid", uid);
                    userProfile.put("displayName", name);
                    userProfile.put("email", email);
                    userProfile.put("createdAt", System.currentTimeMillis());

                    FirebaseDatabase.getInstance()
                            .getReference("users")
                            .child(uid)
                            .setValue(userProfile)
                            .addOnCompleteListener(profileTask -> {

                                setLoading(false);

                                if (profileTask.isSuccessful()) {
                                    Toast.makeText(this,
                                            "Account created successfully!",
                                            Toast.LENGTH_SHORT).show();

                                    Intent intent = new Intent(
                                            RegisterActivity.this,
                                            MainActivity.class
                                    );

                                    intent.setFlags(
                                            Intent.FLAG_ACTIVITY_NEW_TASK |
                                                    Intent.FLAG_ACTIVITY_CLEAR_TASK
                                    );

                                    startActivity(intent);
                                    finish();

                                } else {
                                    Toast.makeText(this,
                                            "Account created, but profile saving failed. Please log in again.",
                                            Toast.LENGTH_LONG).show();
                                }
                            });
                });
    }

    private void setLoading(boolean loading) {
        authProgress.setVisibility(
                loading ? android.view.View.VISIBLE
                        : android.view.View.GONE
        );

        registerBtn.setEnabled(!loading);
    }
}
