package dev.cleantv.tv

import java.io.File

/**
 * Pushes one APK to the TV and installs it, replacing an older copy.
 *
 * Every caller gets the TV's own words back when something fails, turned into one sentence that
 * says what to do next — the same map for our launcher, the launchers from GitHub, and YouTube+.
 */
object ApkInstall {

    /** Returns null when the TV said Success, else a plain sentence for the banner. */
    fun install(conn: TvConnection, apk: File, tmp: String, what: String): String? {
        conn.push(apk, tmp)
        val result = conn.shell("pm install -r -d $tmp")
        conn.shell("rm -f $tmp")
        val text = result.output.trim()
        return when {
            text.contains("Success") -> null
            text.contains("UPDATE_INCOMPATIBLE") ->
                "Another app with the same name, signed with a different key, is on the TV. " +
                    "Uninstall it on the TV first, then try again."
            text.contains("VERIFICATION_FAILURE") || text.contains("INSTALL_FAILED_ABORTED") ->
                "The TV's Play Protect blocked $what. Nothing was installed."
            text.contains("INSUFFICIENT_STORAGE") ->
                "The TV is out of space. Free some up in Storage, then try again."
            text.isBlank() -> "The TV did not say whether the install worked."
            else -> text.take(300)
        }
    }
}
