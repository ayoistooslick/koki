# Koki interface system

Koki is a small personal companion, not a project-management dashboard. Its interface should feel calm and considered, keep the next useful action obvious, and let the character add personality without making every surface decorative.

The first UI foundation pass is called **Field Notes**.

## Direction

- **Paper and ink:** warm, low-glare light surfaces and deep evergreen dark surfaces.
- **Forest, clay and ochre:** one dependable green action color, with clay and ochre reserved for secondary meaning and status.
- **Solid materials:** opaque cards, sheets and controls. No Liquid Glass, frosted controls, blur, translucent navigation layers or decorative gradients.
- **Character with restraint:** Koki is the expressive element. The surrounding UI should be quieter so the character and the task remain easy to read. When a task becomes due, the character deliberately breaks that calm with a strong alert animation.
- **Useful density:** the home screen surfaces a short day summary, the next task and the active task list. Detail and configuration live on their own screens.

## Color tokens

The values are defined in `ui/theme/KokiTheme.kt`. Components should use the semantic `KokiPalette` properties rather than inventing local colors.

| Role | Light | Dark | Use |
| --- | --- | --- | --- |
| Background | `#F4F1E8` | `#151B17` | Main canvas |
| Raised background | `#ECE8DE` | `#1B241D` | Subtle separation |
| Ink | `#202821` | `#F2F0E7` | Main text and icons |
| Muted ink | `#626C63` | `#B3BAAF` | Supporting copy |
| Primary | `#456A4F` | `#AFC39E` | Main actions and selected state |
| Secondary | `#B86B4D` | `#D18A68` | Personal / secondary emphasis |
| Warm status | `#C18D3A` | `#E3B765` | Warnings and warm metadata |
| Danger | `#B44E43` | `#FF8D7B` | Overdue and destructive state |
| Surface | `#FFFEFA` | `#202820` | Cards and sheets |
| Input | `#FFFDF8` | `#242D26` | Text input background |

Colors are not decoration. Danger is for a genuine problem or destructive action, warning is for a caution, and the primary color marks the main action or current selection. Keep text contrast high and never communicate task state by color alone.

## Typography

The foundation uses two roles:

- **Display:** the platform serif family for the greeting and large editorial headings.
- **Interface:** the platform sans-serif family for task titles, body copy, forms, labels, controls and settings.

This pairing gives Koki a distinct voice while keeping functional text familiar and legible. Weight and size establish hierarchy; labels remain readable and are not used as tiny decoration. Font scaling must continue to work with Android's system accessibility settings.

No remote or downloadable font is required. Koki remains network-permission-free and the design foundation adds no font or UI dependency. A bundled typeface can be evaluated separately once it has been checked on the actual target devices and licensed assets can be included with their notices.

## Layout and components

- Use the shared four-point spacing rhythm in `KokiSpacing`.
- Use `KokiShapes` for consistent, moderately rounded corners. Avoid making every control a capsule.
- Use `KokiPanel` for opaque grouped content. The old `GlassPanel` API remains temporarily as a compatibility wrapper, but it renders the same opaque material.
- Use solid primary buttons, outlined or filled secondary buttons, and 48 dp minimum interactive targets.
- Use the standard Material 3 bottom sheet and system navigation behaviour instead of floating glass docks.
- Keep task lists scannable: title first, due information next, notes only when present, then category and actions.
- Use stable keys for lazy task items and avoid introducing animated background effects or expensive work during scrolling.

## Home screen hierarchy

1. The top bar identifies Koki and exposes the companion's current state and Settings.
2. The greeting gives the screen a human time context.
3. The day overview shows open tasks, completions today and overdue tasks at a glance.
4. The character-led next-up panel connects Koki's expression to the real shared task state.
5. Active tasks are grouped by urgency: overdue, today and upcoming.
6. A solid bottom navigation strip provides Today, Add and History.

The dashboard is intentionally not a chart page. The numbers answer immediate questions and the task list remains the main content.

## Interaction and accessibility

- Keep touch targets at least 48 dp high or wide.
- Preserve semantic roles and meaningful content descriptions for icon-only controls.
- Do not use color as the only indication of due or error state.
- Respect Android system font scale and reduced-motion preferences.
- Use short transitions to establish navigation context, not perpetual motion.
- Keep controls visually distinct from their surrounding card and from disabled states.
- Keep destructive actions explicit and reversible where the existing task flow supports undo.

## Architectural boundaries

This is a presentation-layer change. It does not change Room entities, repositories, task coordinators, alarm scheduling, notification actions, permissions, foreground-service lifecycle, floating-window geometry or character-state policy. The local-only privacy model is preserved.

The UI foundation stays on the existing Jetpack Compose and Material 3 stack. It deliberately adds no dependency, backend, account flow, analytics or network access.

## Research and implementation references

These sources inform the implementation patterns. They are references for platform guidance and sample architecture, not visual templates to copy wholesale.

- [Material Design 3 in Compose](https://developer.android.com/develop/ui/compose/designsystems/material3): semantic color schemes, typography and shapes.
- [Material 3 accessibility](https://developer.android.com/develop/ui/compose/accessibility): accessible component behaviour and touch targets.
- [Now in Android](https://github.com/android/nowinandroid): Google's maintained sample app for modern Android UI and architecture patterns.
- [Android Architecture Samples](https://github.com/android/architecture-samples): separation of screen state, ViewModels, data flows and persistence.
- [Compose state hoisting](https://developer.android.com/develop/ui/compose/state-hoisting): keeping state close to where it is used and exposing events at the right boundary.
- [Compose performance best practices](https://developer.android.com/develop/ui/compose/performance/bestpractices): stable lazy-list keys and avoiding unnecessary recomposition work.
- [Compose typography and fonts](https://developer.android.com/develop/ui/compose/text/fonts): type roles, font families and bundled-font options.
