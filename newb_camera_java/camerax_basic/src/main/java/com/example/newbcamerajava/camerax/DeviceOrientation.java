package com.example.newbcamerajava.camerax;

import android.content.Context;
import android.view.OrientationEventListener;
import android.view.Surface;

import java.util.function.IntConsumer;

/**
 * Tells us how the user is holding the phone, as a Surface.ROTATION_* value.
 * CameraX uses this as ImageCapture.targetRotation so photos come out upright.
 * It uses the motion sensor, so it works even with the screen rotation locked.
 */
public class DeviceOrientation {

    private final OrientationEventListener listener;

    public DeviceOrientation(Context context, IntConsumer onRotationChanged) {
        listener = new OrientationEventListener(context) {
            @Override
            public void onOrientationChanged(int orientation) {
                // UNKNOWN means the phone is lying flat; keep the last good value.
                if (orientation == ORIENTATION_UNKNOWN) return;

                // Phone angle (clockwise) -> the matching display rotation
                // (counter-clockwise), which is why 90 maps to ROTATION_270.
                int rotation;
                if (orientation >= 45 && orientation < 135) {
                    rotation = Surface.ROTATION_270;
                } else if (orientation >= 135 && orientation < 225) {
                    rotation = Surface.ROTATION_180;
                } else if (orientation >= 225 && orientation < 315) {
                    rotation = Surface.ROTATION_90;
                } else {
                    rotation = Surface.ROTATION_0;
                }
                onRotationChanged.accept(rotation);
            }
        };
    }

    public void enable() {
        listener.enable();
    }

    public void disable() {
        listener.disable();
    }
}
