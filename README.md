# YouTube Music Playlist Navigation Search

A standalone Morphe patch project for YouTube Music.

## Planned feature

Replace the playlist header's **Comments** button with YouTube Music's native **Find in playlist** action when enabled.

### Planned setting

- **Enable Search from the Playlist screen**
- Description: **This will remove the comments button.**
- Default: **Off**

When disabled, the original Comments button must remain unchanged. When enabled, the replacement must invoke YouTube Music's playlist-scoped filtering action, not global search or a custom search screen. The existing overflow-menu action must remain untouched.

## Compatibility

- Development target: YouTube Music **9.50.51** (experimental).
- Exact APK-level compatibility and runtime behavior have not yet been verified.

## Development status

**Not yet functional.**

The repository currently has a successful template build and a generated Morphe bundle, but the generated `patches-list.json` contains an empty `patches` array. The bundle is therefore a project scaffold, not an installable feature patch. Do not install or rely on release v1.0.0 for the requested behavior.

The native route is now better understood from a decompilation of YouTube Music 9.42.52 (reference only, not the 9.50.51 target): the playlist-filter action is an `aotp` protobuf extension on the `ajwo` command. The app's `gez.h(ajwo, affd)` handler reads the playlist ID from that extension, creates `PlaylistFilterSearchInputFragment` (`ilc`), passes the ID as `playlist_id`, and opens the fragment. The fragment then uses playlist-scoped filtering through `FEplaylist_filter_search`.

Morphe also exposes a promising interception point for preserving the existing header button's layout: `LithoButtonCommandFingerprint` identifies the command executor used when a Litho button is tapped. The intended implementation path is to identify the playlist-header Comments command at that tap boundary and substitute the native `aotp` command using the current playlist ID. `PlaylistPageFilter` already captures the page playlist ID, but its current page capture is gated by Downloads' flyout-menu override. The new patch must register or provide its own reliable page-ID capture and must not alter player action buttons. The exact 9.50.51 command fingerprint and header-specific Comments marker are still unverified.

## Build

```bash
./gradlew :patches:buildAndroid
```

The Morphe bundle is generated under `patches/build/libs/`.
