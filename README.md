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

The native route is now better understood from a decompilation of YouTube Music 9.42.52 (reference only, not the 9.50.51 target): the playlist-filter action is an `aotp` extension on the `ajwo` command, handled by the app's `gez.h(...)` route. That handler creates the native `PlaylistFilterSearchInputFragment` (`ilc`) with the `playlist_id` argument. The fragment uses the playlist's own item identifiers and `FEplaylist_filter_search` for filtering. This confirms the native screen and dispatch path; it does not yet prove the 9.50.51 obfuscated method mapping or the playlist-header Comments tile's serialized command. Those two points must be verified before an installable patch is published.

## Build

```bash
./gradlew :patches:buildAndroid
```

The Morphe bundle is generated under `patches/build/libs/`.
