package com.example.rehabapp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import com.google.mlkit.vision.pose.Pose;
import com.google.mlkit.vision.pose.PoseLandmark;

import java.util.List;

public class OverlayView extends View {

    private Pose pose;
    private Paint pointPaint;
    private Paint linePaint;
    private Paint textPaint;
    private double leftArmAngle = 0;
    private double rightArmAngle = 0;
    private boolean showAngles = false;

    // Coordinate transformation variables
    private int imageWidth = 0;
    private int imageHeight = 0;
    private float scaleFactor = 1.0f;
    private float postScaleWidthOffset = 0f;
    private float postScaleHeightOffset = 0f;

    // Manual offset adjustments - tune these values to align skeleton
    private static final float MANUAL_X_OFFSET = 110f;  // Positive = shift right, Negative = shift left
    private static final float MANUAL_Y_OFFSET = 0f;  // Positive = shift down, Negative = shift up

    public OverlayView(Context context, AttributeSet attrs) {
        super(context, attrs);

        // Paint for drawing points (joints)
        pointPaint = new Paint();
        pointPaint.setColor(Color.GREEN);
        pointPaint.setStyle(Paint.Style.FILL);
        pointPaint.setStrokeWidth(15f);

        // Paint for drawing lines (bones)
        linePaint = new Paint();
        linePaint.setColor(Color.YELLOW);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(8f);

        // Paint for text
        textPaint = new Paint();
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(40f);
        textPaint.setStyle(Paint.Style.FILL);
    }

    public void setPose(Pose pose) {
        this.pose = pose;
        invalidate();
    }

    public void setArmAngles(double leftAngle, double rightAngle) {
        this.leftArmAngle = leftAngle;
        this.rightArmAngle = rightAngle;
        invalidate();
    }

    public void setShowAngles(boolean show) {
        this.showAngles = show;
        invalidate();
    }

    public void setImageSourceInfo(int imageWidth, int imageHeight) {
        this.imageWidth = imageWidth;
        this.imageHeight = imageHeight;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (pose == null) {
            return;
        }

        List<PoseLandmark> landmarks = pose.getAllPoseLandmarks();

        if (landmarks.isEmpty()) {
            return;
        }

        // Calculate scale and offset
        if (imageWidth > 0 && imageHeight > 0) {
            float viewAspectRatio = (float) getWidth() / getHeight();
            float imageAspectRatio = (float) imageWidth / imageHeight;

            if (viewAspectRatio > imageAspectRatio) {
                scaleFactor = (float) getHeight() / imageHeight;
                postScaleWidthOffset = (getWidth() - imageWidth * scaleFactor) / 2;
                postScaleHeightOffset = 0;
            } else {
                scaleFactor = (float) getWidth() / imageWidth;
                postScaleWidthOffset = 0;
                postScaleHeightOffset = (getHeight() - imageHeight * scaleFactor) / 2;
            }
        }

        // Flip canvas horizontally to un-mirror
        canvas.save();
        canvas.scale(-1, 1, getWidth() / 2f, getHeight() / 2f);

        // Draw skeleton connections
        drawLine(canvas, PoseLandmark.LEFT_SHOULDER, PoseLandmark.RIGHT_SHOULDER);
        drawLine(canvas, PoseLandmark.LEFT_SHOULDER, PoseLandmark.LEFT_ELBOW);
        drawLine(canvas, PoseLandmark.LEFT_ELBOW, PoseLandmark.LEFT_WRIST);
        drawLine(canvas, PoseLandmark.RIGHT_SHOULDER, PoseLandmark.RIGHT_ELBOW);
        drawLine(canvas, PoseLandmark.RIGHT_ELBOW, PoseLandmark.RIGHT_WRIST);
        drawLine(canvas, PoseLandmark.LEFT_SHOULDER, PoseLandmark.LEFT_HIP);
        drawLine(canvas, PoseLandmark.RIGHT_SHOULDER, PoseLandmark.RIGHT_HIP);
        drawLine(canvas, PoseLandmark.LEFT_HIP, PoseLandmark.RIGHT_HIP);
        drawLine(canvas, PoseLandmark.LEFT_HIP, PoseLandmark.LEFT_KNEE);
        drawLine(canvas, PoseLandmark.LEFT_KNEE, PoseLandmark.LEFT_ANKLE);
        drawLine(canvas, PoseLandmark.RIGHT_HIP, PoseLandmark.RIGHT_KNEE);
        drawLine(canvas, PoseLandmark.RIGHT_KNEE, PoseLandmark.RIGHT_ANKLE);

        // Draw landmark points
        for (PoseLandmark landmark : landmarks) {
            float x = translateX(landmark.getPosition().x);
            float y = translateY(landmark.getPosition().y);
            canvas.drawCircle(x, y, 10f, pointPaint);
        }

        // Draw angle text (if enabled)
        if (showAngles) {
            PoseLandmark leftShoulder = pose.getPoseLandmark(PoseLandmark.LEFT_SHOULDER);
            PoseLandmark rightShoulder = pose.getPoseLandmark(PoseLandmark.RIGHT_SHOULDER);

            if (leftShoulder != null && leftArmAngle > 0) {
                String leftText = String.format("%.0f°", leftArmAngle);
                float x = translateX(leftShoulder.getPosition().x);
                float y = translateY(leftShoulder.getPosition().y);
                canvas.drawText(leftText, x - 50, y - 30, textPaint);
            }

            if (rightShoulder != null && rightArmAngle > 0) {
                String rightText = String.format("%.0f°", rightArmAngle);
                float x = translateX(rightShoulder.getPosition().x);
                float y = translateY(rightShoulder.getPosition().y);
                canvas.drawText(rightText, x + 20, y - 30, textPaint);
            }
        }

        // Restore canvas state
        canvas.restore();
    }

    private void drawLine(Canvas canvas, int landmarkType1, int landmarkType2) {
        PoseLandmark landmark1 = pose.getPoseLandmark(landmarkType1);
        PoseLandmark landmark2 = pose.getPoseLandmark(landmarkType2);

        if (landmark1 != null && landmark2 != null) {
            float x1 = translateX(landmark1.getPosition().x);
            float y1 = translateY(landmark1.getPosition().y);
            float x2 = translateX(landmark2.getPosition().x);
            float y2 = translateY(landmark2.getPosition().y);

            canvas.drawLine(x1, y1, x2, y2, linePaint);
        }
    }

    private float translateX(float x) {
        return x * scaleFactor + postScaleWidthOffset + MANUAL_X_OFFSET;
    }

    private float translateY(float y) {
        return y * scaleFactor + postScaleHeightOffset + MANUAL_Y_OFFSET;
    }
}