# YTM 9.50.51 toolbar menu DEX audit

Date: 2026-12-14

APK inspected: YouTube Music 9.50.51 (version code 95051240), arm64-v8a.
SHA-256: 63d6a062fdc9913d36f2459b3adb47e6af75fa8f31c9531d03ca0c7ec161c7b5

## Confirmed native playlist-search symbols

The target APK contains:
- `FEplaylist_filter_search`
- `get_playlist_filter_search_metadata`
- `PlaylistFilterSearchDataService`
- `PlaylistFilterSearchInputFragment`
- `Command does not contain playlistFilterSearchEndpoint`

These confirm that the native playlist-filter route and its endpoint handler are present in 9.50.51. They do not alone prove a valid way to invoke the route from the playlist header.

## Confirmed toolbar menu population method

The DEX method matching the upstream `ToolbarServerButtonsFingerprint` pattern is:

```smali
Lhjj;->c(Landroid/view/Menu;Ljava/util/List;Z)V
```

Its bytecode calls:
- `List.isEmpty()`
- `Menu.removeGroup(I)` (twice)
- `Menu.clear()`
- constructs `Lhji;` with `(Lhjj; Z; Menu)`
- `Iterable.forEach(Iterable, Consumer)`

This is the server-provided toolbar menu population path. It is a much narrower and more relevant interception point than the player action bar or comments-panel filters.

The same class also contains:
- `Lhjj;->b(Menu, Lakdq, Optional, I, I)V`, which calls `Menu.add(...)` and creates a menu-item binding object.
- `Lhjj;->a(Lhck;)Ljava/util/List;`
- `Lhjj;->e(Menu, Lhck;)V`

These methods are candidates for tracing the individual server button proto and the action binding.

## What is not yet established

This audit does not yet identify:
1. The stable action key or proto field value that uniquely represents the individual playlist page's Comments button.
2. The exact action binding/callback used by that Comments item.
3. A verified YTM 9.50.51 executor path for dispatching the playlist-filter command with the current playlist ID.
4. A preference-gated implementation that changes only that one item.

Do not replace an item based only on its displayed label or a global Comments marker. Do not reuse the player Comments filter.

## Implementation direction

Trace the server button objects consumed by `Lhjj.c(Menu,List,Z)`, follow the per-item binding through `Lhjj.b` / `Lhjj.e`, and identify the Comments action by its native command metadata. Then verify a native playlist-filter command dispatch path before implementing the toggle.

No functional patch or installable MPP is claimed by this audit.
