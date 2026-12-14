# Native playlist toolbar action binding research

Date: 2026-12-14
Reference baseline: YouTube Music 9.42.52 decompilation (analysis only).

## Confirmed construction path

The playlist/page toolbar is populated from server-provided action records:

- `hkq.d(heh)` clears its current list, reads `heh.h`, obtains `wfy.a`, filters `almd.l`, and maps each surviving record into the toolbar list.
- `hkq.a(Menu, ajnf, Optional, int, int)` creates a native `MenuItem`, then creates `hkr` with the supplied `Optional<String>`.
- `hkr.a()` inflates `top_bar_menu_item`, obtains `top_bar_menu_item_image_view`, and creates the image/action binding through `jij.a(...)`.
- When the Optional string is present, `hkr.a()` calls `wco.b(zwb.e()).k(actionString).O(avmb).af(new hjd(this, 12))`. The string is therefore passed into the action-binding layer; it is not merely an accessibility label.
- `hkq.b(Menu)` later replaces the server menu items with the collected list. This is the method family matched by Morphe's `ToolbarServerButtonsFingerprint`.

## Consequence for the requested replacement

This identifies the native action-binding seam more precisely than the earlier view-only investigation. A safe replacement likely needs to substitute the action identifier passed into `hkr` for exactly the Comments record, while preserving the original server list and all unrelated records.

However, this does **not** yet identify the Comments record's action identifier or prove that the same call graph and action-binding interface persist in YTM 9.50.51. It also does not prove that the playlist-filter command can be expressed as a string action identifier rather than the separate protobuf command envelope identified in the 9.42.52 command-handler research.

## Remaining target-specific verification

1. Inspect YTM 9.50.51 bytecode for the equivalents of `hkq.d`, `hkq.a`, and `hkr.a`.
2. Identify the Comments server record by its action metadata, not by guessing a localized label.
3. Trace the Comments record's action string through the action-binding provider to its command handler.
4. Establish whether the native playlist-filter command can be bound through this same interface and construct its payload with the current playlist ID.
5. Add the preference-gated hook only after the above is verified; confirm Off leaves the original record unchanged and On replaces only that one record.

## Evidence references

- Baseline decompiled `hkq`: https://github.com/mohamedbassem612/youtube-music-decompiled/blob/92db0ece9613e6318075715b3b589d2ed201b219/sources/defpackage/hkq.java
- Baseline decompiled `hkr`: https://github.com/mohamedbassem612/youtube-music-decompiled/blob/92db0ece9613e6318075715b3b589d2ed201b219/sources/defpackage/hkr.java
- Baseline decompiled `hkp`: https://github.com/mohamedbassem612/youtube-music-decompiled/blob/92db0ece9613e6318075715b3b589d2ed201b219/sources/defpackage/hkp.java
- Baseline decompiled `wco`: https://github.com/mohamedbassem612/youtube-music-decompiled/blob/92db0ece9613e6318075715b3b589d2ed201b219/sources/defpackage/wco.java
- Morphe toolbar hook fingerprint: https://github.com/MorpheApp/morphe-patches/blob/38d767448dfaec76a5d4d8ef1a007f958bdcb8d9/patches/src/main/kotlin/app/morphe/patches/music/layout/buttons/navigation/Fingerprints.kt
