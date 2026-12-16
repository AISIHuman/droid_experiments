package com.example.newbcamera.camera2

import android.graphics.Matrix
import android.util.Size
import kotlin.math.max

/**
 * Builds the Matrix that makes a TextureView show the camera preview upright
 * and not squashed. CameraX's PreviewView does this for you; with Camera2 you
 * do it yourself.
 *
 * What the TextureView does by default:
 *  - It already turns the camera frame by the sensor orientation, so the frame
 *    is upright when the phone is in its natural (portrait) orientation.
 *  - It then stretches that frame to fill the whole view.
 *
 * So we have to: undo the stretch, turn the frame against the display
 * rotation, then scale it up to fill the view (cropping the edges).
 */
object PreviewTransform {

    fun build(
        viewWidth: Int,
        viewHeight: Int,
        previewSize: Size,       // camera buffer size, e.g. 1440x1080 (sensor is landscape)
        sensorOrientation: Int,  // 0, 90, 180 or 270
        displayDegrees: Int,     // 0, 90, 180 or 270
    ): Matrix {
        val matrix = Matrix()
        if (viewWidth == 0 || viewHeight == 0) return matrix

        val w = viewWidth.toFloat()
        val h = viewHeight.toFloat()
        val cx = w / 2f
        val cy = h / 2f

        // 1. Frame size as it looks with the phone in its natural orientation.
        //    A 90/270 sensor means width and height swap.
        val sensorSideways = sensorOrientation % 180 != 0
        val frameW = (if (sensorSideways) previewSize.height else previewSize.width).toFloat()
        val frameH = (if (sensorSideways) previewSize.width else previewSize.height).toFloat()

        // 2. Undo the stretch: shrink the view-sized picture back to the frame's real shape.
        matrix.postScale(frameW / w, frameH / h, cx, cy)

        // 3. Turn the picture against the display rotation so it stays upright.
        matrix.postRotate(-displayDegrees.toFloat(), cx, cy)

        // 4. After turning by 90/270 the frame is wider than tall (or the other way).
        val displaySideways = displayDegrees % 180 != 0
        val turnedW = if (displaySideways) frameH else frameW
        val turnedH = if (displaySideways) frameW else frameH

        // 5. Scale evenly until the frame covers the whole view ("center crop").
        val scale = max(w / turnedW, h / turnedH)
        matrix.postScale(scale, scale, cx, cy)
        return matrix
    }
}
