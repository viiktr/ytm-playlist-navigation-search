# Native YTM playlist-filter command: verified route details

Date: 2026-12-14

Baseline: public decompilation of YouTube Music 9.42.52, repository commit `92db0ece9613e6318075715b3b589d2ed201b219`.

## Confirmed command payload

The native playlist-filter route is not just a browse ID. It is an extension on the app's `ajwo` command message:

- Extension descriptor: `aotp.b`
- Extension field number: `1986`
- Payload message: `aotp`
- Playlist ID field: `aotp.c` (string)

The generated `aotp` class declares the extension using `newSingularGeneratedExtension(ajwo.a, ..., 1986, MESSAGE, aotp.class)`.

## Confirmed native command handler

`gez.h(ajwo command, affd host)`:

1. Requires the `aotp.b` extension to be present.
2. Reads the payload's `aotp.c` string.
3. Places that string into a Bundle under `playlist_id`.
4. Creates `ilc`, the native `PlaylistFilterSearchInputFragment`.
5. Replaces the current fragment in `R.id.fragment_container` and commits the fragment transaction.

The fragment tag/back-stack name is `goa.PLAYLIST_FILTER_SEARCH_INPUT.j`.

The callback wrapper `gwo` checks for the same extension and delegates to `gfp.h(command, host)`. This confirms the extension is the command discriminator for the native route.

## Native search data flow

The native fragment/data service uses the playlist's available video identifiers and builds a browse request whose browse ID is `FEplaylist_filter_search`. This is the playlist-scoped native search flow, not global search.

## What this establishes

The destination and command payload are now known on the 9.42.52 baseline. A future patch can construct the native command only if it can safely reach the existing YTM command executor (or its route handler) and supply the correct playlist ID.

## Remaining compatibility and integration blockers

This is not yet a production implementation:

1. The source above is 9.42.52, not the requested 9.50.51 target. The extension descriptor, handler class, fragment class, and executor path must be re-fingerprinted against 9.50.51.
2. The individual playlist header's Comments button component and its command are still not identified from the user's available Litho log.
3. Morphe's current YTM Litho hooks can observe/filter components, but the inspected button-proto hook exposes a getter, not a verified safe setter/replacement API for the command payload.
4. The current playlist ID capture code in Morphe is Downloads-gated and normalizes `VL` browse IDs. It must be independently captured and checked against the exact identifier expected by `aotp.c`.

Do not ship by merely opening `FEplaylist_filter_search` or by reusing the player action-bar Comments marker. Either would be an incomplete or mis-scoped implementation.
