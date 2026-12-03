package dev.cleantv.tv

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Fetches a launcher APK from GitHub on the phone, so the TV never needs internet access.
 *
 * Redirects are followed by hand (GitHub sends the asset to a second host), the size is capped,
 * and a download that comes back as an error page is rejected rather than handed to `pm install`.
 */
object LauncherFetch {
    private const val MAX_BYTES = 40L * 1024 * 1024
    private const val MIN_BYTES = 20_000L

    fun download(url: String, dest: File): File {
        var current = URL(url)
        var redirects = 0
        while (true) {
            val conn = open(current)
            try {
                when (val code = conn.responseCode) {
                    in 300..399 -> {
                        val next = conn.getHeaderField("Location")
                            ?: throw TvException("GitHub sent a redirect with no address.")
                        if (++redirects > 5) throw TvException("GitHub kept redirecting, so the download was stopped.")
                        current = URL(current, next)
                        continue
                    }
                    200 -> {
                        if (conn.contentLengthLong > MAX_BYTES) {
                            throw TvException("That file is larger than a launcher should be.")
                        }
                        copy(conn, dest)
                        return dest
                    }
                    else -> throw TvException(
                        "GitHub answered ${conn.responseMessage ?: "with an error"} (HTTP $code).",
                    )
                }
            } catch (error: IOException) {
                throw TvException(explain(error), error)
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun open(url: URL): HttpURLConnection = try {
        (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 90_000
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", "TV-Cleaner")
            setRequestProperty("Accept", "application/octet-stream")
        }
    } catch (error: IOException) {
        throw TvException(explain(error), error)
    }

    private fun copy(conn: HttpURLConnection, dest: File) {
        var written = 0L
        conn.inputStream.use { input ->
            dest.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    written += read
                    if (written > MAX_BYTES) {
                        throw TvException("The download grew past a launcher's size and was stopped.")
                    }
                    output.write(buffer, 0, read)
                }
            }
        }
        if (written < MIN_BYTES) {
            dest.delete()
            throw TvException("The download came back empty. Try again in a moment.")
        }
    }

    private fun explain(error: IOException): String {
        val raw = error.message.orEmpty()
        return when {
            error is java.net.UnknownHostException ->
                "This phone cannot reach GitHub. Check its internet connection and try again."
            error is java.net.SocketTimeoutException ->
                "GitHub took too long to answer. Try again in a moment."
            raw.isBlank() -> "The download failed (${error.javaClass.simpleName})."
            else -> "The download failed: $raw"
        }
    }
}
