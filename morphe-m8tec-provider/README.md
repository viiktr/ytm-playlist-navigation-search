# Apple (m8tec) animated artwork provider — Morphe integration

This repository contains the experimental work for adding **Apple (m8tec)** as a
separate provider in Morphe's existing YouTube Music **Animated artwork** patch.

## Add to Morphe

The Morphe source deep-link format for this repository is:

[Add Apple Animated Artwork to Morphe](https://morphe.software/add-source?github=viiktr/ytm-playlist-navigation-search&name=Apple%20Animated%20Artwork)

**Important:** this link is prepared but is not ready for installation yet. The repository
currently contains an adapter and integration notes, not a complete Morphe patch source
with a compiled/published `.mpp` bundle and source metadata. Morphe may reject it or show
no usable patches until the actual integration and release are published.

Once the provider is integrated into the Morphe patch project and its release is published,
the link should point to that dedicated Morphe patch-source repository instead. For manual
source addition, Morphe accepts a GitHub repository URL; it does not install a standalone
Java source file or README.

## m8tec API

- Base URL: `https://artwork.m8tec.top`
- Endpoint: `GET /api/v1/artwork/search`
- Required query parameters: `artist`, `album`
- Optional query parameter: `title`
- Successful JSON fields: `url`, `url_tall`, `artist`, `album`, `isCached`
- `url` and `url_tall` are HLS playlist URLs; HTTP 404 means no animated artwork.

The API requires artist and album metadata. The integration therefore needs to wait until
album metadata is available and retry when it is populated. The square `url` can then be
passed through Morphe's existing HLS resolver/downloader and MP4 cache.

## Intended Morphe integration

In the full Morphe patches source:

1. Add `M8TEC("_m8tec")` to `AnimatedArtworkPatch.ArtworkSource`.
2. Add an independent `Settings.M8TEC_ARTWORK` preference and include it in the master
   enabled/fullscreen preference dependencies.
3. Add a visible m8tec switch to the existing Animated artwork settings screen.
4. Add M8tec to the `ANIMATED_ARTWORK_PRIORITY` options.
5. Dispatch the provider to
   `M8tecArtworkCatalog.findMotionArtwork(song.artist, song.album, song.title)`.
6. Pass the returned HLS playlist through the existing variant resolver and downloader.
7. Use a distinct cache suffix so m8tec files cannot collide with Apple Music artwork.

The existing Apple Music, Spotify Canvas, and Yandex Music providers must remain intact.
The new provider should be independently switchable and participate in the existing
provider priority/fallback behavior.

## Current status

- [`M8tecArtworkCatalog.java`](M8tecArtworkCatalog.java): experimental API adapter.
- The adapter and this documentation are committed on the
  `feature/m8tec-animated-artwork` branch.
- The adapter has **not** yet been wired into Morphe's actual Animated artwork patch.
- It has **not** been compiled against the full Morphe source tree or released as an
  installable `.mpp`.

Do not install this repository as a working m8tec provider yet. The add-source link above
is a prepared deep link, not proof that the repository is already a valid Morphe source.
