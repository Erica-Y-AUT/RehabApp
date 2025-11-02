# RehabApp - AI-Powered Mobile Rehabilitation Assistant

## 📱 Overview

RehabApp is an intelligent mobile application designed to assist users in performing physical rehabilitation exercises with real-time feedback. Using advanced machine learning for pose detection, the app provides instant corrective guidance to ensure proper form and technique during exercise routines.

The application leverages Google's ML Kit Pose Detection API to track body movements through the device's camera, calculate joint angles in real-time, and provide visual and textual feedback to help users maintain correct posture and movement patterns.

---

## ✨ Key Features

### 🎯 Core Functionality
- **Real-Time Pose Detection**: Utilizes Google ML Kit for accurate body landmark tracking
- **Skeleton Overlay Visualization**: Visual representation of detected body pose with coordinate transformation
- **Intelligent Angle Calculation**: Custom algorithms for precise arm elevation and joint angle measurement
- **Adaptive Feedback System**: Dynamic guidance with color-coded indicators (green for correct, red for correction needed)
- **Smoothing Algorithm**: Exponential smoothing reduces jitter for stable, user-friendly feedback
- **Exercise Validation**: Tolerance-based validation (±20°) ensures realistic and achievable targets

### 🔐 Authentication & User Management
- **Firebase Authentication**: Secure email/password authentication
- **User Profile Management**: Display names stored in Firebase user profiles
- **Password Reset**: Email-based password recovery system
- **Change Password**: In-app password modification for signed-in users
- **Persistent Sessions**: Automatic login state management
- **Multi-User Support**: Seamless switching between different user accounts

### 🎨 User Interface
- **Modern Material Design**: Clean, professional UI following Material Design guidelines
- **Responsive Layout**: Optimized spacing and padding for various screen sizes
- **Hamburger Menu**: Professional three-dot menu for settings access
- **Status Bar Integration**: Proper handling of system UI elements
- **Visual Feedback**: Color-coded backgrounds and directional arrows for corrections
- **Real-Time Updates**: Instant display of calculated angles and form status

---

## 🚀 Installation & Setup

### ⚠️ Important Notice

**The `google-services.json` Firebase configuration file is NOT included in this repository for security reasons.**

This file contains API keys and sensitive project credentials and must be obtained separately.

---

### 📋 For Instructors/Evaluators

**Quick Setup - Recommended:**

1. **Obtain Firebase Configuration**
   - Locate `google-services.json` in the submission package (provided separately on Canvas)
   - This file is required for Firebase Authentication to function

2. **Place Configuration File**
   ```
   RehabApp/app/google-services.json
   ```
   ⚠️ Important: File must be in `app/` directory, NOT `app/src/`

3. **Open Project**
   - Launch Android Studio
   - File → Open → Select RehabApp directory
   - Wait for Gradle sync to complete

4. **Sync & Build**
   - File → Sync Project with Gradle Files
   - Build → Rebuild Project

5. **Run Application**
   - Connect Android device (API 24+) via USB
   - Enable USB debugging on device
   - Click Run (▶) in Android Studio
   - Grant camera permission when prompted

**Test Accounts (Pre-configured):**

```
Email: test1@test.com
Password: test123
Name: TestUser1

Email: test2@test.com
Password: test123
Name: TestUser2

Email: long@test.com
Password: test123
Name: Loooooooooong
```

You can also create new accounts using the app's Sign Up feature.

**Troubleshooting:**

- **"google-services.json not found"**: Ensure file is in `app/` directory (not `app/src/`)
- **"Firebase initialization failed"**: File → Sync Project with Gradle Files, then Build → Clean Project
- **"Camera permission denied"**: Grant permission in device settings and restart app

---

### 🔧 Alternative Setup: Create Your Own Firebase Project

If you prefer to use your own Firebase instance:

1. **Create Firebase Project**
   - Visit [Firebase Console](https://console.firebase.google.com)
   - Click "Add project"
   - Follow setup wizard

2. **Add Android App**
   - Click Android icon
   - Package name: `com.example.rehabapp` ⚠️ (must match exactly)
   - App nickname: RehabApp (optional)
   - Click "Register app"

3. **Download Configuration**
   - Download `google-services.json`
   - Place in `app/` directory

4. **Enable Authentication**
   - Firebase Console → Authentication → Get Started
   - Sign-in method tab → Email/Password → Enable
   - Click Save

5. **Build & Run**
   - Sync Gradle files
   - Rebuild project
   - Run on device

---

### 🛠️ Prerequisites

- **Android Studio**: Arctic Fox (2020.3.1) or later
- **Android SDK**: API Level 24 (Android 7.0) or higher
- **Physical Android Device**: Recommended for camera testing (API 24+)
- **Firebase Account**: Only if creating your own project

---

## 💻 Technology Stack

### Mobile Development
- **Platform**: Android (API 24+)
- **Language**: Java
- **IDE**: Android Studio
- **Build System**: Gradle

### Machine Learning & Computer Vision
- **ML Framework**: Google ML Kit Pose Detection
- **Camera API**: CameraX (Camera2 API)
- **Image Processing**: Real-time video stream analysis
- **Pose Detection Mode**: STREAM_MODE for optimized real-time performance

### Backend & Cloud Services
- **Authentication**: Firebase Authentication
- **User Management**: Firebase User Profiles
- **Cloud Platform**: Google Firebase

### UI/UX Libraries
- **Material Components**: Material Design Components for Android
- **ConstraintLayout**: Advanced layout management
- **TextInputLayout**: Material Design text input fields

---

## 📐 Architecture

### Application Structure

```
RehabApp/
├── Activities
│   ├── WelcomeActivity       # Entry point, checks authentication state
│   ├── SignInActivity        # User login screen
│   ├── SignUpActivity        # New user registration
│   ├── MainActivity          # Main camera & pose detection screen
│   ├── ChangePasswordActivity # Password modification
│   └── ForgotPasswordActivity # Password reset via email
│
├── Custom Views
│   └── OverlayView           # Canvas-based skeleton rendering
│
├── Utilities
│   └── AngleCalculator       # Mathematical angle calculations
│
└── Resources
    ├── layouts/              # XML layout files
    ├── drawables/            # Vector icons and graphics
    └── menu/                 # Menu resource files
```

---

## 🧮 Technical Implementation

### Pose Detection Algorithm

The app implements a sophisticated pose detection and analysis system:

1. **Camera Input Processing**
   - Front-facing camera capture via CameraX
   - Image mirroring for natural user experience
   - Real-time frame analysis at optimal FPS

2. **ML Kit Integration**
   ```java
   PoseDetectorOptions options = new PoseDetectorOptions.Builder()
       .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
       .build();
   poseDetector = PoseDetection.getClient(options);
   ```

3. **Coordinate Transformation**
   - Maps ML Kit coordinates to screen coordinates
   - Handles different camera resolutions and aspect ratios
   - Manual offset calibration for precise alignment

4. **Angle Calculation**
   ```
   Arm Elevation = angle between:
   - Vertical reference line (body axis)
   - Line from shoulder through elbow to wrist
   
   Target: 90° (arms horizontal at shoulder height)
   Tolerance: ±20° (70-110° acceptable range)
   ```

5. **Smoothing Algorithm**
   ```
   smoothed_angle = previous_angle × (1 - α) + current_angle × α
   where α (smoothing factor) = 0.3
   ```

### Exercise Validation Logic

**Lateral Arm Raises Exercise:**
- **Target Elevation**: 90° (horizontal at shoulder height)
- **Elevation Tolerance**: ±20° (user-friendly range)
- **Elbow Angle Target**: 180° (straight arms)
- **Elbow Tolerance**: ±40° (allows slight bend)

**Feedback States:**
- ✅ **Perfect Form**: Both arms within target range (green background)
- ⬆️ **Raise Arms**: Arms below target (red background, up arrows)
- ⬇️ **Lower Arms**: Arms above target (red background, down arrows)
- ⚠️ **Position Warning**: Arms not visible or body out of frame

---

## 🎯 Supported Exercises

### Current Implementation

**Lateral Arm Raises**
- **Target**: Arms horizontal at shoulder height (90° elevation)
- **Benefits**: Shoulder strength, deltoid development, posture improvement
- **Form Cues**: 
  - Start with arms at sides
  - Raise arms laterally to shoulder height
  - Keep elbows slightly bent
  - Control the movement
  - Hold at top position

### Planned Future Exercises

- Squats (knee angle tracking)
- Lunges (hip and knee alignment)
- Planks (body alignment)
- Shoulder presses (arm elevation + extension)
- Bicep curls (elbow angle tracking)

---

## 🔒 Privacy & Security

### Data Handling
- **No Video Recording**: Camera feed processed in real-time, not stored
- **No Image Upload**: All pose detection occurs on-device
- **Secure Authentication**: Passwords encrypted by Firebase
- **User Data**: Only email and display name stored in Firebase
- **No Analytics**: No user behavior tracking implemented

### Permissions Required
- **Camera**: Required for pose detection and exercise monitoring
- **Internet**: Required for Firebase authentication only

---

## 🐛 Known Limitations

1. **Single Exercise Type**: Currently supports only lateral arm raises
2. **Front Camera Only**: Optimized for front-facing camera use
3. **Lighting Dependency**: Works best in well-lit environments
4. **Device Orientation**: Portrait mode only (landscape not optimized)
5. **Full Body Requirement**: Best results when upper body fully visible
6. **Real-Time Processing**: Requires moderate to high-end device for smooth performance

---

## 🙏 Acknowledgments

- **Google ML Kit**: For powerful pose detection capabilities
- **Firebase**: For robust authentication infrastructure
- **Material Design**: For comprehensive UI components
- **Android Developer Community**: For extensive documentation and support
