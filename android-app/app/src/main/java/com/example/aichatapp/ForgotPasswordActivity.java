
package com.example.aichatapp;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class ForgotPasswordActivity extends AppCompatActivity {

    private EditText emailInput;
    private Button resetPasswordBtn;

    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        mAuth = FirebaseAuth.getInstance();

        emailInput = findViewById(R.id.emailInput);
        resetPasswordBtn = findViewById(R.id.resetPasswordBtn);

        resetPasswordBtn.setOnClickListener(v -> sendResetEmail());
    }

    private void sendResetEmail() {

        String email = emailInput.getText().toString().trim();

        if (email.isEmpty()) {
            emailInput.setError("Enter your email address");
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError("Enter a valid email address");
            return;
        }

        resetPasswordBtn.setEnabled(false);

        mAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(this, task -> {

                    resetPasswordBtn.setEnabled(true);

                    if (task.isSuccessful()) {
                        Toast.makeText(this,
                                "If an account exists for this email, a password reset email will be sent.",
                                Toast.LENGTH_LONG).show();

                        finish();

                    } else {
                        Toast.makeText(this,
                                "Unable to send reset email. Please try again.",
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
}
