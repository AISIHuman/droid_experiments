================
newb_camera_java
================

Two small Android camera apps, written in Java, that do the same job in two ways:

- ``camera2_basic``: the Camera2 API, used directly.
- ``camerax_basic``: Jetpack CameraX.

Each app shows a preview, switches between back and front camera, and
saves a photo to ``Pictures/NewbCamera`` the right way up, whichever
way the phone is held. The two apps share no code, so you can copy
either one out on its own.

Design: ``../docs/newb_camera_design.rst``

The same apps in Kotlin: ``../newb_camera_kotlin``


Build and run
=============

Needs JDK 17+ and the Android SDK (platform 36). Point
``local.properties`` at your SDK (``sdk.dir=/path/to/android-sdk``),
or open the ``newb_camera_java`` folder in Android Studio.

::

    ./gradlew assembleDebug lint test
    adb install -r camera2_basic/build/outputs/apk/debug/camera2_basic-debug.apk
    adb install -r camerax_basic/build/outputs/apk/debug/camerax_basic-debug.apk

Minimum Android version: 10 (API 29).

The app code is plain Java. The Gradle build files are ``.kts``
(Gradle's Kotlin script format, the Android Studio default); you do not
need to write Kotlin to use them. The AndroidX libraries are written in
Kotlin, so the Kotlin standard library still ends up inside the APK.


What to read, in order
======================

Start with CameraX: it is shorter, and it shows what the camera needs
to do before you see how much Camera2 makes you do by hand.

camerax_basic (``src/main/java/com/example/newbcamerajava/camerax/``)
-----------------------------------------------------------------

1. ``MainActivity.java``: permission and buttons.
2. ``CameraXController.java``: the Preview and ImageCapture use cases,
   binding them to the lifecycle, and switching lens.
3. ``DeviceOrientation.java``: keeps ``ImageCapture.targetRotation`` in
   step with how the phone is held.
4. ``PhotoSaver.java``: where the photo is saved.

camera2_basic (``src/main/java/com/example/newbcamerajava/camera2/``)
-----------------------------------------------------------------

1. ``MainActivity.java``: permission, buttons, open and close with the
   lifecycle, and the display listener for 90 to 270 flips.
2. ``Camera2Controller.java``: pick camera, open it, create the session,
   start the preview, take a photo. Read it top to bottom.
3. ``Orientation.java``: the rotation maths (with tests in
   ``src/test``).
4. ``PreviewTransform.java``: the TextureView matrix that keeps the
   preview upright and unsquashed. CameraX's PreviewView hides this.
5. ``DeviceOrientation.java`` and ``PhotoSaver.java``: small helpers.


The rotation idea in one paragraph
==================================

The camera sensor is mounted sideways in the phone (sensor orientation,
usually 90 for back and 270 for front). The **preview** must be turned
against the *display* rotation. The **saved photo** must be turned by
the sensor orientation plus how the user *holds* the phone (from the
motion sensor, which still works when rotation is locked). The front
camera faces you, so its rotation is counted the other way.


Left out on purpose
===================

Video, flash, zoom, tap to focus, image analysis, Compose. In
``camera2_basic`` the focus lock and exposure "precapture" step before
a photo is skipped; the code marks where it would go.
