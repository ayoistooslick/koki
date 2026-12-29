# Character

Koki is an original creature. No existing Pokémon or franchise assets are used.

Source concept: `app/src/main/assets/character/` (SVG prototypes + docs).

Palette:
- Warm cream #FFF1D9
- Soft oat #F4D7AE
- Deep outline #A9785E
- Leaf signal #B8F36B
- Leaf shadow #3D9B79
- Warm ear #E98E69
- Eye #24342F

Animation states: IDLE, CURIOUS, HAPPY, ALERT, URGENT, SLEEP, SAD, THINKING, GREETING, DRAGGING.

The runtime renderer is a Compose Canvas implementation. Rive integration point is isolated in the `:core:character` module; a `.riv` file can replace the renderer without app changes. Rive authoring requires the Rive editor; no paid dependency is required.
