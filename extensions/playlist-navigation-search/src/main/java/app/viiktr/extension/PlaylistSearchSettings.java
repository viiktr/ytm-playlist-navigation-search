package app.viiktr.extension;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

/** Runtime bridge between the Morphe switch and the playlist UI hook. */
public final class PlaylistSearchSettings {
    private static final String TAG = "PlaylistNavigationSearch";
    private static final String MORPHE_PREFERENCES = "morphe_prefs";
    private static volatile Context app;
    private static volatile boolean morpheAvailable;

    private static final SharedPreferences.OnSharedPreferenceChangeListener LISTENER =
            (preferences, key) -> {
                if ("playlist_navigation_search_enabled".equals(key)) {
                    Log.d(TAG, "Playlist navigation search setting changed");
                }
            };

    private PlaylistSearchSettings() {}

    /** Injected into the YouTube Music Application.onCreate method. */
    public static void initialize(Context context) {
        if (app != null) return;
        app = context.getApplicationContext();
        new Handler(Looper.getMainLooper()).post(() -> {
            try {
                Class.forName(
                        "app.morphe.extension.shared.settings.Setting",
                        false,
                        PlaylistSearchSettings.class.getClassLoader()
                );
                MorpheSettings.load();
                morpheAvailable = true;
                app.getSharedPreferences(MORPHE_PREFERENCES, Context.MODE_PRIVATE)
                        .registerOnSharedPreferenceChangeListener(LISTENER);
            } catch (ClassNotFoundException | LinkageError | RuntimeException error) {
                Log.i(TAG, "Morphe settings unavailable; playlist search remains disabled", error);
            }
        });
    }

    public static boolean isEnabled() {
        return morpheAvailable && MorpheSettings.ENABLED.get();
    }
}
