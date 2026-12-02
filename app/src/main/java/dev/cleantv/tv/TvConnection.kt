package dev.cleantv.tv

import com.flyfishxu.kadb.Kadb
import java.io.Closeable
import java.io.File

class TvException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Thin, blocking wrapper around one ADB transport to a TV.
 *
 * Kadb connects lazily, so the first command is what triggers the authorisation
 * prompt on the TV. Every call here blocks and must run on a background thread.
 */
class TvConnection(val host: String, val port: Int) : Closeable {

    private val kadb: Kadb = Kadb.create(
        host = host,
        port = port,
        connectTimeout = 15_000,
        // The TV may sit on an "Allow debugging?" dialog for a while.
        socketTimeout = 120_000,
    )

    fun shell(command: String): ShellResult = wrap {
        val response = kadb.shell(command)
        ShellResult(response.allOutput, response.exitCode)
    }

    fun push(file: File, remotePath: String) = wrap {
        kadb.push(file, remotePath)
    }

    fun pull(remotePath: String, destination: File) = wrap {
        kadb.pull(destination, remotePath)
    }

    fun install(files: List<File>) = wrap {
        if (files.size == 1) {
            kadb.install(files.first(), "-r")
        } else {
            kadb.installMultiple(files, "-r")
        }
    }

    override fun close() {
        runCatching { kadb.close() }
    }

    private inline fun <T> wrap(block: () -> T): T = try {
        block()
    } catch (error: Throwable) {
        throw TvException(explain(error), error)
    }

    private fun explain(error: Throwable): String {
        val raw = error.message.orEmpty()
        val lower = raw.lowercase()
        return when {
            lower.contains("auth") || lower.contains("unauthorized") ->
                "The TV did not approve this phone. Look at the TV screen and tap Allow, then try again."
            lower.contains("refused") || lower.contains("failed to connect") || lower.contains("connect") ->
                "Nothing answered at $host:$port. Check that network debugging is on and the address is right."
            lower.contains("timeout") || lower.contains("timed out") ->
                "The TV stopped responding. It may have gone to sleep — wake it and try again."
            lower.contains("reset") || lower.contains("closed") || lower.contains("broken pipe") ->
                "The connection to the TV dropped. Reconnect and try again."
            raw.isBlank() -> "The TV rejected the request (${error.javaClass.simpleName})."
            else -> raw
        }
    }
}
