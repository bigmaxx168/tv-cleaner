package dev.cleantv.tv

/** A preinstalled app that most people never open, and the one line that explains why. */
data class DebloatTarget(
    val pkg: String,
    val reason: String,
    val group: Group,
    /**
     * Picked when the screen opens. Apps that change how the TV behaves — the keyboard,
     * casting, voice search, YouTube itself — start unpicked so they are a deliberate choice.
     */
    val onByDefault: Boolean = true,
) {
    enum class Group(val title: String) {
        Google("From Google"),
        Vendor("From the TV's maker"),
        Android("Android extras"),
    }
}

/** A target that is actually installed, switched on, and not the home screen. */
data class DebloatSuggestion(
    val app: TvApp,
    val reason: String,
    val group: DebloatTarget.Group,
    val onByDefault: Boolean,
)

/**
 * The short list of preinstalled apps worth switching off, kept deliberately small.
 *
 * Everything here is either a store, a promo row, a first-run helper that has already
 * finished, a factory test tool, or a Google extra that no one opens on a TV. Nothing
 * that draws the interface, keeps the TV recoverable, or handles input is on the list —
 * and [suggestions] drops anything the TV marks as CORE, anything already off, and the
 * launcher that is currently the home screen.
 */
object Debloat {

    private val targets: List<DebloatTarget> = listOf(
        // ---------------------------------------------------------------- Google
        DebloatTarget(
            "com.google.android.videos",
            "The film and TV store. Your other apps keep working without it.",
            DebloatTarget.Group.Google,
        ),
        DebloatTarget(
            "com.google.android.play.games",
            "Game profiles and achievements. Rarely opened on a TV.",
            DebloatTarget.Group.Google,
        ),
        DebloatTarget(
            "com.google.android.youtube.tvmusic",
            "YouTube Music for the TV. Off if you play music another way.",
            DebloatTarget.Group.Google,
        ),
        DebloatTarget(
            "com.google.android.tvrecommendations",
            "Feeds the 'Recommended for you' rows into the home screen.",
            DebloatTarget.Group.Google,
        ),
        DebloatTarget(
            "com.google.android.backdrop",
            "Decorative art behind the home screen.",
            DebloatTarget.Group.Google,
        ),
        DebloatTarget(
            "com.google.android.tv.remote.service",
            "Lets other phones on your network act as a remote.",
            DebloatTarget.Group.Google,
        ),
        DebloatTarget(
            "com.google.android.partnersetup",
            "Runs once to set up the maker's partner apps.",
            DebloatTarget.Group.Google,
        ),
        DebloatTarget(
            "com.google.android.syncadapters.calendar",
            "Keeps Google Calendar in sync. A TV has no calendar to keep.",
            DebloatTarget.Group.Google,
        ),
        DebloatTarget(
            "com.google.android.feedback",
            "Sends bug reports and usage notes to Google.",
            DebloatTarget.Group.Google,
        ),
        DebloatTarget(
            "com.google.android.onetimeinitializer",
            "Ran once, the first time the TV started.",
            DebloatTarget.Group.Google,
        ),
        DebloatTarget(
            "com.google.android.tungsten.setupwraith",
            "The first-run setup helper. It has finished its job.",
            DebloatTarget.Group.Google,
        ),
        DebloatTarget(
            "com.google.android.leanbacklauncher.partnercustomizer",
            "Adds the maker's own rows to the home screen.",
            DebloatTarget.Group.Google,
        ),
        DebloatTarget(
            "com.google.android.youtube.tv",
            "YouTube itself. Off only if you never watch it on this TV.",
            DebloatTarget.Group.Google,
            onByDefault = false,
        ),
        DebloatTarget(
            "com.google.android.katniss",
            "Voice search from the remote's microphone stops working.",
            DebloatTarget.Group.Google,
            onByDefault = false,
        ),
        DebloatTarget(
            "com.google.android.apps.mediashell",
            "The cast receiver. Casting from your phone stops working.",
            DebloatTarget.Group.Google,
            onByDefault = false,
        ),
        DebloatTarget(
            "com.google.android.apps.nbu.smartconnect.tv",
            "The phone-remote bridge. Off if you only use this app.",
            DebloatTarget.Group.Google,
            onByDefault = false,
        ),

        // ---------------------------------------------------------------- the maker
        DebloatTarget(
            "com.homwee.store",
            "The maker's app store.",
            DebloatTarget.Group.Vendor,
        ),
        DebloatTarget(
            "com.homwee.help",
            "A help and how-to app.",
            DebloatTarget.Group.Vendor,
        ),
        DebloatTarget(
            "com.homwee.howtocast",
            "A tutorial about casting.",
            DebloatTarget.Group.Vendor,
        ),
        DebloatTarget(
            "com.homwee.aipont",
            "The maker's own brand app.",
            DebloatTarget.Group.Vendor,
        ),
        DebloatTarget(
            "com.homwee.factory",
            "A factory test app, left in by the manufacturer.",
            DebloatTarget.Group.Vendor,
        ),
        DebloatTarget(
            "com.mediatek.testpq",
            "A picture-quality test tool used on the production line.",
            DebloatTarget.Group.Vendor,
        ),
        DebloatTarget(
            "com.mediatek.wwtv.setupwizard",
            "The first-run wizard for live TV. It has finished its job.",
            DebloatTarget.Group.Vendor,
        ),
        DebloatTarget(
            "com.mstar.android.tv.disclaimercustomization",
            "Legal disclaimer text shown once during setup.",
            DebloatTarget.Group.Vendor,
        ),
        DebloatTarget(
            "tv.anoki.acr.controller",
            "Fingerprints what you watch to build advertising profiles.",
            DebloatTarget.Group.Vendor,
        ),
        DebloatTarget(
            "com.homwee.mmp.imageplayer",
            "The maker's photo viewer for USB sticks.",
            DebloatTarget.Group.Vendor,
            onByDefault = false,
        ),
        DebloatTarget(
            "com.homwee.mmp.fileexplorer",
            "The maker's file browser.",
            DebloatTarget.Group.Vendor,
            onByDefault = false,
        ),
        DebloatTarget(
            "com.homwee.mmp.screenshare",
            "AirPlay-style mirroring from an iPhone.",
            DebloatTarget.Group.Vendor,
            onByDefault = false,
        ),
        DebloatTarget(
            "com.homwee.multiscreenshare",
            "Mirroring several phones to the TV at once.",
            DebloatTarget.Group.Vendor,
            onByDefault = false,
        ),

        // ---------------------------------------------------------------- Android extras
        DebloatTarget(
            "com.android.deskclock",
            "A clock app. A TV has its time on the screen already.",
            DebloatTarget.Group.Android,
        ),
        DebloatTarget(
            "com.android.printspooler",
            "Printing. There is nothing to print from a TV.",
            DebloatTarget.Group.Android,
        ),
        DebloatTarget(
            "com.android.providers.userdictionary",
            "Learned words for the on-screen keyboard.",
            DebloatTarget.Group.Android,
        ),
        DebloatTarget(
            "com.android.soundpicker",
            "Picks notification sounds.",
            DebloatTarget.Group.Android,
        ),
        DebloatTarget(
            "com.android.wallpaperbackup",
            "Backs up wallpaper settings.",
            DebloatTarget.Group.Android,
        ),
        DebloatTarget(
            "com.android.sharedstoragebackup",
            "Backs up shared storage.",
            DebloatTarget.Group.Android,
        ),
        DebloatTarget(
            "com.android.backupconfirm",
            "Asks before a backup is restored.",
            DebloatTarget.Group.Android,
        ),
        DebloatTarget(
            "com.android.pacprocessor",
            "Reads proxy auto-config files.",
            DebloatTarget.Group.Android,
        ),
        DebloatTarget(
            "com.android.proxyhandler",
            "Handles HTTP proxies.",
            DebloatTarget.Group.Android,
        ),
        DebloatTarget(
            "com.android.cts.ctsshim",
            "A compatibility test shim left in by the manufacturer.",
            DebloatTarget.Group.Android,
        ),
        DebloatTarget(
            "com.android.cts.priv.ctsshim",
            "A compatibility test shim left in by the manufacturer.",
            DebloatTarget.Group.Android,
        ),
        DebloatTarget(
            "com.android.dynsystem",
            "Installs dynamic system updates. Rarely used on a TV.",
            DebloatTarget.Group.Android,
        ),
        DebloatTarget(
            "com.android.settings.intelligence",
            "Search inside the Settings app.",
            DebloatTarget.Group.Android,
        ),
    )

    private val byPackage: Map<String, DebloatTarget> = targets.associateBy { it.pkg }

    /**
     * What this TV could lose, in the order it is shown: installed, still on, not the
     * current home screen, and never something [KnownApps] calls CORE.
     */
    fun suggestions(apps: List<TvApp>, currentHomePkg: String?): List<DebloatSuggestion> {
        val installed = apps.associateBy { it.pkg }
        return targets.mapNotNull { target ->
            val app = installed[target.pkg] ?: return@mapNotNull null
            if (!app.enabled) return@mapNotNull null
            if (app.risk == Risk.CORE) return@mapNotNull null
            if (target.pkg == currentHomePkg) return@mapNotNull null
            DebloatSuggestion(
                app = app,
                reason = target.reason,
                group = target.group,
                onByDefault = target.onByDefault,
            )
        }
    }

    /** The packages [suggestions] would offer, for callers that only need the names. */
    fun candidatePackages(apps: List<TvApp>, currentHomePkg: String?): Set<String> =
        suggestions(apps, currentHomePkg).map { it.app.pkg }.toSet()

    fun isKnown(pkg: String): Boolean = byPackage.containsKey(pkg)
}
