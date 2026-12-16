===========================
newb_camera: Camera Worklog
===========================

:Design: ``docs/newb_camera_design.rst``
:Branch: ``t3/newb-camera-examples`` (from ``trunk``)
:Status: Not started, waiting for design approval

Each phase ends with ``./gradlew assembleDebug lint test`` passing.
Each commit is one logical unit and builds on its own.

Legend: ``[ ]`` to do, ``[x]`` done, ``[-]`` dropped.


Phase 1: Gradle project skeleton
================================

- [ ] ``newb_camera/`` root: ``settings.gradle.kts``, root
  ``build.gradle.kts``, ``gradle.properties``, Gradle wrapper,
  ``.gitignore``
- [ ] ``camera2_basic`` module: manifest, empty ``MainActivity``,
  layout with ``TextureView`` and two buttons
- [ ] ``camerax_basic`` module: same, with ``PreviewView``
- [ ] Both apps build and launch to a blank screen


Phase 2: Camera2 preview
========================

- [ ] ``MainActivity``: camera permission request
- [ ] ``Camera2Controller``: background thread, pick back camera, pick
  preview size, open device, session, repeating preview
- [ ] ``PreviewTransform``: matrix for display rotation and fill
- [ ] Preview shows upright in portrait and landscape


Phase 3: Camera2 rotation and camera switch
===========================================

- [ ] ``Orientation`` pure functions + JVM tests
- [ ] ``DeviceOrientation`` listener
- [ ] ``DisplayListener`` for the 90 to 270 flip
- [ ] ``switchCamera()`` back / front


Phase 4: Camera2 photo capture
==============================

- [ ] ``ImageReader`` output in the session
- [ ] ``takePhoto()`` with ``JPEG_ORIENTATION``
- [ ] ``PhotoSaver`` to ``Pictures/NewbCamera``


Phase 5: CameraX preview and camera switch
==========================================

- [ ] CameraX dependencies
- [ ] ``MainActivity`` permission request
- [ ] ``CameraXController``: provider, ``Preview`` use case, bind,
  ``switchCamera()``


Phase 6: CameraX photo capture and rotation
===========================================

- [ ] ``ImageCapture`` use case
- [ ] ``DeviceOrientation`` setting ``targetRotation``
- [ ] ``PhotoSaver`` output options, ``takePhoto()``


Phase 7: Docs and device check
==============================

- [ ] ``newb_camera/README.rst``: build, run, reading order for each app
- [ ] Manual test table from the design, results recorded below
- [ ] Any bugs found go in ``docs/bugs/``


Results
=======

(filled in during Phase 7)
