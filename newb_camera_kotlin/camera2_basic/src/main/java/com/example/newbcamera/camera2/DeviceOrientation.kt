package com.example.newbcamera.camera2

import android.content.Context
import android.view.OrientationEventListener

/**
 * Remembers how the user is holding the phone: 0, 90, 180 or 270 degrees.
 * Uses the motion sensor, so it works even with the screen rotation locked.
 */
class DeviceOrientation(context: Context) {

    /** Latest angle, snapped to 0/90/180/270. */
    var degrees = 0
        private set

    private val listener = object : OrientationEventListener(context) {
        override fun onOrientationChanged(orientation: Int) {
            // UNKNOWN means the phone is lying flat; keep the last good value.
            if (orientation == ORIENTATION_UNKNOWN) return
            degrees = Orientation.roundToRightAngle(orientation)
        }
    }

    fun enable() = listener.enable()
    fun disable() = listener.disable()
}
