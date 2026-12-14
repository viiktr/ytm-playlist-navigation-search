/*
 * Experimental playlist navigation search bootstrap for YouTube Music 9.50.51.
 *
 * The standalone bundle declares its Morphe settings through the supported
 * morphe_addon_prefs.xml add-on protocol. Morphe's built-in settings patch
 * merges this declaration into the Appearance screen.
 */

package app.viiktr.patches.music

import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile
import app.viiktr.patches.shared.Constants

private const val ADD_ON_PREFERENCES = "morphe_addon_prefs.xml"

val playlistNavigationSearchPatch = patch(
    name = "Playlist Navigation Search (experimental)",
    description = "Adds a Playlist Navigation Search entry under Morphe Appearance. Search behavior is not implemented yet.",
) {
    compatibleWith(Constants.COMPATIBILITY_YOUTUBE_MUSIC)

    execute {
        val declaration = """
            <screen key="morphe_appearance_screen">
                <PreferenceScreen
                    android:key="playlist_navigation_search_screen"
                    android:title="Playlist navigation search">
                    <Preference
                        android:key="playlist_navigation_search_status"
                        android:title="Experimental feature"
                        android:summary="The Appearance entry is installed. Replacing the playlist Comments button with native playlist search is still under development." />
                </PreferenceScreen>
            </screen>
        """.trimIndent()

        val file = resourceFile(ADD_ON_PREFERENCES)
        val closingTag = "</morphe-add-on-preferences>"
        val existing = if (file.exists()) file.readText() else ""

        file.writeText(
            if (closingTag in existing) {
                existing.replace(closingTag, "$declaration$closingTag")
            } else {
                """<?xml version="1.0" encoding="utf-8"?>""" +
                    """<morphe-add-on-preferences xmlns:android="http://schemas.android.com/apk/res/android">$declaration</morphe-add-on-preferences>"""
            }
        )
    }
}
