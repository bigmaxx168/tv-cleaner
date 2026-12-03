package dev.cleantv

import android.app.Application
import android.content.ContentResolver
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.flyfishxu.kadb.Kadb
import dev.cleantv.data.BackupStore
import dev.cleantv.data.BackupSummary
import dev.cleantv.data.Prefs
import dev.cleantv.data.SentFile
import dev.cleantv.data.Snapshot
import dev.cleantv.data.SnapshotPackage
import dev.cleantv.data.Wallpaper
import dev.cleantv.tv.AppDetails
import dev.cleantv.tv.ApkFetch
import dev.cleantv.tv.Debloat
import dev.cleantv.tv.DebloatSuggestion
import dev.cleantv.tv.DeviceInfo
import dev.cleantv.tv.DeviceInfoReader
import dev.cleantv.tv.Discovery
import dev.cleantv.tv.DnsConfig
import dev.cleantv.tv.FoundDevice
import dev.cleantv.tv.Handover
import dev.cleantv.tv.HomeLauncher
import dev.cleantv.tv.HomeLauncherState
import dev.cleantv.tv.KnownApps
import dev.cleantv.tv.LauncherOption
import dev.cleantv.tv.LightLaunchers
import dev.cleantv.tv.Look
import dev.cleantv.tv.Risk
import dev.cleantv.tv.StorageInfo
import dev.cleantv.tv.ThemePack
import dev.cleantv.tv.Themes
import dev.cleantv.tv.TvApp
import dev.cleantv.tv.TvApps
import dev.cleantv.tv.TvConnection
import dev.cleantv.tv.TvException
import dev.cleantv.tv.TvScreenshot
import dev.cleantv.tv.YoutubePlus
import dev.cleantv.tv.YoutubePlusState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface Screen {
    data object Connect : Screen
    data object Home : Screen
    data object Apps : Screen
    data object Clean : Screen
    data class AppDetail(val pkg: String) : Screen
    data object Remote : Screen
    data object Files : Screen
    data object Storage : Screen
    data object Launcher : Screen
    data object Look : Screen
    data object MyTv : Screen
    data object Dns : Screen
    data object CopyApp : Screen
    data object Backups : Screen
    data object Youtube : Screen
}

enum class AppFilter { All, Preinstalled, Disabled, Installed }

data class ConnectProgress(val title: String, val detail: String)

data class Busy(val title: String, val detail: String = "", val progress: Float? = null)

enum class BannerKind { Info, Success, Problem }

data class Banner(val id: Long, val text: String, val kind: BannerKind)

/** An app on this phone, with what it will cost to send: its base APK plus any split APKs. */
data class PhoneApp(
    val pkg: String,
    val label: String,
    val bytes: Long = 0L,
    val splits: Int = 0,
    val preinstalled: Boolean = false,
) {
    val megabytes: Float get() = bytes / (1024f * 1024f)
}

data class AppState(
    val screen: Screen = Screen.Connect,
    val stack: List<Screen> = emptyList(),
    val lastHost: String = "",
    val lastPort: Int = 5555,
    val connected: Boolean = false,
    val device: DeviceInfo? = null,
    val connectProgress: ConnectProgress? = null,
    val connectError: String? = null,
    val autoConnecting: Boolean = false,
    val foundDevices: List<FoundDevice> = emptyList(),
    val scanning: Boolean = false,
    val apps: List<TvApp> = emptyList(),
    val appsLoading: Boolean = false,
    val launchable: List<TvApp> = emptyList(),
    val appQuery: String = "",
    val appFilter: AppFilter = AppFilter.All,
    val appDetail: TvApp? = null,
    val appDetails: AppDetails? = null,
    val appDetailLoading: Boolean = false,
    val launchers: List<LauncherOption> = emptyList(),
    val launchersLoading: Boolean = false,
    /** Packages of the light launchers from GitHub that are already on the TV. */
    val lightInstalled: Set<String> = emptySet(),
    /** The light launcher the user picked, waiting for the confirmation dialog. */
    val pendingLight: String? = null,
    val home: HomeLauncherState? = null,
    val homeLoading: Boolean = false,
    val themes: List<ThemePack> = emptyList(),
    val activeTheme: String? = null,
    val pendingHandover: Boolean = false,
    val pendingUninstallHome: Boolean = false,
    val screenshot: File? = null,
    val screenshotLoading: Boolean = false,
    val reappeared: List<TvApp> = emptyList(),
    val dns: DnsConfig? = null,
    val dnsLoading: Boolean = false,
    val storage: StorageInfo? = null,
    val storageLoading: Boolean = false,
    val backups: List<BackupSummary> = emptyList(),
    val phoneApps: List<PhoneApp> = emptyList(),
    val phoneAppsLoading: Boolean = false,
    val recentSends: List<SentFile> = emptyList(),
    val pendingDisable: String? = null,
    val cleanPicked: Set<String>? = null,
    val pendingClean: Boolean = false,
    val cleanDone: List<String> = emptyList(),
    val cleanRunning: Boolean = false,
    /** The look to put on the TV when the post-clean offer is confirmed; null when nothing is pending. */
    val pendingSetUpHome: String? = null,
    val youtube: YoutubePlusState? = null,
    val youtubeLoading: Boolean = false,
    /** The download-and-install of YouTube+ the user just asked for, waiting for the dialog. */
    val pendingYoutubePlus: Boolean = false,
    val pendingRemoveYoutube: Boolean = false,
    val busy: Busy? = null,
    val banner: Banner? = null,
) {
    val visibleApps: List<TvApp>
        get() {
            val query = appQuery.trim().lowercase()
            return apps.filter { app ->
                val matchesFilter = when (appFilter) {
                    AppFilter.All -> true
                    AppFilter.Preinstalled -> app.system
                    AppFilter.Disabled -> !app.enabled
                    AppFilter.Installed -> !app.system
                }
                val matchesQuery = query.isEmpty() ||
                    app.label.lowercase().contains(query) ||
                    app.pkg.lowercase().contains(query)
                matchesFilter && matchesQuery
            }
        }
}

class CleanTvViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = Prefs(application)
    private val backups = BackupStore(File(application.filesDir, "backups"))
    private val discovery = Discovery(application)
    private var connection: TvConnection? = null
    private var autoJob: Job? = null

    private val _state = MutableStateFlow(
        AppState(
            lastHost = prefs.lastHost,
            lastPort = prefs.lastPort,
            backups = backups.list(),
            recentSends = prefs.recentSends(),
        ),
    )
    val state = _state.asStateFlow()

    init {
        // Quietly try the TV used last, so opening the app usually lands on Home.
        autoReconnect()
    }

    // ------------------------------------------------------------- navigation

    fun open(screen: Screen) {
        _state.update { current ->
            if (current.screen == screen) current
            else current.copy(stack = current.stack + current.screen, screen = screen)
        }
    }

    fun back(): Boolean {
        val current = _state.value
        if (current.stack.isEmpty()) return false
        _state.update {
            it.copy(screen = it.stack.last(), stack = it.stack.dropLast(1))
        }
        return true
    }

    fun dismissBanner() {
        _state.update { it.copy(banner = null) }
    }

    // ------------------------------------------------------------- connecting

    fun scanForTvs() {
        if (_state.value.scanning) return
        viewModelScope.launch {
            _state.update { it.copy(scanning = true, connectError = null) }
            val found = runCatching { discovery.find() }.getOrDefault(emptyList())
            _state.update { it.copy(scanning = false, foundDevices = found) }
            if (found.isEmpty()) {
                banner("No TVs answered. Check that the TV is awake and on the same Wi-Fi.", BannerKind.Info)
            }
        }
    }

    fun connect(host: String, port: Int, pairingPort: Int?, pairingCode: String?) {
        if (_state.value.connectProgress != null) return
        val cleanHost = host.trim().removePrefix("http://").removeSuffix("/")
        if (cleanHost.isBlank()) {
            _state.update { it.copy(connectError = "Enter the TV's address first.") }
            return
        }
        cancelAutoConnect()
        viewModelScope.launch {
            _state.update {
                it.copy(
                    connectError = null,
                    connectProgress = ConnectProgress("Connecting", "Opening a link to $cleanHost:$port"),
                )
            }
            try {
                if (!pairingCode.isNullOrBlank() && pairingPort != null && pairingPort > 0) {
                    _state.update {
                        it.copy(
                            connectProgress = ConnectProgress(
                                "Pairing",
                                "Sending the code to the TV. Keep the pairing screen open.",
                            ),
                        )
                    }
                    withContext(Dispatchers.IO) {
                        Kadb.pair(cleanHost, pairingPort, pairingCode.trim(), Build.MODEL.ifBlank { "Phone" })
                    }
                }

                _state.update {
                    it.copy(
                        connectProgress = ConnectProgress(
                            "Waiting for approval",
                            "Look at the TV and tap Allow. This can wait for up to two minutes.",
                        ),
                    )
                }

                val (conn, info) = open(cleanHost, port)
                adopt(conn, info, cleanHost, port, pairingPort)
            } catch (error: Throwable) {
                _state.update {
                    it.copy(connectProgress = null, connectError = friendly(error))
                }
            }
        }
    }

    /**
     * Tries the TV that was used last, without any tapping. Runs once when the app
     * starts; a failure just leaves the Connect screen with the address filled in.
     */
    private fun autoReconnect() {
        val host = prefs.lastHost
        if (host.isBlank()) return
        val port = prefs.lastPort
        autoJob = viewModelScope.launch {
            _state.update { it.copy(autoConnecting = true, connectError = null) }
            try {
                val (conn, info) = open(host, port)
                adopt(conn, info, host, port, null)
            } catch (error: Throwable) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                _state.update {
                    it.copy(autoConnecting = false, connectError = friendly(error))
                }
            }
        }
    }

    fun cancelAutoConnect() {
        autoJob?.cancel()
        autoJob = null
        _state.update { it.copy(autoConnecting = false) }
    }

    /** Opens the transport and reads the device; the caller owns the connection. */
    private suspend fun open(host: String, port: Int): Pair<TvConnection, DeviceInfo> =
        withContext(Dispatchers.IO) {
            val fresh = TvConnection(host, port)
            try {
                fresh to DeviceInfoReader.read(fresh)
            } catch (error: Throwable) {
                fresh.close()
                throw error
            }
        }

    private fun adopt(
        conn: TvConnection,
        info: DeviceInfo,
        host: String,
        port: Int,
        pairingPort: Int?,
    ) {
        connection?.close()
        connection = conn
        prefs.lastHost = host
        prefs.lastPort = port
        if (pairingPort != null && pairingPort > 0) prefs.lastPairingPort = pairingPort

        _state.update {
            it.copy(
                connected = true,
                device = info,
                connectProgress = null,
                autoConnecting = false,
                connectError = null,
                screen = Screen.Home,
                stack = emptyList(),
                apps = emptyList(),
                appFilter = AppFilter.All,
                appQuery = "",
            )
        }
        refreshApps(silent = true)
    }

    fun disconnect() {
        autoJob?.cancel()
        autoJob = null
        connection?.close()
        connection = null
        _state.update {
            AppState(
                screen = Screen.Connect,
                lastHost = prefs.lastHost,
                lastPort = prefs.lastPort,
                backups = backups.list(),
                recentSends = prefs.recentSends(),
                foundDevices = it.foundDevices,
            )
        }
    }

    /** Forgets the saved TV so the app stops reconnecting to it on launch. */
    fun forgetLastTv() {
        autoJob?.cancel()
        autoJob = null
        prefs.forgetLastTv()
        _state.update { it.copy(lastHost = "", lastPort = 5555, autoConnecting = false) }
    }

    // ------------------------------------------------------------- apps

    fun setAppQuery(value: String) = _state.update { it.copy(appQuery = value) }

    fun setAppFilter(value: AppFilter) = _state.update { it.copy(appFilter = value) }

    fun refreshApps(silent: Boolean = false) {
        val conn = connection ?: return
        viewModelScope.launch {
            if (!silent) _state.update { it.copy(appsLoading = true) }
            runCatching { withContext(Dispatchers.IO) { TvApps.list(conn) } }
                .onSuccess { list ->
                    val host = _state.value.device?.host
                    val snapshot = host?.let { backups.latestFor(it) }
                    val cameBack = if (snapshot == null) emptyList() else {
                        val now = list.associateBy { it.pkg }
                        snapshot.packages
                            .filter { !it.enabled }
                            .mapNotNull { now[it.pkg] }
                            .filter { it.enabled }
                    }
                    _state.update { it.copy(apps = list, appsLoading = false, reappeared = cameBack) }
                }
                .onFailure { error ->
                    _state.update { it.copy(appsLoading = false) }
                    banner(friendly(error), BannerKind.Problem)
                }
        }
    }

    fun openAppDetail(app: TvApp) {
        _state.update { it.copy(appDetail = app, appDetails = null, appDetailLoading = true) }
        open(Screen.AppDetail(app.pkg))
        val conn = connection ?: return
        viewModelScope.launch {
            val details = runCatching { withContext(Dispatchers.IO) { TvApps.details(conn, app.pkg) } }.getOrNull()
            _state.update { it.copy(appDetails = details, appDetailLoading = false) }
        }
    }

    fun toggleApp(app: TvApp) {
        if (!app.enabled) {
            enableApp(app.pkg)
            return
        }
        // CORE packages are the ones the TV needs to draw itself and to be recoverable.
        // 0TV guards these too: the switch stays on and the reason is said plainly.
        if (app.risk == Risk.CORE) {
            banner(
                "${app.label} is part of how the TV works, so TV Cleaner keeps it on.",
                BannerKind.Info,
            )
            return
        }
        val host = _state.value.device?.host ?: return
        if (backups.latestFor(host) == null) {
            _state.update { it.copy(pendingDisable = app.pkg) }
        } else {
            disableApp(app.pkg)
        }
    }

    fun confirmDisableWithBackup() {
        val pkg = _state.value.pendingDisable ?: return
        _state.update { it.copy(pendingDisable = null) }
        viewModelScope.launch {
            saveSnapshotNow()
            disableApp(pkg)
        }
    }

    fun cancelPendingDisable() = _state.update { it.copy(pendingDisable = null) }

    // ------------------------------------------------------------- cleaning up

    fun openClean() {
        open(Screen.Clean)
        if (_state.value.apps.isEmpty()) refreshApps(silent = true)
    }

    /** What the Clean screen would offer for this TV right now. */
    private fun cleanSuggestions(): List<DebloatSuggestion> {
        val current = _state.value
        return Debloat.suggestions(current.apps, current.home?.currentHomePkg)
    }

    /**
     * What is ticked. Before the user touches anything that is the safe defaults, so the
     * screen is useful on the first visit without guessing on their behalf afterwards.
     */
    fun cleanSelection(): Set<String> = _state.value.cleanPicked
        ?: cleanSuggestions().filter { it.onByDefault }.map { it.app.pkg }.toSet()

    fun toggleCleanPick(pkg: String) {
        val next = cleanSelection().toMutableSet()
        if (!next.add(pkg)) next.remove(pkg)
        _state.update { it.copy(cleanPicked = next) }
    }

    /** Back to the recommended set — the same one the screen opens with. */
    fun pickRecommendedClean() = _state.update { it.copy(cleanPicked = null) }

    fun pickAllClean() {
        _state.update { it.copy(cleanPicked = cleanSuggestions().map { it.app.pkg }.toSet()) }
    }

    fun pickNoClean() = _state.update { it.copy(cleanPicked = emptySet()) }

    fun runClean() {
        if (_state.value.cleanRunning) return
        val picked = cleanSelection()
        if (picked.isEmpty()) return
        val host = _state.value.device?.host ?: return
        if (backups.latestFor(host) == null) {
            _state.update { it.copy(pendingClean = true) }
        } else {
            doClean(picked)
        }
    }

    fun confirmCleanWithBackup() {
        _state.update { it.copy(pendingClean = false) }
        val picked = cleanSelection()
        viewModelScope.launch {
            saveSnapshotNow()
            doClean(picked)
        }
    }

    fun cancelPendingClean() = _state.update { it.copy(pendingClean = false) }

    private fun doClean(picked: Set<String>) {
        val conn = connection ?: return
        viewModelScope.launch {
            _state.update { it.copy(cleanRunning = true) }
            val done = mutableListOf<String>()
            val failed = mutableListOf<String>()
            withContext(Dispatchers.IO) {
                picked.forEach { pkg ->
                    _state.update { it.copy(busy = Busy("Switching off", KnownApps.label(pkg))) }
                    runCatching { TvApps.setEnabled(conn, pkg, false) }
                        .onSuccess { done += pkg }
                        .onFailure { failed += pkg }
                }
            }
            _state.update {
                it.copy(
                    busy = null,
                    cleanRunning = false,
                    cleanDone = done.toList(),
                    // Back to the recommended set, so a second visit opens with ticks on the
                    // apps that arrived since, rather than a blank list.
                    cleanPicked = null,
                )
            }
            refreshApps(silent = true)
            // The offer that follows a clean needs to know what the TV's home screen is right now,
            // and which apps it could draw on the preview shelf.
            refreshLook(silent = true)
            refreshLaunchable()
            when {
                done.isEmpty() -> banner(
                    "The TV would not switch any of those off. It may protect them.",
                    BannerKind.Problem,
                )
                failed.isEmpty() -> banner(
                    "${done.size} ${plural(done.size, "app is", "apps are")} off. Nothing was deleted.",
                    BannerKind.Success,
                )
                else -> banner(
                    "${done.size} off, ${failed.size} would not budge. The TV protects those.",
                    BannerKind.Problem,
                )
            }
        }
    }

    /** Puts back every app the last clean run switched off. */
    fun undoClean() {
        val done = _state.value.cleanDone
        if (done.isEmpty() || _state.value.cleanRunning) return
        val conn = connection ?: return
        viewModelScope.launch {
            _state.update { it.copy(cleanRunning = true) }
            val back = mutableListOf<String>()
            withContext(Dispatchers.IO) {
                done.forEach { pkg ->
                    _state.update { it.copy(busy = Busy("Switching on", KnownApps.label(pkg))) }
                    runCatching { TvApps.setEnabled(conn, pkg, true) }.onSuccess { back += pkg }
                }
            }
            _state.update {
                it.copy(
                    busy = null,
                    cleanRunning = false,
                    cleanDone = if (back.size == done.size) emptyList() else done - back.toSet(),
                )
            }
            refreshApps(silent = true)
            banner(
                if (back.size == done.size) {
                    "${back.size} ${plural(back.size, "app is", "apps are")} back on"
                } else {
                    "${back.size} back on, ${done.size - back.size} would not come back"
                },
                if (back.size == done.size) BannerKind.Success else BannerKind.Problem,
            )
        }
    }

    private fun disableApp(pkg: String) {
        val conn = connection ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = Busy("Switching off", KnownApps.label(pkg))) }
            runCatching { withContext(Dispatchers.IO) { TvApps.setEnabled(conn, pkg, false) } }
                .onSuccess {
                    updateApp(pkg, enabled = false)
                    banner("${KnownApps.label(pkg)} is now off", BannerKind.Success)
                }
                .onFailure { banner(friendly(it), BannerKind.Problem) }
            _state.update { it.copy(busy = null) }
        }
    }

    private fun enableApp(pkg: String) {
        val conn = connection ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = Busy("Switching on", KnownApps.label(pkg))) }
            runCatching { withContext(Dispatchers.IO) { TvApps.setEnabled(conn, pkg, true) } }
                .onSuccess {
                    updateApp(pkg, enabled = true)
                    banner("${KnownApps.label(pkg)} is back on", BannerKind.Success)
                }
                .onFailure { banner(friendly(it), BannerKind.Problem) }
            _state.update { it.copy(busy = null) }
        }
    }

    private fun updateApp(pkg: String, enabled: Boolean) {
        _state.update { current ->
            current.copy(
                apps = current.apps.map { if (it.pkg == pkg) it.copy(enabled = enabled) else it },
                appDetail = current.appDetail?.let { if (it.pkg == pkg) it.copy(enabled = enabled) else it },
            )
        }
    }

    /** Copies the app's APKs onto the phone, so it can be reinstalled later. */
    fun saveApkToPhone(app: TvApp) {
        val conn = connection ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = Busy("Saving the app file", app.label)) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val root = getApplication<Application>().getExternalFilesDir("apks")
                        ?: getApplication<Application>().filesDir
                    val target = File(root, app.pkg)
                    TvApps.pullApks(conn, app.pkg, target)
                }
            }
            _state.update { it.copy(busy = null) }
            result
                .onSuccess { files ->
                    banner("Saved ${files.size} file(s) — ${files.first().parentFile?.absolutePath}", BannerKind.Success)
                }
                .onFailure { banner(friendly(it), BannerKind.Problem) }
        }
    }

    // ------------------------------------------------------------- launcher

    fun refreshLaunchers() {
        val conn = connection ?: return
        viewModelScope.launch {
            _state.update { it.copy(launchersLoading = true) }
            runCatching {
                withContext(Dispatchers.IO) {
                    val apps = _state.value.apps.ifEmpty { TvApps.list(conn) }
                    val installed = LightLaunchers.all
                        .filter { conn.shell("pm list packages ${it.pkg}").output.contains("package:${it.pkg}") }
                        .map { it.pkg }
                        .toSet()
                    Triple(TvApps.launchers(conn, apps), apps, installed)
                }
            }.onSuccess { (options, apps, installed) ->
                _state.update {
                    it.copy(launchers = options, apps = apps, lightInstalled = installed, launchersLoading = false)
                }
            }.onFailure { error ->
                _state.update { it.copy(launchersLoading = false) }
                banner(friendly(error), BannerKind.Problem)
            }
        }
    }

    fun useLauncher(option: LauncherOption) {
        // A light launcher is switched with the checking handover, not the one-line preference.
        LightLaunchers.all.firstOrNull { it.pkg == option.pkg }?.let { light ->
            askForLight(light.id)
            return
        }
        val conn = connection ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = Busy("Changing the home screen", option.label)) }
            runCatching { withContext(Dispatchers.IO) { TvApps.setLauncher(conn, option.component) } }
                .onSuccess {
                    _state.update { current ->
                        current.copy(
                            launchers = current.launchers.map { it.copy(isCurrent = it.component == option.component) },
                        )
                    }
                    banner("${option.label} is now the home screen", BannerKind.Success)
                }
                .onFailure { banner(friendly(it), BannerKind.Problem) }
            _state.update { it.copy(busy = null) }
        }
    }

    // ------------------------------------------------------------- light launchers

    fun askForLight(id: String) = _state.update { it.copy(pendingLight = id) }

    fun cancelLight() = _state.update { it.copy(pendingLight = null) }

    fun confirmLight() {
        val id = _state.value.pendingLight
        _state.update { it.copy(pendingLight = null) }
        if (id != null) useLight(id)
    }

    /**
     * Puts a launcher from GitHub on the TV: download it on the phone, check that the file really
     * is the package named in the catalogue, install it, then hand Home over with the same checks
     * as our own launcher. The TV's own launcher is never uninstalled.
     */
    fun useLight(id: String) {
        val conn = connection ?: return
        val launcher = LightLaunchers.find(id) ?: return
        val sdk = _state.value.device?.sdk ?: 30
        val context = getApplication<Application>()
        val installed = launcher.pkg in _state.value.lightInstalled
        viewModelScope.launch {
            _state.update { it.copy(busy = Busy("Switching the home screen", "Getting ${launcher.name} ready")) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    if (!installed) {
                        val apk = File(context.cacheDir, "light-${launcher.id}.apk")
                        try {
                            _state.update {
                                it.copy(busy = Busy("Downloading ${launcher.name}", "${launcher.size} from GitHub"))
                            }
                            ApkFetch.download(launcher.apkUrl, apk, maxBytes = 40L * 1024 * 1024)
                            val info = context.packageManager.getPackageArchiveInfo(apk.path, 0)
                            if (info?.packageName != launcher.pkg) {
                                throw TvException(
                                    "The file GitHub sent is not ${launcher.name}. Nothing was installed.",
                                )
                            }
                            _state.update {
                                it.copy(busy = Busy("Installing ${launcher.name}", "Sending it to the TV — this can take a minute"))
                            }
                            val error = HomeLauncher.install(conn, apk)
                            if (error != null) throw TvException(error)
                        } finally {
                            apk.delete()
                        }
                    }
                    _state.update {
                        it.copy(
                            busy = Busy(
                                "Switching the home screen",
                                "Showing ${launcher.name}, then asking Android for Home",
                            ),
                        )
                    }
                    HomeLauncher.handOverTo(conn, sdk, launcher.pkg, launcher.component, launcher.name)
                }
            }
            _state.update { it.copy(busy = null) }
            result
                .onSuccess { outcome ->
                    when (outcome) {
                        is Handover.Done -> {
                            rememberStock(outcome.disabledStock)
                            banner(
                                if (outcome.disabledStock == null) "${launcher.name} is now the home screen"
                                else "${launcher.name} is now the home screen — the TV's own launcher was switched off",
                                BannerKind.Success,
                            )
                        }
                        is Handover.AlreadyHome ->
                            banner("${launcher.name} is already the home screen", BannerKind.Info)
                        is Handover.Failed -> banner(outcome.message, BannerKind.Problem)
                        is Handover.RolledBack -> banner(outcome.message, BannerKind.Problem)
                    }
                }
                .onFailure { banner(friendly(it), BannerKind.Problem) }
            refreshLook(silent = true)
            refreshLaunchers()
            refreshApps(silent = true)
        }
    }

    /**
     * Remembers the TV's own launcher when a handover had to switch it off. A launcher this app
     * installed is not the TV's own, so it is never recorded as the thing to go back to.
     */
    private fun rememberStock(pkg: String?) {
        if (pkg == null) return
        if (pkg == HomeLauncher.PKG || LightLaunchers.all.any { it.pkg == pkg }) return
        prefs.stockLauncherOff = pkg
    }

    // ------------------------------------------------------------- YouTube+

    fun openYoutube() {
        open(Screen.Youtube)
        if (_state.value.youtube == null) refreshYoutube(silent = true)
    }

    fun refreshYoutube(silent: Boolean = false) {
        val conn = connection ?: return
        viewModelScope.launch {
            if (!silent) _state.update { it.copy(youtubeLoading = true) }
            runCatching { withContext(Dispatchers.IO) { YoutubePlus.state(conn) } }
                .onSuccess { youtube ->
                    _state.update { it.copy(youtube = youtube, youtubeLoading = false) }
                }
                .onFailure { error ->
                    _state.update { it.copy(youtubeLoading = false) }
                    if (!silent) banner(friendly(error), BannerKind.Problem)
                }
        }
    }

    fun askForYoutubePlus() = _state.update { it.copy(pendingYoutubePlus = true) }

    fun cancelYoutubePlus() = _state.update { it.copy(pendingYoutubePlus = false) }

    fun confirmYoutubePlus() {
        _state.update { it.copy(pendingYoutubePlus = false) }
        installYoutubePlus()
    }

    /**
     * Downloads the pinned release on the phone, checks that the file really is TizenTube, then
     * installs it on the TV. The TV's own YouTube is left exactly as it is.
     */
    fun installYoutubePlus() {
        val conn = connection ?: return
        if (_state.value.busy != null) return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _state.update { it.copy(busy = Busy("Downloading YouTube+", "Finding the right build for this TV")) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val asset = YoutubePlus.assetFor(conn)
                    val apk = File(context.cacheDir, "youtube-plus.apk")
                    try {
                        _state.update {
                            it.copy(
                                busy = Busy(
                                    "Downloading YouTube+",
                                    "${asset.size} from GitHub — keep this screen open",
                                ),
                            )
                        }
                        ApkFetch.download(asset.url, apk, maxBytes = 200L * 1024 * 1024)
                        val info = context.packageManager.getPackageArchiveInfo(apk.path, 0)
                        if (info?.packageName != YoutubePlus.PKG) {
                            throw TvException("The file GitHub sent is not YouTube+. Nothing was installed.")
                        }
                        _state.update {
                            it.copy(
                                busy = Busy(
                                    "Installing YouTube+",
                                    "Sending ${asset.size} to the TV — this can take a minute",
                                ),
                            )
                        }
                        val error = YoutubePlus.install(conn, apk)
                        if (error != null) throw TvException(error)
                    } finally {
                        apk.delete()
                    }
                    YoutubePlus.state(conn)
                }
            }
            _state.update { it.copy(busy = null) }
            result
                .onSuccess { youtube ->
                    _state.update { it.copy(youtube = youtube) }
                    banner(
                        "YouTube+ is on the TV. Open it from here, or from the TV's own app list.",
                        BannerKind.Success,
                    )
                    refreshApps(silent = true)
                }
                .onFailure { banner(friendly(it), BannerKind.Problem) }
        }
    }

    fun openYoutubePlus() {
        val conn = connection ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = Busy("Opening YouTube+", "On the TV")) }
            val result = runCatching { withContext(Dispatchers.IO) { YoutubePlus.open(conn) } }
            _state.update { it.copy(busy = null) }
            result
                .onSuccess { error -> if (error != null) banner(error, BannerKind.Problem) }
                .onFailure { banner(friendly(it), BannerKind.Problem) }
        }
    }

    fun askToRemoveYoutube() = _state.update { it.copy(pendingRemoveYoutube = true) }

    fun cancelRemoveYoutube() = _state.update { it.copy(pendingRemoveYoutube = false) }

    fun removeYoutubePlus() {
        val conn = connection ?: return
        _state.update { it.copy(pendingRemoveYoutube = false) }
        viewModelScope.launch {
            _state.update { it.copy(busy = Busy("Removing YouTube+", "From the TV")) }
            val result = runCatching { withContext(Dispatchers.IO) { YoutubePlus.remove(conn) } }
            _state.update { it.copy(busy = null) }
            result
                .onSuccess { error ->
                    if (error != null) {
                        banner(error, BannerKind.Problem)
                    } else {
                        _state.update {
                            it.copy(
                                youtube = it.youtube?.copy(installed = false, versionName = null)
                                    ?: YoutubePlusState(false, null),
                            )
                        }
                        banner("YouTube+ was removed from the TV.", BannerKind.Info)
                        refreshApps(silent = true)
                    }
                }
                .onFailure { banner(friendly(it), BannerKind.Problem) }
        }
    }

    // ------------------------------------------------------------- home screen look

    fun refreshLook(silent: Boolean = false) {
        val conn = connection ?: return
        viewModelScope.launch {
            if (!silent) _state.update { it.copy(homeLoading = true) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val assets = getApplication<Application>().assets
                    val packs = _state.value.themes.ifEmpty { Themes.load(assets) }
                    val config = Look.readConfig(conn)
                    Triple(HomeLauncher.state(conn), config, packs)
                }
            }
            result.onSuccess { (home, config, packs) ->
                _state.update {
                    it.copy(
                        home = home,
                        homeLoading = false,
                        themes = packs,
                        activeTheme = Look.activeTheme(config),
                    )
                }
            }.onFailure { error ->
                _state.update { it.copy(homeLoading = false) }
                if (!silent) banner(friendly(error), BannerKind.Problem)
            }
        }
    }

    fun installHome() {
        val conn = connection ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _state.update { it.copy(busy = Busy("Installing the home screen", "Sending it to the TV")) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val apk = File(context.cacheDir, "cleantv-home.apk")
                    context.assets.open("home.apk").use { input ->
                        apk.outputStream().use { output -> input.copyTo(output) }
                    }
                    val error = HomeLauncher.install(conn, apk)
                    apk.delete()
                    error
                }
            }
            _state.update { it.copy(busy = null) }
            result
                .onSuccess { error ->
                    if (error == null) banner("TV Cleaner Home is installed on the TV", BannerKind.Success)
                    else banner(error, BannerKind.Problem)
                }
                .onFailure { banner(friendly(it), BannerKind.Problem) }
            refreshLook(silent = true)
        }
    }

    fun askToHandOver() = _state.update { it.copy(pendingHandover = true) }

    fun cancelHandover() = _state.update { it.copy(pendingHandover = false) }

    fun handOverHome() {
        val conn = connection ?: return
        val sdk = _state.value.device?.sdk ?: 30
        _state.update { it.copy(pendingHandover = false) }
        viewModelScope.launch {
            _state.update { it.copy(busy = Busy("Changing the home screen", "Showing it, then asking Android for Home")) }
            val result = runCatching { withContext(Dispatchers.IO) { HomeLauncher.handOver(conn, sdk) } }
            _state.update { it.copy(busy = null) }
            result
                .onSuccess { outcome ->
                    when (outcome) {
                        is Handover.Done -> {
                            // Remember what was switched off, so "put the TV's home screen back"
                            // can turn it on again.
                            rememberStock(outcome.disabledStock)
                            banner(
                                if (outcome.disabledStock == null) "Home is now TV Cleaner Home"
                                else "Home is now TV Cleaner Home — the TV's own launcher was switched off",
                                BannerKind.Success,
                            )
                        }
                        is Handover.AlreadyHome -> banner("TV Cleaner Home is already the home screen", BannerKind.Info)
                        is Handover.Failed -> banner(outcome.message, BannerKind.Problem)
                        is Handover.RolledBack -> banner(outcome.message, BannerKind.Problem)
                    }
                }
                .onFailure { banner(friendly(it), BannerKind.Problem) }
            refreshLook(silent = true)
            refreshApps(silent = true)
        }
    }

    fun askToUninstallHome() = _state.update { it.copy(pendingUninstallHome = true) }

    fun cancelUninstallHome() = _state.update { it.copy(pendingUninstallHome = false) }

    /**
     * The offer that follows a clean: install the launcher if it is not there yet, put the
     * chosen look on it, and hand Home over — one tap, one confirmation.
     */
    fun askToSetUpHome(pack: ThemePack) =
        _state.update { it.copy(pendingSetUpHome = pack.id) }

    fun cancelSetUpHome() = _state.update { it.copy(pendingSetUpHome = null) }

    fun confirmSetUpHome() {
        val id = _state.value.pendingSetUpHome
        _state.update { it.copy(pendingSetUpHome = null) }
        setUpHome(_state.value.themes.firstOrNull { it.id == id })
    }

    private fun setUpHome(pack: ThemePack?) {
        val conn = connection ?: return
        val sdk = _state.value.device?.sdk ?: 30
        val context = getApplication<Application>()
        viewModelScope.launch {
            _state.update { it.copy(busy = Busy("Setting up the home screen", "Sending it to the TV")) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    if (_state.value.home?.installed != true) {
                        val apk = File(context.cacheDir, "cleantv-home.apk")
                        context.assets.open("home.apk").use { input ->
                            apk.outputStream().use { output -> input.copyTo(output) }
                        }
                        val error = HomeLauncher.install(conn, apk)
                        apk.delete()
                        if (error != null) throw TvException(error)
                    }
                    if (pack != null) {
                        val dock = Look.dockOf(Look.readConfig(conn))
                        Look.apply(conn, pack.config, pack.wallpaper, dock)
                    }
                    HomeLauncher.handOver(conn, sdk)
                }
            }
            _state.update { it.copy(busy = null) }
            result
                .onSuccess { outcome ->
                    when (outcome) {
                        is Handover.Done -> {
                            // Remember what was switched off, so "put the TV's home screen back"
                            // can turn it on again.
                            rememberStock(outcome.disabledStock)
                            banner(
                                if (outcome.disabledStock == null) "Home is now TV Cleaner Home"
                                else "Home is now TV Cleaner Home — the TV's own launcher was switched off",
                                BannerKind.Success,
                            )
                        }
                        is Handover.AlreadyHome -> banner(
                            "TV Cleaner Home is already the home screen",
                            BannerKind.Info,
                        )
                        is Handover.Failed -> banner(outcome.message, BannerKind.Problem)
                        is Handover.RolledBack -> banner(outcome.message, BannerKind.Problem)
                    }
                }
                .onFailure { banner(friendly(it), BannerKind.Problem) }
            refreshLook(silent = true)
            refreshApps(silent = true)
        }
    }

    fun uninstallHome() {
        val conn = connection ?: return
        val sdk = _state.value.device?.sdk ?: 30
        val currentPkg = _state.value.home?.currentHomePkg
        val stock = prefs.stockLauncherOff.takeIf { it.isNotBlank() }
            ?: currentPkg?.takeIf { pkg ->
                pkg != HomeLauncher.PKG && LightLaunchers.all.none { it.pkg == pkg }
            }
        val ourHomeInstalled = _state.value.home?.installed == true
        _state.update { it.copy(pendingUninstallHome = false) }
        viewModelScope.launch {
            _state.update { it.copy(busy = Busy("Removing the home screen", "Putting the TV's own launcher back")) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val back = HomeLauncher.giveBackHome(conn, sdk, stock)
                    // A launcher the user chose from GitHub is left installed; only our own is removed.
                    val removed = if (ourHomeInstalled) HomeLauncher.uninstall(conn) else null
                    back ?: removed
                }
            }
            _state.update { it.copy(busy = null) }
            result
                .onSuccess { problem ->
                    if (problem == null) {
                        prefs.stockLauncherOff = ""
                        banner("The TV is back on its own home screen", BannerKind.Success)
                    } else {
                        banner(problem, BannerKind.Problem)
                    }
                }
                .onFailure { banner(friendly(it), BannerKind.Problem) }
            refreshLook(silent = true)
        }
    }

    fun applyTheme(pack: ThemePack) {
        val conn = connection ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = Busy("Applying the look", pack.name)) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val dock = Look.dockOf(Look.readConfig(conn))
                    Look.apply(conn, pack.config, pack.wallpaper, dock)
                }
            }
            _state.update { it.copy(busy = null) }
            result
                .onSuccess { applied ->
                    if (applied) {
                        _state.update { it.copy(activeTheme = pack.id) }
                        banner("${pack.name} is on the TV's home screen", BannerKind.Success)
                    } else {
                        banner("The TV did not take the look. Check that TV Cleaner Home is installed.", BannerKind.Problem)
                    }
                }
                .onFailure { banner(friendly(it), BannerKind.Problem) }
        }
    }

    fun applyPhoto(uri: Uri) {
        val conn = connection ?: return
        val resolver = getApplication<Application>().contentResolver
        viewModelScope.launch {
            _state.update { it.copy(busy = Busy("Preparing your photo", "Cropping it to the TV's shape")) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val image = Wallpaper.fromPhoto {
                        resolver.openInputStream(uri) ?: throw TvException("That photo could not be read.")
                    } ?: throw TvException("That photo could not be read.")
                    val current = Look.readConfig(conn)
                    val base = current ?: _state.value.themes.firstOrNull()?.config.orEmpty()
                    val dock = Look.dockOf(current)
                    Look.apply(conn, Look.forPhoto(base), image.jpeg, dock) to image
                }
            }
            _state.update { it.copy(busy = null) }
            result
                .onSuccess { (applied, image) ->
                    if (applied) {
                        _state.update { it.copy(activeTheme = "photo") }
                        banner("Your photo is on the TV's home screen (${image.kilobytes} KB)", BannerKind.Success)
                    } else {
                        banner("The TV did not take the photo. Check that TV Cleaner Home is installed.", BannerKind.Problem)
                    }
                }
                .onFailure { banner(friendly(it), BannerKind.Problem) }
        }
    }

    // ------------------------------------------------------------- my tv

    fun openMyTv() {
        open(Screen.MyTv)
        if (_state.value.screenshot == null) captureScreenshot()
    }

    fun captureScreenshot() {
        val conn = connection ?: return
        if (_state.value.screenshotLoading) return
        val host = _state.value.device?.host ?: conn.host
        val context = getApplication<Application>()
        viewModelScope.launch {
            _state.update { it.copy(screenshotLoading = true) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val dir = File(context.cacheDir, "screens").apply { mkdirs() }
                    val target = File(dir, "$host.png")
                    TvScreenshot.capture(conn, target)
                    target
                }
            }
            _state.update { it.copy(screenshotLoading = false) }
            result
                .onSuccess { file -> _state.update { it.copy(screenshot = file) } }
                .onFailure { banner(friendly(it), BannerKind.Problem) }
        }
    }

    // ------------------------------------------------------------- dns

    fun refreshDns() {
        val conn = connection ?: return
        viewModelScope.launch {
            _state.update { it.copy(dnsLoading = true) }
            runCatching { withContext(Dispatchers.IO) { TvApps.dns(conn) } }
                .onSuccess { config -> _state.update { it.copy(dns = config, dnsLoading = false) } }
                .onFailure { error ->
                    _state.update { it.copy(dnsLoading = false) }
                    banner(friendly(error), BannerKind.Problem)
                }
        }
    }

    fun applyDns(mode: String, specifier: String) {
        val conn = connection ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = Busy("Updating DNS", "Applying the filter on the TV")) }
            runCatching { withContext(Dispatchers.IO) { TvApps.applyDns(conn, mode, specifier) } }
                .onSuccess {
                    _state.update { it.copy(dns = DnsConfig(mode, specifier)) }
                    banner(
                        if (mode == "hostname") "DNS filtering is on" else "DNS is back to normal",
                        BannerKind.Success,
                    )
                }
                .onFailure { banner(friendly(it), BannerKind.Problem) }
            _state.update { it.copy(busy = null) }
        }
    }

    // ------------------------------------------------------------- storage

    fun refreshStorage() {
        val conn = connection ?: return
        viewModelScope.launch {
            _state.update { it.copy(storageLoading = true) }
            runCatching { withContext(Dispatchers.IO) { TvApps.storage(conn) } }
                .onSuccess { info -> _state.update { it.copy(storage = info, storageLoading = false) } }
                .onFailure { error ->
                    _state.update { it.copy(storageLoading = false) }
                    banner(friendly(error), BannerKind.Problem)
                }
        }
    }

    fun clearCaches() {
        val conn = connection ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = Busy("Clearing caches", "Temporary files only — nothing is removed")) }
            val before = _state.value.storage
            runCatching { withContext(Dispatchers.IO) { TvApps.trimCaches(conn) } }
                .onSuccess {
                    val after = runCatching { withContext(Dispatchers.IO) { TvApps.storage(conn) } }.getOrNull()
                    _state.update { it.copy(storage = after ?: before) }
                    val freed = if (before != null && after != null) (after.freeBytes - before.freeBytes) else 0L
                    banner(
                        if (freed > 0) "Freed ${formatBytes(freed)} of cache" else "Caches cleared",
                        BannerKind.Success,
                    )
                }
                .onFailure { banner(friendly(it), BannerKind.Problem) }
            _state.update { it.copy(busy = null) }
        }
    }

    // ------------------------------------------------------------- remote

    fun sendKey(keyCode: Int) {
        val conn = connection ?: return
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { TvApps.sendKey(conn, keyCode) } }
                .onFailure { banner(friendly(it), BannerKind.Problem) }
        }
    }

    fun sendText(text: String) {
        val conn = connection ?: return
        if (text.isBlank()) return
        if (dev.cleantv.tv.Shell.hasNonAscii(text)) {
            banner("Only plain English letters and numbers can be typed this way.", BannerKind.Info)
            return
        }
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { TvApps.sendText(conn, text) } }
                .onSuccess { banner("Text sent to the TV", BannerKind.Success) }
                .onFailure { banner(friendly(it), BannerKind.Problem) }
        }
    }

    fun launchOnTv(pkg: String) {
        val conn = connection ?: return
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { TvApps.launchApp(conn, pkg) } }
                .onFailure { banner(friendly(it), BannerKind.Problem) }
        }
    }

    fun refreshLaunchable() {
        val conn = connection ?: return
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val apps = _state.value.apps.ifEmpty { TvApps.list(conn) }
                    apps to TvApps.launchableApps(conn, apps)
                }
            }.onSuccess { (apps, launchable) ->
                _state.update { it.copy(apps = apps, launchable = launchable) }
            }
        }
    }

    // ------------------------------------------------------------- files

    fun sendFiles(uris: List<Uri>, remoteDirectory: String) {
        val conn = connection ?: return
        if (uris.isEmpty()) return
        val app = getApplication<Application>()
        val resolver = app.contentResolver
        viewModelScope.launch {
            var sent = 0
            uris.forEachIndexed { index, uri ->
                val name = displayName(resolver, uri)
                _state.update {
                    it.copy(
                        busy = Busy(
                            title = "Sending ${index + 1} of ${uris.size}",
                            detail = name,
                            progress = if (uris.isEmpty()) null else index.toFloat() / uris.size,
                        ),
                    )
                }
                runCatching {
                    withContext(Dispatchers.IO) {
                        val temp = File(app.cacheDir, "outbox/$name")
                        temp.parentFile?.mkdirs()
                        resolver.openInputStream(uri)?.use { input ->
                            temp.outputStream().use { output -> input.copyTo(output) }
                        } ?: throw TvException("That file could not be read.")
                        val remote = "$remoteDirectory/${temp.name}"
                        conn.push(temp, remote)
                        temp.delete()
                        remote
                    }
                }.onSuccess { remote ->
                    sent += 1
                    prefs.rememberSend(SentFile(name, remote, System.currentTimeMillis()))
                }.onFailure { error ->
                    banner("$name: ${friendly(error)}", BannerKind.Problem)
                }
            }
            _state.update { it.copy(busy = null, recentSends = prefs.recentSends()) }
            if (sent > 0) banner("Sent $sent file(s) to the TV", BannerKind.Success)
        }
    }

    private fun displayName(resolver: ContentResolver, uri: Uri): String {
        val fallback = uri.lastPathSegment?.substringAfterLast('/') ?: "file"
        return runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) cursor.getString(index) else null
                } else {
                    null
                }
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: fallback
    }

    // ------------------------------------------------------------- backups

    fun refreshBackups() {
        _state.update { it.copy(backups = backups.list()) }
    }

    fun createBackup() {
        viewModelScope.launch { saveSnapshotNow() }
    }

    private suspend fun saveSnapshotNow() {
        val conn = connection ?: return
        _state.update { it.copy(busy = Busy("Saving a backup", "Reading the state of every app")) }
        runCatching { withContext(Dispatchers.IO) { snapshot(conn) } }
            .onSuccess { snapshot ->
                backups.save(snapshot)
                _state.update { it.copy(backups = backups.list()) }
                banner("Backup saved — ${snapshot.packages.size} apps recorded", BannerKind.Success)
            }
            .onFailure { banner(friendly(it), BannerKind.Problem) }
        _state.update { it.copy(busy = null) }
    }

    private fun snapshot(conn: TvConnection): Snapshot {
        val apps = TvApps.list(conn)
        val launcher = runCatching { TvApps.currentLauncher(conn) }.getOrNull()
        val dns = runCatching { TvApps.dns(conn) }.getOrNull()
        return Snapshot(
            id = System.currentTimeMillis().toString(),
            createdAt = System.currentTimeMillis(),
            deviceLabel = _state.value.device?.title ?: conn.host,
            host = conn.host,
            packages = apps.map { SnapshotPackage(it.pkg, it.enabled) },
            launcher = launcher,
            dnsMode = dns?.mode,
            dnsSpecifier = dns?.specifier,
        )
    }

    fun restoreBackup(id: String) {
        val conn = connection ?: return
        val snapshot = backups.read(id) ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = Busy("Restoring backup", "Putting apps back the way they were")) }
            val outcome = withContext(Dispatchers.IO) {
                var changed = 0
                var failed = 0
                val disabled = runCatching { TvApps.disabledPackages(conn) }.getOrDefault(emptySet())
                snapshot.packages.forEach { entry ->
                    val isDisabled = entry.pkg in disabled
                    val needsWork = (entry.enabled && isDisabled) || (!entry.enabled && !isDisabled)
                    if (needsWork) {
                        runCatching { TvApps.setEnabled(conn, entry.pkg, entry.enabled) }
                            .onSuccess { changed += 1 }
                            .onFailure { failed += 1 }
                    }
                }
                snapshot.launcher?.let { launcher ->
                    runCatching { TvApps.setLauncher(conn, launcher) }
                }
                snapshot.dnsMode?.let { mode ->
                    runCatching { TvApps.applyDns(conn, mode, snapshot.dnsSpecifier.orEmpty()) }
                }
                changed to failed
            }
            _state.update { it.copy(busy = null) }
            refreshApps(silent = true)
            refreshLaunchers()
            val (changed, failed) = outcome
            val message = when {
                changed == 0 && failed == 0 -> "Nothing needed changing — the TV already matches this backup"
                failed == 0 -> "Restored $changed app(s) from the backup"
                else -> "Restored $changed app(s), $failed could not be changed"
            }
            banner(message, if (failed == 0) BannerKind.Success else BannerKind.Problem)
        }
    }

    fun deleteBackup(id: String) {
        backups.delete(id)
        _state.update { it.copy(backups = backups.list()) }
    }

    // ------------------------------------------------------------- phone -> TV

    fun loadPhoneApps() {
        if (_state.value.phoneAppsLoading) return
        viewModelScope.launch {
            _state.update { it.copy(phoneAppsLoading = true) }
            val apps = withContext(Dispatchers.IO) {
                val manager = getApplication<Application>().packageManager
                val installed = manager.getInstalledApplications(0)
                installed
                    .filter { info ->
                        info.packageName != getApplication<Application>().packageName &&
                            (info.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM == 0 ||
                                info.flags and android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0)
                    }
                    .map { info ->
                        val paths = buildList {
                            info.sourceDir?.let { add(it) }
                            info.splitSourceDirs?.forEach { add(it) }
                        }
                        PhoneApp(
                            pkg = info.packageName,
                            label = manager.getApplicationLabel(info).toString(),
                            bytes = paths.sumOf { File(it).length() },
                            splits = (info.splitSourceDirs?.size ?: 0),
                            preinstalled =
                                info.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM != 0,
                        )
                    }
                    .sortedWith(compareBy({ it.preinstalled }, { it.label.lowercase() }))
            }
            _state.update { it.copy(phoneApps = apps, phoneAppsLoading = false) }
        }
    }

    fun installPhoneApp(app: PhoneApp) {
        val conn = connection ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _state.update { it.copy(busy = Busy("Copying to the TV", app.label)) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val info = context.packageManager.getApplicationInfo(app.pkg, 0)
                    val paths = buildList {
                        info.sourceDir?.let { add(it) }
                        info.splitSourceDirs?.forEach { add(it) }
                    }
                    val needed = paths.sumOf { File(it).length() }

                    // The APKs are staged on the TV before they are installed, so it needs room
                    // for the copy plus the installed result.
                    val free = runCatching { TvApps.storage(conn).freeBytes }.getOrDefault(-1L)
                    if (free in 0 until needed * 2) {
                        throw TvException(
                            "The TV has ${free / (1024 * 1024)} MB free and this app needs " +
                                "${needed / (1024 * 1024)} MB. Clear some space on the TV first.",
                        )
                    }

                    val staging = File(context.cacheDir, "upload/${app.pkg}")
                    staging.mkdirs()
                    val files = paths.mapIndexed { index, path ->
                        val source = File(path)
                        val target = File(staging, if (index == 0) "base.apk" else "split-$index.apk")
                        source.copyTo(target, overwrite = true)
                        target
                    }
                    try {
                        conn.install(files)
                    } finally {
                        files.forEach { it.delete() }
                        staging.delete()
                    }
                }
            }
            _state.update { it.copy(busy = null) }
            result
                .onSuccess {
                    banner("${app.label} is installed on the TV", BannerKind.Success)
                    refreshApps(silent = true)
                }
                .onFailure { banner("${app.label}: ${friendly(it)}", BannerKind.Problem) }
        }
    }

    // ------------------------------------------------------------- helpers

    private fun friendly(error: Throwable): String {
        val message = error.message.orEmpty()
        return when {
            error is TvException && message.isNotBlank() -> message
            message.contains("pair", ignoreCase = true) ->
                "Pairing failed. Check the code and that the TV still shows the pairing screen."
            message.isNotBlank() -> message
            else -> "Something went wrong (${error.javaClass.simpleName})."
        }
    }

    private fun banner(text: String, kind: BannerKind) {
        _state.update { it.copy(banner = Banner(System.nanoTime(), text, kind)) }
    }

    private fun plural(count: Int, one: String, many: String): String = if (count == 1) one else many

    private fun formatBytes(bytes: Long): String = when {
        bytes >= 1_000_000_000L -> String.format("%.1f GB", bytes / 1_000_000_000.0)
        bytes >= 1_000_000L -> String.format("%.0f MB", bytes / 1_000_000.0)
        bytes >= 1_000L -> String.format("%.0f KB", bytes / 1_000.0)
        else -> "$bytes B"
    }

    override fun onCleared() {
        connection?.close()
        connection = null
        super.onCleared()
    }
}
