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
}
