# YTM native playlist-filter command dispatch (9.42.52)

## Confirmed native route

The 9.42.52 decompilation at `mohamedbassem612/youtube-music-decompiled`, commit `92db0ece9613e6318075715b3b589d2ed201b219`, exposes the complete destination handler:

- `gfp` is the playlist/browse command handler interface. Its method `h(ajwo, affd)` is the playlist-filter-search entry point.
- `gez` implements `gfp`. In `gez.h`, it requires extension `aotp.b`, reads `aotp.c` as the playlist ID, puts it in fragment arguments under `playlist_id`, creates `ilc` (`PlaylistFilterSearchInputFragment`), and replaces the current fragment.
- `gwo` is the Elements command adapter for this route. Its `a(ajwo)` validates that `aotp.b` exists and delegates to `gfp.h(ajwo, affd)`.
- `ggt` case 19 constructs `gwo(this.c.b(), this.b.o())`; `gjt` exposes that provider as `u`. This confirms the native route is registered as a command adapter in the Elements/Blocks integration, rather than as an ordinary browse navigation.
- `aotp.b` is registered in the protobuf extension registry as field 1986 (see `aikk`); `aotp.c` is the playlist ID string.
- The destination fragment's data service uses browse ID `FEplaylist_filter_search` and sends playlist-scoped requests with the playlist video identifiers. Merely opening that browse ID is not equivalent to opening the input fragment.

## Consequence for this patch

The desired click must reach the existing `gwo` adapter with a valid `ajwo` carrying `aotp.b` and the current playlist ID in `aotp.c`. Calling global search, navigating directly to `FEplaylist_filter_search`, or opening a custom dialog is not an acceptable substitute.

The handler and command adapter are now confirmed for the 9.42.52 baseline. This does **not** yet prove that the same generated command adapter, protobuf extension, or dispatch registration is unchanged in YTM 9.50.51.

## Remaining implementation blockers

1. Identify the individual playlist page's Comments action in the Litho/Elements tree and capture its exact command/action representation. The previously supplied Litho log only covers the library playlist-list chip bar; it does not identify this header action.
2. Establish an independent playlist-ID capture on the individual playlist page. The upstream `PlaylistPageFilter` is currently gated by the Downloads flyout override, so it cannot be used as-is as the only source.
3. Verify the 9.50.51 command adapter and protobuf extension before wiring the replacement action.
4. Implement the Morphe patch and extension, register it in the patch catalogue, then build and inspect the generated `.mpp` before calling it testable.

No speculative command construction or fake patch registration is included in this research commit.
