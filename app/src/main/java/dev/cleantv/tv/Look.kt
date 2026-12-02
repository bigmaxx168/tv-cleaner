package dev.cleantv.tv

import android.content.res.AssetManager
import java.io.File

/** One bundled look for the TV Cleaner home screen: its config.json and its wallpaper. */
data class ThemePack(
    val id: String,
    val name: String,
    val blurb: String,
    val config: String,
    val wallpaper: ByteArray,
)

/**
 * The looks carried in `assets/themes/`. Each is a config.json the launcher overlays on its own
 * defaults, plus a 1920x1080 wallpaper; the launcher reads them from its data folder.
 */
object Themes {
    private val order = listOf("midnight", "aurora", "ember", "slate", "moss")

    private val names = mapOf(
        "midnight" to ("Midnight" to "Deep navy, one blue glow, a quiet shelf."),
        "aurora" to ("Aurora" to "Teal ribbons over black, five apps across."),
        "ember" to ("Ember" to "A warm copper horizon for a dark room."),
        "slate" to ("Slate" to "Plain grey-blue, no artwork, names always on."),
        "moss" to ("Moss" to "Green dusk behind a glass dock."),
    )

    fun load(assets: AssetManager): List<ThemePack> = order.mapNotNull { id ->
        val config = runCatching {
            assets.open("themes/$id/config.json").use { it.readBytes().decodeToString() }
        }.getOrNull() ?: return@mapNotNull null
        val wallpaper = runCatching {
            assets.open("themes/$id/wallpaper.jpg").use { it.readBytes() }
        }.getOrNull() ?: return@mapNotNull null
        val (name, blurb) = names[id] ?: (id to "")
        ThemePack(id = id, name = name, blurb = blurb, config = config, wallpaper = wallpaper)
    }

    /** The wallpaper bytes for a theme id, for the picker's preview. */
    fun wallpaper(assets: AssetManager, id: String): ByteArray? = runCatching {
        assets.open("themes/$id/wallpaper.jpg").use { it.readBytes() }
    }.getOrNull()
}

/**
 * Puts a look on the TV Cleaner home screen. Files are staged in /data/local/tmp and then written
 * through the launcher's ThemeProvider, so the launcher owns them (on Android 14 a file the shell
 * creates in Android/data cannot be read by the app); `cp` is the fallback for older Android.
 * The owner's dock is kept, and the launcher is restarted so it rereads the look.
 */
object Look {
    private const val DIR = HomeLauncher.CONFIG_DIR
    private const val AUTHORITY = HomeLauncher.THEME_AUTHORITY
    private const val STAGE = "/data/local/tmp/cleantv-look-"

    /** True when the look was written and Home restarted with it. */
    fun apply(conn: TvConnection, config: String, wallpaper: ByteArray?, dock: List<String>): Boolean {
        if (!conn.shell("mkdir -p $DIR && echo ok").output.contains("ok")) return false
        if (!put(conn, "config.json", mergeDock(config, dock).toByteArray())) return false
        if (wallpaper != null) {
            if (!put(conn, "wallpaper.jpg", wallpaper)) return false
        } else {
            conn.shell("rm -f $DIR/wallpaper.jpg 2>/dev/null; content delete --uri content://$AUTHORITY/wallpaper.jpg 2>/dev/null")
        }
        conn.shell(
            "mkdir -p $DIR/wallpapers 2>/dev/null; rm -f $DIR/wallpapers/*.jpg $DIR/wallpapers/*.jpeg " +
                "$DIR/wallpapers/*.png $DIR/wallpapers/*.webp 2>/dev/null",
        )
        put(conn, "theme_revision", System.currentTimeMillis().toString().toByteArray())
        var restarted = restart(conn)
        // A launcher that has never run wipes a folder the shell made before its first start
        // (seen on a TCL with Android 11), so if the look did not survive the restart, write it again.
        if (restarted && readConfig(conn)?.contains("\"theme_id\"") != true) {
            if (!put(conn, "config.json", mergeDock(config, dock).toByteArray())) return false
            if (wallpaper != null) put(conn, "wallpaper.jpg", wallpaper)
            put(conn, "theme_revision", System.currentTimeMillis().toString().toByteArray())
            restarted = restart(conn)
        }
        return restarted
    }

    /** The config.json on the TV now, or null. */
    fun readConfig(conn: TvConnection): String? =
        conn.shell("cat $DIR/config.json 2>/dev/null").output.takeIf { it.contains('{') }

    /** The dock apps in a config.json, so a new look keeps the owner's choice. */
    fun dockOf(config: String?): List<String> {
        if (config == null) return emptyList()
        val body = Regex("\"dock_apps\"\\s*:\\s*\\[(.*?)]", RegexOption.DOT_MATCHES_ALL)
            .find(config)?.groupValues?.get(1) ?: return emptyList()
        return body.split(',')
            .map { it.trim().trim('"') }
            .filter { it.matches(Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+")) }
    }

    /** The theme id last written, if the file carries one. */
    fun activeTheme(config: String?): String? =
        config?.let { Regex("\"theme_id\"\\s*:\\s*\"([a-z0-9_-]+)\"").find(it)?.groupValues?.get(1) }

    /**
     * The owner's current look with their photo as the wallpaper. The cinematic scrim is eased off,
     * otherwise a look built for dark artwork buries the picture under a near-black shade; the layout,
     * the dock and the rest of the settings stay exactly as they were.
     */
    fun forPhoto(config: String): String {
        var out = config.replace(
            Regex("\"theme_id\"\\s*:\\s*\"[a-z0-9_-]+\","),
            "\"theme_id\": \"photo\",",
        )
        out = out.replace(Regex("\"wallpaper\"\\s*:\\s*false"), "\"wallpaper\": true")
        val scrim = Regex("\"cinematic_scrim\"\\s*:\\s*\\d+")
        return when {
            scrim.containsMatchIn(out) -> out.replace(scrim, "\"cinematic_scrim\": $PHOTO_SCRIM")
            Regex("\"cinematic_home\"\\s*:\\s*true").containsMatchIn(out) ->
                out.replaceFirst("{", "{\n  \"cinematic_scrim\": $PHOTO_SCRIM,")
            else -> out
        }
    }

    /** How much of the cinematic shade stays over a photo: enough to read the text, not to hide it. */
    private const val PHOTO_SCRIM = 50

    /** The theme's settings with the owner's dock in place of the theme's sample dock. */
    fun mergeDock(config: String, dock: List<String>): String {
        if (dock.isEmpty()) return config
        val list = dock.joinToString(", ") { "\"$it\"" }
        val brace = config.indexOf('{')
        if (brace < 0) return config
        return config.substring(0, brace + 1) + "\n  \"dock_apps\": [$list]," + config.substring(brace + 1)
    }

    private fun put(conn: TvConnection, name: String, bytes: ByteArray): Boolean {
        val stage = STAGE + name.replace('/', '-')
        val temp = File.createTempFile("look-", ".bin")
        return try {
            temp.writeBytes(bytes)
            conn.push(temp, stage)
            val dir = DIR
            val sub = if (name.startsWith("wallpapers/")) "mkdir -p $dir/wallpapers 2>/dev/null; " else ""
            val out = conn.shell(
                "${sub}rm -f $dir/$name 2>/dev/null; " +
                    "{ o=\$(content write --uri content://$AUTHORITY/$name < $stage 2>&1) && " +
                    "case \"\$o\" in *'Unsupported operation'*) false ;; esac; } || cp $stage $dir/$name 2>/dev/null; " +
                    "rm -f $stage; echo put",
            ).output
            out.contains("put")
        } finally {
            temp.delete()
        }
    }

    private fun restart(conn: TvConnection): Boolean {
        val out = conn.shell(
            "a=\$(settings get secure enabled_accessibility_services); " +
                "am force-stop ${HomeLauncher.PKG}; " +
                "case \"\$(cmd package resolve-activity --brief -a android.intent.action.MAIN " +
                "-c android.intent.category.HOME | tail -n 1)\" in ${HomeLauncher.PKG}/*) " +
                "am start -a android.intent.action.MAIN -c android.intent.category.HOME >/dev/null ;; *) " +
                "am start -n ${HomeLauncher.COMPONENT} >/dev/null ;; esac; " +
                "case \"\$a\" in *${HomeLauncher.PKG}*) sleep 1; " +
                "settings put secure enabled_accessibility_services \"\$a\"; " +
                "settings put secure accessibility_enabled 1; sleep 1; " +
                "settings put secure enabled_accessibility_services ''; " +
                "settings put secure accessibility_enabled 0; sleep 1; " +
                "settings put secure enabled_accessibility_services \"\$a\"; " +
                "settings put secure accessibility_enabled 1 ;; esac; echo restarted",
        ).output
        return out.contains("restarted")
    }
}
