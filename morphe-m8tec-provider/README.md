# Apple (m8tec) animated artwork provider — Morphe integration

This branch holds the provider adapter and integration work for adding **Apple (m8tec)**
as a separate source in Morphe's existing YouTube Music **Animated artwork** patch.

## Source API verified from m8tec's upstream implementation

- Base URL: `https://artwork.m8tec.top`
- Endpoint: `GET /api/v1/artwork/search`
- Required query parameters: `artist`, `album`
- Optional query parameter: `title`
- Successful JSON fields: `url`, `url_tall`, `artist`, `album`, `isCached`
- `url` and `url_tall` are HLS playlist URLs; HTTP 404 means no animated artwork.

The API requires artist and album, so the integration must wait for album metadata
and retry after the album is populated. The adapter returns the square `url`, then
Morphe's existing HLS variant resolver/downloader and MP4 cache can be reused.

## Intended source integration

In Morphe's upstream source:

1. Add `M8TEC("_m8tec")` to `AnimatedArtworkPatch.ArtworkSource`.
2. Add `Settings.M8TEC_ARTWORK` and include it in the master ENABLED and fullscreen
   preference dependencies.
3. Add a visible switch to the existing Animated artwork preference screen.
4. Add M8tec to `ANIMATED_ARTWORK_PRIORITY`'s enum options.
5. Dispatch M8TEC to `M8tecArtworkCatalog.findMotionArtwork(song.artist, song.album, song.title)`.
6. Feed the returned playlist URL through `HlsDownloader.getVariantUrls()` and the
   existing square artwork downloader, preserving Apple Music's display mode.
7. Give M8tec a distinct cache suffix so it cannot collide with Apple Music files.

The existing Apple Music provider remains unchanged.

## Current status

The adapter is committed as a source-integration component. It is **not yet wired into
Morphe's upstream patch, has not been compiled against Morphe, and is not an installable
`.mpp` yet**. This repository is a separate YTM patch project, not a Morphe source fork.
A build must run against the full Morphe source tree after the integration changes are
applied. Do not install this adapter by itself.
