# YTM 9.42.52 reference implementation notes

This branch intentionally uses **YouTube Music 9.42.52** as the available reference target. It is not a compatibility claim for 9.50.51. The main branch's 9.50.51 target is unchanged.

## User-visible contract

- Preference: `Enable Search from the Playlist screen`
- Summary: `This will remove the comments button.`
- Default: `false`
- Off: leave the original Comments button and command untouched.
- On: replace only the playlist-header Comments action with YTM's native playlist-filter action.
- Do not change the overflow-menu action or player action buttons.

## Confirmed native route and protobuf shape

The publicly available YTM decompilation contains the exact generated-message definitions and handler for this route:

1. `aotp` is a generated protobuf message with one public string field, `c`.
2. Its static extension descriptor `aotp.b` is registered on `ajwo.a` with field number **1986** and message type `aotp`.
3. YTM's command handler `gez.h(ajwo, affd)` reads that extension, reads `aotp.c` as the playlist ID, puts it in the fragment arguments under `playlist_id`, creates `ilc` (`PlaylistFilterSearchInputFragment`), and opens it in the fragment container.
4. The native fragment/data-service path uses browse ID `FEplaylist_filter_search`. Its data service builds playlist-scoped request data from the selected playlist's video identifiers; this is not a global search.
5. The native command can therefore be described as an `ajwo` command carrying extension `aotp.b` whose payload has `c = playlistId`. The app's own command handler performs the navigation and native fragment setup.

This establishes the extension number and payload field that were previously unknown. It does **not** establish the exact Comments-button command fingerprint or prove that a proposed DEX hook is safe.

Reference source files in the public decompilation:
- `sources/defpackage/aotp.java`: extension registration (field 1986) and payload string field `c`.
- `sources/defpackage/ajwo.java`: command message.
- `sources/defpackage/gez.java`: `h(ajwo, affd)` native playlist-filter command handler.
- `sources/defpackage/ikv.java`: playlist-filter data-service request path.
- `sources/defpackage/ilc.java`: native input fragment.

## Existing Morphe integration points

The upstream Morphe source has two useful building blocks:

- `LithoButtonCommandFingerprint` in `patches/src/main/kotlin/app/morphe/patches/youtube/interaction/ask/Fingerprints.kt` locates the command executor used by a tapped Litho button. The Ask Flyout Menu patch demonstrates how to intercept this executor and inspect/replace a command.
- `PlaylistPageFilter` in `extensions/music/src/main/java/app/morphe/extension/music/patches/components/PlaylistPageFilter.java` already parses playlist IDs from the `music_page_header.` component. However, its capture is currently gated by `DownloadsPatch.isFlyoutMenuOverridden()`; this feature must have an independent page-ID capture path rather than relying on Downloads being enabled.

Morphe's Android Auto patch also defines `PhoneBrowseRequestCallsFingerprint` in `patches/src/main/kotlin/app/morphe/patches/music/misc/androidauto/Fingerprints.kt`. Its corresponding `patchPhoneBrowseClient()` helper in `AndroidAutoPatch.kt` creates a phone browse request, sets its browse ID, initializes tracking, and sends it. This is not needed to open the native filter input fragment: the native `aotp` command handler already performs that navigation. The fragment itself owns the subsequent playlist-scoped filter request.

## Implementation sequence

1. Add the preference with default Off and register one Morphe patch entry.
2. Add an independent playlist-page ID capture hook, scoped to playlist headers only.
3. Identify the playlist-header Comments command in the 9.42.52 target and intercept it at the Litho command executor. Do not match generic/player buttons by label alone.
4. When the preference is Off, pass the original command through byte-for-byte.
5. When On and a valid playlist ID is available, construct an `ajwo` command with extension `aotp.b` (field 1986) and payload `aotp.c = playlistId`; send it through YTM's existing command executor so YTM's own handler opens the native input fragment.
6. If the command or playlist ID cannot be safely resolved, fail open to the original Comments action; never launch global search.
7. Build against 9.42.52, validate the generated Morphe catalogue contains exactly the registered patch, and inspect the patched DEX before creating a release.

## Remaining reverse-engineering item

The native extension descriptor and payload field are now confirmed. The remaining blocker is a verified way to distinguish the playlist-header Comments command from other Litho button commands in the target APK, plus a verified playlist-ID capture hook that does not depend on Downloads. Until those are proven against the target DEX, wiring a replacement risks changing the wrong button or producing a command with stale/missing playlist context.

## Release policy

This branch is research work. Do not publish it as a working patch until the feature source exists, the Morphe patch catalogue is non-empty, the build succeeds, and the patched DEX checks confirm the intended hook and default-Off behavior.


## Additional upstream Morphe findings (checked 2026-12-14)

The current upstream Morphe source provides two more relevant references:

- `patches/src/main/kotlin/app/morphe/patches/music/misc/androidauto/Fingerprints.kt` defines `PhoneBrowseRequestCallsFingerprint`. It specifically matches a phone browse request sequence containing `FEplaylist_filter_search`, followed by setting the browse ID, initializing the request, and sending it. This independently confirms that YTM has a native phone-side playlist-filter browse path. It is not, by itself, the UI-opening action: the native `aotp` command handler remains the route that creates the input fragment.
- `patches/src/main/kotlin/app/morphe/patches/music/interaction/playlisttracktap/Fingerprints.kt` defines `CommandResolverFingerprint`, the generic resolver for commands dispatched after a tap, plus `WatchEndpointCommandBuilderFingerprint`. These are useful command-dispatch references, but they do not identify the playlist-header Comments button's command and must not be treated as that fingerprint.

A separate upstream YouTube (not YouTube Music) `PlaylistSearchPatch` adds a new playlist search menu item and uses a custom dialog/request/results sheet. That implementation is deliberately **not** suitable for this request: it adds a second button and custom search UI, while the requested behavior replaces the existing YTM Comments action and opens YTM's native filter fragment.

The integration boundary is therefore clearer, but the blocker remains: we still need the exact 9.42.52 Comments button command and a page-ID capture hook independent of Downloads. No runnable feature patch or catalogue entry has been added.


## Source-baseline provenance and current interception blocker

The reference APK analysis is reproducible against the public decompilation repository:

- Source: `https://github.com/mohamedbassem612/youtube-music-decompiled`
- Baseline: YouTube Music **9.42.52**, arm64-v8a.
- APK SHA-256 recorded by that repository: `9c38d63907362715f6172545bcb36f11ddbd45f014938626068016f06dcc3c56`.
- Decompiled source commit: `92db0ece9613e6318075715b3b589d2ed201b219`.
- The repository reports 170 JADX decompilation errors and explicitly notes that recovered Java is analysis-only, not buildable source.

This confirms that the native `aotp` route documented above is grounded in the same 9.42.52 APK baseline. It does **not** expose the playlist-header Comments button's command in a reliable, directly searchable form. A broad interception of every `ajwo` command would risk replacing unrelated playlist/player actions and is not acceptable.

The requested behavior remains strictly: replace the existing playlist-header Comments action in place with native playlist-scoped filtering; preference off preserves the original action. No extra search button, global search, or custom dialog is in scope.

The next safe implementation step is to identify the header's specific rendered component/action binding (or its unique command payload) in the target DEX, then fingerprint that exact call site. Until that is known, do not add a generic command resolver override or publish a bundle.
