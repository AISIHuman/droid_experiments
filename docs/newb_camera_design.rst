==================================
newb_camera: Camera Examples Design
==================================

:Status: Approved 2026-12-16 (minSdk 29, Views, emulator-only testing)
:Branch: ``t3/newb-camera-examples``
:Worklog: ``docs/newb_camera_worklog.rst``


1. Goal
=======

Two small, readable Android camera apps that a newcomer can study,
copy, and reuse:

1. ``camera2_basic`` uses the **Camera2 API** directly.
2. ``camerax_basic`` uses **Jetpack CameraX**.

Both apps do the same three things, so they can be compared side by
side:

- Show a live preview.
- Switch between the back and the front camera.
- Take a photo that is saved the right way up, whichever way the phone
  is held, with either camera.

Non-goals (left out on purpose to avoid bloat): video recording, flash,
zoom, tap-to-focus, image analysis, Compose UI, dependency injection,
ViewModels, a shared library module, and custom error screens.


2. Ground rules for the code
============================

- **Kotlin**, Android Views with XML layouts. No Compose: it would add
  a second thing to learn on top of the camera APIs.
- **One class per job.** Each file does one thing, and the activity only
  wires buttons to those classes. A reader can lift one class into their
  own app.
- **Short comments** on each class and on each step that is not obvious
  (why a matrix is built, why a number is added to 360, and so on).
- **No shared module** between the two apps. Each app stands alone, so
  it can be copied out of the repo without pulling in the other one.
  The two apps repeat a little code; that is accepted.
- Only AndroidX core libraries, plus CameraX in the second app.


3. Project layout
=================

One Gradle project with two application modules::

    newb_camera_kotlin/           (newb_camera_java/ has the same layout,
                                  with .java files and package newbcamerajava)
      settings.gradle.kts         includes both modules
      build.gradle.kts            plugin versions only
      gradle.properties
      gradlew, gradle/wrapper/    Gradle wrapper
      README.rst                  how to build, run, and what to read first

      camera2_basic/
        build.gradle.kts
        src/main/AndroidManifest.xml
        src/main/res/layout/activity_main.xml
        src/main/java/com/example/newbcamera/camera2/
          MainActivity.kt         permission, buttons, lifecycle
          Camera2Controller.kt    open camera, preview session, capture
          PreviewTransform.kt     TextureView matrix for rotation and fit
          Orientation.kt          rotation maths (JPEG orientation)
          DeviceOrientation.kt    listens to how the phone is held
          PhotoSaver.kt           writes a JPEG to MediaStore
        src/test/java/.../OrientationTest.kt   JVM tests for the maths

      camerax_basic/
        build.gradle.kts
        src/main/AndroidManifest.xml
        src/main/res/layout/activity_main.xml
        src/main/java/com/example/newbcamera/camerax/
          MainActivity.kt         permission, buttons, lifecycle
          CameraXController.kt    bind preview + capture, switch lens
          DeviceOrientation.kt    updates ImageCapture target rotation
          PhotoSaver.kt           MediaStore output options

Package and module names can be changed by the reader with a find and
replace; nothing depends on them.


4. Shared app behaviour
=======================

Screen
------

A full-screen preview with two buttons along the bottom edge:
**Switch** and **Capture**. A ``Toast`` shows where the photo was saved
or why it failed.

Permission
----------

Only ``CAMERA`` is needed. The activity asks with the AndroidX
``ActivityResultContracts.RequestPermission`` contract. If the user says
no, a ``Toast`` explains and the preview stays empty.

Saving photos
-------------

Photos go to the shared gallery through ``MediaStore`` under
``Pictures/NewbCamera``. With ``minSdk 29`` no storage permission is
needed, which keeps the permission code to one call.

SDK levels
----------

- ``minSdk 29`` (Android 10): see above.
- ``compileSdk`` / ``targetSdk``: latest platform installed locally
  (36). Pinned in the module build files.

Lifecycle
---------

The activity opens the camera in ``onResume`` and releases it in
``onPause``. On rotation the activity is recreated (the Android default);
we do **not** use ``android:configChanges``, because the default is
what most real apps meet and it keeps the code honest.


5. Rotation: the core idea
==========================

Three different "rotations" are in play. Both apps comment on this in
the code.

1. **Sensor orientation**: how the camera sensor is mounted in the
   phone, fixed per camera (usually 90 for back, 270 for front).
2. **Display rotation**: how the screen's UI is turned
   (``Surface.ROTATION_0/90/180/270``). Matters for the *preview*.
3. **Device orientation**: how the user is physically holding the
   phone, in degrees, from ``OrientationEventListener``. Matters for the
   *saved photo*. It still works if the user has rotation lock on.

The front camera is a mirror: its preview is mirrored (like a mirror)
and its rotation is counted the other way.


6. Example 1: Camera2
=====================

Classes
-------

``MainActivity``
    Gets permission, holds the ``TextureView`` and buttons, and calls
    ``Camera2Controller.open()`` / ``close()`` from the lifecycle.

``Camera2Controller``
    Owns everything Camera2:

    - Camera2 callbacks run on the main thread (``context.mainExecutor``);
      one thread means open and close can never race. Only saving the
      JPEG runs on a background ``HandlerThread``. (Changed during the
      build from "all camera calls on a background thread", which needed
      a lock like Google's sample.)
    - Picks the camera id for the wanted ``LENS_FACING``.
    - Picks a preview size (the largest 4:3 size up to 1920 wide) and a
      JPEG size (the largest 4:3 size).
    - Opens the ``CameraDevice``, creates one ``CameraCaptureSession``
      with two outputs: the ``TextureView`` surface and an
      ``ImageReader`` (JPEG).
    - Starts a repeating preview request with continuous auto-focus.
    - ``takePhoto()``: sends a single still request with
      ``JPEG_ORIENTATION`` set, then hands the bytes to ``PhotoSaver``.
    - ``switchCamera()``: closes, flips the lens, opens again.

    To keep it short we skip the "lock focus, wait for AE precapture"
    state machine from Google's big sample. Continuous auto-focus and
    auto-exposure are good enough for a learning app; the code has a
    comment saying where that state machine would go.

``PreviewTransform``
    One function that builds the ``Matrix`` for the ``TextureView``:
    turns the preview for display rotation 90/270/180, and scales it so
    the picture fills the view without being squashed. This is the part
    of Camera2 that CameraX hides inside ``PreviewView``.

``Orientation``
    Pure functions, no Android framework calls, so they have JVM tests:

    - ``jpegOrientation(sensorDegrees, deviceDegrees, isFront)``, using
      the formula from the ``CaptureRequest.JPEG_ORIENTATION`` docs
      (round to 90, negate for front, add sensor, wrap at 360).
    - ``surfaceRotationToDegrees(rotation)``.

``DeviceOrientation``
    Thin wrapper on ``OrientationEventListener`` that keeps the latest
    device angle, rounded to 0/90/180/270.

``PhotoSaver``
    Writes a byte array to ``MediaStore`` and returns the ``Uri``.

Rotation handling in Camera2
----------------------------

- Preview, 0 to 90 or 90 to 0: the activity is recreated, so the
  controller reopens and ``PreviewTransform`` runs with the new display
  rotation.
- Preview, 90 to 270 (a straight flip): Android does **not** recreate
  the activity for this. A ``DisplayManager.DisplayListener`` catches it
  and reapplies ``PreviewTransform``. This is a classic Camera2 bug and
  the code calls it out.
- Saved photo: ``JPEG_ORIENTATION`` from ``Orientation.jpegOrientation``
  using the current ``DeviceOrientation`` and the camera's facing.
- Front camera preview mirroring is done by the camera framework on the
  ``SurfaceTexture``; we do not add our own flip. The saved JPEG is not
  mirrored (this is what most camera apps do).


7. Example 2: CameraX
=====================

Classes
-------

``MainActivity``
    Gets permission, holds the ``PreviewView`` and buttons, and passes
    itself (a ``LifecycleOwner``) to the controller.

``CameraXController``
    - Gets the ``ProcessCameraProvider``.
    - Builds one ``Preview`` and one ``ImageCapture`` use case.
    - ``bindToLifecycle`` with the current ``CameraSelector`` (back or
      front). CameraX opens and closes the camera with the lifecycle, so
      there is no ``open()`` / ``close()``.
    - ``switchCamera()``: flips the selector, ``unbindAll``, binds again.
    - ``takePhoto()``: ``ImageCapture.takePicture`` with
      ``OutputFileOptions`` from ``PhotoSaver``.

``DeviceOrientation``
    ``OrientationEventListener`` that turns degrees into a
    ``Surface.ROTATION_*`` value and sets
    ``imageCapture.targetRotation``. This is the approach the CameraX docs
    recommend, and it works with rotation lock on.

``PhotoSaver``
    Builds ``ImageCapture.OutputFileOptions`` pointing at ``MediaStore``.

Rotation handling in CameraX
----------------------------

- Preview: ``PreviewView`` handles display rotation, aspect fill, and
  front-camera mirroring. Nothing for us to do; the code says so.
- Saved photo: CameraX writes the right EXIF / pixel rotation from
  ``targetRotation``, which ``DeviceOrientation`` keeps up to date.

Dependencies: ``androidx.camera:camera-camera2``,
``camera-lifecycle``, ``camera-view`` (one stable version for all three).


8. Testing
==========

- ``./gradlew assembleDebug lint test`` must pass for both modules.
- JVM unit tests for ``Orientation`` in the Camera2 app (all four
  device angles × back/front, with sensor 90 and 270).
- Manual check on a real phone (preferred) or the emulator's virtual
  cameras, recorded in the worklog:

  ====================  ==========================================
  Case                  Expect
  ====================  ==========================================
  Back, portrait        Preview upright; photo upright
  Back, landscape L/R   Preview upright, not squashed; photo upright
  Back, 90 to 270 flip  Preview stays upright (DisplayListener)
  Front, all of above   Preview mirrored and upright; photo upright
  Rotation lock on      Preview stays portrait; photo still upright
  Deny permission       Toast; app does not crash
  ====================  ==========================================


9. Open questions for the user
==============================

1. ``minSdk 29`` OK? Going lower (e.g. 24) adds the old storage
   permission path to ``PhotoSaver``.
2. Views + XML OK, or do you want Jetpack Compose for the UI?
3. Package name ``com.example.newbcamera.*`` OK?
4. Is a test device available, or should the manual check be done on
   the emulator only?


10. Java version
================

Added 2026-12-16 at the user's request. ``newb_camera_kotlin/`` (renamed
from ``newb_camera/``) keeps the Kotlin apps; ``newb_camera_java/`` has the
same two apps in Java, with the same classes, comments and behaviour.

- Package and app id ``com.example.newbcamerajava.*``, app labels end in
  "(Java)", so both versions can be installed side by side.
- Dependencies are ``androidx.core:core`` and ``androidx.activity:activity``
  (not the ``-ktx`` versions).
- Callbacks use ``java.util.function.Consumer`` / ``IntConsumer`` instead
  of Kotlin lambdas, so no extra interfaces are needed.
- Camera2 calls that throw ``CameraAccessException`` are caught and logged
  where they happen.
- Gradle build files stay as ``.kts`` (the Android default).
