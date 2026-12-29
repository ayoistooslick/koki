# Koki Character Pack — concept v0.1

An original creature-companion direction for Koki. It uses a soft, warm fantasy-creature silhouette, leaf-like crest, amber ear-fins, large expressive eyes and a curled tail. It is inspired by the broad creature-companion language of monster-collecting games, but is not based on or intended to resemble any specific existing character or franchise.

## Files

- `svg/koki-master.svg` — canonical static character artwork.
- `svg/koki-idle.svg` — idle bob and blink animation.
- `svg/koki-alert.svg` — alert bounce with expanding signal ring.
- `svg/koki-happy.svg` — celebratory hop and sparkles.
- `svg/koki-sleep.svg` — quiet-hours idle with drifting z marks.

## Important implementation note

These are animated SVG prototypes, not production `.riv` files. They establish the character's silhouette, palette and initial motion language. For Android production, recreate/rig the approved character in Rive with bones/meshes, eye controls and a state machine. Do not use the SVG animations as a substitute for a properly rigged Rive character in the final app.

## Palette

- Warm cream: `#FFF1D9`
- Soft oat: `#F4D7AE`
- Deep outline: `#A9785E`
- Leaf signal: `#B8F36B`
- Leaf shadow: `#3D9B79`
- Warm ear: `#E98E69`
- Eye: `#24342F`

## Usage

The master SVG is self-contained. The animated SVG files reference `koki-master.svg` by relative path, so keep the files together. Preview in a modern browser. SVG animations may be disabled by some image viewers.

## Asset provenance

This initial pack was authored as original vector artwork and CSS/SVG animation in this workspace. No third-party character art, game franchise assets, stock GIFs, or external AI image API output is included. The free no-signup API researched for future concept exploration is documented in the project conversation; its availability and output consistency should be validated before depending on it.

## Next production pass

1. Review the silhouette and character personality.
2. Create a layered source illustration with independently movable parts.
3. Rig in Rive and author `idle`, `curious`, `alert`, `urgent`, `happy`, `sleep`, `tap`, and `snooze` state transitions.
4. Export the production `.riv` and preview renders.
5. Test at small overlay sizes (48–96 dp) for legibility.
