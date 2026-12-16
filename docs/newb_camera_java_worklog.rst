===================================
newb_camera_java: Java Port Worklog
===================================

:Design: ``docs/newb_camera_design.rst`` (section 10)
:Kotlin worklog: ``docs/newb_camera_worklog.rst``
:Branch: ``t3/newb-camera-examples``
:Status: Done, waiting for user review before merge to ``trunk``

One phase: port both Kotlin apps to Java, file for file.


Phase 1: Rename and port
========================

- [x] Rename ``newb_camera/`` to ``newb_camera_kotlin/``
- [x] ``newb_camera_java/``: Gradle wrapper and project files
- [x] ``camera2_basic``: ``Orientation``, ``PreviewTransform``,
  ``DeviceOrientation``, ``PhotoSaver``, ``OrientationTest``
- [x] ``camera2_basic``: ``Camera2Controller``, ``MainActivity``
- [x] ``camerax_basic``: ``CameraXController``, ``DeviceOrientation``,
  ``PhotoSaver``, ``MainActivity``
- [x] READMEs for both folders; design doc section 10
- [x] Build, lint, tests, emulator check


Results
=======

``./gradlew assembleDebug lint test`` passes in ``newb_camera_java``
(5 JVM tests). Each commit was also built on its own in a scratch
worktree. Lint warnings are the same as the Kotlin project's (newer
versions, missing launcher icon).

Emulator (Pixel_6_API_33, same poses as the Kotlin check):

==================  ================  ================
Pose                camera2_basic     camerax_basic
==================  ================  ================
Back, portrait      90                90
Back, landscape     180, preview ok   180, preview ok
Front, landscape    180               180
Front, portrait     270               270
==================  ================  ================

The numbers are the saved photo rotation, the same as the Kotlin apps in
every pose. Front camera in landscape still needs a real phone (see the
Kotlin worklog note on the emulator's fake front scene).
