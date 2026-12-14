/*
 * Experimental playlist navigation search for YouTube Music 9.50.51.
 *
 * The add-on preference is registered by the bundled extension. The native
 * playlist-filter screen is the intended search implementation; the playlist
 * header entry point is being wired separately.
 */

package app.viiktr.patches.music

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile
import app.viiktr.patches.shared.Constants

private const val ADD_ON_PREFERENCES = "morphe_addon_prefs.xml"
private const val EXTENSION = "Lapp/viiktr/extension/PlaylistSearchSettings;"

private object ApplicationOnCreateFingerprint : Fingerprint(
    definingClass = "Lggj;",
    name = "onCreate",
    returnType = "V",
    parameters = emptyList(),
    strings = listOf("activity"),
)

private val playlistSearchExtension = patch {
    extendWith("extensions/playlist-navigation-search.mpe")
}

val playlistNavigationSearchPatch = patch(
    name = "Playlist Navigation Search (experimental)",
    description = "Registers the Appearance switch and prepares native playlist-filter search integration.",
) {
    compatibleWith(Constants.COMPATIBILITY_YOUTUBE_MUSIC)
    dependsOn(playlistSearchExtension)

    execute {
        val declaration = """
            <screen key="morphe_appearance_screen">
                <PreferenceScreen
                    android:key="playlist_navigation_search_screen"
                    android:title="Playlist navigation search">
                    <app.morphe.extension.shared.settings.preference.BooleanSettingPreference
                        android:key="playlist_navigation_search_enabled"
                        android:title="Enable playlist navigation search"
                        android:summaryOn="Playlist search integration enabled"
                        android:summaryOff="Playlist search integration disabled" />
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

        ApplicationOnCreateFingerprint.matchAll(1..1).single().method.addInstruction(
            0,
            "invoke-static/range {p0 .. p0}, $EXTENSION->initialize(Landroid/content/Context;)V",
        )
    }
}
