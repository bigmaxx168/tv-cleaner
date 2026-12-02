package dev.cleantv.tv

/** Result of a single `adb shell` command. */
data class ShellResult(val output: String, val exitCode: Int) {
    val ok: Boolean get() = exitCode == 0

    fun lines(): List<String> =
        output.split('\n').map { it.trim() }.filter { it.isNotEmpty() }

    fun firstLine(): String = lines().firstOrNull().orEmpty()

    /** adbd reports failures on stdout for `pm` and `settings`, so both streams matter. */
    fun failed(): Boolean =
        exitCode != 0 ||
            output.contains("Exception") ||
            output.contains("Error:") ||
            output.contains("Failure [")
}

object Shell {
    /** POSIX single-quote escaping, matching what adb does for its own arguments. */
    fun quote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

    /**
     * `input text` takes a shell word where spaces are written as %s and a literal
     * percent must be doubled. Non-ASCII characters cannot be injected this way.
     */
    fun inputText(text: String): String {
        val encoded = buildString {
            text.forEach { ch ->
                when (ch) {
                    ' ' -> append("%s")
                    '%' -> append("%%")
                    else -> append(ch)
                }
            }
        }
        return "input text " + quote(encoded)
    }

    fun hasNonAscii(text: String): Boolean = text.any { it.code > 127 }
}
