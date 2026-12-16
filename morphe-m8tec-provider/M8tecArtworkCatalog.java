/*
 * M8tec animated artwork lookup adapter for Morphe's AnimatedArtworkPatch.
 *
 * Intended integration point:
 *   M8tecArtworkCatalog.findMotionArtwork(song.title, song.artist, song.album)
 *
 * The provider returns the square HLS playlist URL. Morphe's existing
 * HlsDownloader resolves the variant playlist and downloads the MP4 cache file.
 */
package app.morphe.extension.music.patches.animatedartwork;

import androidx.annotation.Nullable;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import app.morphe.extension.shared.Logger;

public final class M8tecArtworkCatalog {
    private static final String API =
            "https://artwork.m8tec.top/api/v1/artwork/search";

    private M8tecArtworkCatalog() {}

    /**
     * Searches m8tec by artist and album. The API requires both values;
     * callers should wait for album metadata instead of issuing a title-only query.
     *
     * @return square HLS (.m3u8) URL, or null when no animated artwork exists.
     */
    @Nullable
    public static String findMotionArtwork(
            @Nullable String artist,
            @Nullable String album,
            @Nullable String title
    ) {
        if (isBlank(artist) || isBlank(album)) return null;

        HttpURLConnection connection = null;
        try {
            String query = "artist=" + encode(artist)
                    + "&album=" + encode(album)
                    + (isBlank(title) ? "" : "&title=" + encode(title));
            connection = (HttpURLConnection) new URL(API + "?" + query).openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(10000);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("User-Agent", "Morphe-AnimatedArtwork/1.0");

            int status = connection.getResponseCode();
            if (status == HttpURLConnection.HTTP_NOT_FOUND) return null;
            if (status != HttpURLConnection.HTTP_OK) {
                Logger.printDebug(() -> "m8tec artwork API returned HTTP " + status);
                return null;
            }

            try (InputStream input = connection.getInputStream();
                 BufferedReader reader = new BufferedReader(
                         new InputStreamReader(input, StandardCharsets.UTF_8))) {
                StringBuilder body = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line);
                    if (body.length() > 256 * 1024) {
                        Logger.printDebug(() -> "m8tec artwork response exceeded size limit");
                        return null;
                    }
                }

                JSONObject result = new JSONObject(body.toString());
                String url = result.optString("url", null);
                if (isBlank(url) || "null".equalsIgnoreCase(url)) return null;
                if (!url.startsWith("https://")) {
                    Logger.printDebug(() -> "Rejected non-HTTPS m8tec artwork URL");
                    return null;
                }
                return url;
            }
        } catch (Exception exception) {
            Logger.printInfo(() -> "Could not search m8tec animated artwork for "
                    + artist + " - " + album, exception);
            return null;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static String encode(String value) throws Exception {
        return URLEncoder.encode(value, StandardCharsets.UTF_8.name());
    }

    private static boolean isBlank(@Nullable String value) {
        return value == null || value.trim().isEmpty();
    }
}
