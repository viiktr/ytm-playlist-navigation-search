# YouTube Music Playlist Header Search

A Morphe patch project targeting YouTube Music **9.50.51**.

## Intended behavior

Add a separate magnifying-glass **Find in playlist** button beside the existing playlist header actions.

- The new button opens YouTube Music's native playlist-filter-search route.
- The existing Comments, Share, Download, Edit and overflow actions remain unchanged.
- The existing three-dot menu Search action remains available as a second entry point.
- The Appearance preference controls whether the additional button is shown.
- The action is created through YouTube Music's own toolbar renderer and command dispatcher.

## Target APK

- YouTube Music: **9.50.51**
- Version code: **95051240**
- ABI: **arm64-v8a**
- SHA-256: `63d6a062fdc9913d36f2459b3adb47e6af75fa8f31c9531d03ca0c7ec161c7b5`

## Target-version research

The exact target APK contains the playlist toolbar population and per-item binding methods:

- `Lhjj.c(Menu, List, boolean)` populates the toolbar.
- `Lhjj.b(Menu, Lakdq, Optional, int, int)` creates and binds an individual action.
- `Lakdq` is the server-rendered toolbar action model.
- The native playlist-filter route is handled by the app's `PlaylistFilterSearchEndpoint` command.
- The native fragment is `PlaylistFilterSearchInputFragment`, using the `FEplaylist_filter_search` route.

## Additive implementation

When the existing playlist Comments toolbar item is bound, the extension:

1. Clones its immutable action model rather than mutating the original.
2. Replaces the clone's primary command with a native playlist-filter-search command carrying the current playlist ID.
3. Changes the clone's icon to the Search glyph.
4. Passes the clone through the same `Lhjj.b(...)` native toolbar binder.
5. Leaves the original Comments item and all other toolbar/overflow items untouched.

The recursive binder call is guarded by the icon discriminator: the synthetic Search item is not treated as another Comments item.

## Status

This is an experimental implementation branch. The CI build must pass and the resulting MPP must be tested on YouTube Music 9.50.51 before the feature can be called working. Runtime assumptions around the target action proto, generated command fields and menu ordering still require validation on-device.
