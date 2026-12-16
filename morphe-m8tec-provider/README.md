# m8tec Animated Artwork for Morphe

This integration adds Apple (m8tec) as a fourth source in Morphe's existing
YouTube Music Animated Artwork patch. It reuses Morphe's source priority,
variant handling, HLS playlist resolver, downloader, and cache.

## Build a test MPP

Open Actions → Build m8tec Animated Artwork MPP → Run workflow. The workflow
checks out the current MorpheApp/morphe-patches dev source, applies the
fail-closed integration script, builds the full Morphe patches bundle, and
uploads morphe-m8tec-animated-artwork.mpp.

The artifact is a full Morphe patches bundle based on upstream dev, with the
m8tec provider added. It is not the separate Playlist Navigation Search MPP.

## Enable in YouTube Music

After installing the generated MPP with Morphe Manager, rebuild/repatch
YouTube Music 9.50.51. In Settings → Player → Animated artwork, enable
m8tec artwork. It is included in source priority and is searched by artist
and album once album metadata is available.

## Integration details

- Provider endpoint: https://artwork.m8tec.top/api/v1/artwork/search
- Query fields: artist, album, and optional title
- Square HLS artwork is passed through Morphe's existing HLS variant resolver
  and downloader, then stored in the existing animated artwork cache under a
  separate _m8tec source suffix.
- Existing Apple Music, Spotify Canvas, and Yandex Music providers remain.
- The script aborts if an upstream integration point has changed, rather than
  generating an MPP with a partially applied provider.

The build workflow follows upstream dev; a successful build validates the
source integration and MPP packaging. Runtime artwork availability still
depends on the m8tec API returning a compatible HLS URL for the requested
artist/album.
