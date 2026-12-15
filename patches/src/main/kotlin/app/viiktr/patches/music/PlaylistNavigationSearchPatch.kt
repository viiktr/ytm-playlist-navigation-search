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
private const val HIDE_SHARE_SETTING_KEY = "morphe_music_playlist_navigation_search_hide_share"

private val playlistPageModelFingerprint = Fingerprint(
    definingClass = "Lhjj;",
    name = "a",
    returnType = "Ljava/util/List;",
    parameters = listOf("Lhck;")
)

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

private val playlistHeaderButtonListFingerprint = Fingerprint(
    definingClass = "Lhjj;",
    name = "c",
    returnType = "V",
    parameters = listOf(
        "Landroid/view/Menu;",
        "Ljava/util/List;",
        "Z"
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
                    android:summary="Control the native playlist Search and Share header actions.">
                    <app.morphe.extension.shared.settings.preference.BooleanSettingPreference
                        android:key="$SETTING_KEY"
                        android:title="Show Find in playlist button"
                        android:summaryOn="A separate native Search button is shown in the playlist header."
                        android:summaryOff="The additional Search button is hidden."
                        android:defaultValue="true" />
                    <app.morphe.extension.shared.settings.preference.BooleanSettingPreference
                        android:key="$HIDE_SHARE_SETTING_KEY"
                        android:title="Hide playlist Share button"
                        android:summaryOn="Share is hidden from the playlist header."
                        android:summaryOff="The original Share button remains visible."
                        android:defaultValue="false" />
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

        playlistPageModelFingerprint.method.addInstruction(
            0,
            "invoke-static/range { p0 .. p0 }, $EXTENSION_CLASS->capturePlaylistId(Ljava/lang/Object;)V"
        )

        playlistHeaderButtonListFingerprint.method.addInstruction(
            0,
            """
                invoke-static { p0, p2 }, $EXTENSION_CLASS->filterShareButtonList(Ljava/lang/Object;Ljava/util/List;)Ljava/util/List;
                move-result-object p2
            """.trimIndent()
        )

        // Hook each native toolbar action at the point where YTM binds it.
        // When the Share action is encountered, clone it as Search and feed
        // the clone back through the same binder; the Search icon prevents recursion.
        playlistHeaderButtonFingerprint.method.addInstruction(
            0,
            "invoke-static/range { p0 .. p5 }, $EXTENSION_CLASS->addSearchButtonBesideShare(Ljava/lang/Object;Landroid/view/Menu;Ljava/lang/Object;Lj$/util/Optional;II)V"
        )

    }
}
