package app.viiktr.patches.music

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.patch
import app.viiktr.patches.shared.Constants.COMPATIBILITY_YOUTUBE_MUSIC

private const val EXTENSION_CLASS =
    "Lapp/viiktr/extension/PlaylistNavigationSearch;"

private const val SETTING_KEY = "morphe_music_playlist_navigation_search"
private const val HIDE_SHARE_SETTING_KEY = "morphe_music_playlist_navigation_search_hide_share"

/*
 * Lhjj.a(Lhck;) obtains the server button list for the current page.
 * Lhck.b() returns the page's BrowseEndpoint browse ID.
 */
private val playlistPageModelFingerprint = Fingerprint(
    definingClass = "Lhjj;",
    name = "a",
    returnType = "Ljava/util/List;",
    parameters = listOf("Lhck;")
)

/*
 * This is the per-server-button binding method. p2 is the Lakdq button proto.
 * Replacing it here keeps the existing toolbar renderer and click dispatcher.
 */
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

/*
 * Lhjj.c(Menu, List, boolean) renders the server-provided playlist toolbar list.
 * Filtering here keeps the Share action out before any menu items are created.
 */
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
    extendWith("extensions/extension.mpe")
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    execute {
        /*
         * Register this through Morphe's supported add-on settings API.
         * The previous runtime attempt incorrectly searched the settings
         * headers fragment for a nested Appearance screen that is not there.
         */
        registerMusicAddonScreen(
            targetScreenKey = "morphe_appearance_screen",
            screenKey = "morphe_music_playlist_navigation_search_screen",
            title = "Playlist navigation search",
            summary = "Control the native playlist Search and Share header actions."
        ) {
            appendMusicCategory("morphe_music_playlist_navigation_search_category", "Playlist header") {
                appendMusicSwitch(
                    key = SETTING_KEY,
                    title = "Show Find in playlist button",
                    summary = "Add a separate Search button beside the existing playlist header actions."
                )
                appendMusicSwitch(
                    key = HIDE_SHARE_SETTING_KEY,
                    title = "Hide playlist Share button",
                    summary = "Hide Share from the playlist header so Search can take its place."
                )
            }
        }

        /*
         * Capture the playlist ID from the same BrowseModel used to populate
         * this page's server buttons. Non-playlist pages clear the cached ID.
         */
        playlistPageModelFingerprint.method.addInstruction(
            0,
            "invoke-static { p0 }, $EXTENSION_CLASS->capturePlaylistId(Ljava/lang/Object;)V"
        )

        /*
         * Optionally remove only the Share action from the playlist header list.
         * The extension returns a copied list and preserves every other action.
         */
        playlistHeaderButtonListFingerprint.method.addInstruction(
            0,
            """
                invoke-static { p0, p2 }, $EXTENSION_CLASS->filterShareButtonList(Ljava/lang/Object;Ljava/util/List;)Ljava/util/List;
                move-result-object p2
            """.trimIndent()
        )

        /*
         * Add a separate Search action beside Comments through the native renderer.
         * The original Comments action and every other button remain unchanged.
         */
        playlistHeaderButtonFingerprint.method.addInstruction(
            0,
            "invoke-static/range { p0 .. p5 }, $EXTENSION_CLASS->addSearchButtonBesideComments(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;II)V"
        )
    }
}
