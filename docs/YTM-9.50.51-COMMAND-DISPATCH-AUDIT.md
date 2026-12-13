# YTM 9.50.51 command-dispatch integration audit

Date: 2026-12-14

## Result

The current Morphe source exposes reusable command-execution patterns for the **YouTube** app, but the inspected source does not establish an equivalent command router or tapped-button executor for **YouTube Music**.

This is a hard implementation boundary for the requested replacement. The native playlist-filter command discovered in the 9.42.52 decompilation is not enough by itself: a patch must invoke it through a valid YTM execution path on 9.50.51.

## Source findings

The upstream Morphe source at commit `c564212082802fad67b60608d4615fbc3beea083` contains:

- `patches/src/main/kotlin/app/morphe/patches/youtube/misc/commandrouter/CommandRouterHookPatch.kt`
- `patches/src/main/kotlin/app/morphe/patches/youtube/interaction/ask/AskFlyoutMenuPatch.kt`
- `extensions/youtube/src/main/java/app/morphe/extension/youtube/patches/CommandRouterPatch.java`
- `extensions/youtube/src/main/java/app/morphe/extension/youtube/patches/ask/AskFlyoutMenuPatch.java`

These are explicitly under the `youtube` source sets and use YouTube-specific fingerprints and extension classes. They demonstrate that Morphe can execute a serialized command through a tapped-button executor in YouTube, but do not prove that the same class, method, or hook exists in YTM.

The corresponding source search for `commandExecutor`, `CommandRouter`, and `executeCommand` returned YouTube command-router implementations and unrelated Music download command handling, but no YTM command-router implementation. A repository code search is not proof that no such YTM method exists in the APK; it means the upstream Morphe code currently inspected does not provide a reusable YTM implementation.

The Music source does provide Litho filters, including `PlaylistPageFilter` and the shared `addLithoFilter` mechanism. That can support playlist-context and component discovery, but does not itself provide command execution.

## Safe implementation consequence

Do not transplant the YouTube command-router patch into the Music patch. Do not assume the YTM command executor has the same signature or protobuf parser. Do not dispatch the 9.42.52 `aotp.b` payload until the YTM 9.50.51 executor and command schema are independently verified.

## Remaining proof required

1. Identify a YTM 9.50.51 method that accepts and executes the same command envelope used by native playlist-header buttons, or another verified native navigation mechanism.
2. Identify the individual playlist page's Comments control in its Litho tree and capture its endpoint/command metadata.
3. Confirm the playlist ID is available at the replacement point.
4. Verify the replacement is conditional on the preference, leaving Comments intact when disabled and preserving overflow and unrelated action controls.

## References

- Morphe YouTube command-router hook: https://github.com/MorpheApp/morphe-patches/blob/c564212082802fad67b60608d4615fbc3beea083/patches/src/main/kotlin/app/morphe/patches/youtube/misc/commandrouter/CommandRouterHookPatch.kt
- Morphe YouTube Ask executor hook: https://github.com/MorpheApp/morphe-patches/blob/c564212082802fad67b60608d4615fbc3beea083/patches/src/main/kotlin/app/morphe/patches/youtube/interaction/ask/AskFlyoutMenuPatch.kt
- Morphe YTM playlist page filter: https://github.com/MorpheApp/morphe-patches/blob/c564212082802fad67b60608d4615fbc3beea083/extensions/music/src/main/java/app/morphe/extension/music/patches/components/PlaylistPageFilter.java
