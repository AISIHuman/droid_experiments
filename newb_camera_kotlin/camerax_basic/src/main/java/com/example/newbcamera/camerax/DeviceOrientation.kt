package com.example.newbcamera.camerax

import android.content.Context
import android.view.OrientationEventListener
import android.view.Surface

/**
 * Tells us how the user is holding the phone, as a Surface.ROTATION_* value.
 * CameraX uses this as ImageCapture.targetRotation so photos come out upright.
 * It uses the motion sensor, so it works even with the screen rotation locked.
 */
class DeviceOrientation(context: Context, private val onRotationChanged: (Int) -> Unit) {

    private val listener = object : OrientationEventListener(context) {
        override fun onOrientationChanged(orientation: Int) {
            // UNKNOWN means the phone is lying flat; keep the last good value.
            if (orientation == ORIENTATION_UNKNOWN) return

            // Phone angle (clockwise) -> the matching display rotation
            // (counter-clockwise), which is why 90 maps to ROTATION_270.
            val rotation = when (orientation) {
                in 45 until 135 -> Surface.ROTATION_270
                in 135 until 225 -> Surface.ROTATION_180
                in 225 until 315 -> Surface.ROTATION_90
                else -> Surface.ROTATION_0
            }
            onRotationChanged(rotation)
        }
    }

    fun enable() = listener.enable()
    fun disable() = listener.disable()
}
