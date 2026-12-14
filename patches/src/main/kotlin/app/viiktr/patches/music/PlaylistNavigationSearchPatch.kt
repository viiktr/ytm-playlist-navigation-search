/*
 * Experimental playlist navigation search bootstrap for YouTube Music 9.50.51.
 *
 * The standalone patch bundle cannot import Morphe's internal settings patch
 * implementation. Keep this patch buildable until the Appearance preference
 * is implemented through supported standalone patch APIs.
 */

package app.viiktr.patches.music

import app.morphe.patcher.patch.patch
import app.viiktr.patches.shared.Constants

val playlistNavigationSearchPatch = patch(
    name = "Playlist Navigation Search (experimental)",
    description = "Experimental playlist-scoped search for the playlist header. UI integration is not implemented yet.",
) {
    compatibleWith(Constants.COMPATIBILITY_YOUTUBE_MUSIC)
}
