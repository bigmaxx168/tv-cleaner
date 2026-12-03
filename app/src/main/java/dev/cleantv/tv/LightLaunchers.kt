package dev.cleantv.tv

import java.util.Locale

/**
 * A lightweight home screen the app can fetch from GitHub and put on the TV.
 *
 * Every entry is a real release asset with a fixed URL, so the APK the phone downloads is the
 * one this build was written against. The package and activity are checked against the download
 * before anything is installed, and the TV's own launcher is never uninstalled.
 */
data class LightLauncher(
    val id: String,
    val name: String,
    val author: String,
    val pkg: String,
    val activity: String,
    val version: String,
    val apkUrl: String,
    val apkBytes: Long,
    val repo: String,
    val blurb: String,
    val note: String,
    val preview: String,
) {
    val component: String get() = "$pkg/$activity"

    /** "0.6 MB" / "45 KB", the size the phone has to download. */
    val size: String
        get() = if (apkBytes >= 1_000_000) {
            String.format(Locale.US, "%.1f MB", apkBytes / 1_000_000.0)
        } else {
            "${apkBytes / 1024} KB"
        }
}

/**
 * The three launchers offered beside TV Cleaner Home, picked for weight and for being safe to
 * sideload: all are GPL-3.0, all declare the HOME intent filter, none asks for a privileged
 * permission, and each one was installed on a real Android 11 TV without Play Protect blocking it.
 */
object LightLaunchers {

    val all: List<LightLauncher> = listOf(
        LightLauncher(
            id = "flauncher",
            name = "FLauncher",
            author = "osrosal",
            pkg = "me.efesser.flauncher",
            activity = "me.efesser.flauncher.MainActivity",
            version = "2025.07.001",
            apkUrl = "https://github.com/osrosal/flauncher/releases/download/v2025.07.001/flauncher-armeabi-v7a-release.apk",
            apkBytes = 10_581_743,
            repo = "https://github.com/osrosal/flauncher",
            blurb = "The open-source TV launcher most people start with: favourites and app rows " +
                "over your own wallpaper. No ads, no tracking, no account.",
            note = "Built with Flutter, so it is about 10 MB on disk and takes more memory than " +
                "Lite Launcher.",
            preview = "launchers/flauncher.jpg",
        ),
        LightLauncher(
            id = "lite",
            name = "Lite Launcher",
            author = "anujmv",
            pkg = "dev.lite.launcher",
            activity = "dev.lite.launcher.MainActivity",
            version = "1.1",
            apkUrl = "https://github.com/anujmv/lite-tv-launcher/releases/download/v1.1/lite-tv-launcher-v1.1.apk",
            apkBytes = 46_313,
            repo = "https://github.com/anujmv/lite-tv-launcher",
            blurb = "A plain grid of app banners, written for low-RAM TVs: no libraries, no network " +
                "access, 45 KB on disk.",
            note = "Long-press a tile on the TV to move or hide it. There is no settings app.",
            preview = "launchers/lite.jpg",
        ),
        LightLauncher(
            id = "ltv",
            name = "LTvLauncher",
            author = "LeanBitLab",
            pkg = "com.leanbitlab.ltvL",
            activity = "com.leanbitlab.ltvL.MainActivity",
            version = "2026.11.28",
            apkUrl = "https://github.com/leanbitlab-org/LtvLauncher/releases/download/v2026.11.28/LTvLauncher-armeabi-v7a-release.apk",
            apkBytes = 10_019_679,
            repo = "https://github.com/leanbitlab-org/LtvLauncher",
            blurb = "The FLauncher fork with the most in it: favourites and rows, a data-usage widget, " +
                "weather and an OLED screensaver.",
            note = "The richest and the heaviest of the three: it carries a Flutter engine, so it " +
                "takes more memory than the other two.",
            preview = "launchers/ltv.jpg",
        ),
    )

    fun find(id: String): LightLauncher? = all.firstOrNull { it.id == id }
}
