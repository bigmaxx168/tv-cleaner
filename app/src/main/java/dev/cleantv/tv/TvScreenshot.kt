package dev.cleantv.tv

import java.io.File

/** Takes a picture of what is on the TV right now, so the phone can show it. */
object TvScreenshot {
    private const val REMOTE = "/sdcard/cleantv-screen.png"

    fun capture(conn: TvConnection, target: File) {
        val shot = conn.shell("screencap -p $REMOTE")
        if (shot.output.contains("Error") || shot.output.contains("Permission")) {
            throw TvException("The TV would not take a screenshot.")
        }
        try {
            conn.pull(REMOTE, target)
        } finally {
            conn.shell("rm -f $REMOTE")
        }
        if (!target.exists() || target.length() < 1_000L) {
            throw TvException("The TV returned an empty screenshot.")
        }
    }
}
