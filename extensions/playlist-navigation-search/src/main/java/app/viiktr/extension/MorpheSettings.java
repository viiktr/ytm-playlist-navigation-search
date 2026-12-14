package app.viiktr.extension;

import app.morphe.extension.shared.settings.BooleanSetting;

/** Registers settings referenced by morphe_addon_prefs.xml. */
final class MorpheSettings {
    static final BooleanSetting ENABLED =
            new BooleanSetting("playlist_navigation_search_enabled", false);

    private MorpheSettings() {}

    static void load() {}
}
