package com.example.rehabapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.Toast;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SignInActivity extends AppCompatActivity {

    private TextInputEditText emailInput;
    private TextInputEditText passwordInput;
    private Button signInButton;
    private Button goToSignUpButton;

    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_in);

        // Initialize Firebase Auth
        mAuth = FirebaseAuth.getInstance();

        // Initialize views
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        signInButton = findViewById(R.id.signInButton);
        goToSignUpButton = findViewById(R.id.goToSignUpButton);

        // Sign in button click
        signInButton.setOnClickListener(v -> signInUser());

        // Go to sign up button click
        goToSignUpButton.setOnClickListener(v -> {
            startActivity(new Intent(SignInActivity.this, SignUpActivity.class));
            finish();
        });

        // Forgot password button click
        Button forgotPasswordButton = findViewById(R.id.forgotPasswordButton);
        forgotPasswordButton.setOnClickListener(v -> {
            startActivity(new Intent(SignInActivity.this, ForgotPasswordActivity.class));
        });
    }

    private void signInUser() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString().trim();

        // Validation
        if (TextUtils.isEmpty(email)) {
            Toast.makeText(this, "Please enter email", Toast.LENGTH_SHORT).show();
            return;
        }

        if (TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Please enter password", Toast.LENGTH_SHORT).show();
            return;
        }

        // Show progress
        signInButton.setEnabled(false);
        signInButton.setText("Signing In...");

        // Sign in with Firebase
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        // Sign in success
                        FirebaseUser user = mAuth.getCurrentUser();

                        if (user != null) {
                            // Reload user to get latest profile data from Firebase
                            user.reload().addOnCompleteListener(reloadTask -> {
                                if (reloadTask.isSuccessful()) {
                                    // After reload, get the display name
                                    String userName = "User";
                                    if (user.getDisplayName() != null) {
                                        userName = user.getDisplayName();
                                    }

                                    Log.d("SignInActivity", "After reload - Display name: " + userName);

                                    Toast.makeText(this, "Welcome back!", Toast.LENGTH_SHORT).show();

                                    // Go to main activity
                                    Intent intent = new Intent(SignInActivity.this, MainActivity.class);
                                    intent.putExtra("USER_NAME", userName);
                                    startActivity(intent);
                                    finish();
                                } else {
                                    // Reload failed, use default
                                    Log.e("SignInActivity", "Failed to reload user", reloadTask.getException());

                                    String userName = "User";
                                    if (user.getDisplayName() != null) {
                                        userName = user.getDisplayName();
                                    }

                                    Intent intent = new Intent(SignInActivity.this, MainActivity.class);
                                    intent.putExtra("USER_NAME", userName);
                                    startActivity(intent);
                                    finish();
                                }
                            });
                        } else {
                            // No user (shouldn't happen)
                            Toast.makeText(this, "Welcome back!", Toast.LENGTH_SHORT).show();
                            Intent intent = new Intent(SignInActivity.this, MainActivity.class);
                            intent.putExtra("USER_NAME", "User");
                            startActivity(intent);
                            finish();
                        }
                    }
                });
    }
}