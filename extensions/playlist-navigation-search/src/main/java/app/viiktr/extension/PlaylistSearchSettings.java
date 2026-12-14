package app.viiktr.extension;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/** Runtime bridge between the Morphe switch and the playlist UI hook. */
public final class PlaylistSearchSettings {
    private static final String TAG = "PlaylistNavigationSearch";
    private static final String MORPHE_PREFERENCES = "morphe_prefs";
    private static final String KEY = "playlist_navigation_search_enabled";
    private static volatile Context app;
    private static volatile Object enabledSetting;
    private static volatile Method settingGet;

    private static final SharedPreferences.OnSharedPreferenceChangeListener LISTENER =
            (preferences, key) -> {
                if (KEY.equals(key)) {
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
                ClassLoader loader = PlaylistSearchSettings.class.getClassLoader();
                Class.forName("app.morphe.extension.shared.settings.Setting", false, loader);
                Class<?> type = Class.forName(
                        "app.morphe.extension.shared.settings.BooleanSetting", true, loader);
                Constructor<?> constructor = type.getDeclaredConstructor(String.class, boolean.class);
                constructor.setAccessible(true);
                enabledSetting = constructor.newInstance(KEY, false);
                settingGet = type.getMethod("get");
                app.getSharedPreferences(MORPHE_PREFERENCES, Context.MODE_PRIVATE)
                        .registerOnSharedPreferenceChangeListener(LISTENER);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException error) {
                Log.i(TAG, "Morphe settings unavailable; playlist search remains disabled", error);
            }
        });
    }

    public static boolean isEnabled() {
        Object setting = enabledSetting;
        Method getter = settingGet;
        if (setting == null || getter == null) return false;
        try {
            return Boolean.TRUE.equals(getter.invoke(setting));
        } catch (ReflectiveOperationException | RuntimeException error) {
            Log.w(TAG, "Could not read playlist search preference", error);
            return false;
        }
    }
}
