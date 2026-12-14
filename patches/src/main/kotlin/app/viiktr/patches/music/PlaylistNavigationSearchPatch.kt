/*
 * Experimental bootstrap for YouTube Music 9.50.51.
 *
 * This deliberately registers a single Morphe patch so the package can be
 * discovered by Morphe Manager while the native Comments -> playlist-filter
 * interception is being developed. It does NOT change the app UI yet.
 */

package app.viiktr.patches.music

import app.morphe.patcher.patch.patch
import app.viiktr.patches.shared.Constants

val playlistNavigationSearchPatch = patch(
    name = "Playlist Navigation Search (experimental)",
    description = "Experimental bootstrap for playlist-scoped search in the playlist header. " +
        "This build registers the patch but does not yet replace the Comments button.",
) {
    compatibleWith(Constants.COMPATIBILITY_YOUTUBE_MUSIC)

    execute {
        // Intentionally empty: the native endpoint and header interception are
        // still being mapped for YouTube Music 9.50.51.
    }
}
