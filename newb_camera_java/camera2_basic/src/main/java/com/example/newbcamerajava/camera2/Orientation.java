package com.example.newbcamerajava.camera2;

import android.view.Surface;

/**
 * Rotation maths with no Android objects, so it can be unit tested on the JVM.
 *
 * Three rotations matter:
 *  - sensor orientation: how the camera chip is mounted (fixed, usually 90 back / 270 front)
 *  - display rotation:   how the screen UI is turned (Surface.ROTATION_*), used for the preview
 *  - device orientation: how the user holds the phone (OrientationEventListener), used for photos
 */
public final class Orientation {

    private Orientation() {} // only static helpers

    /** Surface.ROTATION_0/90/180/270 to degrees. */
    public static int surfaceRotationToDegrees(int rotation) {
        switch (rotation) {
            case Surface.ROTATION_90: return 90;
            case Surface.ROTATION_180: return 180;
            case Surface.ROTATION_270: return 270;
            default: return 0;
        }
    }

    /**
     * Snap a raw OrientationEventListener angle (0..359) to 0, 90, 180 or 270.
     * Example: 44 -> 0, 46 -> 90, 350 -> 0.
     */
    public static int roundToRightAngle(int degrees) {
        return ((degrees + 45) / 90 * 90) % 360;
    }

    /**
     * How many degrees to turn the saved JPEG so it looks upright.
     * Formula from the CaptureRequest.JPEG_ORIENTATION docs.
     *
     * @param sensorDegrees camera SENSOR_ORIENTATION
     * @param deviceDegrees how the phone is held, already 0/90/180/270
     * @param isFront       the front camera turns the opposite way (it faces you)
     */
    public static int jpegOrientation(int sensorDegrees, int deviceDegrees, boolean isFront) {
        int device = isFront ? -deviceDegrees : deviceDegrees;
        return (sensorDegrees + device + 360) % 360; // +360 keeps it positive
    }
}
