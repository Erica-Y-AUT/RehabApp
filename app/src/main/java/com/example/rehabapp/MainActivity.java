package com.example.rehabapp;

import android.widget.ImageButton;
import androidx.appcompat.widget.PopupMenu;
import android.Manifest;
import android.content.pm.PackageManager;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.firebase.auth.FirebaseAuth;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.pose.Pose;
import com.google.mlkit.vision.pose.PoseDetection;
import com.google.mlkit.vision.pose.PoseDetector;
import com.google.mlkit.vision.pose.PoseLandmark;
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@ExperimentalGetImage
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "RehabApp";
    private static final int CAMERA_PERMISSION_REQUEST = 100;

    // UI Components
    private PreviewView previewView;
    private OverlayView overlayView;
    private TextView welcomeText;
    private TextView feedbackText;

    // ML Kit & Camera
    private PoseDetector poseDetector;
    private ExecutorService cameraExecutor;

    // Angle smoothing to reduce jitter and improve user experience
    private double smoothedLeftArm = 0;
    private double smoothedRightArm = 0;
    private static final double SMOOTHING_FACTOR = 0.3;  // Lower = smoother (0.1-0.5), 0.3 = balanced responsiveness

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Get user name from welcome screen
        String userName = getIntent().getStringExtra("USER_NAME");
        if (userName == null) {
            userName = "User";
        }

        // Initialize UI components
        previewView = findViewById(R.id.previewView);
        overlayView = findViewById(R.id.overlayView);
        welcomeText = findViewById(R.id.welcomeText);
        feedbackText = findViewById(R.id.feedbackText);

        welcomeText.setText("Welcome, " + userName + "!");

        // Menu button handler
        ImageButton menuButton = findViewById(R.id.menuButton);
        menuButton.setOnClickListener(v -> showMenu(v));

        // Initialize ML Kit Pose Detector with STREAM_MODE for real-time detection
        PoseDetectorOptions options = new PoseDetectorOptions.Builder()
                .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
                .build();
        poseDetector = PoseDetection.getClient(options);

        // Create executor for camera processing on background thread
        cameraExecutor = Executors.newSingleThreadExecutor();

        // Check and request camera permission
        if (checkCameraPermission()) {
            startCamera();
        } else {
            requestCameraPermission();
        }
    }

    private boolean checkCameraPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestCameraPermission() {
        ActivityCompat.requestPermissions(
                this,
                new String[]{Manifest.permission.CAMERA},
                CAMERA_PERMISSION_REQUEST
        );
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == CAMERA_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startCamera();
            } else {
                Toast.makeText(this, "Camera permission is required", Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture =
                ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                bindCameraUseCases(cameraProvider);
            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Error starting camera", e);
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void bindCameraUseCases(ProcessCameraProvider cameraProvider) {
        // Preview use case
        Preview preview = new Preview.Builder().build();
        preview.setSurfaceProvider(previewView.getSurfaceProvider());

        // Image analysis use case (for ML Kit)
        ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build();

        imageAnalysis.setAnalyzer(cameraExecutor, new ImageAnalysis.Analyzer() {
            @Override
            public void analyze(@NonNull ImageProxy imageProxy) {
                processImageProxy(imageProxy);
            }
        });

        // Select front camera
        CameraSelector cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA;

        try {
            // Unbind all use cases before rebinding
            cameraProvider.unbindAll();

            // Bind use cases to camera
            Camera camera = cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector,
                    preview,
                    imageAnalysis
            );

        } catch (Exception e) {
            Log.e(TAG, "Use case binding failed", e);
        }
    }

    private void processImageProxy(ImageProxy imageProxy) {
        android.media.Image mediaImage = imageProxy.getImage();  // No annotation needed here now

        if (mediaImage != null) {
            InputImage image = InputImage.fromMediaImage(
                    mediaImage,
                    imageProxy.getImageInfo().getRotationDegrees()
            );

            // Pass image dimensions to overlay for coordinate transformation
            overlayView.setImageSourceInfo(image.getWidth(), image.getHeight());

            // Process image with ML Kit
            poseDetector.process(image)
                    .addOnSuccessListener(pose -> {
                        // Update overlay with detected pose
                        overlayView.setPose(pose);

                        // Calculate arm angles and provide feedback
                        runOnUiThread(() -> {
                            if (pose.getAllPoseLandmarks().isEmpty()) {
                                feedbackText.setText("No person detected");
                                feedbackText.setBackgroundColor(0x80FF0000); // Red background
                            } else {
                                analyzePoseAndProvideFeedback(pose);
                            }
                        });
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Pose detection failed", e);
                    })
                    .addOnCompleteListener(task -> {
                        imageProxy.close();
                    });
        } else {
            imageProxy.close();
        }
    }

    private void analyzePoseAndProvideFeedback(Pose pose) {
        // Get key landmarks for arm tracking
        PoseLandmark leftShoulder = pose.getPoseLandmark(PoseLandmark.LEFT_SHOULDER);
        PoseLandmark leftElbow = pose.getPoseLandmark(PoseLandmark.LEFT_ELBOW);
        PoseLandmark leftWrist = pose.getPoseLandmark(PoseLandmark.LEFT_WRIST);

        PoseLandmark rightShoulder = pose.getPoseLandmark(PoseLandmark.RIGHT_SHOULDER);
        PoseLandmark rightElbow = pose.getPoseLandmark(PoseLandmark.RIGHT_ELBOW);
        PoseLandmark rightWrist = pose.getPoseLandmark(PoseLandmark.RIGHT_WRIST);

        // Ensure all landmarks are visible before proceeding
        if (leftShoulder == null || leftElbow == null || leftWrist == null ||
                rightShoulder == null || rightElbow == null || rightWrist == null) {
            feedbackText.setText("Position yourself so both arms are visible");
            feedbackText.setBackgroundColor(0x80FFA500); // Orange background
            return;
        }

        // Calculate elbow angles (should be close to 180° for straight arms)
        double leftElbowAngle = AngleCalculator.calculateAngle(leftShoulder, leftElbow, leftWrist);
        double rightElbowAngle = AngleCalculator.calculateAngle(rightShoulder, rightElbow, rightWrist);

        // Calculate arm elevation (target: 90° for lateral raise)
        double leftArmElevation = AngleCalculator.calculateArmElevation(leftShoulder, leftElbow, leftWrist);
        double rightArmElevation = AngleCalculator.calculateArmElevation(rightShoulder, rightElbow, rightWrist);

        // Apply exponential smoothing to reduce jitter from frame-to-frame variations
        smoothedLeftArm = smoothedLeftArm * (1 - SMOOTHING_FACTOR) + leftArmElevation * SMOOTHING_FACTOR;
        smoothedRightArm = smoothedRightArm * (1 - SMOOTHING_FACTOR) + rightArmElevation * SMOOTHING_FACTOR;

        // Use smoothed values
        leftArmElevation = smoothedLeftArm;
        rightArmElevation = smoothedRightArm;

        // Define target values for lateral arm raise exercise
        double targetElevation = 90.0;     // Arms horizontal at shoulder height
        double elevationTolerance = 20.0;  // ±20° for user-friendly experience
        double targetElbowAngle = 180.0;   // Straight arms
        double elbowTolerance = 40.0;      // ±40° allows slight bend

        // Check if both arms meet the criteria
        boolean leftArmCorrect = AngleCalculator.isAngleInRange(leftArmElevation, targetElevation, elevationTolerance) &&
                AngleCalculator.isAngleInRange(leftElbowAngle, targetElbowAngle, elbowTolerance);

        boolean rightArmCorrect = AngleCalculator.isAngleInRange(rightArmElevation, targetElevation, elevationTolerance) &&
                AngleCalculator.isAngleInRange(rightElbowAngle, targetElbowAngle, elbowTolerance);

        // Provide real-time feedback with visual indicators
        if (leftArmCorrect && rightArmCorrect) {
            // Success state
            feedbackText.setText("✓ PERFECT FORM!\nLeft: " + String.format("%.0f°", leftArmElevation) +
                    " | Right: " + String.format("%.0f°", rightArmElevation));
            feedbackText.setBackgroundColor(0x8000FF00); // Green background
        } else {
            // Correction needed - build helpful feedback message
            StringBuilder feedback = new StringBuilder();
            feedback.append("Raise arms to shoulder height (90°)\n");
            feedback.append("Left: ").append(String.format("%.0f°", leftArmElevation));

            if (!leftArmCorrect) {
                if (leftArmElevation < targetElevation - elevationTolerance) {
                    feedback.append(" ↑");
                } else if (leftArmElevation > targetElevation + elevationTolerance) {
                    feedback.append(" ↓");
                }
            } else {
                feedback.append(" ✓");
            }

            feedback.append(" | Right: ").append(String.format("%.0f°", rightArmElevation));

            if (!rightArmCorrect) {
                if (rightArmElevation < targetElevation - elevationTolerance) {
                    feedback.append(" ↑");
                } else if (rightArmElevation > targetElevation + elevationTolerance) {
                    feedback.append(" ↓");
                }
            } else {
                feedback.append(" ✓");
            }

            feedbackText.setText(feedback.toString());
            feedbackText.setBackgroundColor(0x80FF0000); // Red background
        }

        // Update skeleton overlay with current angles
        overlayView.setArmAngles(leftArmElevation, rightArmElevation);
    }

    private void showMenu(android.view.View anchor) {
        // Create popup menu
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenuInflater().inflate(R.menu.main_menu, popup.getMenu());

        // Handle menu item clicks
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();

            if (id == R.id.action_change_password) {
                // Open change password screen
                Intent intent = new Intent(MainActivity.this, ChangePasswordActivity.class);
                startActivity(intent);
                return true;

            } else if (id == R.id.action_sign_out) {
                // Sign out from Firebase
                FirebaseAuth.getInstance().signOut();

                // Go back to sign in screen
                Intent intent = new Intent(MainActivity.this, SignInActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
                return true;
            }

            return false;
        });

        // Show the popup menu
        popup.show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cameraExecutor.shutdown();
        poseDetector.close();
    }
}