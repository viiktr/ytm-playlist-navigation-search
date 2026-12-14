# YTM 9.50.51 playlist Comments button discriminator

Status: additional reverse-engineering evidence; not yet a functional patch.

## Button icon metadata

The server toolbar entries are unwrapped from `apji` into `ajnf` in the toolbar collection path. The `ajnf` proto carries a custom icon enum in field `f` when field `e` is set to value `8`.

The button presenter resolves that icon through:

- `jbm.d(Context, ajnf)`
- If `ajnf.e == 8`, it reads `ajnf.f` and resolves the enum through `aliz.a(alja.c)`.

The YTM enum `aliz` contains `COMMENT(243)`. This provides a concrete candidate discriminator for the playlist-header Comments button:

```
ajnf.e == 8
ajnf.f.c == 243 // aliz.COMMENT
```

This is materially narrower than matching the string `music-comment-panel`, which belongs to the comments panel/player area and is not sufficient to identify the playlist-header toolbar button.

## Native search command

The native playlist search handler is `gez.h(ajwo, affd)`. It reads extension `aotp.b` from the command, obtains the playlist ID from `aotp.c`, and opens `ilc` (PlaylistFilterSearchInputFragment) with a Bundle key `playlist_id`.

The generated extension is registered on `ajwo` at field number 1986.

## Remaining blocker

The Comments-icon discriminator is now identified from the decompiled 9.50.51 class definitions, but it has not yet been validated against a captured live playlist-toolbar response. More importantly, the patch still needs a reliable playlist ID at the point where `hkq.d(heh)` collects the toolbar entries, and a verified immutable-protobuf replacement of the `ajnf` primary command with an `ajwo` carrying `aotp.b`.

The current evidence does not justify building or publishing an installable `.mpp` yet. The earlier native-route and toolbar-flow audits remain valid; this note narrows the next implementation step.
