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
    private static final String KEY = "playlist_navigation_search_enabled";
    private static volatile Context app;
    private static volatile SharedPreferences preferences;

    private static final SharedPreferences.OnSharedPreferenceChangeListener LISTENER =
            (prefs, key) -> {
                if (KEY.equals(key)) {
                    Log.d(TAG, "Playlist navigation search enabled=" + prefs.getBoolean(KEY, false));
                }
            };

    private PlaylistSearchSettings() {}

    /** Injected into the YouTube Music Application.onCreate method. */
    public static void initialize(Context context) {
        if (app != null) return;
        app = context.getApplicationContext();
        new Handler(Looper.getMainLooper()).post(() -> {
            try {
                preferences = app.getSharedPreferences(MORPHE_PREFERENCES, Context.MODE_PRIVATE);
                preferences.registerOnSharedPreferenceChangeListener(LISTENER);
                Log.d(TAG, "Morphe preference bridge initialized");
            } catch (RuntimeException error) {
                Log.w(TAG, "Could not initialize Morphe preference bridge", error);
            }
        });
    }

    /** Reads the exact key used by BooleanSettingPreference in morphe_addon_prefs.xml. */
    public static boolean isEnabled() {
        SharedPreferences prefs = preferences;
        return prefs != null && prefs.getBoolean(KEY, false);
    }
}
