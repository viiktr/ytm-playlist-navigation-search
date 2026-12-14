# YTM playlist-header action binding trace

Date: 2026-12-14

## New trace result

The playlist detail header buttons are not ordinary Android menu callbacks and are not the player Comments control.

The server response supplies button-renderer protos. In the 9.42.52 decompilation, the toolbar presenter:

1. Collects the server button proto from the page response.
2. Creates a toolbar menu item for each proto.
3. Creates a native top-bar item view that retains the original renderer proto.
4. Binds the image view to the renderer using the app's interaction binder.
5. Builds the tap interaction from a key plus the renderer, then subscribes a callback.

The relevant old-build implementation is:

- `hkq.d(heh)`: collects the server button protos.
- `hkq.b(Menu)`: clears/replaces toolbar entries and creates a menu item for each proto.
- `hkq.a(Menu, ajnf, Optional, int, int)`: creates the per-button item and its binding object.
- `hkr.a()`: inflates `top_bar_menu_item`, binds the original renderer with `jij.a(..., ajnf, ...)`, and creates the click interaction using `hkr.a.b(hkr.b.e()).k(key).O(renderer).af(callback)`.

This establishes that the correct replacement layer is the individual server-rendered header action or its immutable renderer/command metadata—not a generic `View.OnClickListener` replacement and not a global Comments filter.

## 9.50.51 correspondence

The local target APK audit identifies the server toolbar population method as:

```smali
Lhjj;->c(Landroid/view/Menu;Ljava/util/List;Z)V
```

It performs the menu clear/removal and iterates the server button list. The adjacent target methods include:

- `Lhjj;->b(Menu, Lakdq, Optional, I, I)V` — candidate per-item menu binding method.
- `Lhjj;->a(Lhck;)Ljava/util/List;`
- `Lhjj;->e(Menu, Lhck;)V`

The 9.42.52 class names and signatures above must not be copied literally into the 9.50.51 patch. They provide a tracing map only. The 9.50.51 DEX references and parameter types still need to be inspected directly.

## Playlist ID capture

Morphe's existing Music extension has a `PlaylistPageFilter` that extracts the open page's playlist ID from the Litho byte stream and exposes `getPagePlaylistId()`. However, the existing filter is tied to the Downloads flyout override and its page-header detection depends on the download-button marker. The requested patch cannot assume this capture is active. It needs either a separate narrowly-scoped capture hook or a verified way to read the playlist ID from the header action's own page context.

## Current implementation boundary

The native playlist-filter fragment and browse route are present in 9.50.51, and the server-rendered toolbar binding architecture is now mapped. The remaining proof is:

1. Identify the Comments server-button renderer in the 9.50.51 button list by a stable proto discriminator (not label text).
2. Trace the target build's interaction binder and determine whether it accepts a replacement command/renderer or can invoke the native playlist-filter handler.
3. Confirm the playlist ID source at that same hook point.
4. Implement a preference-gated replacement that leaves every other server button, overflow entry, and player control unchanged.

No production feature patch or installable MPP is claimed by this research note.


## Deeper click-dispatch trace from the older decompilation

The old-build top-bar interaction binder constructs a `jbm` interaction object. Its click path is `jbm.hV(View)`:

- It selects the command payload from the retained button renderer (`ajnf.s`, when present).
- It calls the command dispatcher `vxe.c(command, interactionMap)`.
- It falls back to a different action payload (`ajnf.q`) when the normal command is absent.
- It then invokes any ordinary view click listener, if supplied.

The same old-build source shows `jij.a(..., ajnf, ...)` constructing this interaction object and `jij.h(aliz, String, Optional)` building an action descriptor that contains the numeric `aliz` enum value. The enum includes `COMMENT(243)`.

This makes the old-build candidate chain substantially more concrete:

`server ajnf renderer -> jbm interaction -> vxe.c(command, map) -> registered command handler`.

However, `COMMENT(243)` and the `vxe.c` call are observations from the 9.42.52 decompilation, not yet bytecode-verified in 9.50.51. The 9.50.51 APK must be checked for the corresponding renderer field, interaction binder, dispatcher method, and enum value before using these names or signatures in patch code.


## Exact 9.50.51 DEX confirmation (APK recovered from the Library)

Target APK: YouTube Music 9.50.51, version code 95051240, arm64-v8a.
SHA-256: `63d6a062fdc9913d36f2459b3adb47e6af75fa8f31c9531d03ca0c7ec161c7b5`.

The exact target DEX confirms the toolbar and native route sides:

- `Lhjj;->c(Landroid/view/Menu;Ljava/util/List;Z)V` is the playlist/page toolbar population method. It checks the supplied list, clears the menu when required, and iterates the server-provided actions.
- `Lhjj;->a(Lhck;)Ljava/util/List;` builds the list of action models from the page header data.
- `Lhjj;->b(Landroid/view/Menu;Lakdq;Lj$/util/Optional;II)V` creates each toolbar item and binds it to the native interaction layer.
- `Lhjk;->a()Landroid/view/View;` inflates and binds the individual top-bar action view; its model is `Lakdq`.
- The native playlist-filter route handler is `Lhjg;->g(Laknd;Lafuw;)V`. Its body checks the command for the `playlistFilterSearchEndpoint` extension, reads the playlist ID, constructs a native navigation request, and hands it to the app's navigation service.
- The target also contains `PlaylistFilterSearchInputFragment`, the `FEplaylist_filter_search` browse route, and the `get_playlist_filter_search_metadata` request.

This establishes that both the actual toolbar construction seam and the native search route handler exist in 9.50.51. It does **not** yet prove the Share action's stable discriminator or the safe way to invoke the route handler from a replacement click. The handler's `Laknd` command envelope and `Lafuw` context must be constructed/dispatched through the app's real command router; directly invoking the privacy-save action or guessing a fragment transaction is not acceptable.

The next implementation step is to identify the Share action's field/discriminator in the `Lakdq` model, then connect a preference-gated replacement click to the native command router using the current page playlist ID. Until that is done, no testable Share-replacement MPP is claimed.
