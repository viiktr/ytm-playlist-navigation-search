# YouTube Music Playlist Header Search

A Morphe patch project targeting YouTube Music **9.50.51**.

## Intended behavior

Replace only the playlist header's **Share** action with a magnifying-glass **Search** action.

- The replacement uses YouTube Music's native playlist-filter-search route.
- The existing Appearance preference controls the replacement.
- When disabled, the original Share command and icon are restored.
- Comments, Download, Edit, overflow actions, and player controls are not targeted.
- The patch must not change playlist visibility or invoke the privacy-save action.

## Target APK

- YouTube Music: **9.50.51**
- Version code: **95051240**
- ABI: **arm64-v8a**
- SHA-256: `63d6a062fdc9913d36f2459b3adb47e6af75fa8f31c9531d03ca0c7ec161c7b5`

## 9.50.51 reverse-engineering findings

The exact target APK contains:

- Playlist header toolbar population in `Lhjj`.
- Individual action binding in `Ljcf.f(Ladyy, Lakdq)`.
- The primary tap command in the action model's `Lakdq.r` field. The native interaction listener dispatches this command.
- Playlist header navigation data in `Lhck`; its `b()` method exposes the browse identifier.
- Native playlist-filter route handler `Lhjg.g(Laknd, Lafuw)`.
- Native route object `Lisc`, whose `playlistId` is passed to the navigation service.
- Native endpoint extension `Laplu.b` on `Laknd`, extension number **1986**. Its payload contains the playlist ID in field **2**.
- Native fragment `PlaylistFilterSearchInputFragment` and browse route `FEplaylist_filter_search`.

The implementation substitutes the Share renderer's primary command before YouTube Music binds its own click listener. This keeps command dispatch inside YouTube Music rather than launching a separate screen or changing privacy directly.

## Development status

The `experiment/share-button-search-route` branch contains the first runtime implementation attempt:

1. Capture the playlist browse ID from the native header model.
2. Identify the Share renderer using its model/resource metadata.
3. Build and verify the native playlist-filter-search command through YouTube Music's protobuf extension registry.
4. Replace only the Share renderer's primary command while the Appearance switch is enabled.
5. Restore the original command on switch-off and rebind active header actions.
6. Apply a Search glyph to the existing action image view.

**This is an experimental implementation, not yet device-verified.** The next CI build must pass the patch fingerprints and produce a non-empty Morphe patch catalogue before its MPP is suitable for installation. Runtime identification of the Share renderer and the native route must still be confirmed on-device.
