# YTM 9.50.51 compatibility verification update

Date: 2026-12-14

Target: YouTube Music 9.50.51 (experimental)

## What is now independently confirmed for 9.50.51

Morphe Patches added experimental YTM 9.50.51 support in commit:

`MorpheApp/morphe-patches@9582b5d3aa61b64e43b2f32c0da341402a9abd6f`

Source:
`patches/src/main/kotlin/app/morphe/patches/music/misc/androidauto/Fingerprints.kt`

The current `PhoneBrowseRequestCallsFingerprint` explicitly matches the literal browse ID:

`FEplaylist_filter_search`

Its documented sequence creates a browse request, sets that browse ID, initializes tracking, and sends the request. This is direct evidence that the playlist-filter-search browse route remains present in the 9.50.51 target supported by this commit. It confirms the browse route, not the fragment command extension or Comments button.

The same 9.50.51 support commit also shows why blanket assumptions about version stability are unsafe. It adds version-specific changes for:
- navigation button factory changing from static to private instance method;
- player overlay chip removal;
- bottom-sheet styleable index changes;
- gradient color method changing to static;
- Android Auto settings fingerprint instruction movement;
- share endpoint network-status instruction insertion.

Therefore, the 9.42.52 command descriptor and handler may be unchanged, but that cannot be asserted without 9.50.51 bytecode or an exact 9.50.51 decompilation.

## What remains unverified

1. `aotp.b` field number 1986 and payload `aotp.c` still come from the 9.42.52 decompilation only.
2. Handler `gez.h` and fragment class `ilc` still come from 9.42.52 only.
3. The playlist header Comments component and its command are not identified.
4. The current YTM command executor/handler bridge has not been fingerprinted for the requested 9.50.51 build.
5. The existing Morphe `PlaylistPageFilter` is still gated by Downloads settings and requires an independent capture implementation.

## Safe conclusion

The native playlist-search browse route is verified to persist in the 9.50.51 Morphe-supported target. The precise command wrapper and Comments-button replacement are not yet verified for 9.50.51. Do not describe the patch as ready or ship an APK/MPP until those pieces are established and the actual patch compiles and applies to 9.50.51.
