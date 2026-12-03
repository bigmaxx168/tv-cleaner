package dev.cleantv.tv

import java.io.File
import java.util.Locale

/** One release file of TizenTube Cobalt, pinned to the tag this build was written against. */
data class YoutubePlusAsset(
    val name: String,
    val url: String,
    val bytes: Long,
) {
    /** "80.6 MB" / "153 MB" — the size the phone has to download before it can send it on. */
    val size: String
        get() = if (bytes >= 100_000_000L) {
            String.format(Locale.US, "%.0f MB", bytes / 1_000_000.0)
        } else {
            String.format(Locale.US, "%.1f MB", bytes / 1_000_000.0)
        }
}

/** Whether the TV has YouTube+ on it, which version, and which build this TV would download. */
data class YoutubePlusState(
    val installed: Boolean,
    val versionName: String?,
    val asset: YoutubePlusAsset? = null,
)

/**
 * TizenTube Cobalt: an open-source YouTube client for TVs that are not Samsung.
 *
 * It is the same YouTube people know — sign-in, subscriptions, the remote — with the ads and the
 * sponsored segments taken out. It is not from Google, it is not a replacement for the TV's own
 * YouTube unless the owner wants one, and the APK is downloaded on the phone from a fixed GitHub
 * release so the TV never has to reach the internet for it.
 */
object YoutubePlus {
    const val PKG = "io.gh.reisxd.tizentube.cobalt"
    const val ACTIVITY = "dev.cobalt.app.MainActivity"
    const val COMPONENT = "$PKG/$ACTIVITY"
    const val VERSION = "2.0.3"
    const val REPO = "https://github.com/reisxd/TizenTubeCobalt"
    const val LICENSE = "BSD-3-Clause"

    private const val TAG = "v2.0.3"
    private const val BASE = "https://github.com/reisxd/TizenTubeCobalt/releases/download/$TAG"
    private const val TMP = "/data/local/tmp/cleantv-youtube-plus.apk"

    private val arm = YoutubePlusAsset("cobalt-arm.apk", "$BASE/cobalt-arm.apk", 80_570_825L)
    private val arm64 = YoutubePlusAsset("cobalt-arm64.apk", "$BASE/cobalt-arm64.apk", 153_048_724L)

    /** The build that matches the TV's CPU, so a 64-bit TV does not get the 32-bit one. */
    fun assetFor(conn: TvConnection): YoutubePlusAsset {
        val abis = conn.shell("getprop ro.product.cpu.abilist").output
        return if (abis.contains("arm64")) arm64 else arm
    }

    fun state(conn: TvConnection): YoutubePlusState {
        val listed = conn.shell("pm list packages $PKG").lines().any { it.trim() == "package:$PKG" }
        val version = if (listed) {
            conn.shell("dumpsys package $PKG | grep versionName | head -1")
                .output
                .lineSequence()
                .firstOrNull()
                ?.substringAfter("versionName=", "")
                ?.trim()
                ?.ifBlank { null }
        } else {
            null
        }
        return YoutubePlusState(installed = listed, versionName = version, asset = assetFor(conn))
    }

    /** Returns null on success, else the sentence to show. */
    fun install(conn: TvConnection, apk: File): String? =
        ApkInstall.install(conn, apk, TMP, "YouTube+")

    /** Starts it on the TV. Returns null on success, else what the TV said. */
    fun open(conn: TvConnection): String? {
        val out = conn.shell("am start -n $COMPONENT").output
        return if (out.contains("Error") || out.contains("Exception")) {
            out.lineSequence().firstOrNull { it.contains("Error") || it.contains("Exception") }
                ?.trim()
                ?: "The TV would not start YouTube+."
        } else {
            null
        }
    }

    fun remove(conn: TvConnection): String? {
        val text = conn.shell("pm uninstall $PKG").output.trim()
        return if (text.contains("Success")) null else text.take(300).ifBlank { "The TV did not remove it." }
    }
}
