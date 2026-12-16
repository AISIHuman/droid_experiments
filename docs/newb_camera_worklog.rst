===========================
newb_camera: Camera Worklog
===========================

:Design: ``docs/newb_camera_design.rst``
:Branch: ``t3/newb-camera-examples`` (from ``trunk``)
:Status: Done, waiting for user review before merge to ``trunk``

Each phase ends with ``./gradlew assembleDebug lint test`` passing.
Each commit is one logical unit and builds on its own.

Legend: ``[ ]`` to do, ``[x]`` done, ``[-]`` dropped.


Phase 1: Gradle project skeleton
================================

- [x] ``newb_camera/`` (now ``newb_camera_kotlin/``) root: ``settings.gradle.kts``, root
  ``build.gradle.kts``, ``gradle.properties``, Gradle wrapper,
  ``.gitignore``
- [x] ``camera2_basic`` module: manifest, empty ``MainActivity``,
  layout with ``TextureView`` and two buttons
- [x] ``camerax_basic`` module: same, with ``PreviewView``
- [x] Both apps build and launch to a blank screen


Phase 2: Camera2 preview
========================

- [x] ``MainActivity``: camera permission request
- [x] ``Camera2Controller``: background thread, pick back camera, pick
  preview size, open device, session, repeating preview
- [x] ``PreviewTransform``: matrix for display rotation and fill
- [x] Preview shows upright in portrait and landscape


Phase 3: Camera2 rotation and camera switch
===========================================

- [x] ``Orientation`` pure functions + JVM tests
- [x] ``DeviceOrientation`` listener
- [x] ``DisplayListener`` for the 90 to 270 flip
- [x] ``switchCamera()`` back / front


Phase 4: Camera2 photo capture
==============================

- [x] ``ImageReader`` output in the session
- [x] ``takePhoto()`` with ``JPEG_ORIENTATION``
- [x] ``PhotoSaver`` to ``Pictures/NewbCamera``


Phase 5: CameraX preview and camera switch
==========================================

- [x] CameraX dependencies
- [x] ``MainActivity`` permission request
- [x] ``CameraXController``: provider, ``Preview`` use case, bind,
  ``switchCamera()``


Phase 6: CameraX photo capture and rotation
===========================================

- [x] ``ImageCapture`` use case
- [x] ``DeviceOrientation`` setting ``targetRotation``
- [x] ``PhotoSaver`` output options, ``takePhoto()``


Phase 7: Docs and device check
==============================

- [x] ``newb_camera/README.rst`` (now ``newb_camera_kotlin/``): build, run, reading order for each app
- [x] Manual test table from the design, results recorded below
- [x] Any bugs found go in ``docs/bugs/``


Notes and changes from the design
=================================

- Camera2 callbacks run on the main thread, and only JPEG saving runs on a
  background thread. This removed the open/close race, so no Semaphore is
  needed. The design doc is updated.
- Kept the chosen lens across rotation (``onSaveInstanceState``) in both
  apps. Without it, rotating while on the front camera jumps back to the
  back camera.
- Both apps pad the button bar by the navigation-bar inset (target SDK 36
  draws edge to edge).
- Toolchain: Gradle 9.8.1, AGP 9.1.0 (built-in Kotlin), CameraX 1.6.2,
  compile/target SDK 36, JDK 21.
- No bugs found, so nothing went in ``docs/bugs/``.


Results
=======

``./gradlew assembleDebug lint test``: passes. Lint has only warnings
about newer versions and the missing launcher icon. 5 JVM tests pass.

Manual check on the emulator (Pixel_6_API_33; back camera = 3D virtual
scene, front camera = flat emulated scene). "Physical" rotation was done
with ``adb emu rotate``. Photos were checked in the Google Photos viewer,
which applies EXIF.

========================  ========================  ==========================
Case                      camera2_basic             camerax_basic
========================  ========================  ==========================
Back, portrait            preview ok, photo ok      photo rotation 90 ok
Back, landscape (270)     preview ok, photo ok      photo rotation 180 ok
Back, 270 to 90 flip      preview ok                not tested
Front, portrait           preview ok, photo ok      preview ok, rotation 270 ok
Front, landscape          same as CameraX (note)    same as Camera2 (note)
Rotation lock on          photo rotation 180 ok     photo rotation 180 ok
Deny permission           toast, no crash           toast, no crash
========================  ========================  ==========================

Camera2 photos were opened in the gallery and looked upright. CameraX
photos were checked by their saved rotation value only.

Photo rotation values written by both apps were the same in every pose
(back/portrait 90, back/landscape 180, front/landscape 180,
front/portrait 270). CameraX is Google's code, so this shows the
``Orientation.jpegOrientation`` maths matches it.

Note on front camera, landscape: the emulator's emulated front camera
draws a flat test scene and turns that scene with the emulated motion
sensor. In landscape its picture looks sideways in **both** apps, and
the Camera2 preview matched CameraX's ``PreviewView`` pixel for pixel. This
is the emulator's fake scene, not the app. Check it on a real phone
when one is available.
