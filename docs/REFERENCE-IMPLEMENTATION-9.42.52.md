# YTM 9.42.52 reference implementation notes

This branch intentionally uses **YouTube Music 9.42.52** as the available reference target, as requested. It is not a compatibility claim for 9.50.51. The main branch's 9.50.51 target is unchanged.

## User-visible contract

- Preference: `Enable Search from the Playlist screen`
- Summary: `This will remove the comments button.`
- Default: `false`
- Off: leave the original Comments button and command untouched.
- On: replace only the playlist-header Comments action with YTM's native playlist-filter action.
- Do not change the overflow-menu action or player action buttons.

## Confirmed native route (9.42.52 reference)

The decompilation notes already recorded in the project identify the native route:

1. The native action is an `aotp` protobuf extension on the `ajwo` command.
2. YTM's handler `gez.h(ajwo, affd)` reads the playlist ID from that extension.
3. The handler creates `PlaylistFilterSearchInputFragment` (obfuscated type `ilc`), supplies the `playlist_id` argument, and opens the fragment.
4. The fragment performs playlist-scoped filtering using browse ID `FEplaylist_filter_search`.

**Important:** this is not equivalent to opening a global search screen or issuing a bare browse request. The native input fragment is responsible for the playlist-filter UI and request context. Do not replace it with a global search intent.

## Existing Morphe integration points

The upstream Morphe source has two useful building blocks:

- `LithoButtonCommandFingerprint` in `patches/src/main/kotlin/app/morphe/patches/youtube/interaction/ask/Fingerprints.kt` locates the command executor used by a tapped Litho button. The Ask Flyout Menu patch demonstrates how to intercept this executor and inspect/replace a command.
- `PlaylistPageFilter` in `extensions/music/src/main/java/app/morphe/extension/music/patches/components/PlaylistPageFilter.java` already parses playlist IDs from the `music_page_header.` component. However, its capture is currently gated by `DownloadsPatch.isFlyoutMenuOverridden()`; this feature must have an independent page-ID capture path rather than relying on Downloads being enabled.

Morphe's Android Auto patch also defines `PhoneBrowseRequestCallsFingerprint` in `patches/src/main/kotlin/app/morphe/patches/music/misc/androidauto/Fingerprints.kt`. Its corresponding `patchPhoneBrowseClient()` helper in `AndroidAutoPatch.kt` creates a phone browse request, sets its browse ID, initializes tracking, and sends it. This is useful reference code, but the browse bridge alone does not recreate the native input fragment or its `aotp` command.

## Implementation sequence

1. Add the preference with default Off and register one Morphe patch entry.
2. Add an independent playlist-page ID capture hook, scoped to playlist headers only.
3. Identify the playlist-header Comments command in the 9.42.52 target and intercept it at the Litho command executor. Do not match generic/player buttons by label alone.
4. When the preference is Off, pass the original command through byte-for-byte.
5. When On and a valid playlist ID is available, construct the native `ajwo` command with the `aotp` playlist-filter extension and let YTM's own command handler open `PlaylistFilterSearchInputFragment`.
6. If the command or playlist ID cannot be safely resolved, fail open to the original Comments action; never launch global search.
7. Build against 9.42.52, validate the generated Morphe catalogue contains exactly the registered patch, and inspect the patched DEX before creating a release.

## Remaining reverse-engineering item

The available reference notes establish the native handler and extension names, but do not yet include the exact generated extension descriptor/field-number construction or a verified fingerprint for the playlist-header Comments command. Those must be recovered from the 9.42.52 DEX before implementing command synthesis. Guessing either would risk a no-op button or a broken playlist header.

## Release policy

This branch is research work. Do not publish it as a working patch until the feature source exists, the Morphe patch catalogue is non-empty, the build succeeds, and the patched DEX checks confirm the intended hook and default-Off behavior.
