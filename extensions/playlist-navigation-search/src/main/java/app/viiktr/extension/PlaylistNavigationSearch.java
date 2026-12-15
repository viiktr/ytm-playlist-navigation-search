package app.viiktr.extension;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.MenuItem;

import java.io.ByteArrayOutputStream;
import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Array;
import java.util.IdentityHashMap;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import java.util.ArrayList;
import java.util.List;

/**
 * Runtime half of the playlist-navigation-search patch.
 *
 * Adds a second native YTM toolbar item by cloning the existing playlist
 * Comments action model and changing only the clone's icon and command.
 * The original toolbar actions remain intact.
 */
public final class PlaylistNavigationSearch {
    private static final String TAG = "PlaylistNavigationSearch";
    private static final String SETTING_KEY = "morphe_music_playlist_navigation_search";
    private static final String HIDE_SHARE_SETTING_KEY = "morphe_music_playlist_navigation_search_hide_share";
    private static final int COMMENTS_ICON_TYPE = 243;
    private static final int SEARCH_ICON_TYPE = 60;
    // YTM icon enum: SHARE(48). Confirmed in the decompiled enum baseline; target runtime remains to be verified.
    private static final int SHARE_ICON_TYPE = 48;
    private static final int PLAYLIST_FILTER_SEARCH_EXTENSION = 1986;

    private static volatile WeakReference<Object> settingsFragment = new WeakReference<>(null);
    private static volatile String currentPlaylistId;

    private PlaylistNavigationSearch() {
    }

    /** Called before the Morphe settings fragment rewrites its peer register. */
    public static void captureSettingsFragment(Object fragment) {
        settingsFragment = new WeakReference<>(fragment);
    }

    /** Defers insertion until all onCreatePreferences hooks have finished. */
    public static void addAppearancePreference() {
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() {
                addAppearancePreferenceNow();
            }
        });
    }

    /** Adds a persistent switch to Morphe's Appearance preference screen. */
    private static void addAppearancePreferenceNow() {
        Object fragment = settingsFragment.get();
        if (fragment == null) return;

        try {
            Object root = invoke(fragment, "getPreferenceScreen");
            if (root == null) return;

            Object existing = findPreference(root, SETTING_KEY);
            if (existing != null) return;

            Object appearance = findPreference(root, "morphe_appearance_screen");
            if (appearance == null) {
                Log.w(TAG, "Morphe Appearance preference screen was not found; switch was not added.");
                return;
            }

            Context context = (Context) invoke(fragment, "getContext");
            if (context == null) return;

            Class<?> switchClass = Class.forName("androidx.preference.SwitchPreferenceCompat");
            Constructor<?> constructor = switchClass.getConstructor(Context.class);
            Object preference = constructor.newInstance(context);

            invoke(preference, "setKey", new Class<?>[]{String.class}, SETTING_KEY);
            invoke(preference, "setTitle", new Class<?>[]{CharSequence.class}, "Find in playlist");
            invoke(preference, "setSummary", new Class<?>[]{CharSequence.class},
                    "Add a separate Search button beside the existing playlist header actions.");
            invoke(preference, "setDefaultValue", new Class<?>[]{Object.class}, Boolean.TRUE);
            invoke(preference, "setPersistent", new Class<?>[]{boolean.class}, true);
            invoke(preference, "setOrder", new Class<?>[]{int.class}, 10000);

            Class<?> preferenceClass = Class.forName("androidx.preference.Preference");
            Method addPreference = appearance.getClass().getMethod("addPreference", preferenceClass);
            addPreference.invoke(appearance, preference);

            Object hideShareExisting = findPreference(root, HIDE_SHARE_SETTING_KEY);
            if (hideShareExisting == null) {
                Object hideSharePreference = constructor.newInstance(context);
                invoke(hideSharePreference, "setKey", new Class<?>[]{String.class}, HIDE_SHARE_SETTING_KEY);
                invoke(hideSharePreference, "setTitle", new Class<?>[]{CharSequence.class}, "Hide playlist Share button");
                invoke(hideSharePreference, "setSummary", new Class<?>[]{CharSequence.class},
                        "Hide Share from the playlist header so Search can take its place.");
                invoke(hideSharePreference, "setDefaultValue", new Class<?>[]{Object.class}, Boolean.FALSE);
                invoke(hideSharePreference, "setPersistent", new Class<?>[]{boolean.class}, true);
                invoke(hideSharePreference, "setOrder", new Class<?>[]{int.class}, 10001);
                addPreference.invoke(appearance, hideSharePreference);
            }

            Log.i(TAG, "Added playlist Search and Share visibility switches to Morphe Appearance.");
        } catch (Throwable error) {
            Log.e(TAG, "Could not add Find in playlist to Morphe Appearance.", error);
        }
    }

    /**
     * Filters only the playlist Share action from the native toolbar model list.
     * Returning a copy avoids mutating a server-owned or immutable response list.
     */
    public static List<?> filterShareButtonList(Object presenter, List<?> buttons) {
        if (buttons == null || buttons.isEmpty()) return buttons;

        boolean hideShare = isHideShareEnabled(presenter);
        Log.i(TAG, "Toolbar action-list hook reached; actions=" + buttons.size()
                + ", playlistId=" + (currentPlaylistId == null ? "missing" : "captured")
                + ", hideShare=" + hideShare);

        if (!hideShare) return buttons;

        ArrayList<Object> updated = new ArrayList<>(buttons.size());
        boolean changed = false;
        for (Object button : buttons) {
            boolean isShare = false;
            try {
                Object icon = readField(button, "m");
                isShare = icon != null && readIntField(icon, "b") == SHARE_ICON_TYPE;
            } catch (Throwable error) {
                Log.w(TAG, "Could not inspect a toolbar action while filtering Share.", error);
            }

            if (isShare) {
                changed = true;
                Log.i(TAG, "Removed native playlist Share action.");
            } else {
                updated.add(button);
            }
        }
        return changed ? updated : buttons;
    }

    private static Object cloneAsSearchButton(Object sourceButton, String playlistId) throws Exception {
        Object searchCommand = buildPlaylistSearchCommand(playlistId);
        Object builder = invoke(sourceButton, "toBuilder");
        invoke(builder, "copyOnWrite");
        Object mutableButton = readField(builder, "instance");

        writeField(mutableButton, "r", searchCommand);
        replaceIconField(mutableButton);
        try { replaceLabelField(mutableButton, "u"); } catch (Throwable ignored) {}
        try { replaceNestedLabelField(mutableButton, "v"); } catch (Throwable ignored) {}

        return invoke(builder, "build");
    }

    private static boolean isHideShareEnabled(Object presenter) {
        Context context = findContext(presenter);
        if (context == null) {
            Log.w(TAG, "Cannot resolve toolbar Context; keeping Share visible");
            return false;
        }
        try {
            SharedPreferences preferences = PlaylistSearchRuntime.findPreferences(
                    context, HIDE_SHARE_SETTING_KEY, "morphe_addon_prefs");
            return preferences.getBoolean(HIDE_SHARE_SETTING_KEY, false);
        } catch (Throwable error) {
            Log.w(TAG, "Could not read Hide Share preference; keeping Share visible", error);
            return false;
        }
    }

    /**
     * Adds a second native toolbar item immediately alongside the existing
     * Comments item. The original Comments model is never modified.
     *
     * The clone is passed back through Lhjj.b(...), so YouTube Music creates
     * the view and its normal native command-dispatch listener.
     */
    // Keep YTM's desugared Optional opaque: the injected hook passes its runtime instance through reflection.
    public static void addSearchButtonBesideShare(
            Object presenter, android.view.Menu menu, Object button, Object optional, int group, int order) {
        if (presenter == null || menu == null || button == null || !isEnabled(presenter)) return;

        try {
            Object icon = readField(button, "m");
            if (icon == null || readIntField(icon, "b") != SHARE_ICON_TYPE) return;

            currentPlaylistId = null;
            String playlistId = findPlaylistIdInAction(button);
            if (playlistId == null || playlistId.isEmpty()) {
                Log.w(TAG, "Share action found, but no playlist ID was present in its native command model");
                return;
            }
            currentPlaylistId = playlistId;

            Object searchCommand = buildPlaylistSearchCommand(playlistId);
            Object builder = invoke(button, "toBuilder");
            invoke(builder, "copyOnWrite");
            Object mutableButton = readField(builder, "instance");

            // The Share action's primary click command is Lakdq.r in YTM 9.50.51.
            // Do not pick the first Laknd field: q/r/s are different command slots.
            writeField(mutableButton, "r", searchCommand);
            replaceIconField(mutableButton);
            try { replaceLabelField(mutableButton, "u"); } catch (Throwable ignored) {}
            try { replaceNestedLabelField(mutableButton, "v"); } catch (Throwable ignored) {}

            Object searchButton = invoke(builder, "build");
            Method binder = findToolbarBinder(presenter, menu, button, optional);

            // Remember existing MenuItems so we can identify the exact item
            // created by YTM's native binder without depending on obfuscated IDs.
            IdentityHashMap<MenuItem, Boolean> existingItems = new IdentityHashMap<>();
            for (int i = 0; i < menu.size(); i++) {
                existingItems.put(menu.getItem(i), Boolean.TRUE);
            }

            binder.invoke(presenter, menu, searchButton, optional, group, order);

            // Morphe PR #5200 uses SHOW_AS_ACTION_ALWAYS for the playlist-page
            // Search action. YTM's action-model binder otherwise inherits the
            // Share item's overflow placement, leaving Search in the 3-dot menu.
            forceSearchActionVisible(menu, existingItems);
            Log.i(TAG, "Added native Find in playlist button before Share for playlist " + playlistId);
        } catch (Throwable error) {
            Log.e(TAG, "Could not clone Share into a separate playlist Search toolbar item; original controls remain unchanged", error);
        }
    }

    /**
     * Forces the newly bound Find in playlist item into the visible action bar.
     * This mirrors Morphe's PlaylistSearchPatch menuItem.setShowAsAction(ALWAYS).
     */
    private static void forceSearchActionVisible(
            android.view.Menu menu, IdentityHashMap<MenuItem, Boolean> existingItems) {
        boolean found = false;
        for (int i = 0; i < menu.size(); i++) {
            MenuItem item = menu.getItem(i);
            if (item == null) continue;

            CharSequence title = item.getTitle();
            boolean isNewItem = !existingItems.containsKey(item);
            boolean isSearchTitle = title != null
                    && "Find in playlist".contentEquals(title);

            if (isNewItem || isSearchTitle) {
                item.setTitle("Find in playlist");
                item.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
                item.setVisible(true);
                Log.i(TAG, "Forced Find in playlist into the visible action bar; itemId="
                        + item.getItemId() + ", wasNew=" + isNewItem);
                found = true;
                if (isSearchTitle) return;
            }
        }

        if (!found) {
            Log.w(TAG, "Native binder returned without an identifiable Search MenuItem; "
                    + "action-bar placement could not be forced. menuSize=" + menu.size());
        }
    }

    /**
     * The Lhck argument previously used for playlist capture is a BrowseModel:
     * its b() accessor returns the status string, not a browse ID. Resolve the
     * playlist ID from the bound Share action's nested command protobuf instead.
     */
    private static String findPlaylistIdInAction(Object action) {
        try {
            return findPlaylistIdInObject(action, new IdentityHashMap<Object, Boolean>(), 0, new int[]{0});
        } catch (Throwable error) {
            Log.w(TAG, "Could not inspect the Share command for a playlist ID", error);
            return null;
        }
    }

    private static String findPlaylistIdInObject(
            Object value, IdentityHashMap<Object, Boolean> seen, int depth, int[] visited) {
        if (value == null || depth > 8 || visited[0]++ > 256) return null;
        if (value instanceof String) return extractPlaylistId((String) value);
        if (value instanceof CharSequence) return extractPlaylistId(value.toString());
        if (value instanceof byte[]) {
            return extractPlaylistId(new String((byte[]) value, StandardCharsets.UTF_8));
        }
        Class<?> type = value.getClass();
        if (type.isPrimitive() || value instanceof Number || value instanceof Boolean
                || value instanceof Character || value instanceof Enum<?> || value instanceof Class<?>) return null;
        if (seen.put(value, Boolean.TRUE) != null) return null;

        if (type.isArray()) {
            int length = Math.min(Array.getLength(value), 128);
            for (int i = 0; i < length; i++) {
                String found = findPlaylistIdInObject(Array.get(value, i), seen, depth + 1, visited);
                if (found != null) return found;
            }
            return null;
        }
        if (value instanceof Iterable<?>) {
            for (Object item : (Iterable<?>) value) {
                String found = findPlaylistIdInObject(item, seen, depth + 1, visited);
                if (found != null) return found;
            }
        }

        // j$.util.Optional is deliberately treated reflectively to avoid a hard
        // compile-time dependency on the desugared library type.
        if (type.getName().endsWith("Optional")) {
            try {
                Object present = type.getMethod("isPresent").invoke(value);
                if (Boolean.TRUE.equals(present)) {
                    Object nested = type.getMethod("get").invoke(value);
                    String found = findPlaylistIdInObject(nested, seen, depth + 1, visited);
                    if (found != null) return found;
                }
            } catch (Throwable ignored) {}
        }

        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(field.getModifiers())
                        || field.getType().isPrimitive()) continue;
                try {
                    field.setAccessible(true);
                    String found = findPlaylistIdInObject(field.get(value), seen, depth + 1, visited);
                    if (found != null) return found;
                } catch (Throwable ignored) {}
            }
        }
        return null;
    }

    private static String extractPlaylistId(String text) {
        if (text == null || text.isEmpty()) return null;
        String candidate = text.trim();
        if (candidate.startsWith("VL")) candidate = candidate.substring(2);
        if (isPlaylistId(candidate)) return candidate;

        java.util.regex.Matcher matcher = Pattern.compile(
                "(?:VL)?(?:PL|UU|LL|FL|OLAK5uy_|MPSP)[A-Za-z0-9_-]{8,64}")
                .matcher(text);
        while (matcher.find()) {
            candidate = matcher.group();
            if (candidate.startsWith("VL")) candidate = candidate.substring(2);
            if (isPlaylistId(candidate)) return candidate;
        }
        return null;
    }

    private static Field findFieldByType(Object target, Class<?> expectedType) throws Exception {
        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(field.getModifiers())) continue;
                if (expectedType.isAssignableFrom(field.getType())) {
                    field.setAccessible(true);
                    return field;
                }
            }
        }
        throw new NoSuchFieldException("No " + expectedType.getName() + " field in " + target.getClass().getName());
    }

    private static Method findToolbarBinder(Object presenter, Object menu, Object button, Object optional)
            throws Exception {
        for (Class<?> type = presenter.getClass(); type != null; type = type.getSuperclass()) {
            for (Method method : type.getDeclaredMethods()) {
                Class<?>[] parameters = method.getParameterTypes();
                if (!method.getName().equals("b") || parameters.length != 5) continue;
                if (!android.view.Menu.class.isAssignableFrom(parameters[0])) continue;
                if (!parameters[1].isAssignableFrom(button.getClass())) continue;
                if (optional != null && !parameters[2].isAssignableFrom(optional.getClass())) continue;
                if (parameters[3] != Integer.TYPE || parameters[4] != Integer.TYPE) continue;
                method.setAccessible(true);
                return method;
            }
        }
        throw new NoSuchMethodException("Lhjj.b(Menu, Lakdq, Optional, int, int)");
    }

    /**
     * Replaces only the primary command of the Comments server button. The
     * original proto is cloned; no shared page response object is mutated.
     */
    public static Object replaceCommentsButton(Object presenter, Object button) {
        if (button == null || !isEnabled(presenter)) return button;

        final String playlistId = currentPlaylistId;
        if (playlistId == null) return button;

        try {
            Object icon = readField(button, "m");
            if (icon == null || readIntField(icon, "b") != COMMENTS_ICON_TYPE) return button;

            Object searchCommand = buildPlaylistSearchCommand(playlistId);

            Object builder = invoke(button, "toBuilder");
            invoke(builder, "copyOnWrite");
            Object mutableButton = readField(builder, "instance");
            writeField(mutableButton, "q", searchCommand);
            replaceIconField(mutableButton);

            // Update the button's accessibility label while preserving its style.
            replaceLabelField(mutableButton, "u");
            replaceNestedLabelField(mutableButton, "v");

            Object replacement = invoke(builder, "build");
            Log.i(TAG, "Replaced playlist Comments command with native search for " + playlistId);
            return replacement;
        } catch (Throwable error) {
            Log.e(TAG, "Could not replace the playlist Comments command; keeping original action.", error);
            return button;
        }
    }

    private static boolean isEnabled(Object presenter) {
        Context context = findContext(presenter);
        if (context == null) {
            // Do not silently disable the feature merely because the obfuscated
            // presenter does not expose its Context in field "a".
            Log.w(TAG, "Cannot resolve toolbar Context; allowing Search hook to continue");
            return true;
        }
        try {
            SharedPreferences preferences = PlaylistSearchRuntime.findPreferences(
                    context, SETTING_KEY, "morphe_addon_prefs");
            boolean enabled = preferences.getBoolean(SETTING_KEY, true);
            Log.i(TAG, "Find in playlist preference enabled=" + enabled);
            return enabled;
        } catch (Throwable error) {
            Log.w(TAG, "Could not read Find in playlist preference; using enabled default", error);
            return true;
        }
    }

    /** Resolves Context without assuming a particular obfuscated presenter field. */
    private static Context findContext(Object target) {
        if (target == null) return null;
        if (target instanceof Context) return (Context) target;
        if (target instanceof android.view.View) return ((android.view.View) target).getContext();

        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(field.getModifiers())) continue;
                try {
                    field.setAccessible(true);
                    Object value = field.get(target);
                    if (value instanceof Context) return (Context) value;
                    if (value instanceof android.view.View) {
                        return ((android.view.View) value).getContext();
                    }
                } catch (Throwable ignored) {
                    // Continue through the presenter fields.
                }
            }
        }

        // Some YTM presenters retain their Activity through a small owner object.
        try {
            Object owner = invoke(target, "getActivity");
            if (owner instanceof Context) return (Context) owner;
        } catch (Throwable ignored) {}
        try {
            Object context = invoke(target, "getContext");
            if (context instanceof Context) return (Context) context;
        } catch (Throwable ignored) {}
        return null;
    }

    private static Object buildPlaylistSearchCommand(String playlistId) throws Exception {
        /*
         * Current YTM 9.50.51 DEX:
         * Laplu.b is the generated PlaylistFilterSearchEndpoint extension
         * on Laknd, with extension field number 1986.
         * Laplu.c is the endpoint's playlist_id string (protobuf field 2).
         */
        ByteArrayOutputStream endpoint = new ByteArrayOutputStream();
        writeVarint(endpoint, 18); // field 2, wire type 2
        byte[] id = playlistId.getBytes(StandardCharsets.UTF_8);
        writeVarint(endpoint, id.length);
        endpoint.write(id);

        ByteArrayOutputStream commandBytes = new ByteArrayOutputStream();
        writeVarint(commandBytes, (PLAYLIST_FILTER_SEARCH_EXTENSION << 3) | 2);
        byte[] endpointBytes = endpoint.toByteArray();
        writeVarint(commandBytes, endpointBytes.length);
        commandBytes.write(endpointBytes);
        byte[] serializedCommand = commandBytes.toByteArray();

        Class<?> registryClass = Class.forName("com.google.protobuf.ExtensionRegistryLite");
        Object registry = registryClass.getMethod("newInstance").invoke(null);

        Object extension = Class.forName("Laplu").getField("b").get(null);
        Method addExtension = null;
        for (Method candidate : registryClass.getMethods()) {
            if ((candidate.getName().equals("add") || candidate.getName().equals("b"))
                    && candidate.getParameterTypes().length == 1
                    && candidate.getParameterTypes()[0].isInstance(extension)) {
                addExtension = candidate;
                break;
            }
        }
        if (addExtension == null) {
            throw new NoSuchMethodException("ExtensionRegistryLite.add(extension)");
        }
        addExtension.invoke(registry, extension);

        Class<?> commandClass = Class.forName("Laknd");
        Object defaultCommand = commandClass.getField("a").get(null);
        Object builder = invoke(defaultCommand, "toBuilder");

        Method mergeFrom = builder.getClass().getMethod(
                "mergeFrom", byte[].class, int.class, int.class, registryClass);
        mergeFrom.invoke(builder, serializedCommand, 0, serializedCommand.length, registry);

        return invoke(builder, "build");
    }

    private static void replaceIconField(Object mutableButton) throws Exception {
        Object icon = readField(mutableButton, "m");
        if (icon == null) return;

        Object builder = invoke(icon, "toBuilder");
        invoke(builder, "copyOnWrite");
        Object mutableIcon = readField(builder, "instance");
        writeField(mutableIcon, "b", SEARCH_ICON_TYPE);
        writeField(mutableButton, "m", invoke(builder, "build"));
    }

    private static void replaceLabelField(Object mutableButton, String fieldName) throws Exception {
        Object label = readField(mutableButton, fieldName);
        if (label == null) return;

        Object builder = invoke(label, "toBuilder");
        invoke(builder, "copyOnWrite");
        Object mutableLabel = readField(builder, "instance");
        writeField(mutableLabel, "c", "Find in playlist");
        writeField(mutableButton, fieldName, invoke(builder, "build"));
    }

    private static void replaceNestedLabelField(Object mutableButton, String fieldName) throws Exception {
        Object wrapper = readField(mutableButton, fieldName);
        if (wrapper == null) return;

        Object wrapperBuilder = invoke(wrapper, "toBuilder");
        invoke(wrapperBuilder, "copyOnWrite");
        Object mutableWrapper = readField(wrapperBuilder, "instance");
        Object label = readField(mutableWrapper, "c");
        if (label != null) {
            Object labelBuilder = invoke(label, "toBuilder");
            invoke(labelBuilder, "copyOnWrite");
            Object mutableLabel = readField(labelBuilder, "instance");
            writeField(mutableLabel, "c", "Find in playlist");
            writeField(mutableWrapper, "c", invoke(labelBuilder, "build"));
        }
        writeField(mutableButton, fieldName, invoke(wrapperBuilder, "build"));
    }

    private static boolean isPlaylistId(String value) {
        if (value == null || value.length() < 10 || value.length() > 64) return false;
        return value.startsWith("PL")
                || value.startsWith("UU")
                || value.startsWith("LL")
                || value.startsWith("FL")
                || value.startsWith("OLAK5uy_")
                || value.startsWith("MPSP");
    }

    private static void writeVarint(ByteArrayOutputStream output, int value) {
        while ((value & ~0x7f) != 0) {
            output.write((value & 0x7f) | 0x80);
            value >>>= 7;
        }
        output.write(value);
    }

    private static Object findPreference(Object group, String key) throws Exception {
        Class<?> charSequence = CharSequence.class;
        Method method = group.getClass().getMethod("findPreference", charSequence);
        return method.invoke(group, key);
    }

    private static Object invoke(Object target, String method) throws Exception {
        return target.getClass().getMethod(method).invoke(target);
    }

    private static Object invoke(Object target, String method, Class<?>[] types, Object... args) throws Exception {
        return target.getClass().getMethod(method, types).invoke(target, args);
    }

    private static Object readField(Object target, String name) throws Exception {
        Field field = findField(target.getClass(), name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static int readIntField(Object target, String name) throws Exception {
        Field field = findField(target.getClass(), name);
        field.setAccessible(true);
        return field.getInt(target);
    }

    private static void writeField(Object target, String name, Object value) throws Exception {
        Field field = findField(target.getClass(), name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static Field findField(Class<?> type, String name) throws NoSuchFieldException {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                // Continue through the generated protobuf / builder superclass chain.
            }
        }
        throw new NoSuchFieldException(type.getName() + "." + name);
    }
}
