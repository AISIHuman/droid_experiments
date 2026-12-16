package com.example.newbcamerajava.camera2;

import android.content.Context;
import android.view.OrientationEventListener;

/**
 * Remembers how the user is holding the phone: 0, 90, 180 or 270 degrees.
 * Uses the motion sensor, so it works even with the screen rotation locked.
 */
public class DeviceOrientation {

    private int degrees = 0; // latest angle, snapped to 0/90/180/270
    private final OrientationEventListener listener;

    public DeviceOrientation(Context context) {
        listener = new OrientationEventListener(context) {
            @Override
            public void onOrientationChanged(int orientation) {
                // UNKNOWN means the phone is lying flat; keep the last good value.
                if (orientation == ORIENTATION_UNKNOWN) return;
                degrees = Orientation.roundToRightAngle(orientation);
            }
        };
    }

    public int getDegrees() {
        return degrees;
    }

    public void enable() {
        listener.enable();
    }

    public void disable() {
        listener.disable();
    }
}
