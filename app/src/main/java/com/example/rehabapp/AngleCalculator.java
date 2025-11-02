package com.example.rehabapp;

import com.google.mlkit.vision.pose.PoseLandmark;

/**
 * Utility class for calculating angles from pose landmarks
 * Used for exercise form validation in rehabilitation app
 */
public class AngleCalculator {

    /**
     * Calculate angle at a joint (e.g., elbow angle)
     * Uses three points to determine the angle at the middle point
     *
     * @param firstPoint First landmark (e.g., shoulder)
     * @param midPoint Middle landmark - the vertex of the angle (e.g., elbow)
     * @param lastPoint Last landmark (e.g., wrist)
     * @return Angle in degrees (0-180)
     */
    public static double calculateAngle(PoseLandmark firstPoint,
                                        PoseLandmark midPoint,
                                        PoseLandmark lastPoint) {
        if (firstPoint == null || midPoint == null || lastPoint == null) {
            return 0.0;
        }

        // Get coordinates
        double x1 = firstPoint.getPosition().x;
        double y1 = firstPoint.getPosition().y;
        double x2 = midPoint.getPosition().x;
        double y2 = midPoint.getPosition().y;
        double x3 = lastPoint.getPosition().x;
        double y3 = lastPoint.getPosition().y;

        // Calculate angle using atan2
        double angle = Math.toDegrees(
                Math.atan2(y3 - y2, x3 - x2) - Math.atan2(y1 - y2, x1 - x2)
        );

        // Normalize to 0-180 range
        angle = Math.abs(angle);
        if (angle > 180) {
            angle = 360 - angle;
        }

        return angle;
    }

    /**
     * Calculate arm elevation for lateral raises
     * Measures angle from vertical (body axis) to arm
     *
     * @return 0° = arm down, 90° = arm horizontal, 180° = arm up
     */
    public static double calculateArmElevation(PoseLandmark shoulder,
                                               PoseLandmark elbow,
                                               PoseLandmark wrist) {
        if (shoulder == null || wrist == null) {
            return 0.0;
        }

        // Get positions
        float shoulderX = shoulder.getPosition().x;
        float shoulderY = shoulder.getPosition().y;
        float wristX = wrist.getPosition().x;
        float wristY = wrist.getPosition().y;

        // Calculate horizontal and vertical distances
        float horizontalDist = Math.abs(wristX - shoulderX);
        float verticalDist = shoulderY - wristY;  // Positive when wrist is ABOVE shoulder

        // Calculate angle from the downward vertical (arms at sides = 0°)
        // atan2(horizontal, vertical) gives angle from vertical axis
        double angleRad = Math.atan2(horizontalDist, -verticalDist);
        double angle = Math.toDegrees(angleRad);

        // Clamp to 0-180 range
        if (angle < 0) angle = 0;
        if (angle > 180) angle = 180;

        return angle;
    }

    /**
     * Check if angle is within target range
     */
    public static boolean isAngleInRange(double angle, double target, double tolerance) {
        return Math.abs(angle - target) <= tolerance;
    }
}