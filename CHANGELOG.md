# Koki 1.3.0 — Recognizable 3D Koki, stable companion and refined interface

Koki 1.3.0 is a complete overhaul of the character, the floating companion, the task panel and the visual system.

## Direct download

- **APK:** `Koki-1.3.0-Android.apk` (attached to this release)
- **Checksum:** `Koki-1.3.0-Android.apk.sha256` (verify with `sha256sum -c Koki-1.3.0-Android.apk.sha256`)

## What changed

### A recognizable, expressive 3D Koki
- Redesigned the original Koki model with a cream face, bright leaf crest, large eyes, cheeks and a rounded body. The generated glTF asset has 7,108 vertices, 12,832 triangles, 18 joints, 9 PBR materials and 12 animation clips.
- Replaced SceneView with a direct Filament 1.56 renderer that draws into a `TextureView`. This is safe inside a circular overlay window and shares one renderer configuration between the app and the floating companion.
- Added real facial and body states: idle, curious, happy, greeting, thinking, sleeping, sad, alert, angry, urgent, dragging and completed.
- The Compose Canvas Koki is kept as an automatic fallback and now matches the 3D design and all twelve states.

### Shared, task-derived state
- Added `KokiStatePolicy` and `KokiStateCoordinator`. Both the in-app character and the floating companion read one shared controller.
- An overdue task makes Koki angry/displeased, a task due within ten minutes shows an alert expression, and a task due within a day makes Koki curious. Completing, snoozing, rescheduling or deleting a task updates both surfaces immediately.

### Floating companion reliability
- The companion is a circular 1:1 window sized in three options (Compact, Standard, Large) and starts at a saved edge: Left, Right or Top.
- Top placement uses the real display cutout and system bar insets, so Koki sits below the status bar or camera cutout.
- Drag with safe-frame clamping, snap to Left/Right/Top, and optional edge tuck. A tucked Koki keeps a visible handle at the edge; tap it to restore.
- Position, edge and tuck state persist and restore across rotation, display size changes and process recreation.
- Single-window guards prevent duplicates and leaks. The service stops cleanly when display-over-other-apps access is revoked and restarts when it is granted again.
- Touches are fully guarded so a bad gesture cannot crash the app or make Koki disappear. While a game is in front, the window is hidden and restored afterwards.

### Complete floating task panel
- Opaque, readable panel with the same task data as the app: view overdue and upcoming tasks, create tasks, edit title, notes and due date/time, complete, snooze, delete with confirmation and undo, and open the full app.
- Reuses the existing Room repository and `TaskActionCoordinator`, so every change is reflected in the app, widget, alarms and history.

### Independent companion bell
- Sharp bell with its own on/off switch, volume and once/every policy, separate from the notification sound.
- `BellArbiter` consolidates simultaneous due alerts into one ring, cancels the ring if every task is handled before the short window closes, and suppresses the bell for silent mode, Do Not Disturb and Gaming mode.

### Refined interface
- Reworked the design system around opaque content surfaces and one translucent glass layer for controls and navigation, instead of glass on top of glass. This follows current iOS 27 / Liquid Glass principles translated to native Android.
- New ink/forest and paper/sage palettes, a stronger typographic scale with no thin weights, concentric radii, calmer static ambient background (paints once, saving battery) and the redesigned Koki brand mark.
- Added motion tokens and system reduced-motion support for screen transitions. Every control has at least a 48 dp touch target.
- Settings now includes start position, companion size, tuck-at-edge, companion bell and reset position. Version display comes from the real build version.

### Testing and delivery
- Added unit tests for companion geometry (insets, cutouts, rotation, drag clamping, snapping, tuck/restore), the bell policy and arbiter, and the shared state policy.
- Added real instrumentation tests that drive onboarding, task create/edit/delete, the floating companion window, panel CRUD with delete/undo, repeated drags, edge tuck/restore, overlay permission denial, duplicate-window checks, shared task state and real reminder notifications with actions.
- GitHub Actions now runs unit tests, builds debug and instrumentation APKs, boots real Android emulators (API 34 and API 35, normal, cutout and small-screen configurations), installs the real APKs and runs the instrumentation suite. The release workflow installs, launches and smoke-checks the signed release APK on an emulator before publishing.

## Signing and installation
- Signed with the permanent release key stored in GitHub repository secrets (`KOKI_KEYSTORE_BASE64`, `KOKI_KEYSTORE_PASSWORD`, `KOKI_KEY_ALIAS`, `KOKI_KEY_PASSWORD`).
- Users on 1.2.0 can update in place. Users still on 1.1.0 must uninstall it first because its temporary key differs.

---

# Koki 1.2.0 — Real-time 3D companion

Koki 1.2.0 upgrades the companion to a real-time 3D character and stabilises the floating companion, alerting, panel, shared state and release signing.

## Direct download

- **APK:** `Koki-1.2.0-Android.apk` (attached to this release)
- **Checksum:** `Koki-1.2.0-Android.apk.sha256` (verify with `sha256sum -c Koki-1.2.0-Android.apk.sha256`)

## What changed

### Real-time 3D character
- Replaced the flat Canvas-only character in the app and overlay with a SceneView/Filament GLB character when 3D is available, keeping the Canvas renderer as a fallback.
- Added a rigged original Koki model with skeletal animation and one clip per character state.
- Shared character state between app and overlay through `KokiStateController`.

### Floating companion stability
- Compact circular 1:1 companion window with a stable touch pipeline using raw screen coordinates.
- Drag, snap, restore and rotation handling are guarded against repeated add/remove and recreation.
- Circular overlay and opaque premium task panel.

### Alerting
- Optional companion bell with volume control, once/every policy, DND/silent/gaming suppression and alert consolidation.
- Shared alert state keeps the app and overlay in sync.

### Signing
- v1.1.0 used a temporary debug-type key and its private key is not recoverable.
- v1.2.0 introduces a permanent release identity stored in GitHub secrets; future releases use it.
- Existing users must uninstall v1.1.0 before installing v1.2.0 because the signing identity changed.

## Signing and installation
- The APK is signed with the new permanent release key.
- Uninstall any CI-built 1.1.0 artifact first if Android reports a signature conflict.

---

# Koki 1.1.0 — Complete product overhaul

Koki 1.1.0 is a full rebuild of the app after physical-device testing of 1.0.0 showed missing permissions, a non-working companion, unreliable task actions and an unfinished interface.

---
