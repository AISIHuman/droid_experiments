package com.example.newbcamerajava.camera2;

import android.graphics.Matrix;
import android.util.Size;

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
public final class PreviewTransform {

    private PreviewTransform() {} // only static helpers

    /**
     * @param previewSize       camera buffer size, e.g. 1440x1080 (sensor is landscape)
     * @param sensorOrientation 0, 90, 180 or 270
     * @param displayDegrees    0, 90, 180 or 270
     */
    public static Matrix build(int viewWidth, int viewHeight, Size previewSize,
                               int sensorOrientation, int displayDegrees) {
        Matrix matrix = new Matrix();
        if (viewWidth == 0 || viewHeight == 0) return matrix;

        float w = viewWidth;
        float h = viewHeight;
        float cx = w / 2f;
        float cy = h / 2f;

        // 1. Frame size as it looks with the phone in its natural orientation.
        //    A 90/270 sensor means width and height swap.
        boolean sensorSideways = sensorOrientation % 180 != 0;
        float frameW = sensorSideways ? previewSize.getHeight() : previewSize.getWidth();
        float frameH = sensorSideways ? previewSize.getWidth() : previewSize.getHeight();

        // 2. Undo the stretch: shrink the view-sized picture back to the frame's real shape.
        matrix.postScale(frameW / w, frameH / h, cx, cy);

        // 3. Turn the picture against the display rotation so it stays upright.
        matrix.postRotate(-displayDegrees, cx, cy);

        // 4. After turning by 90/270 the frame is wider than tall (or the other way).
        boolean displaySideways = displayDegrees % 180 != 0;
        float turnedW = displaySideways ? frameH : frameW;
        float turnedH = displaySideways ? frameW : frameH;

        // 5. Scale evenly until the frame covers the whole view ("center crop").
        float scale = Math.max(w / turnedW, h / turnedH);
        matrix.postScale(scale, scale, cx, cy);
        return matrix;
    }
}
