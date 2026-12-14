# YouTube Music Playlist Navigation Search

A standalone Morphe patch project for YouTube Music.

## Planned feature

Replace the playlist header's **Comments** button with YouTube Music's native **Find in playlist** action when enabled.

### Planned setting

- **Enable Search from the Playlist screen**
- Description: **This will remove the comments button.**
- Default: **Off**

When disabled, the original Comments button must remain unchanged. When enabled, the replacement must invoke YouTube Music's playlist-scoped filtering action, not global search or a custom search screen. The existing overflow-menu action and player controls must remain untouched.

## Target compatibility

- YouTube Music **9.50.51** (version code **95051240**, arm64-v8a).
- The uploaded target APK's SHA-256 matches the audit recorded in `docs/YTM-9.50.51-TOOLBAR-DEX-AUDIT.md`.
- Compatibility metadata is marked experimental.

## Development status

**Not yet functional. Do not install this branch as a feature patch.**

The repository currently has no registered feature patch implementation. Its generated Morphe patch catalogue is empty (`patches-list.json` contains `"patches": []`), so the existing v1.0.0 MPP is only a template scaffold and cannot provide playlist search.

The 9.50.51 APK contains the native playlist-filter route and its fragment. The playlist toolbar population method and a candidate Comments icon discriminator have also been identified. However, the exact YTM 9.50.51 command-execution path and a verified way to construct/dispatch the native playlist-filter command with the current playlist ID are not yet established. Those are required before the requested button can be safely replaced.

The current research branch updates the app compatibility target to 9.50.51 and records the DEX findings. That compatibility update is not a feature implementation and does not create a usable MPP.

Do not publish a release until a real Morphe patch is registered, the generated catalogue contains it, the build succeeds, and the patched DEX confirms the intended playlist-header-only hook and default-Off behavior.
