package com.example.newbcamera.camera2

import android.view.Surface

/**
 * Rotation maths with no Android objects, so it can be unit tested on the JVM.
 *
 * Three rotations matter:
 *  - sensor orientation: how the camera chip is mounted (fixed, usually 90 back / 270 front)
 *  - display rotation:   how the screen UI is turned (Surface.ROTATION_*), used for the preview
 *  - device orientation: how the user holds the phone (OrientationEventListener), used for photos
 */
object Orientation {

    /** Surface.ROTATION_0/90/180/270 to degrees. */
    fun surfaceRotationToDegrees(rotation: Int): Int = when (rotation) {
        Surface.ROTATION_90 -> 90
        Surface.ROTATION_180 -> 180
        Surface.ROTATION_270 -> 270
        else -> 0
    }

    /**
     * Snap a raw OrientationEventListener angle (0..359) to 0, 90, 180 or 270.
     * Example: 44 -> 0, 46 -> 90, 350 -> 0.
     */
    fun roundToRightAngle(degrees: Int): Int = ((degrees + 45) / 90 * 90) % 360

    /**
     * How many degrees to turn the saved JPEG so it looks upright.
     * Formula from the CaptureRequest.JPEG_ORIENTATION docs.
     *
     * @param sensorDegrees camera SENSOR_ORIENTATION
     * @param deviceDegrees how the phone is held, already 0/90/180/270
     * @param isFront       the front camera turns the opposite way (it faces you)
     */
    fun jpegOrientation(sensorDegrees: Int, deviceDegrees: Int, isFront: Boolean): Int {
        val device = if (isFront) -deviceDegrees else deviceDegrees
        return (sensorDegrees + device + 360) % 360 // +360 keeps it positive
    }
}
