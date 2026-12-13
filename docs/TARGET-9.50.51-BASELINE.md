# YTM 9.50.51 implementation baseline

Checked 2026-12-14 against the current Morphe Patches `dev` source.

## Target support

Morphe Patches added experimental YouTube Music 9.50.51 support in commit [9582b5d](https://github.com/MorpheApp/morphe-patches/commit/9582b5d). The project already declares 9.50.51 experimental as its main target. This confirms that the target version is in Morphe's supported-version set; it does not prove that this project's own fingerprints match the target APK.

## Relevant upstream integration points

The following upstream source was checked on the current `dev` branch:

- [LithoButtonCommandFingerprint](https://github.com/MorpheApp/morphe-patches/blob/dev/patches/src/main/kotlin/app/morphe/patches/youtube/interaction/ask/Fingerprints.kt) remains a generic tapped-Litho-button command-executor fingerprint. It identifies the executor call site, not a particular playlist-header button.
- [AskFlyoutMenuPatch](https://github.com/MorpheApp/morphe-patches/blob/dev/patches/src/main/kotlin/app/morphe/patches/youtube/interaction/ask/AskFlyoutMenuPatch.kt) demonstrates capturing the executor and working with generated protobuf messages. It is an implementation pattern, not a ready-made Comments-button hook.
- [PlaylistPageFilter](https://github.com/MorpheApp/morphe-patches/blob/dev/extensions/music/src/main/java/app/morphe/extension/music/patches/components/PlaylistPageFilter.java) still recognizes `music_page_header.` and `music_blurred_background_header.`, but its `isFiltered` method exits unless `DownloadsPatch.isFlyoutMenuOverridden()` is true. It also checks for `music_download_button.` in the page-header buffer before extracting the playlist ID. Thus the current filter is not an always-on independent playlist-ID capture path.
- [PhoneBrowseRequestCallsFingerprint](https://github.com/MorpheApp/morphe-patches/blob/dev/patches/src/main/kotlin/app/morphe/patches/music/misc/androidauto/Fingerprints.kt) recognizes YTM's phone browse request setup for `FEplaylist_filter_search`. This is useful confirmation of the native filter data path, but it does not itself open the input fragment or supply its playlist-filter form data.

## Consequences for this patch

1. Keep 9.50.51 as the intended compatibility target. The 9.42.52 decompilation remains a reference for the protobuf route only.
2. Do not treat the generic Litho executor fingerprint as identification of the Comments button.
3. Do not force Downloads' override setting on as a side effect of this patch.
4. A separate playlist-ID capture mechanism, or a carefully scoped extension of the existing page filter, is still needed.
5. The individual playlist header's Comments command must be identified before replacing it. The user's current Litho log does not contain that interaction.

## Current status

This document records upstream compatibility and integration findings only. No runtime patch implementation, 9.50.51 DEX validation, successful build, or installable Morphe bundle is claimed.
