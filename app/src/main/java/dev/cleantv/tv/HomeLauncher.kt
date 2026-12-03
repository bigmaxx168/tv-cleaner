package dev.cleantv.tv

import java.io.File

/** What the TV currently has for a home screen, and whether it is ours. */
data class HomeLauncherState(
    val installed: Boolean,
    val versionName: String?,
    val currentHome: String?,
    val currentHomePkg: String?,
    val oursIsHome: Boolean,
)

sealed interface Handover {
    /** Home is ours. [disabledStock] is the stock launcher this turned off, if the firmware ignored the preference. */
    data class Done(val disabledStock: String?) : Handover
    data class AlreadyHome(val component: String) : Handover
    /** Nothing was changed; the message says why in plain words. */
    data class Failed(val message: String) : Handover
    /** The switch was undone, so the TV is back on its own home screen. */
    data class RolledBack(val message: String) : Handover
}

/**
 * Installs the TV Cleaner home screen (built from :home, carried in assets) and hands Home over to it.
 *
 * Order matters, and follows what the upstream launcher's build-and-install script does: install on
 * its own, start the new home screen and confirm it came up, ask Android for Home, and only if the
 * firmware ignores that, turn the stock launcher off — then check where Home landed and undo
 * everything if it is not ours.
 */
object HomeLauncher {
    const val PKG = "dev.cleantv.home"
    const val ACTIVITY = "com.gathin.tvhome.MainActivity"
    const val COMPONENT = "$PKG/$ACTIVITY"
    const val APK_TMP = "/data/local/tmp/cleantv-home.apk"
    const val THEME_AUTHORITY = "$PKG.theme"
    const val CONFIG_DIR = "/sdcard/Android/data/$PKG/files"

    private const val HOME_ARGS =
        "-a android.intent.action.MAIN -c android.intent.category.HOME"

    fun state(conn: TvConnection): HomeLauncherState {
        val current = currentHome(conn)
        val listed = conn.shell("pm list packages $PKG").lines().any { it == "package:$PKG" }
        val version = if (listed) {
            conn.shell("dumpsys package $PKG | grep versionName | head -1")
                .firstLine()
                .substringAfter("versionName=", "")
                .trim()
                .ifBlank { null }
        } else {
            null
        }
        return HomeLauncherState(
            installed = listed,
            versionName = version,
            currentHome = current,
            currentHomePkg = current?.substringBefore('/'),
            oursIsHome = current?.substringBefore('/') == PKG,
        )
    }

    /** `pkg/activity`, or null when Android cannot name one (the chooser, or no home screen at all). */
    fun currentHome(conn: TvConnection): String? {
        val out = conn.shell("cmd package resolve-activity --brief $HOME_ARGS").output
        return out.lineSequence()
            .map { it.trim() }
            .lastOrNull { it.contains('/') && !it.contains(' ') && !it.startsWith("priority") }
            ?.takeIf { !it.startsWith("android/") }
    }

    /** Installs the APK, replacing an older copy of ours. Returns null on success, else the TV's own words. */
    fun install(conn: TvConnection, apk: File): String? {
        conn.push(apk, APK_TMP)
        val result = conn.shell("pm install -r -d $APK_TMP")
        conn.shell("rm -f $APK_TMP")
        val text = result.output.trim()
        return when {
            text.contains("Success") -> null
            text.contains("UPDATE_INCOMPATIBLE") ->
                "Another app with the same name, signed with a different key, is on the TV. " +
                    "Uninstall it on the TV first, then try again."
            text.contains("VERIFICATION_FAILURE") || text.contains("INSTALL_FAILED_ABORTED") ->
                "The TV's Play Protect blocked this app. Choose a different launcher from the list."
            text.isBlank() -> "The TV did not say whether the install worked."
            else -> text.take(300)
        }
    }

    fun uninstall(conn: TvConnection): String? {
        val text = conn.shell("pm uninstall $PKG").output.trim()
        return if (text.contains("Success")) null else text.take(300).ifBlank { "The TV did not remove it." }
    }

    /**
     * Makes the installed home screen the one the Home key opens. Blocking; call on a background thread.
     * The caller has already confirmed with the user that this changes the TV's home screen.
     */
    fun handOver(conn: TvConnection, sdk: Int): Handover = handOverTo(conn, sdk, PKG, COMPONENT, "TV Cleaner Home")

    /**
     * The same handover for any launcher: ours, or one of the light ones fetched from GitHub.
     * [label] is the name the messages use, so a failure reads as plain words on the phone.
     */
    fun handOverTo(conn: TvConnection, sdk: Int, pkg: String, component: String, label: String): Handover {
        val before = currentHome(conn)
        if (before?.substringBefore('/') == pkg) return Handover.AlreadyHome(before)
        val stock = before?.substringBefore('/')

        // 1. Start it on its own and see it on screen before anything else changes.
        val start = conn.shell("am start -W -n $component").output
        if (start.contains("Error") || !start.contains("Status: ok")) {
            return Handover.Failed(
                start.lineSequence().firstOrNull { it.contains("Error") }?.trim()
                    ?: "$label did not start.",
            )
        }
        Thread.sleep(700)
        val focused = focusedPackage(conn)
        if (focused != pkg) {
            return Handover.Failed(
                "$label started but the TV went back to ${focused ?: "another app"}. " +
                    "Nothing was changed.",
            )
        }

        // 2. Ask Android for Home. On most TVs the preference alone is enough, and the stock
        //    launcher stays on, which keeps vendor remote buttons working.
        setHome(conn, sdk, pkg, component)
        if (currentHome(conn)?.substringBefore('/') == pkg) return Handover.Done(null)

        // 3. The firmware ignored the preference: the stock launcher has to go off.
        if (stock == null) {
            rollback(conn, before, sdk)
            return Handover.Failed(
                "The TV is asking which home screen to use. Choose $label once on the TV, then come back.",
            )
        }
        if (stock == "android" || isPersistent(conn, stock)) {
            rollback(conn, before, sdk)
            return Handover.Failed(
                "This TV keeps its own home screen even when another is chosen. Nothing was changed.",
            )
        }
        conn.shell("pm disable-user --user 0 $stock")
        Thread.sleep(2_000)
        setHome(conn, sdk, pkg, component)
        val now = currentHome(conn)
        if (now?.substringBefore('/') == pkg) return Handover.Done(stock)

        rollback(conn, before, sdk)
        return Handover.RolledBack(
            "Home stayed with ${now?.substringBefore('/') ?: "the TV's own launcher"}, so the change was undone.",
        )
    }

    /** Puts the TV's own home screen back, for the "use the TV's home screen again" action. */
    fun giveBackHome(conn: TvConnection, sdk: Int, stockComponent: String?): String? {
        val remembered = stockComponent?.takeIf { it.contains('/') && !it.startsWith(PKG) }

        // A launcher that was switched off to make room for ours is invisible to every query,
        // so turn it back on before asking Android where Home should go.
        val candidates = buildList {
            remembered?.substringBefore('/')?.let { add(it) }
            addAll(disabledLaunchers(conn))
        }.distinct().filter { it != PKG }
        candidates.forEach { conn.shell("pm enable $it") }

        val target = remembered
            ?: conn.shell("cmd package query-activities --brief $HOME_ARGS").output
                .lineSequence()
                .map { it.trim() }
                .firstOrNull {
                    it.contains('/') && !it.startsWith(PKG) && !it.startsWith("android/") &&
                        LightLaunchers.all.none { light -> it.startsWith(light.pkg + "/") }
                }
            ?: return "The TV does not list another home screen to go back to."

        val pkg = target.substringBefore('/')
        conn.shell("pm enable $pkg")
        conn.shell("pm enable $pkg/.MainActivity")
        if (sdk >= 29) conn.shell("cmd role add-role-holder --user 0 android.app.role.HOME $pkg")
        conn.shell("cmd package set-home-activity --user 0 $target")
        val now = currentHome(conn)
        return if (now?.substringBefore('/') == pkg) null
        else "Android still points Home at ${now ?: "nothing"}. Open Settings > Apps > Default apps on the TV."
    }

    /** Disabled packages whose names look like launchers, confirmed by a HOME intent filter. */
    private fun disabledLaunchers(conn: TvConnection): List<String> =
        conn.shell("pm list packages -d").lines()
            .map { it.removePrefix("package:").trim() }
            .filter { it.isNotEmpty() && it != PKG && LAUNCHERISH.containsMatchIn(it) }
            .filter { pkg -> LightLaunchers.all.none { it.pkg == pkg } }
            .filter { pkg ->
                conn.shell("dumpsys package $pkg | grep -m1 android.intent.category.HOME")
                    .output.isNotBlank()
            }

    private val LAUNCHERISH = Regex("launcher|home|leanback|tvhome", RegexOption.IGNORE_CASE)

    private fun setHome(conn: TvConnection, sdk: Int, pkg: String = PKG, component: String = COMPONENT) {
        if (sdk >= 29) conn.shell("cmd role add-role-holder --user 0 android.app.role.HOME $pkg")
        conn.shell("cmd package set-home-activity --user 0 $component")
    }

    private fun rollback(conn: TvConnection, before: String?, sdk: Int) {
        val pkg = before?.substringBefore('/') ?: return
        if (pkg == "android") return
        conn.shell("pm enable $pkg")
        if (sdk >= 29) conn.shell("cmd role add-role-holder --user 0 android.app.role.HOME $pkg")
        conn.shell("cmd package set-home-activity --user 0 $before")
    }

    /** A PERSISTENT app cannot be turned off at all; an unreadable flag list is treated as persistent. */
    private fun isPersistent(conn: TvConnection, pkg: String): Boolean {
        val flags = conn.shell("dumpsys package $pkg | grep pkgFlags | head -1").output
        return flags.isBlank() || flags.contains("PERSISTENT")
    }

    private fun focusedPackage(conn: TvConnection): String? =
        Regex("""mFocusedApp=\S*\{[^}]*\bu\d+\s+([A-Za-z_][A-Za-z0-9_]*(?:\.[A-Za-z0-9_]+)+)/""")
            .find(conn.shell("dumpsys activity activities | grep mFocusedApp | head -1").output)
            ?.groupValues?.get(1)
}
