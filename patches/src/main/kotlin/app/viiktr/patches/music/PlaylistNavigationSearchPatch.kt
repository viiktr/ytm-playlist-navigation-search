package app.viiktr.patches.music

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.patch
import app.morphe.patcher.string
import app.morphe.patches.all.misc.extension.ExtensionHook
import app.morphe.patches.all.misc.extension.sharedExtensionPatch
import app.viiktr.patches.shared.Constants.COMPATIBILITY_YOUTUBE_MUSIC

private const val EXTENSION_CLASS =
    "Lapp/viiktr/extension/PlaylistNavigationSearch;"

private const val SETTINGS_HEADERS_FRAGMENT =
    "Lcom/google/android/apps/youtube/music/settings/fragment/SettingsHeadersFragment;"

private const val MUSIC_ACTIVITY =
    "Lcom/google/android/apps/youtube/music/activities/MusicActivity;"

/*
 * The app initialization hook loads the extension MPE. The activity hook is the
 * same stable main-activity lifecycle point used by Morphe's Music extension.
 */
private val applicationInitFingerprint = Fingerprint(
    name = "onCreate",
    returnType = "V",
    parameters = listOf(),
    filters = listOf(string("activity"))
)

private val mainActivityOnCreateFingerprint = Fingerprint(
    definingClass = MUSIC_ACTIVITY,
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;")
)

private val playlistSearchExtensionPatch = sharedExtensionPatch(
    listOf("extension"),
    ExtensionHook(applicationInitFingerprint),
    ExtensionHook(mainActivityOnCreateFingerprint)
)

private val settingsHeadersOnCreatePreferencesFingerprint = Fingerprint(
    definingClass = SETTINGS_HEADERS_FRAGMENT,
    name = "onCreatePreferences",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;", "Ljava/lang/String;")
)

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

@Suppress("unused")
val playlistNavigationSearchPatch = patch(
    name = "Playlist navigation search",
    description = "Replaces the playlist header Comments action with native Find in playlist search."
) {
    dependsOn(playlistSearchExtensionPatch)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    execute {
        /*
         * Add the switch to Morphe's Appearance screen after its preferences
         * have been created. Capture p0 before onCreatePreferences reassigns it.
         */
        settingsHeadersOnCreatePreferencesFingerprint.method.apply {
            val returnIndex = implementation!!.instructions.size - 1
            addInstruction(
                returnIndex,
                "invoke-static {}, $EXTENSION_CLASS->addAppearancePreference()V"
            )
            addInstruction(
                0,
                "invoke-static { p0 }, $EXTENSION_CLASS->captureSettingsFragment(Ljava/lang/Object;)V"
            )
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
         * Only the Comments icon discriminator is replaced. The helper returns
         * the original Lakdq unchanged when the switch is off or no playlist ID
         * is available, preserving the original Comments action.
         */
        playlistHeaderButtonFingerprint.method.addInstruction(
            0,
            """
                invoke-static { p0, p2 }, $EXTENSION_CLASS->replaceCommentsButton(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;
                move-result-object p2
                check-cast p2, Lakdq;
            """.trimIndent()
        )
    }
}
