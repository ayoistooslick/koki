# Character

Koki is an original creature. No existing characters, franchise assets or third-party artwork are used.

## Design

- Warm cream body with a soft radial light and rim highlight.
- Two leaf-shaped crest leaves in signal lime that perk up when alert and droop when sad or sleeping.
- Glossy dark eyes with double highlights, blinking, eyebrow changes and directional looking.
- Coral cheeks, expressive mouth (gentle smile, open happy mouth with tongue, frown, small "o"), small arms and feet.
- Accent colours: lime `#B8F36B`, teal `#5EEAD4`, coral `#FF8A74`, warm amber, deep ink eyes `#22332F`.

## States

The renderer reacts to ten states from `KokiCharacterState`:

| State | Pose and signals |
| --- | --- |
| `IDLE` | Gentle breathing bob, slow blinks, soft smile, swaying leaves |
| `CURIOUS` | Head tilt, eyes look to the side, one brow raised, partial open mouth |
| `HAPPY` | Bounce, raised arms, happy closed-eye arcs, open smile, sparkles |
| `ALERT` | Lift, raised brows, wide eyes, single alert ring, lime exclamation badge |
| `URGENT` | Higher lift, quick shake, wide eyes, two pulsing coral rings, coral exclamation badge |
| `SLEEP` | Drooped leaves, closed eyes, lowered body, floating Z letters |
| `SAD` | Drooped leaves, frown, lowered body, tilted head |
| `THINKING` | Tilt toward a thought, eyes up, flat mouth, rising thought dots |
| `GREETING` | Happy bounce, waving arm, closed-eye arcs, sparkles |
| `DRAGGING` | Stretched body, raised waving arms, wide eyes, sweat drop |

## Motion and feedback

- State changes use spring transitions for lift, tilt, scale, arms, brows, eyes and mouth.
- Continuous loops: breathing/squash, leaf sway, blinking (every ~4.3 s) and state-specific motion.
- Tap feedback: quick squash-and-stretch pulse (used in the app hero panel).
- `intensity` (0..1 from the Animation intensity setting) scales all motion in both the app and the floating companion.
- Every state remains distinguishable at 0% intensity through pose and expression.

## Implementation

- Renderer: `core/character/src/main/java/com/koki/character/KokiCharacter.kt`, a Compose Canvas drawing. No paid dependencies, no licence restrictions, scales to all densities, works without network.
- The app depends only on `KokiCharacter` and `KokiCharacterState`, so a Rive `.riv` animation can replace the renderer inside `:core:character` later without changing app logic. Rive authoring requires the Rive editor; no paid plan is required for runtime playback.
- Brand mark (`KokiMark`) and launcher icon reuse the same leaf-crest face identity.
- Earlier vector prototypes remain in `app/src/main/assets/character/` for provenance.
