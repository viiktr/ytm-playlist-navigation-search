# Independent YTM playlist-page ID capture design

Date: 2026-12-14

## New source-level finding

Morphe's current YouTube Music Downloads patch already contains a Litho filter that can identify the open playlist page:

- Runtime filter: `extensions/music/src/main/java/app/morphe/extension/music/patches/components/PlaylistPageFilter.java`
- Registration: `patches/src/main/kotlin/app/morphe/patches/music/interaction/downloads/DownloadsPatch.kt`

The filter recognizes `music_page_header.` and `music_blurred_background_header.`, then extracts a playlist ID from the serialized component buffer. It exposes `getPagePlaylistId()`.

However, its current implementation returns before inspecting any component unless `DownloadsPatch.isFlyoutMenuOverridden()` is true. That gate is tied to Downloads settings, not to this feature. Depending on the Downloads patch or forcing its override state would be an undesirable coupling and could change unrelated download-menu behavior.

## Better isolated design

A YTM-specific implementation can register its own Litho filter through the shared `addLithoFilter(...)` patch helper and use its own extension filter class:

1. Match the same page-header identifiers used by the existing filter.
2. Extract the page playlist ID from the page-header serialized buffer.
3. Store the ID only while the new feature is enabled, and clear it when leaving the playlist page.
4. Keep this filter independent of the Downloads patch and its settings.

The existing `PlaylistPageFilter` is a useful reference for the component identifiers, buffer parsing strategy, and playlist-ID validation. The new implementation should not copy its Downloads-specific gate or depend on its static page ID.

## What this solves and what it does not

This design gives the new patch an independent way to know which playlist page is open. It does **not** identify the Comments action, its tap command, or the native command executor for YTM 9.50.51.

The remaining critical target-version work is still:

- identify the exact individual-playlist header Comments component and its command;
- establish a 9.50.51-compatible way to suppress/replace only that component when enabled;
- dispatch the native playlist-filter command using the captured playlist ID;
- verify that the Comments action remains unchanged when disabled and that overflow/player controls are untouched.

## Release gate

This is an implementation design note, not a completed hook. Do not register a patch or publish a bundle based only on this finding.
