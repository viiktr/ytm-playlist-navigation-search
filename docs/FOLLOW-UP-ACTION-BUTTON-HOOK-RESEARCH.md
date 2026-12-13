# Follow-up investigation: action-button hook and CI result

Date: 2026-12-14

## Confirmed Morphe integration pattern

The upstream Morphe HideMusicActionButtonsPatch provides a concrete example of safely identifying and manipulating individual player action-bar buttons:

- It registers MusicActionButtonsFilter through the shared Litho filter API.
- It hooks MusicActionButtonsFilter->onLazilyConvertedElementLoaded.
- A patch-injected interface exposes the serialized protobuf buffer from a tree-node item.
- The extension class classifies buttons from their own endpoint markers and can remove a specific tree-node list item before Litho allocates the cell.
- In the player action bar, the Comments endpoint marker is music-comment-panel; the fallback icon marker is _text_bubble_.
- Generic button components are scoped to video_action_bar.e and the leaf |button.e path. This is specifically the player action bar, not evidence about the Comments button in an individual playlist page header.

This is useful implementation precedent, but it does not identify the playlist-header button. Reusing the player marker or filter would be unsafe: it could target the player Comments control rather than the playlist page control.

Source files inspected:
- patches/src/main/kotlin/app/morphe/patches/music/layout/buttons/action/HideMusicActionButtonsPatch.kt
- extensions/music/src/main/java/app/morphe/extension/music/patches/components/MusicActionButtonsFilter.java
- patches/src/main/kotlin/app/morphe/patches/shared/misc/litho/filter/LithoFilterPatch.kt

## What this establishes

1. A custom extension filter can be registered independently through Morphe's shared Litho filter framework; it need not depend on the Downloads patch just to observe Litho components.
2. Morphe's tree-node hook can inspect serialized component data and remove a matched tree-node item.
3. The inspected action-button implementation does not demonstrate how to replace a tree-node item with a different native button, nor how to create a valid playlist-header action element.
4. The known music-comment-panel marker is scoped to the player action bar in this implementation. It must not be treated as the playlist-header Comments command.

## CI result for research commit

Workflow run 49173203071 completed. Gradle compilation and patch generation succeeded (BUILD SUCCESSFUL), but the release workflow intentionally stopped because patches-list.json contains zero patches. Release, attestation, and final verification were skipped. Therefore this run is not a successful patch build or release; it confirms only that the documentation-only research branch compiles.

## Remaining blocker

The individual-playlist header still needs a capture that identifies:
- its Comments component path / accessibility identifier;
- its serialized endpoint or command payload;
- the playlist ID in that same page context;
- the exact native command dispatch path to open YTM's existing playlist-filter input fragment.

Do not implement a global Comments replacement or intercept generic button commands until these are proven. Preserve the user's requirement: replace only the Comments button on an individual playlist screen when the preference is enabled; leave it unchanged when disabled and preserve all other controls.