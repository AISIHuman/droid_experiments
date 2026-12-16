package com.example.newbcamerajava.camera2;

import static org.junit.Assert.assertEquals;

import android.view.Surface;

import org.junit.Test;

public class OrientationTest {

    @Test
    public void roundsToNearestRightAngle() {
        assertEquals(0, Orientation.roundToRightAngle(0));
        assertEquals(0, Orientation.roundToRightAngle(44));
        assertEquals(90, Orientation.roundToRightAngle(46));
        assertEquals(180, Orientation.roundToRightAngle(200));
        assertEquals(270, Orientation.roundToRightAngle(314));
        assertEquals(0, Orientation.roundToRightAngle(350)); // wraps 360 to 0
    }

    @Test
    public void backCameraAddsDeviceAngle() {
        // Typical back camera: sensor mounted at 90.
        assertEquals(90, Orientation.jpegOrientation(90, 0, false));
        assertEquals(180, Orientation.jpegOrientation(90, 90, false));
        assertEquals(270, Orientation.jpegOrientation(90, 180, false));
        assertEquals(0, Orientation.jpegOrientation(90, 270, false));
    }

    @Test
    public void frontCameraSubtractsDeviceAngle() {
        // Typical front camera: sensor mounted at 270.
        assertEquals(270, Orientation.jpegOrientation(270, 0, true));
        assertEquals(180, Orientation.jpegOrientation(270, 90, true));
        assertEquals(90, Orientation.jpegOrientation(270, 180, true));
        assertEquals(0, Orientation.jpegOrientation(270, 270, true));
    }

    @Test
    public void frontCameraWithSensorAt90() {
        // Some phones mount the front sensor at 90; the result must stay in 0..359.
        assertEquals(0, Orientation.jpegOrientation(90, 90, true));
        assertEquals(180, Orientation.jpegOrientation(90, 270, true));
    }

    @Test
    public void surfaceRotationToDegrees() {
        assertEquals(0, Orientation.surfaceRotationToDegrees(Surface.ROTATION_0));
        assertEquals(90, Orientation.surfaceRotationToDegrees(Surface.ROTATION_90));
        assertEquals(180, Orientation.surfaceRotationToDegrees(Surface.ROTATION_180));
        assertEquals(270, Orientation.surfaceRotationToDegrees(Surface.ROTATION_270));
    }
}
