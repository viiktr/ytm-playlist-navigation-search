#!/usr/bin/env python3
"""Apply the m8tec provider to a clean MorpheApp/morphe-patches checkout."""
from pathlib import Path
ROOT = Path(".")
JAVA = ROOT / "extensions/music/src/main/java/app/morphe/extension/music/patches/animatedartwork/AnimatedArtworkPatch.java"
SETTINGS = ROOT / "extensions/music/src/main/java/app/morphe/extension/music/settings/Settings.java"
KOTLIN = ROOT / "patches/src/main/kotlin/app/morphe/patches/music/layout/animatedartwork/AnimatedArtworkPatch.kt"
PROVIDER_SOURCE = Path("m8tec-provider/M8tecArtworkCatalog.java")
PROVIDER_TARGET = ROOT / "extensions/music/src/main/java/app/morphe/extension/music/patches/animatedartwork/M8tecArtworkCatalog.java"

def replace_once(path, old, new):
    data = path.read_text(encoding="utf-8")
    count = data.count(old)
    if count != 1:
        raise SystemExit(f"Expected exactly one integration point in {path}, found {count}: {old[:100]!r}")
    path.write_text(data.replace(old, new), encoding="utf-8")

if not all(p.is_file() for p in (JAVA, SETTINGS, KOTLIN, PROVIDER_SOURCE)):
    raise SystemExit("Required upstream Morphe source files or provider adapter are missing.")
PROVIDER_TARGET.write_text(PROVIDER_SOURCE.read_text(encoding="utf-8"), encoding="utf-8")

replace_once(JAVA, '        YANDEX_MUSIC("_yandex");',
'''        YANDEX_MUSIC("_yandex"),
        M8TEC("_m8tec");''')
replace_once(JAVA, '                case YANDEX_MUSIC -> Settings.YANDEX_MUSIC_VIDEO_SHOT.get();',
'''                case YANDEX_MUSIC -> Settings.YANDEX_MUSIC_VIDEO_SHOT.get();
                case M8TEC -> Settings.M8TEC_ARTWORK.get();''')
replace_once(JAVA, '            return this != APPLE_MUSIC;',
'''            return this != APPLE_MUSIC && this != M8TEC;''')
replace_once(JAVA, '            || Settings.YANDEX_MUSIC_VIDEO_SHOT.get();',
'''            || Settings.YANDEX_MUSIC_VIDEO_SHOT.get() || Settings.M8TEC_ARTWORK.get();''')
replace_once(JAVA, '        volatile boolean appleSearchedWithoutAlbum;',
'''        volatile boolean appleSearchedWithoutAlbum;
        /** m8tec requires album metadata and is retried when the album arrives. */
        volatile boolean m8tecSearchedWithoutAlbum;''')
replace_once(JAVA,
'''                if (previousSong.appleSearchedWithoutAlbum && artworkFile == null) {
                    previousSong.appleSearchedWithoutAlbum = false;
                    executor.execute(() -> findArtwork(previousSong, List.of(ArtworkSource.APPLE_MUSIC)));
                }''',
'''                if (previousSong.appleSearchedWithoutAlbum && artworkFile == null) {
                    previousSong.appleSearchedWithoutAlbum = false;
                    executor.execute(() -> findArtwork(previousSong, List.of(ArtworkSource.APPLE_MUSIC)));
                }
                if (previousSong.m8tecSearchedWithoutAlbum && artworkFile == null) {
                    previousSong.m8tecSearchedWithoutAlbum = false;
                    executor.execute(() -> findArtwork(previousSong, List.of(ArtworkSource.M8TEC)));
                }''')
replace_once(JAVA,
'''        } else {
            String album = song.album;
            String playlistUrl = AppleMusicCatalog.findMotionArtwork(song.title, song.artist, album, song.durationMs);''',
'''        } else if (source == ArtworkSource.M8TEC) {
            String album = song.album;
            if (album == null) song.m8tecSearchedWithoutAlbum = true;
            String playlistUrl = M8tecArtworkCatalog.findMotionArtwork(song.artist, album, song.title);
            variantUrls = playlistUrl == null ? List.of() : HlsDownloader.getVariantUrls(playlistUrl);
        } else {
            String album = song.album;
            String playlistUrl = AppleMusicCatalog.findMotionArtwork(song.title, song.artist, album, song.durationMs);''')

replace_once(SETTINGS,
'''    public static final BooleanSetting YANDEX_MUSIC_VIDEO_SHOT = new BooleanSetting("morphe_music_yandex_music_video_shot", FALSE, true);
    public static final BooleanSetting FULLSCREEN_ANIMATED_PLAYER = new BooleanSetting("morphe_music_fullscreen_animated_player", FALSE, true, parentsAny(SPOTIFY_CANVAS, APPLE_MUSIC_ARTWORK, YANDEX_MUSIC_VIDEO_SHOT));''',
'''    public static final BooleanSetting YANDEX_MUSIC_VIDEO_SHOT = new BooleanSetting("morphe_music_yandex_music_video_shot", FALSE, true);
    public static final BooleanSetting M8TEC_ARTWORK = new BooleanSetting("morphe_music_m8tec_artwork", FALSE, true);
    public static final BooleanSetting FULLSCREEN_ANIMATED_PLAYER = new BooleanSetting("morphe_music_fullscreen_animated_player", FALSE, true, parentsAny(SPOTIFY_CANVAS, APPLE_MUSIC_ARTWORK, YANDEX_MUSIC_VIDEO_SHOT, M8TEC_ARTWORK));''')
replace_once(SETTINGS,
'''parentsAny(SPOTIFY_CANVAS, YANDEX_MUSIC_VIDEO_SHOT, FULLSCREEN_ANIMATED_PLAYER)''',
'''parentsAny(SPOTIFY_CANVAS, YANDEX_MUSIC_VIDEO_SHOT, M8TEC_ARTWORK, FULLSCREEN_ANIMATED_PLAYER)''')
replace_once(SETTINGS,
'''parentsAny(SPOTIFY_CANVAS, APPLE_MUSIC_ARTWORK, YANDEX_MUSIC_VIDEO_SHOT));''',
'''parentsAny(SPOTIFY_CANVAS, APPLE_MUSIC_ARTWORK, YANDEX_MUSIC_VIDEO_SHOT, M8TEC_ARTWORK));''')

replace_once(KOTLIN,
'''                    SwitchPreference("morphe_music_yandex_music_video_shot", summary = true),''',
'''                    SwitchPreference("morphe_music_yandex_music_video_shot", summary = true),
                    SwitchPreference("morphe_music_m8tec_artwork", summary = true),''')
replace_once(KOTLIN,
'''            "Apple Music and Yandex Music (video shots) in the player, " +''',
'''            "Apple Music, m8tec and Yandex Music (video shots) in the player, " +''')
print("Applied m8tec provider to Morphe Animated Artwork runtime, settings, and preference screen.")
