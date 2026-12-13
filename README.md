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

- This research branch uses YouTube Music **9.42.52** as the available reference target, as requested.
- This is not a compatibility claim for 9.50.51.
- The main branch retains the original experimental 9.50.51 target.

## Development status

**Not yet functional. Do not install this branch as a patch.**

Release v1.0.0 is a template scaffold: its generated Morphe patch catalogue contains an empty `patches` array. It does not contain the requested feature.

The native route is better understood from the 9.42.52 decompilation notes: the playlist-filter action is an `aotp` protobuf extension on the `ajwo` command. YTM's `gez.h(ajwo, affd)` handler reads the playlist ID from that extension, creates `PlaylistFilterSearchInputFragment` (`ilc`), passes the ID as `playlist_id`, and opens the fragment. The fragment uses playlist-scoped filtering through `FEplaylist_filter_search`.

Morphe's `LithoButtonCommandFingerprint` is a promising interception point for preserving the header button layout. Morphe's `PlaylistPageFilter` already parses playlist IDs from page headers, but its capture is gated by Downloads' flyout-menu override; this feature needs an independent capture path. Morphe also has a `PhoneBrowseRequestCallsFingerprint` and phone-browse bridge, but a bare browse request is not a replacement for the native input fragment and its `aotp` command.

The exact Comments command fingerprint and generated protobuf extension construction still need to be recovered from the 9.42.52 DEX before feature code can be implemented safely. The full technical findings and implementation sequence are in [docs/REFERENCE-IMPLEMENTATION-9.42.52.md](docs/REFERENCE-IMPLEMENTATION-9.42.52.md).

Do not publish a release until the source contains a real registered patch, the generated catalogue is non-empty, the build succeeds, and the patched DEX confirms the intended hook and default-Off behavior.
