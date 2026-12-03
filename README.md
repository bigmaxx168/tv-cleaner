# TV Cleaner

An Android phone app that tidies up an Android TV over your own Wi-Fi, using ADB
(Android Debug Bridge) with no server in between.

## What it does

- **Connect** to a TV on the local network — mDNS discovery, a /24 port sweep, or the
  address typed by hand. Newer TVs that use a pairing code are supported too. The TV used
  last is remembered and tried automatically when the app opens; **Forget this TV** stops
  that.
- **My TV** — a picture of what is on the TV right now, taken on the TV and sent to the
  phone, plus the TV's model, Android version, address, app count and current home screen.
- **Apps** — read the full package list, see which are preinstalled, and switch off the
  ones you never open. A plain-language note explains what each well-known package does
  and whether it is safe to touch. Packages the TV needs to draw itself or to be recovered
  (the system interface, settings, the stock launcher) are marked CORE and the switch stays
  off on them. If an app you had switched off comes back — an update or the TV itself
  turned it on — the home screen says so.
- **Backups** — a snapshot of every app's on/off state, the home screen and the DNS
  setting, saved on the phone as JSON. One is taken automatically before the first app is
  switched off, and any snapshot can be restored in one go.
- **Clean up** — one screen that lists the preinstalled apps most people never open: the
  film store, Play Games, promo rows, first-run helpers that have already finished, factory
  test tools, the maker's extras, and the content-recognition service that fingerprints what
  you watch. Everything that changes how the TV behaves — the keyboard, casting, voice
  search, YouTube itself — starts unticked, so it is a deliberate choice rather than a
  default. The list is curated in `tv/Debloat.kt` and is deliberately short; it never
  offers a CORE package or the launcher that is currently the home screen. The safe set is
  ticked before the screen opens, so the default clean is one press of the button; the
  chips at the top switch between **Recommended**, **All** and **None**, and the button
  names the recommended set when that is what is ticked. One button switches the ticked
  apps off, and one button puts the whole batch back.
  When a clean finishes, the same screen offers **TV Cleaner Home** with a picture of what
  it looks like: the look's own wallpaper, the clock and a shelf of the TV's real apps. Pick
  one of the five looks with the chips, and one button installs the launcher, applies that
  look and hands Home over — behind a confirmation, because that is the one change that
  touches the TV's shell.
- **Home screen** — install **TV Cleaner Home**, a quiet launcher built into this app, and
  hand Home over to it. Five looks are included, each a wallpaper plus a set of launcher
  settings; a photo from the phone can be used instead, cropped to 16:9 and kept under
  600 KB. The same screen offers three more light launchers from GitHub — **FLauncher**,
  **Lite Launcher** and **LTvLauncher** — each with a picture of its real home screen, its
  download size and its author. Picking one downloads the APK on the phone, checks that the
  file really is that package, installs it on the TV and hands Home over. The TV's own
  launcher is never removed, and the change can be undone from the same screen.
- **Remote** — D-pad, back/home/recents, volume, play/pause, power, text entry, and a
  list of apps to launch.
- **Send files** — push files from the phone into `Download`, `Movies`, `Pictures` or
  `Documents` on the TV.
- **Storage** — free/used space, and a cache trim that deletes nothing visible.
- **DNS filter** — set the TV's Private DNS to a filtering resolver (Cloudflare Family,
  AdGuard Family, Quad9, CleanBrowsing, or a NextDNS hostname).
- **YouTube+** — one button installs **TizenTube Cobalt**, the open-source YouTube client
  with the ads and sponsored segments removed. The phone downloads the release APK (80 MB
  for 32-bit TVs, 153 MB for 64-bit ones), checks that the file really is that package, and
  installs it on the TV. The TV's own YouTube is left installed, and YouTube+ can be opened
  or removed from the same screen.
- **Copy an app** — install an app from the phone onto the TV, split APKs included, with
  the size shown first and a free-space check before anything is sent.

Switching an app off uses `pm disable-user`, so nothing is uninstalled and everything can
be switched back on.

## Build

```powershell
.\gradlew.bat :app:assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

The phone app carries the launcher as an asset, so `:app` builds `:home` first and copies the
launcher APK of the same build type into `app/build/generated/homeDebug` or `homeRelease`.
Building the launcher on its own:

```powershell
.\gradlew.bat :home:assembleDebug
```

Install on a phone:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

### Release build

```powershell
.\gradlew.bat :app:assembleRelease
```

APK: `app/build/outputs/apk/release/app-release.apk`

Release signing is read from `keystore.properties` at the repository root, which is git-ignored.
Copy `keystore.properties.example` and point it at your keystore. Without that file the release
variant still assembles, but the APK is unsigned and will not install.

The release APK is signed with a different key than the debug one, so installing it on a phone
that already has the debug build means uninstalling first — which deletes the app's backups and
saved TV address. Minification is off on purpose: Kadb carries a Bouncy Castle provider that R8
mangles unless it is kept wholesale, and the size saving does not pay for the risk.

The five look wallpapers in `app/src/main/assets/themes/` are generated, not drawn by hand:

```powershell
powershell -ExecutionPolicy Bypass -File tools\make-themes.ps1
```

## On the TV

1. Settings → System → About → tap **Build number** seven times.
2. Developer options → **Network debugging** (some TVs call it ADB over network).
3. Note the address shown, e.g. `192.168.1.24:5555`.
4. Connect from the app and tap **Allow** on the TV the first time.

Brand-specific paths are listed inside the app under "Different on my TV?".

## The home screen

TV Cleaner Home is a fork of the cleanyourtv launcher, built from source in `:home` with the
package `dev.cleantv.home` so it can sit next to any other copy. Handing Home over follows a
fixed order, and every step is checked:

1. Install the APK and start it, confirming the TV is actually showing it.
2. Ask Android for the Home role (`cmd role add-role-holder`) and set the home activity.
3. If the firmware ignores that, switch the stock launcher off with `pm disable-user` —
   never a persistent or `android` package — then confirm Home landed on ours.
4. If it did not, put the original launcher back and say so.

A look is a `config.json` the launcher overlays on its own defaults, plus a 1920×1080
wallpaper. Both are staged in `/data/local/tmp` and written through the launcher's
`content://dev.cleantv.home.theme` provider, so the launcher owns the files; `cp` is the
fallback for Android 8 and 9. The owner's dock apps are spliced into the new config so a
look never rearranges the shelf, and `theme_revision` is bumped so the launcher rereads
them.

### The launchers from GitHub

`tv/LightLaunchers.kt` is the whole catalogue: a fixed release URL, the package and the
activity each one installs. The APK is downloaded on the phone (`tv/LauncherFetch.kt`),
checked with `PackageManager.getPackageArchiveInfo` against the package named in the
catalogue, pushed to `/data/local/tmp` and installed with `pm install -r -d`. Home is then
handed over with the same checks as our own launcher, so a launcher that starts but cannot
take the Home role is rolled back rather than left half-installed.

Every entry was installed on the Android 11 TV this was written against. Plume Launcher was
in an earlier draft and was dropped: it asks for `WRITE_SECURE_SETTINGS`, and Play Protect
blocks it on install ("Aplikasi berbahaya diblokir"). The three here ask for nothing
privileged — Lite Launcher asks for a single permission, `REQUEST_DELETE_PACKAGES`.

## The phone app's look

The phone app is a light dashboard, not a settings list. A pale lavender page holds one white
sheet; every screen starts with the same black bar — a round back button, the title, and the
one control that matters on the right. Under it, a greeting, four small counters, one loud
card for the next thing to do, and a two-column grid of everything else.

Colour points, it does not decorate. Lime is the next action, violet is what is kept for later,
and the pastel plates on icons only say which category a thing belongs to. Type is Outfit, the
same file the TV launcher draws with, so the two halves of the app look like one product.
Cards are white with a hairline and a paper shadow; buttons are pills, black for the main
action and white with a hairline for the quiet one. Everything is sized for a thumb, and the
whole palette is defined once in `ui/theme/Theme.kt`.

## How it is put together

| Path | Role |
| --- | --- |
| `tv/TvConnection.kt` | Blocking wrapper over [Kadb](https://github.com/flyfishxu/Kadb): shell, push, pull, install, close. |
| `tv/TvApps.kt` | Everything that talks to `pm`, `settings`, `cmd`, `input`, `df` on the TV. |
| `tv/KnownApps.kt` | Curated package catalogue with SAFE / CAUTION / CORE risk levels, plus label cleanup. |
| `tv/Discovery.kt` | `NsdManager` for `_adb-tls-connect._tcp` / `_adb._tcp`, and a 48-way socket sweep of port 5555. |
| `tv/AdbIdentity.kt` | Persists the ADB host key in app storage so the TV does not re-prompt on every launch. |
| `tv/HomeLauncher.kt` | Install, Home handover, rollback, and putting the TV's own launcher back. |
| `tv/Look.kt` | Reads and writes the launcher's look: config, wallpaper, dock, revision, restart. |
| `tv/TvScreenshot.kt` | `screencap` on the TV, pulled to a file on the phone. |
| `data/BackupStore.kt` | JSON snapshots in `filesDir/backups`. |
| `data/Wallpaper.kt` | Turns a phone photo into a 16:9 JPEG under 600 KB, upright from EXIF. |
| `data/Prefs.kt` | Last address, pairing port, recent file sends. |
| `CleanTvViewModel.kt` | `StateFlow` state, manual screen stack, all operations on `Dispatchers.IO`. |
| `ui/screens/*` | One composable per screen; `ui/Components.kt` holds the shared pieces — the sheet, the black bar, cards, pills, the tile grid. |
| `ui/theme/Theme.kt` | The light palette and Outfit type scale, and `LocalReduceMotion` from the system animation setting. |
| `home/` | The TV launcher, built as `dev.cleantv.home`. |

Every state-changing command is followed by a re-read of the TV, so the UI only reports a
change the TV actually applied.

## Notes

- The phone and the TV must be on the same network, and the TV must be awake.
- Text injection (`input text`) only carries ASCII; the app says so instead of failing silently.
- `android.experimental.disableCompileSdkChecks=true` is set because Kadb 2.1.4 declares
  `minCompileSdk 37`, which is not installable from this SDK; the code only uses APIs that
  exist in compileSdk 36.
- TV Cleaner Home is landscape-only and uses TV APIs, so it is not meant to run on a phone.

## Licensing

The launcher in `home/` is the cleanyourtv launcher (MIT, Copyright (c) 2026 Gathin) as
modified by 0TV (GPL-3.0, Copyright 2026 ARNAB MANDAL). Because the combined work includes
that GPL-3.0 source, the APK as a whole is conveyed under the GNU General Public License
v3.0 — see `LICENSE` and `NOTICE`. The MIT and Apache-2.0 components keep their own notices.
