# YouTube Music Playlist Navigation Search

A standalone Morphe patch project for YouTube Music.

## Feature

Adds the native **Find in playlist** action to the playlist header by replacing the Comments button when enabled.

### Settings

- **Enable Search from the Playlist screen**
- Description: **This will remove the comments button.**
- Default: **Off**

When disabled, the original Comments button remains unchanged. When enabled, the button should invoke YouTube Music's own playlist-scoped filtering/search action—not global search and not a custom search screen. The existing overflow-menu action must remain untouched.

## Compatibility

- YouTube Music **9.50.51** is the development target.
- The target is currently marked experimental until the exact app build has been compiled against and the native action verified.

## Development status

<badge>In development</badge>

The repository is initialized from the official Morphe patches template and is being converted into a dedicated YouTube Music patch project. The native playlist-filter browse request has been identified in Morphe's YouTube Music fingerprint catalogue as `FEplaylist_filter_search`. The remaining work is to connect that native request to the playlist-header action and preserve the original Comments behavior behind the setting.

No installable patch bundle or Morphe Manager source is published yet. A release will only be announced after a successful build, generated Manager metadata, and bundle validation.

## Add to Morphe Manager

The source link will be enabled once a distributable patch bundle and source metadata have been generated.

## Build

```bash
./gradlew :patches:buildAndroid
```

The Morphe bundle is generated under `patches/build/libs/`.
