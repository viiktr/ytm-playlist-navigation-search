# YTM 9.50.51 native playlist-search route

Status: reverse-engineering evidence; not yet a functional Morphe patch.

## Confirmed native route

The native playlist search UI is an Android fragment, not a web or external search flow.

The decompiled implementation's navigation handler accepts a command carrying the playlist-filter-search endpoint. It:

1. Reads the playlist ID from the endpoint payload.
2. Places it in a Bundle under `playlist_id`.
3. Creates `PlaylistFilterSearchInputFragment`.
4. Sets the Bundle as fragment arguments.
5. Replaces the current fragment in the music fragment container.

The fragment reads the `playlist_id` argument, fetches `get_playlist_filter_search_metadata`, and uses the native `FEplaylist_filter_search` browse route for filtering.

Relevant implementation evidence from the decompiled YTM sources:
- `gez.h(ajwo, affd)`: extracts the playlist ID, constructs the fragment Bundle, and opens `ilc` (PlaylistFilterSearchInputFragment).
- `ilc.g()`: reads the playlist ID and starts metadata retrieval.
- `iky`'s search coroutine: creates the `FEplaylist_filter_search` browse request.
- `aotp.b`: protobuf extension carrying the playlist ID for the native playlist-filter-search command.

## Confirmed toolbar data flow

The playlist/page toolbar is populated from server-provided button protos:
- `hkq.d(heh)` clears the cached button list and collects server button entries from the page response.
- The collection unwraps the `ajnf` button proto from the `apji` wrapper.
- `hkq.b(Menu)` clears/replaces toolbar menu entries and iterates the cached list.
- Each entry is rendered through `hkr`, which retains the original button proto and wires its native interaction handling.

This corresponds to Morphe's upstream `ToolbarServerButtonsFingerprint` hook family (list check, menu clear, list iteration). The YTM 9.50.51 APK contains the matching toolbar population method identified during the local DEX audit.

## Remaining implementation requirement

The patch must identify the Comments entry by its actual button metadata, then replace only that entry's service command with the native playlist-filter-search command while preserving the page's playlist ID. All other entries and all player/overflow controls must remain unchanged.

The exact Comments discriminator and the safest immutable-protobuf replacement point are not yet proven. Do not treat this audit as a working patch or publish it as an installable feature until those are verified and the Morphe build produces a registered patch.
