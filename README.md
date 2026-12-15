# YouTube Music Playlist Navigation Search

A Morphe patch project targeting YouTube Music **9.50.51** (version code **95051240**, arm64-v8a).

## Intended behavior

- Adds a separate magnifying-glass **Find in playlist** button beside the existing playlist header actions.
- Opens YouTube Music's native playlist-filter-search route for the current playlist.
- Leaves the existing Share action visible by default.
- Provides Appearance settings to show/hide the Find in playlist button and, optionally, hide the playlist Share button.
- Does not replace Share or change playlist visibility.

## Compatibility

- YouTube Music: **9.50.51**
- Version code: **95051240**
- ABI: **arm64-v8a**
- Target APK SHA-256: `63d6a062fdc9913d36f2459b3adb47e6af75fa8f31c9531d03ca0c7ec161c7b5`

## Current release

The latest published package is [v1.2.1](https://github.com/viiktr/ytm-playlist-navigation-search/releases/tag/v1.2.1). Download [patches-1.2.1.mpp](https://github.com/viiktr/ytm-playlist-navigation-search/releases/download/v1.2.1/patches-1.2.1.mpp).

The build and MPP packaging succeeded. The patch remains **experimental and not yet device-verified**: successful compilation does not confirm that the button appears or that native playlist search opens correctly at runtime.

## Testing

1. Import the MPP into Morphe Manager and apply the patch to the matching YouTube Music version.
2. Confirm YouTube Music opens without a verifier crash.
3. Open one of your playlists and check for the separate Search icon beside the existing header actions.
4. Confirm Share remains visible by default.
5. Test the native playlist search route.

Please report whether the app opens and whether the Search icon appears; these are separate runtime checks.
