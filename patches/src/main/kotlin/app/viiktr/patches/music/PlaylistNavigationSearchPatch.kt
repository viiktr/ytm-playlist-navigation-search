/*
 * Experimental playlist-header search for YouTube Music 9.50.51.
 *
 * Replaces the playlist header Share action with the native playlist-filter
 * search route. The Appearance preference controls the replacement.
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

/** The playlist page header model supplies the native browse/playlist ID. */
private object PlaylistHeaderActionsFingerprint : Fingerprint(
    definingClass = "Lhjj;",
    name = "a",
    returnType = "Ljava/util/List;",
    parameters = listOf("Lhck;"),
)

/** Binds a server-provided playlist-header action to its native click command. */
private object PlaylistHeaderButtonBindingFingerprint : Fingerprint(
    definingClass = "Ljcf;",
    name = "f",
    returnType = "V",
    parameters = listOf("Ladyy;", "Lakdq;"),
)

private val playlistSearchExtension = patch {
    extendWith("extensions/playlist-navigation-search.mpe")
}

val playlistNavigationSearchPatch = patch(
    name = "Playlist Header Search (experimental)",
    description = "Replaces the playlist header Share button with native playlist search.",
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
                        android:title="Replace playlist Share with Search"
                        android:summaryOn="The playlist header Search button opens native playlist search"
                        android:summaryOff="The original Share button is restored" />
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

        PlaylistHeaderActionsFingerprint.matchAll(1..1).single().method.addInstruction(
            0,
            "invoke-static/range {p1 .. p1}, $EXTENSION->capturePlaylistHeader(Ljava/lang/Object;)V",
        )

        PlaylistHeaderButtonBindingFingerprint.matchAll(1..1).single().method.addInstruction(
            0,
            "invoke-static/range {p0 .. p2}, $EXTENSION->beforePlaylistHeaderButtonBind(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V",
        )
    }
}
