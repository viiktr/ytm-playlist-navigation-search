# Individual playlist header action construction research

Date: 2026-12-14

## New finding: header actions are native toolbar menu items

The individual detail-page header is not the player action bar and should not be approached as a generic Litho `button.e` replacement.

The 9.42.52 decompilation contains the shared toolbar menu-item view class:

- Decompiled class: `defpackage.hkr`
- Layout: `top_bar_menu_item`
- Image view: `top_bar_menu_item_image_view`
- It inflates a native Android view group and binds an action renderer through `jij.a(...)`.
- Its constructor receives an `Optional` value. When present, it builds/binds the action with the supplied string key.

Morphe's Music navigation patch independently confirms that page-specific toolbar actions are server supplied. Its `ToolbarServerButtonsFingerprint` matches a method that checks a list, clears the Android `Menu`, and iterates the server-provided buttons. The existing patch inserts its settings-menu action after that list handling.

References:

- YTM 9.42.52 decompiled class `hkr`: https://github.com/mohamedbassem612/youtube-music-decompiled/blob/92db0ece9613e6318075715b3b589d2ed201b219/sources/defpackage/hkr.java
- Morphe navigation patch: https://github.com/MorpheApp/morphe-patches/blob/38d767448dfaec76a5d4d8ef1a007f958bdcb8d9/patches/src/main/kotlin/app/morphe/patches/music/layout/buttons/navigation/NavigationBarPatch.kt
- Morphe navigation fingerprints: https://github.com/MorpheApp/morphe-patches/blob/38d767448dfaec76a5d4d8ef1a007f958bdcb8d9/patches/src/main/kotlin/app/morphe/patches/music/layout/buttons/navigation/Fingerprints.kt

## Why this matters

The most promising interception point is the server-provided toolbar button list / menu population path, not the Litho player action-bar filter. The generic `hkr` view factory may also help identify the rendered item, but by itself it does not identify which optional key represents Comments or how the associated renderer dispatches its command.

## Still required before implementation

1. Recover the exact 9.50.51 method matching `ToolbarServerButtonsFingerprint` and determine whether its list elements retain a stable endpoint/key.
2. Identify the Comments key from the playlist detail page's server button list.
3. Identify the action renderer's native command invocation and the command payload schema for playlist filter search.
4. Verify that replacing one server action does not clear or reorder unrelated menu entries.

No production Kotlin hook is added based on the 9.42.52-only class. The target key and command executor remain unverified for 9.50.51.