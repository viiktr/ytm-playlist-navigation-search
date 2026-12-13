# Upstream playlist-search implementation: applicability to YouTube Music

Date: 2026-12-14

## Finding

Morphe already contains a feature named **Playlist search**, but the implementation is in the **YouTube** patch family, not the YouTube Music patch family:

- Patch definition: `patches/src/main/kotlin/app/morphe/patches/youtube/interaction/playlistsearch/PlaylistSearchPatch.kt`
- Runtime extension: `extensions/youtube/src/main/java/app/morphe/extension/youtube/patches/PlaylistSearchPatch.java`
- Upstream source baseline inspected: `c564212082802fad67b60608d4615fbc3beea083`

This is useful reference code, but it is not a ready-made YTM patch and must not be copied as if it were compatible.

## What the upstream YouTube implementation actually does

1. Hooks YouTube's browse ID and stores the current playlist browse ID.
2. Treats browse IDs beginning with `VL` as playlist pages and derives the playlist ID from that value.
3. Adds a **second** item to the playlist page action bar, positioned before YouTube's existing search item.
4. Opens Morphe's own `SearchDialog` and `SearchResultsSheet`, then calls `PlaylistSearchRequest.fetch(...)`.

It does **not** replace a Comments button, does **not** open YouTube Music's native `PlaylistFilterSearchInputFragment`, and does **not** use YTM's `aotp` protobuf command.

## Why this matters for this project

The desired feature remains specifically for **YouTube Music**:

- Replace the Comments button on an individual playlist page in place.
- Keep the same action-bar slot; do not add a second search button.
- When enabled, invoke the existing native YTM playlist-scoped filter UI.
- When disabled, preserve the original Comments button.
- Preserve overflow and unrelated player controls.
- Target YTM 9.50.51.

The upstream YouTube patch proves that Morphe's YouTube-side navigation hooks and action-bar menu injection exist, but its class names, fingerprints, browse-ID convention, menu type, search request implementation, and custom results UI are app-specific. None of those establishes a matching hook in YouTube Music.

## Safe reuse boundary

Potentially reusable as design patterns only:

- A setting-gated runtime hook.
- Capturing a page-scoped playlist identifier.
- Updating an existing menu item only while a playlist page is active.
- Keeping the feature disabled by default.

Not reusable without YTM-specific proof:

- `addBrowseIdHook` and `addSearchResultsHook` from the YouTube patch family.
- The `VL` browse-ID prefix assumption.
- `ActionBarCreateMenuFingerprint`.
- `SearchDialog`, `SearchResultsSheet`, and `PlaylistSearchRequest`.
- The assumption that a menu item is the correct replacement target.

## Implementation gate still open

Before registering a YTM patch in `patches-list.json`, obtain target-version evidence for all of the following:

1. The Litho component representing **Comments on an individual YTM playlist page** (not the player action bar and not the Library playlist-list chip bar).
2. Its exact click command / endpoint or callback.
3. The playlist ID in the same page context.
4. A YTM 9.50.51-compatible command-executor or native-fragment dispatch hook.
5. A safe way to replace only that action while preserving the original when the preference is off.

The 9.42.52 decompilation research confirms the native route through the `aotp` extension on `ajwo`, field 1986, and the playlist ID payload `aotp.c`. That is reference evidence only; it is not proof of 9.50.51 compatibility.

## Release decision

Do not register a placeholder patch or publish an `.mpp` until the implementation gate above is satisfied. A documentation-only commit must not be described as a working patch or release.
