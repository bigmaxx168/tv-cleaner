package dev.cleantv.tv

enum class Risk { SAFE, CAUTION, CORE }

data class AppNote(
    val label: String? = null,
    val note: String? = null,
    val risk: Risk = Risk.CAUTION,
)

/**
 * Plain-language notes for the packages that show up on most TVs.
 *
 * The point is not to be exhaustive — it is to stop someone from switching off
 * the home screen or the cast receiver without knowing what will break.
 */
object KnownApps {

    private val catalog: Map<String, AppNote> = mapOf(
        // Home screens
        "com.google.android.tvlauncher" to AppNote(
            "Google TV home",
            "This is the home screen itself. Only switch it off after you have picked another launcher.",
            Risk.CORE,
        ),
        "com.google.android.apps.tv.launcherx" to AppNote(
            "Google TV home (newer)",
            "This is the home screen itself. Only switch it off after you have picked another launcher.",
            Risk.CORE,
        ),
        "com.google.android.leanbacklauncher" to AppNote(
            "Android TV home",
            "The classic Android TV home screen. Only switch it off after you have picked another launcher.",
            Risk.CORE,
        ),
        "com.mitv.tvhome" to AppNote(
            "PatchWall home",
            "Xiaomi's home screen with sponsored rows. Pick another launcher before switching it off.",
            Risk.CORE,
        ),
        "com.amazon.tv.launcher" to AppNote(
            "Fire TV home",
            "The Fire TV home screen. Pick another launcher before switching it off.",
            Risk.CORE,
        ),

        // Recommendation and promo rows
        "com.google.android.leanbacklauncher.recommendations" to AppNote(
            "Recommended row",
            "The 'Recommended for you' strip on the home screen.",
            Risk.SAFE,
        ),
        "com.google.android.tvrecommendations" to AppNote(
            "Recommendations service",
            "Feeds suggestions into the home screen. Safe to switch off if you want a quieter home.",
            Risk.SAFE,
        ),
        "com.google.android.backdrop" to AppNote(
            "Backdrop",
            "Decorative background art behind the home screen.",
            Risk.SAFE,
        ),
        "com.google.android.apps.tv.dreamx" to AppNote(
            "Ambient screensaver",
            "The art slideshow the TV shows when idle.",
            Risk.SAFE,
        ),

        // Google apps people often never open
        "com.google.android.videos" to AppNote(
            "Google TV (movies)",
            "The store for renting and buying films.",
            Risk.SAFE,
        ),
        "com.google.android.play.games" to AppNote(
            "Play Games",
            "Achievements and game profiles. Rarely used on a TV.",
            Risk.SAFE,
        ),
        "com.google.android.apps.youtube.music" to AppNote(
            "YouTube Music",
            "Music streaming app.",
            Risk.SAFE,
        ),
        "com.google.android.youtube.tv" to AppNote("YouTube", "The TV version of YouTube.", Risk.SAFE),
        "com.google.android.youtube.tvmusic" to AppNote("YouTube Music (TV)", "Music app for the TV.", Risk.SAFE),
        "com.google.android.apps.mediashell" to AppNote(
            "Cast receiver",
            "Lets you cast from your phone. Switching it off stops Chromecast-style casting.",
            Risk.CAUTION,
        ),
        "com.google.android.katniss" to AppNote(
            "Google Assistant voice search",
            "Voice search from the remote stops working if this is off.",
            Risk.CAUTION,
        ),
        "com.google.android.tv.remote.service" to AppNote(
            "TV remote service",
            "Lets phones act as a remote. Off is fine if you only use this app.",
            Risk.SAFE,
        ),
        "com.google.android.tungsten.setupwraith" to AppNote(
            "TV setup",
            "Used once during first-time setup.",
            Risk.SAFE,
        ),
        "com.google.android.partnersetup" to AppNote("Partner setup", "Background setup helper.", Risk.SAFE),
        "com.google.android.syncadapters.contacts" to AppNote(
            "Contacts sync",
            "Keeps Google contacts in sync. Not needed on a TV.",
            Risk.SAFE,
        ),

        // Core plumbing — keep these
        "com.google.android.gms" to AppNote(
            "Google Play services",
            "Almost everything Google depends on this. Leave it on.",
            Risk.CORE,
        ),
        "com.google.android.gsf" to AppNote(
            "Google Services Framework",
            "Core Google plumbing. Leave it on.",
            Risk.CORE,
        ),
        "com.android.vending" to AppNote(
            "Play Store",
            "With this off you cannot install or update apps from the TV.",
            Risk.CAUTION,
        ),
        "com.google.android.tts" to AppNote(
            "Text to speech",
            "Reads text aloud. Some accessibility features need it.",
            Risk.CAUTION,
        ),
        "com.google.android.marvin.talkback" to AppNote(
            "TalkBack",
            "Screen reader for blind and low-vision users.",
            Risk.CAUTION,
        ),
        "com.google.android.inputmethod.latin" to AppNote(
            "Gboard keyboard",
            "The on-screen keyboard. Turning it off can make text entry impossible.",
            Risk.CAUTION,
        ),
        "com.android.systemui" to AppNote("System interface", "Draws the TV interface. Leave it on.", Risk.CORE),
        "com.android.settings" to AppNote("Settings", "The TV settings app. Leave it on.", Risk.CORE),
        "com.google.android.tv.frameworkpackagestubs" to AppNote(
            "Framework package stubs",
            "Part of the system. Leave it on.",
            Risk.CORE,
        ),

        // Amazon extras
        "com.amazon.tv.legal.notice" to AppNote("Legal notices", "Terms and privacy text.", Risk.SAFE),
        "com.amazon.bueller.photos" to AppNote("Amazon Photos", "Photo slideshow from Amazon.", Risk.SAFE),
        "com.amazon.avod" to AppNote("Prime Video", "Amazon's streaming app.", Risk.SAFE),
        "com.amazon.venezia" to AppNote("Amazon Appstore", "Amazon's app store.", Risk.SAFE),
        "com.amazon.device.controllermanager" to AppNote(
            "Fire TV game controller",
            "Support for Amazon game controllers.",
            Risk.SAFE,
        ),

        // Xiaomi extras
        "com.xiaomi.mitv.tvplayer" to AppNote(
            "Mi TV player",
            "Xiaomi's built-in video player.",
            Risk.CAUTION,
        ),
        "com.mitv.milink" to AppNote("Mi Link", "Screen mirroring from Xiaomi phones.", Risk.SAFE),
        "com.xiaomi.mitv.shop" to AppNote("Mi TV store", "Xiaomi's shopping and app store.", Risk.SAFE),
        "com.xiaomi.tv.gallery" to AppNote("Mi TV gallery", "Photo gallery and screensaver art.", Risk.SAFE),

        // NVIDIA
        "com.nvidia.tegrazone" to AppNote("GeForce NOW store", "Game store front on Shield.", Risk.SAFE),
        "com.nvidia.ota" to AppNote(
            "Shield update",
            "Handles system updates. Leave it on unless you know why.",
            Risk.CAUTION,
        ),

        // Generic
        "com.android.chrome" to AppNote("Chrome", "Web browser.", Risk.SAFE),
        "com.google.android.apps.photos" to AppNote("Google Photos", "Photo library and slideshow.", Risk.SAFE),
        "com.google.android.apps.messaging" to AppNote("Messages", "SMS app that is rarely useful on a TV.", Risk.SAFE),
    )

    fun describe(packageName: String, system: Boolean): AppNote {
        catalog[packageName]?.let { return it }

        val name = packageName.lowercase()
        val looksLikeLauncher = name.contains("launcher") || name.contains("tvhome") || name.endsWith(".home")
        if (looksLikeLauncher) {
            return AppNote(
                label = prettify(packageName),
                note = "This looks like a home screen. Pick another launcher before switching it off.",
                risk = Risk.CORE,
            )
        }

        val looksLikeExtra = listOf(".shop", ".store", ".promo", ".demo", ".ads", ".gallery", ".game", "recommend")
            .any { name.contains(it) }
        if (looksLikeExtra) {
            return AppNote(
                label = prettify(packageName),
                note = "Looks like a vendor extra rather than something you use.",
                risk = Risk.SAFE,
            )
        }

        return if (system) {
            AppNote(
                label = prettify(packageName),
                note = "A preinstalled app with no description here. Check what it does before switching it off.",
                risk = Risk.CAUTION,
            )
        } else {
            AppNote(
                label = prettify(packageName),
                note = "You installed this one, so it is safe to switch off.",
                risk = Risk.SAFE,
            )
        }
    }

    fun label(packageName: String): String = catalog[packageName]?.label ?: prettify(packageName)

    /** "com.vendor.tv.media_player" -> "Media player" */
    fun prettify(packageName: String): String {
        val segments = packageName.split('.').filter { it.isNotBlank() }
        if (segments.isEmpty()) return packageName
        // Package names often end in plumbing ("...learning.activity", "...instagram.android").
        // Walk back past those so the label names the app, not the module.
        var index = segments.lastIndex
        while (index > 0 && segments[index].lowercase() in genericSegments) index -= 1
        val tail = segments[index]
        val words = if (tail.any { it.isUpperCase() } || tail.contains('_') || tail.contains('-')) {
            tail.replace('_', ' ')
                .replace('-', ' ')
                .replace(Regex("([a-z])([A-Z])"), "$1 $2")
                .split(' ')
                .filter { it.isNotBlank() }
        } else {
            splitRun(tail)
        }
        if (words.isEmpty()) return packageName
        return words.joinToString(" ") { word ->
            val lower = word.lowercase()
            if (lower in acronyms) lower.uppercase()
            else word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    }

    /** Short words that are written in capitals: "Android TV Remote", not "Android Tv Remote". */
    private val acronyms = setOf(
        "tv", "os", "hd", "uhd", "hdr", "usb", "dns", "cec", "ir", "pc", "ai", "vr", "ar", "rro",
    )

    /**
     * "androidcleaner" -> "android cleaner", "androidtvremote" -> "android tv remote".
     * Package names written all in lower case carry no word boundaries, so the tail is
     * scanned for the longest known word at each position; anything unmatched is kept
     * as it is, which leaves a name like "aperture" alone.
     */
    private fun splitRun(run: String): List<String> {
        if (run.length < 6) return listOf(run)
        val out = mutableListOf<String>()
        var carry = StringBuilder()
        var i = 0
        while (i < run.length) {
            val match = wordParts.firstOrNull { run.startsWith(it, i) }
            if (match == null) {
                carry.append(run[i])
                i += 1
            } else {
                if (carry.isNotEmpty()) {
                    out += carry.toString()
                    carry = StringBuilder()
                }
                out += match
                i += match.length
            }
        }
        if (carry.isNotEmpty()) out += carry.toString()
        return if (out.size >= 2) out else listOf(run)
    }

    /** Longest first, so "photos" wins over "photo" and "downloads" over "download". */
    private val wordParts = listOf(
        "accessibility", "entertainment", "provision", "framework", "wellbeing",
        "bluetooth", "downloads", "installer", "assistant", "explorer", "calendar",
        "keyboard", "launcher", "settings", "services", "network", "display",
        "gallery", "camera", "player", "photos", "update", "updater", "browser",
        "manager", "partner", "support", "system", "screen", "center", "centre",
        "remote", "cleaner", "android", "google", "amazon", "xiaomi", "nvidia",
        "download", "service", "weather", "digital", "search", "access", "suite",
        "store", "shop", "home", "music", "video", "photo", "files", "file",
        "input", "cast", "audio", "media", "games", "game", "kids", "news",
        "clock", "email", "mail", "maps", "voice", "talk", "play", "setup",
        "config", "live", "wifi", "tv",
    )

    private val genericSegments = setOf(
        "activity", "activities", "api", "app", "apps", "main", "ui", "core", "base",
        "service", "services", "android", "tv", "phone", "mobile", "client", "sdk",
        "lib", "library", "internal", "impl", "common", "util", "utils", "provider",
        "plugin", "module", "feature", "release", "debug",
    )
}
