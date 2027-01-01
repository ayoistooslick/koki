# Reminder and companion alert behaviour

## Alarm sound

The floating companion's bell is a bundled audio resource, not a network asset. It uses Android's alarm audio usage and alarm-volume stream. When the companion is enabled and visible, one due task starts a short alarm ring after a brief consolidation window. The sample plays once and the service caps the ring window at about five seconds; completing, snoozing, dismissing or deleting the last active due task can stop it sooner. The floating character's visible alert animation is the successful reminder acknowledgement.

The shared task action coordinator emits a clear event after completion, snooze, dismissal or deletion. The companion tracks all due IDs during the ring window, so clearing one task cannot silence an alarm while another due task remains. A suppressed attempt (silent mode, Do Not Disturb, gaming mode or disabled companion bell) clears the temporary batch so a later reminder slot can try again.

The normal task notification remains the fallback when the companion is not running or notification access is unavailable. The current looping bell is specifically owned by the floating companion service; this round does not claim that a looping alarm can survive force-stop or a killed service. Android OEM background restrictions and physical audio routing still require device testing.

## Edge docking

Koki already uses a user-enabled `SYSTEM_ALERT_WINDOW` overlay. Dragging the character flush to an edge persists a tucked placement with approximately 42% of the character window visible. Tapping the visible portion restores it; dragging it restores it under the finger. The saved edge and fractional position survive service recreation and display configuration changes.

This is intentionally not Android picture-in-picture. Android PiP is primarily a video playback multi-window feature, and its stash gesture is owned by the system. Koki's custom overlay provides the same useful edge-peek interaction for a character window without pretending that Koki is a video player. It does require the user to grant overlay permission, and it is hidden while gaming mode suppresses the companion.

## Character alert motion

The shared 3D and Canvas character renderers consume the same state and pose specification. Due and urgent states now use a larger vertical lift, stronger squash/stretch and faster playback. The state is still derived from real task state, not a timer or a decorative animation loop. Reduced-motion settings remain respected by the renderer.

## Platform references

- Android exact alarms: https://developer.android.com/develop/background-work/services/alarms
- Android urgent notifications and full-screen intent restrictions: https://developer.android.com/develop/ui/compose/notifications/create-notification
- Android PiP behaviour and edge stashing: https://developer.android.com/develop/ui/views/picture-in-picture
- Compose spring, tween and keyframe animation guidance: https://developer.android.com/develop/ui/compose/animation/quick-guide
- Android bundled font resources: https://developer.android.com/guide/topics/resources/font-resource

## Remaining device verification

- Listen to the bundled bell on a physical device and verify its duration is close to five seconds.
- Verify alarm-volume controls, silent/vibrate modes and Do Not Disturb on several Android versions.
- Verify that completing, snoozing, dismissing or deleting the last active due task stops the sound promptly.
- Verify that clearing one of multiple due tasks does not stop the sound for the others.
- Verify the edge-peek interaction with gesture navigation, cutouts, rotation and different display sizes.
- Verify the exaggerated alert poses in both the 3D renderer and Canvas fallback, including reduced-motion mode.
