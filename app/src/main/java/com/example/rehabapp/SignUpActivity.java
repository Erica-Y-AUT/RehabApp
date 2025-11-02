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
import com.google.firebase.auth.UserProfileChangeRequest;

public class SignUpActivity extends AppCompatActivity {

    private TextInputEditText emailInput;
    private TextInputEditText passwordInput;
    private TextInputEditText nameInput;
    private Button signUpButton;
    private Button goToSignInButton;

    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);

        // Initialize Firebase Auth
        mAuth = FirebaseAuth.getInstance();

        // Initialize views
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        nameInput = findViewById(R.id.nameInput);
        signUpButton = findViewById(R.id.signUpButton);
        goToSignInButton = findViewById(R.id.goToSignInButton);

        // Sign up button click
        signUpButton.setOnClickListener(v -> signUpUser());

        // Go to sign in button click
        goToSignInButton.setOnClickListener(v -> {
            startActivity(new Intent(SignUpActivity.this, SignInActivity.class));
            finish();
        });
    }

    private void signUpUser() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString().trim();
        String name = nameInput.getText().toString().trim();

        // Validation
        if (TextUtils.isEmpty(email)) {
            Toast.makeText(this, "Please enter email", Toast.LENGTH_SHORT).show();
            return;
        }

        if (TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Please enter password", Toast.LENGTH_SHORT).show();
            return;
        }

        if (password.length() < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
            return;
        }

        if (TextUtils.isEmpty(name)) {
            Toast.makeText(this, "Please enter your name", Toast.LENGTH_SHORT).show();
            return;
        }

        // Show progress
        signUpButton.setEnabled(false);
        signUpButton.setText("Creating Account...");

        // Create user with Firebase
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        // Sign up success
                        FirebaseUser user = mAuth.getCurrentUser();

                        if (user != null) {
                            // Update Firebase user profile with display name
                            UserProfileChangeRequest profileUpdates = new UserProfileChangeRequest.Builder()
                                    .setDisplayName(name)
                                    .build();

                            user.updateProfile(profileUpdates)
                                    .addOnCompleteListener(profileTask -> {
                                        if (profileTask.isSuccessful()) {
                                            // Add logging to verify display name was saved
                                            Log.d("SignUpActivity", "Display name saved: " + user.getDisplayName());

                                            Toast.makeText(this, "Account created successfully!", Toast.LENGTH_SHORT).show();

                                            // Go to main activity
                                            Intent intent = new Intent(SignUpActivity.this, MainActivity.class);
                                            intent.putExtra("USER_NAME", name);
                                            startActivity(intent);
                                            finish();
                                        } else {
                                            // Log the error
                                            Log.e("SignUpActivity", "Failed to save display name", profileTask.getException());

                                            // Profile update failed, but account created
                                            signUpButton.setEnabled(true);
                                            signUpButton.setText("Sign Up");
                                            Toast.makeText(this, "Account created but profile update failed", Toast.LENGTH_SHORT).show();
                                        }
                                    });
                        } else {
                            // Fallback if user is null
                            Toast.makeText(this, "Account created successfully!", Toast.LENGTH_SHORT).show();
                            Intent intent = new Intent(SignUpActivity.this, MainActivity.class);
                            intent.putExtra("USER_NAME", name);
                            startActivity(intent);
                            finish();
                        }
                    } else {
                        // Sign up failed
                        signUpButton.setEnabled(true);
                        signUpButton.setText("Sign Up");
                        Toast.makeText(this, "Sign up failed: " + task.getException().getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
}