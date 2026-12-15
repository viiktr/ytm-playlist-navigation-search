package app.viiktr.extension;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.io.File;
import java.lang.reflect.Field;
import java.util.Locale;

/**
 * Compatibility helpers for Morphe's add-on preference storage and the
 * YouTube Music 9.50.51 playlist toolbar renderer.
 */
final class PlaylistSearchRuntime {
    private PlaylistSearchRuntime() {}

    /**
     * Morphe's add-on preference screen may use a different preference file
     * from the app's ordinary "morphe_prefs". Locate the file that actually
     * contains our declared preference key instead of silently reading false.
     */
    static SharedPreferences findPreferences(Context context, String key, String fallbackName) {
        File directory = new File(context.getApplicationInfo().dataDir, "shared_prefs");
        File[] files = directory.listFiles((dir, name) -> name.endsWith(".xml"));
        if (files != null) {
            for (File file : files) {
                try {
                    String xml = new String(java.nio.file.Files.readAllBytes(file.toPath()),
                            java.nio.charset.StandardCharsets.UTF_8);
                    if (xml.contains(key)) {
                        String name = file.getName().substring(0, file.getName().length() - 4);
                        SharedPreferences prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE);
                        if (prefs.contains(key)) return prefs;
                    }
                } catch (Throwable ignored) {
                    // Ignore inaccessible or malformed preference files.
                }
            }
        }

        SharedPreferences fallback = context.getSharedPreferences(fallbackName, Context.MODE_PRIVATE);
        if (fallback.contains(key)) return fallback;

        // AndroidX PreferenceManager's conventional default preference file.
        try {
            Class<?> manager = Class.forName("androidx.preference.PreferenceManager");
            Object value = manager.getMethod("getDefaultSharedPreferences", Context.class)
                    .invoke(null, context);
            if (value instanceof SharedPreferences) {
                SharedPreferences defaults = (SharedPreferences) value;
                if (defaults.contains(key)) return defaults;
            }
        } catch (Throwable ignored) {
            // PreferenceManager is optional in the target application.
        }
        return fallback;
    }

    /**
     * The Share label/icon is not guaranteed to be present in Lakdq's proto
     * string fields. Inspect the bound toolbar view and its accessibility
     * metadata as well as the action model's primary command.
     */
    static boolean isShareAction(Object binding, Object metadata, Object model, Context app) {
        if (hasShareMarker(String.valueOf(metadata)) || hasShareMarker(String.valueOf(model))) return true;

        Object command = readField(model, "r");
        if (command != null && hasShareMarker(String.valueOf(command))) return true;

        View root = findView(binding);
        return root != null && viewTreeHasShareMarker(root, app);
    }

    private static boolean viewTreeHasShareMarker(View view, Context app) {
        try {
            CharSequence description = view.getContentDescription();
            if (description != null && hasShareMarker(description.toString())) return true;
            CharSequence tooltip = view.getTooltipText();
            if (tooltip != null && hasShareMarker(tooltip.toString())) return true;
            Object tag = view.getTag();
            if (tag != null && hasShareMarker(String.valueOf(tag))) return true;
            if (view instanceof TextView) {
                CharSequence text = ((TextView) view).getText();
                if (text != null && hasShareMarker(text.toString())) return true;
            }
            int id = view.getId();
            if (id != View.NO_ID) {
                try {
                    String entry = app.getResources().getResourceEntryName(id);
                    if (hasShareMarker(entry)) return true;
                } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}

        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                if (viewTreeHasShareMarker(group.getChildAt(i), app)) return true;
            }
        }
        return false;
    }

    private static View findView(Object binding) {
        if (binding == null) return null;
        for (Class<?> type = binding.getClass(); type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                try {
                    field.setAccessible(true);
                    Object value = field.get(binding);
                    if (value instanceof View) return (View) value;
                } catch (Throwable ignored) {}
            }
        }
        return null;
    }

    private static Object readField(Object target, String name) {
        if (target == null) return null;
        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field.get(target);
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private static boolean hasShareMarker(String value) {
        if (value == null) return false;
        String text = value.toLowerCase(Locale.ROOT);
        return text.contains("share") || text.contains("сподел")
                || text.contains("поделиться") || text.contains("partager")
                || text.contains("compartir") || text.contains("compartilhar")
                || text.contains("condividi") || text.contains("teilen")
                || text.contains("teilen");
    }
}
