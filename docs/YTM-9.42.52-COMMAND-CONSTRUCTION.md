# YTM 9.42.52: Native playlist-filter command construction

This note records the concrete command construction and dispatch path verified against the public 9.42.52 decompilation at commit `92db0ece9613e6318075715b3b589d2ed201b219`.

## Verified command payload

The playlist-filter handler is `gez.h(ajwo, affd)`. It:

1. Checks that the `aotp.b` protobuf extension is present on the `ajwo` command.
2. Reads the extension payload and extracts `aotp.c` as the playlist ID.
3. Creates a `Bundle` with `playlist_id`.
4. Instantiates `ilc` (`PlaylistFilterSearchInputFragment`) and sets its arguments.
5. Opens it in the activity's fragment container using the `PLAYLIST_FILTER_SEARCH_INPUT` fragment tag.

The extension descriptor is declared in `aotp`:

- `aotp.b`: singular message extension on `ajwo.a`, field number 1986.
- `aotp.c`: string playlist ID.

## Verified dispatch adapter

`gwo.a(ajwo)` validates that `aotp.b` is present and delegates to `gfp.h(ajwo, affd)`. The concrete `gez` instance implements `gfp`.

The adapter is constructed in `ggt` case 19 as `new gwo(this.c.b(), this.b.o())`; the corresponding provider is exposed by `gjt.u`.

This is a more precise dispatch target than trying to open `FEplaylist_filter_search` directly. A bare browse request is not equivalent: the native fragment requires the playlist ID and the app's navigation/fragment transition.

## Protobuf construction shape

The decompiled protobuf APIs establish the following construction sequence (illustrative Java using the obfuscated 9.42.52 symbols):

```java
aihf payloadBuilder = (aihf) aotp.a.createBuilder();
payloadBuilder.copyOnWrite();
aotp payload = (aotp) payloadBuilder.instance;
payload.c = playlistId;
payloadBuilder.copyOnWrite();
// generated builder setter semantics are supplied by the actual message builder
payload = (aotp) payloadBuilder.build();

aihh commandBuilder = (aihh) ajwo.a.createBuilder();
commandBuilder.e(aotp.b, payload);
ajwo command = (ajwo) commandBuilder.build();

adapter.a(command);
```

The exact generated builder setter bytecode should be emitted from the target's generated protobuf API rather than copying the illustrative field assignment above into extension code. The key invariant is the extension payload on the `ajwo` command, not a string browse ID.

## Remaining implementation blockers

This research does **not** identify the individual playlist-header Comments button's command or its exact YTM 9.50.51 component fingerprint. Nor does it prove that the 9.42.52 adapter/provider graph is unchanged in 9.50.51.

The Morphe upstream `LithoButtonCommandFingerprint` located during research is declared in the YouTube Ask patch package; it has not been verified as a YTM-compatible fingerprint. The YTM Litho filter can capture component identifiers and serialized element bytes, but the available user log only captured the Library playlist chip bar, not the individual playlist header Comments control.

Consequently, do not register a patch that merely creates this native command without a verified header click hook. Doing so would create a visible setting or inert patch rather than the requested feature.

## Next implementation sequence

1. Recover the exact individual playlist header Comments component identifier and tap callback from a page-level Litho trace.
2. Match the click's command data and confirm its target method on the intended YTM APK.
3. Capture the playlist ID independently of the Downloads patch.
4. Capture the real native `gwo` adapter/provider or construct the command through a verified executor bridge.
5. Replace only the Comments action when the setting is enabled; leave its original behavior untouched when disabled.
6. Build the `.mpp`, confirm the generated catalogue contains the named patch, and inspect the patched DEX before distributing it.
