# Follow-up: native command execution path

Date: 2026-12-14

## New confirmed integration path in Morphe

The upstream Ask flyout patch demonstrates a reusable pattern for opening native YouTube UI through the app's own command system rather than building a custom screen:

1. Hook the method identified by LithoButtonCommandFingerprint, which runs the command of a tapped Litho button.
2. Capture the app's command executor and expose an extension interface method that accepts serialized command bytes.
3. Build/serialize a valid command message and pass it to the captured executor; the app parses and dispatches it as if a button had sent it.

Relevant upstream source:
- patches/src/main/kotlin/app/morphe/patches/youtube/interaction/ask/Fingerprints.kt
- patches/src/main/kotlin/app/morphe/patches/youtube/interaction/ask/AskFlyoutMenuPatch.kt
- extensions/youtube/src/main/java/app/morphe/extension/youtube/patches/ask/AskFlyoutMenuPatch.java

This is a strong candidate for dispatching the native YTM playlist-filter command once its command bytes are constructed and the correct playlist ID is known. The cited Ask implementation is for YouTube, however; the hook must be fingerprinted and validated against the YTM target rather than copied blindly.

## Native YTM route and command composition

Prior decompilation research on YTM 9.42.52 established:
- The playlist filter fragment is PlaylistFilterSearchInputFragment (obfuscated class ilc).
- Its browse ID is FEplaylist_filter_search.
- The native open-panel handler reads protobuf extension aotp.b from command message ajwo; the extension field number is 1986.
- The aotp payload contains the playlist ID in field c.
- The handler creates the native fragment and passes playlist_id to it.

Combining the two findings gives a plausible, source-grounded dispatch design: construct an ajwo command containing extension 1986 with aotp.c set to the current playlist ID, then send its serialized bytes through YTM's own captured command executor. This is not yet a tested implementation on 9.50.51.

## Important scope and version limits

- The player action-bar Comments marker music-comment-panel remains unrelated to the playlist-header button unless a target-page capture proves otherwise.
- The previously inspected Litho log does not include the individual playlist header's Comments component or command.
- Morphe's Ask command-executor hook is proven in the YouTube patch source, not yet verified as a YTM 9.50.51-compatible fingerprint.
- The native route was decompiled from YTM 9.42.52. The user target is 9.50.51, so extension field shape and handler compatibility still need target-version verification.

## Next required proof before implementation

Obtain an individual-playlist page Litho capture that records the Comments button's identifier/path and its serialized command or callback, while also exposing the playlist ID in the same page context. Then validate the command executor and native handler fingerprints against the exact YTM 9.50.51 APK. Only then implement a preference-gated replacement that leaves the original command untouched when disabled and never touches player action buttons or overflow.