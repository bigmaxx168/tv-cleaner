package dev.cleantv.tv

import java.io.File

data class TvApp(
    val pkg: String,
    val label: String,
    val apkPath: String?,
    val enabled: Boolean,
    val system: Boolean,
    val note: String?,
    val risk: Risk,
)

data class AppDetails(
    val versionName: String?,
    val installer: String?,
    val firstInstall: String?,
    val apkPath: String?,
    val sizeBytes: Long?,
)

data class LauncherOption(
    val component: String,
    val pkg: String,
    val label: String,
    val isCurrent: Boolean,
)

data class DnsConfig(val mode: String, val specifier: String) {
    val isFiltering: Boolean get() = mode == "hostname" && specifier.isNotBlank()
}

data class StorageInfo(
    val totalBytes: Long,
    val usedBytes: Long,
    val freeBytes: Long,
) {
    val usedFraction: Float
        get() = if (totalBytes <= 0L) 0f else (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
}

/** Everything that talks to `pm`, `settings`, `input` and `cmd` on the TV. */
object TvApps {

    // ---------------------------------------------------------------- packages

    fun list(connection: TvConnection): List<TvApp> {
        val withPaths = connection.shell("pm list packages -f")
        val disabled = connection.shell("pm list packages -d").lines()
            .map { it.removePrefix("package:").trim() }
            .toSet()
        val thirdParty = connection.shell("pm list packages -3").lines()
            .map { it.removePrefix("package:").trim() }
            .toSet()

        val apps = withPaths.lines().mapNotNull { line ->
            val body = line.removePrefix("package:").trim()
            val split = body.lastIndexOf('=')
            if (split <= 0) return@mapNotNull null
            val path = body.substring(0, split)
            val pkg = body.substring(split + 1).trim()
            if (pkg.isBlank()) return@mapNotNull null
            val system = pkg !in thirdParty
            val note = KnownApps.describe(pkg, system)
            TvApp(
                pkg = pkg,
                label = note.label ?: KnownApps.label(pkg),
                apkPath = path.takeIf { it.isNotBlank() },
                enabled = pkg !in disabled,
                system = system,
                note = note.note,
                risk = note.risk,
            )
        }.distinctBy { it.pkg }

        return apps.sortedWith(compareBy({ it.label.lowercase() }, { it.pkg }))
    }

    fun disabledPackages(connection: TvConnection): Set<String> =
        connection.shell("pm list packages -d").lines()
            .map { it.removePrefix("package:").trim() }
            .filter { it.isNotBlank() }
            .toSet()

    /**
     * Switches a package on or off and then re-reads the disabled list, so the UI
     * never claims a change that the TV did not actually apply.
     */
    fun setEnabled(connection: TvConnection, pkg: String, enabled: Boolean): Boolean {
        val primary = if (enabled) "pm enable --user 0 $pkg" else "pm disable-user --user 0 $pkg"
        var result = connection.shell(primary)
        if (result.failed()) {
            val fallback = if (enabled) "pm enable $pkg" else "pm disable-user $pkg"
            result = connection.shell(fallback)
        }
        if (result.failed()) {
            throw TvException(explainPmFailure(result.output, enabled))
        }
        val disabled = runCatching { disabledPackages(connection) }.getOrNull() ?: return true
        val nowDisabled = pkg in disabled
        if (enabled && nowDisabled) {
            throw TvException("The TV kept this app switched off. It may be protected by the manufacturer.")
        }
        if (!enabled && !nowDisabled) {
            throw TvException("The TV did not switch this app off. It may be protected by the manufacturer.")
        }
        return true
    }

    private fun explainPmFailure(output: String, enabled: Boolean): String {
        val detail = output.lines().firstOrNull { it.contains("Exception") || it.contains("Error") || it.contains("Failure") }
            ?: output.lines().firstOrNull { it.isNotBlank() }
            ?: "no detail"
        val action = if (enabled) "switch it back on" else "switch it off"
        return "The TV would not $action: $detail"
    }

    fun details(connection: TvConnection, pkg: String): AppDetails {
        val dump = connection.shell("dumpsys package $pkg").output
        fun field(pattern: String): String? =
            Regex(pattern).find(dump)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }

        val codePath = field("codePath=(\\S+)")
        val size = codePath?.let { path ->
            connection.shell("stat -c %s $path").firstLine().toLongOrNull()
                ?: connection.shell("wc -c < $path").firstLine().trim().toLongOrNull()
        }
        return AppDetails(
            versionName = field("versionName=(\\S+)"),
            installer = field("installerPackageName=(\\S+)"),
            firstInstall = field("firstInstallTime=(.+)"),
            apkPath = codePath,
            sizeBytes = size,
        )
    }

    /** Pulls every APK that makes up the app (base + split configs). */
    fun pullApks(connection: TvConnection, pkg: String, destination: File): List<File> {
        destination.mkdirs()
        val paths = connection.shell("pm path $pkg").lines()
            .map { it.removePrefix("package:").trim() }
            .filter { it.isNotBlank() }
        if (paths.isEmpty()) throw TvException("The TV would not reveal where $pkg is stored.")
        return paths.mapIndexed { index, remote ->
            val name = if (index == 0) "base.apk" else "split-$index.apk"
            val target = File(destination, name)
            connection.pull(remote, target)
            target
        }
    }

    // ---------------------------------------------------------------- launchers

    fun currentLauncher(connection: TvConnection): String? {
        val result = connection.shell(
            "cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME",
        )
        return result.lines().lastOrNull { it.contains('/') }
    }

    fun launchers(connection: TvConnection, apps: List<TvApp>): List<LauncherOption> {
        val current = currentLauncher(connection)
        val installed = apps.associateBy { it.pkg }
        val query = connection.shell(
            "cmd package query-activities -a android.intent.action.MAIN -c android.intent.category.HOME",
        )
        val components = Regex("([A-Za-z0-9_.]+)/([A-Za-z0-9_.$]+)")
            .findAll(query.output)
            .map { "${it.groupValues[1]}/${it.groupValues[2]}" }
            .distinct()
            .filter { component -> installed.containsKey(component.substringBefore('/')) }
            .toMutableSet()

        current?.let { components += it }

        return components.map { component ->
            val pkg = component.substringBefore('/')
            val app = installed[pkg]
            LauncherOption(
                component = component,
                pkg = pkg,
                label = app?.label ?: KnownApps.label(pkg),
                isCurrent = current != null && sameComponent(component, current),
            )
        }.sortedWith(compareByDescending<LauncherOption> { it.isCurrent }.thenBy { it.label.lowercase() })
    }

    private fun sameComponent(a: String, b: String): Boolean {
        fun normalize(value: String): String {
            val pkg = value.substringBefore('/')
            val cls = value.substringAfter('/', "").removePrefix(".")
            return "$pkg/$cls"
        }
        return normalize(a) == normalize(b)
    }

    fun setLauncher(connection: TvConnection, component: String) {
        val result = connection.shell("cmd package set-home-activity $component")
        if (result.failed()) {
            throw TvException("The TV would not change its home screen: ${result.firstLine()}")
        }
        val now = currentLauncher(connection)
        if (now != null && !sameComponent(now, component)) {
            throw TvException("The TV kept its old home screen. Some manufacturers lock this setting.")
        }
    }

    // ---------------------------------------------------------------- dns

    fun dns(connection: TvConnection): DnsConfig = DnsConfig(
        mode = connection.shell("settings get global private_dns_mode").firstLine().ifBlank { "off" },
        specifier = connection.shell("settings get global private_dns_specifier").firstLine()
            .let { if (it == "null") "" else it },
    )

    fun applyDns(connection: TvConnection, mode: String, specifier: String) {
        val modeResult = connection.shell("settings put global private_dns_mode $mode")
        if (modeResult.failed()) {
            throw TvException("The TV would not change its DNS setting: ${modeResult.firstLine()}")
        }
        if (mode == "hostname") {
            val specResult = connection.shell("settings put global private_dns_specifier $specifier")
            if (specResult.failed()) {
                throw TvException("The TV would not accept that DNS address: ${specResult.firstLine()}")
            }
        }
        val applied = dns(connection)
        if (applied.mode != mode) {
            throw TvException("The TV ignored the DNS change. Some models block this setting.")
        }
    }

    // ---------------------------------------------------------------- storage

    fun storage(connection: TvConnection): StorageInfo {
        val result = connection.shell("df -k /data")
        val row = result.lines().lastOrNull { it.split(Regex("\\s+")).size >= 5 }
            ?: throw TvException("The TV did not report its storage.")
        val parts = row.trim().split(Regex("\\s+"))
        val total = parts.getOrNull(1)?.toLongOrNull() ?: 0L
        val used = parts.getOrNull(2)?.toLongOrNull() ?: 0L
        val free = parts.getOrNull(3)?.toLongOrNull() ?: 0L
        return StorageInfo(totalBytes = total * 1024, usedBytes = used * 1024, freeBytes = free * 1024)
    }

    fun trimCaches(connection: TvConnection) {
        val result = connection.shell("pm trim-caches 999G")
        if (result.failed()) {
            throw TvException("The TV would not clear its caches: ${result.firstLine()}")
        }
    }

    // ---------------------------------------------------------------- remote

    fun sendKey(connection: TvConnection, keyCode: Int) {
        val result = connection.shell("input keyevent $keyCode")
        if (result.failed()) {
            throw TvException("The TV did not accept that button press.")
        }
    }

    fun sendText(connection: TvConnection, text: String) {
        if (text.isBlank()) return
        val result = connection.shell(Shell.inputText(text))
        if (result.failed()) {
            throw TvException("The TV did not accept that text.")
        }
    }

    fun launchApp(connection: TvConnection, pkg: String) {
        val categories = listOf(
            "android.intent.category.LEANBACK_LAUNCHER",
            "android.intent.category.LAUNCHER",
        )
        categories.forEach { category ->
            val resolved = connection.shell(
                "cmd package resolve-activity --brief -a android.intent.action.MAIN -c $category $pkg",
            )
            val component = resolved.lines().lastOrNull { it.contains('/') } ?: return@forEach
            val started = connection.shell("am start -n $component")
            if (!started.failed()) return
        }
        throw TvException("The TV could not open ${KnownApps.label(pkg)}.")
    }

    fun launchableApps(connection: TvConnection, apps: List<TvApp>): List<TvApp> {
        val query = connection.shell(
            "cmd package query-activities -a android.intent.action.MAIN -c android.intent.category.LEANBACK_LAUNCHER",
        )
        // Two shapes in the wild: `pkg/.Activity` on one line, and the dumpsys-style
        // ActivityInfo block where the package sits on its own `packageName=` line.
        val slashed = Regex("([A-Za-z0-9_.]+)/[A-Za-z0-9_.$]+")
            .findAll(query.output)
            .map { it.groupValues[1] }
        val fielded = Regex("^\\s*packageName=([A-Za-z0-9_.]+)\\s*$", RegexOption.MULTILINE)
            .findAll(query.output)
            .map { it.groupValues[1] }
        val packages = (slashed + fielded).toSet()
        if (packages.isEmpty()) {
            // Older TVs have no `query-activities`; fall back to everything the user installed.
            val thirdParty = connection.shell("pm list packages -3").lines()
                .map { it.removePrefix("package:").trim() }
                .toSet()
            return apps.filter { it.pkg in thirdParty && it.enabled }
        }
        return apps.filter { it.pkg in packages && it.enabled }
    }
}
