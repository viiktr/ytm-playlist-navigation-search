package app.viiktr.patches.music

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile
import app.viiktr.patches.shared.Constants.COMPATIBILITY_YOUTUBE_MUSIC

private const val EXTENSION_CLASS =
    "Lapp/viiktr/extension/PlaylistNavigationSearch;"

private const val ADD_ON_PREFERENCES = "morphe_addon_prefs.xml"
private const val SETTING_KEY = "morphe_music_playlist_navigation_search"

private val playlistHeaderButtonFingerprint = Fingerprint(
    definingClass = "Lhjj;",
    name = "b",
    returnType = "V",
    parameters = listOf(
        "Landroid/view/Menu;",
        "Lakdq;",
        "Lj$/util/Optional;",
        "I",
        "I"
    )
)

@Suppress("unused")
val playlistNavigationSearchPatch = patch(
    name = "Playlist navigation search",
    description = "Adds a separate native Find in playlist button beside the existing playlist header actions."
) {
    extendWith("extensions/playlist-navigation-search.mpe")
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    execute {
        // Morphe add-on preferences are declared in the patch resource XML.
        val declaration = """
            <screen key="morphe_appearance_screen">
                <PreferenceScreen
                    android:key="morphe_music_playlist_navigation_search_screen"
                    android:title="Playlist navigation search"
                    android:summary="Replace the playlist Share button with Find in playlist.">
                    <app.morphe.extension.shared.settings.preference.BooleanSettingPreference
                        android:key="$SETTING_KEY"
                        android:title="Show Find in playlist button"
                        android:summaryOn="The Share position becomes Find in playlist."
                        android:summaryOff="The original Share button is kept."
                        android:defaultValue="true" />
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

        // Replace the Share model before YTM binds it. Because the replacement
        // occupies Share's original action slot, it inherits Share's visible
        // placement and does not create another overflow-menu entry.
        playlistHeaderButtonFingerprint.method.addInstruction(
            0,
            """
                invoke-static { p0, p2 }, $EXTENSION_CLASS->replaceShareWithSearchButton(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;
                move-result-object p2
            """.trimIndent()
        )

    }
}
