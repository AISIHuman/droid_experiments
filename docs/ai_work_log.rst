===========
AI Work Log
===========

Agents record their sessions here, newest first. This file is edited and
committed on the source branch (``trunk``), not in a worktree.


2026-12-16 newb_camera Java port (branch ``t3/newb-camera-examples``)
=====================================================================

- Renamed ``newb_camera/`` to ``newb_camera_kotlin/`` on the branch and
  added ``newb_camera_java/``: the same two apps in Java. Build, lint,
  tests and emulator check pass; see ``docs/newb_camera_java_worklog.rst``.
- Merged to ``trunk`` (ff) and pushed to gitea and GitHub. The user's
  manual rename copy was moved to ``var/newb_camera_kotlin.user-rename``
  (ignored, not deleted).


2026-12-16 newb_camera examples (branch ``t3/newb-camera-examples``)
=====================================================================

- Wrote ``docs/newb_camera_design.rst`` and ``docs/newb_camera_worklog.rst``
  for two learning apps (Camera2 and CameraX) in ``newb_camera/``.
- Design approved (minSdk 29, Views, emulator only). All 7 phases done on
  the branch: 13 commits, build + lint + 5 JVM tests pass, emulator
  results in ``docs/newb_camera_worklog.rst``.
- Merged to ``trunk`` (ff). Front camera in landscape still needs a
  real-phone check (emulator fake scene).
- Rewrote the author on all commits to the GitHub noreply address,
  force-pushed gitea, and pushed ``trunk`` to the new public repo
  ``github.com/AISIHuman/droid_experiments`` (remote ``github``).
  The old history is kept in branch ``backup/pre-author-rewrite``.


2026-12-16 home lab 2027 setup (branch ``t3/homelab-2027-setup``)
==================================================================

- Reviewed ``docs/home_lab_2027_design.rst`` and gave setup advice.
- No lab changes made and no files changed in the worktree.
- Waiting on the user for the hardware facts in the design's open
  questions (GPU, storage, M1 model, network) before a ``_phases``
  document is written.
