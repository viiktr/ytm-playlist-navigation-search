package app.viiktr.extension;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Runtime bridge for the playlist-header Share-to-Search replacement.
 *
 * The click command is still dispatched by YouTube Music's own Ladyw
 * interaction listener. Only the Share renderer's primary command is
 * substituted, using the native PlaylistFilterSearchEndpoint extension.
 */
public final class PlaylistSearchSettings {
    private static final String TAG = "PlaylistNavigationSearch";
    private static final String MORPHE_PREFERENCES = "morphe_prefs";
    private static final String KEY = "playlist_navigation_search_enabled";

    // 9.50.51 resource ID for top_bar_menu_item_image_view.
    private static final int TOP_BAR_ICON_VIEW_ID = 0x7f0b0dc8;
    private static final int SEARCH_ICON = android.R.drawable.ic_menu_search;

    // Innertube PlaylistFilterSearchEndpoint extension on Laknd.
    private static final int PLAYLIST_FILTER_SEARCH_EXTENSION_NUMBER = 1986;
    private static final int PLAYLIST_FILTER_SEARCH_ID_FIELD_NUMBER = 2;

    private static volatile Context app;
    private static volatile SharedPreferences preferences;
    private static volatile String currentPlaylistId;

    private static final Map<Object, BindingState> BINDINGS =
            Collections.synchronizedMap(new WeakHashMap<>());

    private static final SharedPreferences.OnSharedPreferenceChangeListener LISTENER =
            (prefs, key) -> {
                if (KEY.equals(key)) {
                    boolean enabled = prefs.getBoolean(KEY, false);
                    Log.i(TAG, "Share-to-Search enabled=" + enabled);
                    refreshBoundButtons();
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
                Log.i(TAG, "Morphe preference bridge initialized");
                refreshBoundButtons();
            } catch (RuntimeException error) {
                Log.w(TAG, "Could not initialize Morphe preference bridge", error);
            }
        });
    }

    /** Captures the playlist browse ID from the page header's native navigation command. */
    public static void capturePlaylistHeader(Object header) {
        if (header == null) return;
        try {
            String id = invokeStringMethod(header, "b");
            if (id == null || id.trim().isEmpty()) {
                Object deepLink = readField(header, "b");
                if (deepLink instanceof String) id = playlistIdFromUrl((String) deepLink);
            }
            id = normalizePlaylistId(id);
            if (id != null && !id.isEmpty()) {
                currentPlaylistId = id;
                Log.d(TAG, "Captured playlist ID for native search");
            } else {
                Log.w(TAG, "Playlist header did not expose a usable playlist ID");
            }
        } catch (Throwable error) {
            Log.w(TAG, "Could not capture playlist header ID", error);
        }
    }

    /**
     * Injected at the start of Ljcf.f(Ladyy, Lakdq;). This runs before
     * YouTube Music creates the click listener, so the normal command router
     * receives the replacement command.
     */
    public static void beforePlaylistHeaderButtonBind(
            Object binding, Object metadata, Object model) {
        if (binding == null || model == null) return;

        try {
            BindingState state;
            synchronized (BINDINGS) {
                state = BINDINGS.get(binding);
                if (state == null || state.model.get() != model) {
                    if (!isShareButton(binding, metadata, model)) {
                        logUnmatchedButton(model, binding);
                        return;
                    }
                    Object original = readField(model, "r");
                    if (original == null) {
                        Log.w(TAG, "Share renderer has no primary command; leaving it unchanged");
                        return;
                    }
                    state = new BindingState(metadata, model, original);
                    BINDINGS.put(binding, state);
                    Log.i(TAG, "Identified playlist Share renderer");
                }
            }

            if (!isEnabled()) {
                writeField(model, "r", state.originalCommand);
                return;
            }

            String playlistId = currentPlaylistId;
            if (playlistId == null || playlistId.isEmpty()) {
                Log.w(TAG, "Search replacement skipped: playlist ID is not available yet");
                writeField(model, "r", state.originalCommand);
                return;
            }

            Object searchCommand = createNativeSearchCommand(playlistId);
            if (searchCommand == null) {
                writeField(model, "r", state.originalCommand);
                Log.w(TAG, "Search replacement skipped: native command could not be constructed");
                return;
            }

            writeField(model, "r", searchCommand);
            scheduleSearchIcon(binding);
            Log.i(TAG, "Installed native playlist-filter command on Share renderer");
        } catch (Throwable error) {
            Log.e(TAG, "Could not prepare playlist-header action; preserving original action", error);
        }
    }

    /** Reads the exact key used by BooleanSettingPreference in morphe_addon_prefs.xml. */
    public static boolean isEnabled() {
        SharedPreferences prefs = preferences;
        return prefs != null && prefs.getBoolean(KEY, false);
    }

    private static void refreshBoundButtons() {
        Handler handler = new Handler(Looper.getMainLooper());
        handler.post(() -> {
            List<BindingRef> snapshot = new ArrayList<>();
            synchronized (BINDINGS) {
                for (Map.Entry<Object, BindingState> entry : BINDINGS.entrySet()) {
                    BindingState state = entry.getValue();
                    snapshot.add(new BindingRef(
                            new WeakReference<>(entry.getKey()),
                            state.metadata,
                            state.model));
                }
            }

            for (BindingRef ref : snapshot) {
                Object binding = ref.binding.get();
                Object metadata = ref.metadata.get();
                Object model = ref.model.get();
                if (binding == null || metadata == null || model == null) continue;
                try {
                    Method bind = binding.getClass().getDeclaredMethod(
                            "f", metadata.getClass(), model.getClass());
                    bind.setAccessible(true);
                    bind.invoke(binding, metadata, model);
                } catch (Throwable error) {
                    Log.w(TAG, "Could not refresh a bound playlist action", error);
                }
            }
        });
    }

    private static boolean isShareButton(Object binding, Object metadata, Object model) {
        Context context = findContext(binding);
        if (containsShareMarker(safeString(model)) || containsShareMarker(safeString(metadata))) {
            return true;
        }

        for (Class<?> type = model.getClass(); type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                try {
                    field.setAccessible(true);
                    Object value = field.get(model);
                    if (value instanceof String && containsShareMarker((String) value)) return true;
                    if (value instanceof Integer
                            && isShareResource(context, ((Integer) value).intValue())) return true;
                    if (field.getType() == Integer.TYPE
                            && isShareResource(context, field.getInt(model))) return true;
                } catch (Throwable ignored) {
                    // A field may be inaccessible or unrelated to the button label/icon.
                }
            }
        }
        return false;
    }

    private static boolean isShareResource(Context context, int resourceId) {
        if (context == null || resourceId <= 0) return false;
        try {
            Resources resources = context.getResources();
            String entry = resources.getResourceEntryName(resourceId);
            if (containsShareMarker(entry)) return true;
            if ("string".equals(resources.getResourceTypeName(resourceId))) {
                return containsShareMarker(context.getString(resourceId));
            }
        } catch (Resources.NotFoundException ignored) {
            // Not every integer in the renderer is a resource ID.
        } catch (Throwable ignored) {
            // Keep the original action if resource inspection is unavailable.
        }
        return false;
    }

    private static boolean containsShareMarker(String value) {
        if (value == null) return false;
        String text = value.toLowerCase(Locale.ROOT);
        return text.contains("share")
                || text.contains("сподел")
                || text.contains("поделиться")
                || text.contains("partager")
                || text.contains("compartir")
                || text.contains("compartilhar")
                || text.contains("condividi")
                || text.contains("teilen");
    }

    private static void logUnmatchedButton(Object model, Object binding) {
        // Diagnostic only: this lets a test build reveal the target renderer without
        // changing any other header actions.
        Log.v(TAG, "Unmatched header action: " + safeString(model));
    }

    private static void scheduleSearchIcon(Object binding) {
        View root = findRootView(binding);
        if (root == null) return;
        root.post(() -> {
            if (!isEnabled()) return;
            try {
                ImageView image = findIconView(binding, root);
                if (image == null) {
                    Log.w(TAG, "Could not locate the playlist header action ImageView");
                    return;
                }
                ColorStateList tint = image.getImageTintList();
                Drawable oldDrawable = image.getDrawable();
                image.setImageResource(SEARCH_ICON);
                if (tint != null) image.setImageTintList(tint);
                else if (oldDrawable != null && oldDrawable.getTintList() != null) {
                    image.setImageTintList(oldDrawable.getTintList());
                }
            } catch (Throwable error) {
                Log.w(TAG, "Could not set the Search icon", error);
            }
        });
    }

    private static ImageView findIconView(Object binding, View root) {
        View exact = root.findViewById(TOP_BAR_ICON_VIEW_ID);
        if (exact instanceof ImageView) return (ImageView) exact;
        if (root instanceof ImageView) return (ImageView) root;

        for (Class<?> type = binding.getClass(); type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                try {
                    field.setAccessible(true);
                    Object value = field.get(binding);
                    if (value instanceof ImageView) return (ImageView) value;
                    if (value instanceof View) {
                        View candidate = ((View) value).findViewById(TOP_BAR_ICON_VIEW_ID);
                        if (candidate instanceof ImageView) return (ImageView) candidate;
                    }
                } catch (Throwable ignored) {
                    // Continue looking through the binding's view fields.
                }
            }
        }
        return firstImageView(root);
    }

    private static ImageView firstImageView(View view) {
        if (view instanceof ImageView) return (ImageView) view;
        if (!(view instanceof android.view.ViewGroup)) return null;
        android.view.ViewGroup group = (android.view.ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) {
            ImageView found = firstImageView(group.getChildAt(i));
            if (found != null) return found;
        }
        return null;
    }

    private static View findRootView(Object binding) {
        for (Class<?> type = binding.getClass(); type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                try {
                    field.setAccessible(true);
                    Object value = field.get(binding);
                    if (value instanceof View) return (View) value;
                } catch (Throwable ignored) {
                    // Continue through the view fields.
                }
            }
        }
        return null;
    }

    private static Context findContext(Object binding) {
        View root = findRootView(binding);
        if (root != null) return root.getContext();
        return app;
    }

    private static Object createNativeSearchCommand(String playlistId) {
        try {
            byte[] id = playlistId.getBytes(StandardCharsets.UTF_8);

            ByteArrayOutputStream endpoint = new ByteArrayOutputStream();
            writeVarint(endpoint, (PLAYLIST_FILTER_SEARCH_ID_FIELD_NUMBER << 3) | 2);
            writeVarint(endpoint, id.length);
            endpoint.write(id, 0, id.length);

            ByteArrayOutputStream commandBytes = new ByteArrayOutputStream();
            writeVarint(commandBytes, (PLAYLIST_FILTER_SEARCH_EXTENSION_NUMBER << 3) | 2);
            byte[] endpointBytes = endpoint.toByteArray();
            writeVarint(commandBytes, endpointBytes.length);
            commandBytes.write(endpointBytes, 0, endpointBytes.length);

            Class<?> registryClass = Class.forName("com.google.protobuf.ExtensionRegistryLite");
            Object registry = registryClass.getMethod("newInstance").invoke(null);

            Class<?> endpointClass = Class.forName("Laplu");
            Field extensionField = endpointClass.getDeclaredField("b");
            extensionField.setAccessible(true);
            Object extension = extensionField.get(null);

            Method add = null;
            for (Method method : registryClass.getMethods()) {
                if (method.getName().equals("add")
                        && method.getParameterTypes().length == 1
                        && method.getParameterTypes()[0].isInstance(extension)) {
                    add = method;
                    break;
                }
            }
            if (add == null) throw new NoSuchMethodException("ExtensionRegistryLite.add(extension)");
            add.invoke(registry, extension);

            Class<?> messageBase = Class.forName("Laixq");
            Class<?> commandClass = Class.forName("Laknd");
            Field defaultField = commandClass.getDeclaredField("a");
            defaultField.setAccessible(true);
            Object defaultCommand = defaultField.get(null);

            Method parse = messageBase.getDeclaredMethod(
                    "parseFrom", messageBase, byte[].class, registryClass);
            parse.setAccessible(true);
            Object command = parse.invoke(null, defaultCommand, commandBytes.toByteArray(), registry);

            // Verify that the extension was parsed as a native endpoint, not as unknown bytes.
            Class<?> extensionType = Class.forName("Laiwz");
            Class<?> extendableMessage = Class.forName("Laixl");
            Method hasExtension = extendableMessage.getDeclaredMethod("c", extensionType);
            hasExtension.setAccessible(true);
            Object present = hasExtension.invoke(command, extension);
            if (!Boolean.TRUE.equals(present)) {
                throw new IllegalStateException("PlaylistFilterSearchEndpoint extension was not parsed");
            }

            Object payload = extendableMessage
                    .getDeclaredMethod("b", extensionType)
                    .invoke(command, extension);
            Field idField = endpointClass.getDeclaredField("c");
            idField.setAccessible(true);
            Object parsedId = idField.get(payload);
            if (!playlistId.equals(parsedId)) {
                throw new IllegalStateException("Native search command contains an unexpected playlist ID");
            }
            return command;
        } catch (Throwable error) {
            Log.e(TAG, "Native playlist-filter command construction failed", error);
            return null;
        }
    }

    private static void writeVarint(ByteArrayOutputStream output, int value) {
        while ((value & ~0x7f) != 0) {
            output.write((value & 0x7f) | 0x80);
            value >>>= 7;
        }
        output.write(value);
    }

    private static String invokeStringMethod(Object target, String name) {
        try {
            Method method = target.getClass().getDeclaredMethod(name);
            method.setAccessible(true);
            Object value = method.invoke(target);
            return value instanceof String ? (String) value : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String normalizePlaylistId(String value) {
        if (value == null) return null;
        String id = value.trim();
        if (id.isEmpty()) return null;
        String fromUrl = playlistIdFromUrl(id);
        if (fromUrl != null) id = fromUrl;
        if (id.startsWith("VL")) id = id.substring(2);
        return id;
    }

    private static String playlistIdFromUrl(String value) {
        if (value == null) return null;
        int marker = value.indexOf("list=");
        if (marker < 0) return null;
        String id = value.substring(marker + 5);
        int end = id.indexOf('&');
        if (end >= 0) id = id.substring(0, end);
        return id.isEmpty() ? null : id;
    }

    private static Object readField(Object target, String name) {
        if (target == null) return null;
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(target);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void writeField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static String safeString(Object value) {
        try {
            return String.valueOf(value);
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static final class BindingState {
        final WeakReference<Object> metadata;
        final WeakReference<Object> model;
        final Object originalCommand;

        BindingState(Object metadata, Object model, Object originalCommand) {
            this.metadata = new WeakReference<>(metadata);
            this.model = new WeakReference<>(model);
            this.originalCommand = originalCommand;
        }
    }

    private static final class BindingRef {
        final WeakReference<Object> binding;
        final WeakReference<Object> metadata;
        final WeakReference<Object> model;

        BindingRef(WeakReference<Object> binding,
                   WeakReference<Object> metadata,
                   WeakReference<Object> model) {
            this.binding = binding;
            this.metadata = metadata;
            this.model = model;
        }
    }
}
