/*
 * Experimental playlist navigation search settings for YouTube Music 9.50.51.
 *
 * The Appearance toggle is intentionally exposed before the native toolbar
 * interception is complete. It is a settings-only milestone and does not yet
 * change the Comments button.
 */

package app.viiktr.patches.music

import app.morphe.patcher.patch.patch
import app.morphe.patches.music.misc.settings.PreferenceScreen
import app.morphe.patches.music.misc.settings.settingsPatch
import app.morphe.patches.shared.misc.settings.preference.SwitchPreference
import app.morphe.util.addAppResources
import app.viiktr.patches.shared.Constants

val playlistNavigationSearchPatch = patch(
    name = "Playlist Navigation Search (experimental)",
    description = "Adds an Appearance setting for playlist-scoped search in the playlist header. The setting is not wired to the header yet.",
) {
    compatibleWith(Constants.COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(settingsPatch)

    execute {
        addAppResources("music")

        PreferenceScreen.APPEARANCE.addPreferences(
            SwitchPreference(
                key = "morphe_music_playlist_navigation_search",
                summary = true
            )
        )
    }
}
