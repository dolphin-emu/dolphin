# Dolphin Based

**An enhanced Dolphin Emulator fork focused on controller configuration, user interface improvements, graphics, shaders, and overall quality of life.**

Dolphin Based is an independent project built on the Dolphin Emulator codebase. Its goal is to make Dolphin easier to configure, more intuitive to use, and continually improve the experience across supported platforms.

The project is broader than any single feature. Controller automation is an initial priority, with interface and graphics improvements planned as the project develops.

## Vision

Build on Dolphin's established emulation capabilities while making everyday use simpler and more polished. Improve the experience without losing the flexibility and advanced features that make Dolphin powerful.

## Project goals

### Automatic controller configuration

Make controller setup as close to plug-and-play as possible.

- Detect built-in handheld controls and connected gamepads.
- Provide ready-to-use GameCube controller mappings.
- Configure emulated Wii Remote input and supported extensions more easily.
- Support Wii Remote configurations with Nunchuk and Classic Controller extensions.
- Remember controller preferences, including per-game overrides.
- Handle controller disconnection and reconnection reliably.
- Expand support to other Android handhelds, Xbox controllers, PlayStation controllers, and generic Bluetooth gamepads.

The initial target is the **Retroid Pocket Nova on Android**.

### User interface improvements

Improve navigation, presentation, and day-to-day usability.

- Modernise menus, navigation, and settings layouts.
- Make controller and graphics configuration easier to understand.
- Improve touchscreen interaction and handheld usability.
- Make common features easier to find while retaining access to advanced options.

### Graphics and shader improvements

Explore practical improvements to graphics configuration, shader handling, and visual presentation.

- Improve shader compilation, caching, and management where feasible.
- Investigate shader-related stutter and performance.
- Refine graphics settings and their presentation.
- Explore visual enhancements while maintaining compatibility and performance.

### General quality-of-life improvements

Continue improving the wider emulator experience through sensible defaults, clearer settings, platform-specific refinements, bug fixes, and usability enhancements.

## Development roadmap

The roadmap is iterative; priorities may change as implementation and testing progress.

| Stage | Focus |
| --- | --- |
| 1 | Establish the fork, development workflow, and reliable builds |
| 2 | Controller detection and automatic GameCube mapping |
| 3 | Wii Remote configuration and extension profiles |
| 4 | User interface and usability improvements |
| 5 | Graphics, shader, and performance improvements |
| 6 | Broader device support and ongoing refinements |

## Initial target platform

**Retroid Pocket Nova — Android**

The first implementation focus is reliable automatic configuration of the Nova's built-in controls. The architecture should be designed with additional Android handhelds and external controllers in mind.

## Development principles

- Preserve existing Dolphin functionality and game compatibility.
- Keep changes modular and maintainable.
- Prefer focused, reviewable changes over large unrelated rewrites.
- Test changes on target hardware where practical.
- Keep the fork maintainable alongside upstream Dolphin development.
- Avoid claiming support for features until they are implemented and tested.

## Project status

**Early development.** The goals above describe the project's direction; planned features are not necessarily implemented yet.

Dolphin Based is an independent community project and is not an official Dolphin Emulator release.

## Acknowledgements

Dolphin Based builds on the work of the Dolphin Emulator developers and contributors.

Upstream project: https://github.com/dolphin-emu/dolphin
