# Publish TV Cleaner di F-Droid

Dua jalur yang berbeda. Keduanya sah, biayanya beda.

| | A. Repo F-Droid sendiri | B. Repo utama F-Droid |
|---|---|---|
| Siapa yang build APK | Kamu | Buildserver F-Droid |
| Siapa yang tanda tangan | Kamu (upload key) | F-Droid (repo key) |
| Review | Tidak ada | Reviewer fdroiddata, hitungan minggu |
| Kode harus diubah | Tidak | Ya — beberapa teks + metadata |
| Kapan bisa | Hari ini | Setelah MR diterima |
| Ditemukan user | Hanya yang tahu URL repo | Semua user F-Droid |

Jalur A tidak melanggar aturan apa pun: kebijakan inklusi F-Droid sendiri menyebut app yang tidak lolos tetap boleh
disebar lewat repo sendiri ("you can still make the app available to F-Droid users, via your own ... app repository").

---

## Status kelayakan sekarang

Sudah lolos:

- **Lisensi GPL-3.0** di `LICENSE`, sumber publik di `github.com/bigmaxx168/tv-cleaner`. Ini syarat nomor satu.
- **Tidak ada Google Play Services / Firebase / Crashlytics / SDK iklan.** `app/build.gradle.kts` hanya AndroidX,
  Compose, kotlinx-coroutines, dan Kadb. F-Droid justru menolak yang sebaliknya.
- **Tidak ada binary prebuilt di repo.** `app/src/main/assets/home.apk` tidak ada di git — launcher dibangun dari
  `:home` saat build lewat task `copyHomeRelease` (`app/build.gradle.kts:90`) lalu masuk sebagai asset. Ini
  menghapus blocker terbesar F-Droid (scan binary blob). Satu-satunya jar di repo adalah
  `gradle/wrapper/gradle-wrapper.jar`, yang memang di-whitelist scanner F-Droid.
- **Dependensi dari repo yang diizinkan.** Kebijakan inklusi menyebut eksplisit: "Maven Central, Google Maven, OSS
  Sonatype, OSS JFrog, **JitPack.io** and Clojars". `com.flyfishxu:kadb:2.1.4` ada di Maven Central (Apache-2.0),
  `com.github.Flyfish233:spake2-java` dari JitPack. Keduanya beres.
- **Tidak butuh root.** ADB over network, `RequiresRoot: false`.
- **Tidak butuh app non-free untuk jalan.** Tidak ada dependensi Play Store atau app pihak ketiga yang wajib.
  `NonFreeDep` tidak berlaku.
- **Release unsigned tetap bisa di-build.** Tanpa `keystore.properties` (file itu git-ignored), AGP menghasilkan
  `app-release-unsigned.apk` — persis yang dibutuhkan buildserver F-Droid.
- **`isMinifyEnabled = false`.** R8 mati, jadi build F-Droid tidak akan beda perilaku dari build kamu.

Perlu tindakan sebelum jalur B:

1. **Teks persetujuan unduhan.** Kebijakan 4.5: app tidak boleh mengunduh binary tanpa consent opt-in yang
   menjelaskan bahwa user memilih melewati pemeriksaan F-Droid. `MainActivity.kt:231` (YouTube+) dan
   `MainActivity.kt:189` (launcher dari GitHub) sudah punya dialog konfirmasi dengan tombol "Not now", jadi
   strukturnya benar — tinggal tambah satu kalimat, mis. "GitHub releases are not checked by F-Droid — you are
   choosing to install something the store has not reviewed." Tanpa kalimat ini reviewer bisa menandai MR.
2. **Metadata fastlane di dalam repo.** F-Droid membaca nama, ringkasan, deskripsi, dan screenshot dari
   `fastlane/metadata/android/en-US/`. Sekarang isinya ada di `play/listing.md` (tidak dibaca F-Droid). Pindahkan:
   - `fastlane/metadata/android/en-US/title.txt` — `TV Cleaner` (maks 50)
   - `fastlane/metadata/android/en-US/short_description.txt` — 80 char, sama dengan Play
   - `fastlane/metadata/android/en-US/full_description.txt` — 4000 char
   - `fastlane/metadata/android/en-US/images/phoneScreenshots/01.png` … (4 file 1080×1920 yang sudah dipakai di Play)
3. **Git tag.** `UpdateCheckMode: Tags` butuh tag; repo ini belum punya satu pun (`git tag` kosong). Buat
   `v1.0` di commit rilis.
4. **Atribusi aset.** `NOTICE` sudah mencakup kode (MIT cleanyourtv, 0TV GPL-3.0, Kadb Apache-2.0). Tambahkan
   sumber 3 JPEG preview launcher (`assets/launchers/*.jpg`) dan 5 wallpaper tema — keduanya dari proyek GPL-3.0,
   jadi cukup dicatat, tidak menggugurkan syarat.
5. **Umur repo.** Kebijakan "Quality Control" minta 3 bulan pengembangan publik, kecuali app sudah terbukti punya
   user. App ini sudah terbit di Play dan punya user nyata, jadi pengecualiannya bisa dipakai — tapi siapkan
   argumennya di MR.

Risiko rendah yang perlu kamu tahu:

- **`dev.cleantv` vs domain.** F-Droid menyarankan application ID berasal dari domain milikmu (`cleantv.dev`).
  Bukan syarat, tapi kalau reviewer tanya, jawab saja. ID tidak bisa diganti sekarang karena sudah permanen di Play.
- **Signature beda.** APK jalur B ditandatangani F-Droid, bukan upload key kamu. User yang memasang dari Play tidak
  bisa update ke versi F-Droid tanpa uninstall dulu — dan sebaliknya. Ini normal untuk app yang ada di dua toko.
- **App meng-install APK ke perangkat lain.** Ini yang paling mungkin ditanyakan reviewer. Presedennya kuat:
  F-Droid sendiri, Aurora Store, dan Obtainium semuanya meng-install APK. Yang dinilai adalah consent-nya (poin 1).

Kesimpulan: **layak, tanpa perubahan arsitektur.** Tidak ada yang perlu di-vendor, tidak ada fitur yang harus dibuang.

---

## Jalur A — repo F-Droid sendiri (bisa sekarang)

Butuh Linux. Di Windows paling gampang WSL2 Ubuntu.

```bash
sudo apt update && sudo apt install -y fdroidserver
mkdir -p ~/fdroid && cd ~/fdroid
fdroid init          # bikin config.yml + keystore.p12
```

`fdroid init` mencetak **fingerprint repo**. Simpan. Simpan juga `keystore.p12` + passwordnya di tempat aman —
tanpa file itu semua update berikutnya harus memakai key baru dan semua user harus menambah ulang repo.

Salin APK rilis kamu ke `repo/`:

```bash
cp "/mnt/c/=OPENCODE/CLEANTV/app/build/outputs/apk/release/app-release.apk" repo/
```

Buat `metadata/dev.cleantv.yml`:

```yaml
Categories:
  - System
License: GPL-3.0-only
AuthorName: Elzy Labs
AuthorEmail: elzylabs999@gmail.com
WebSite: https://bigmaxx168.github.io/tv-cleaner/
SourceCode: https://github.com/bigmaxx168/tv-cleaner
IssueTracker: https://github.com/bigmaxx168/tv-cleaner/issues
Name: TV Cleaner
Summary: Bersihkan Android TV dari HP, tanpa root
Description: |
  ...
  .
RepoType: git
Repo: https://github.com/bigmaxx168/tv-cleaner
AllowedAPKSigningKeys: <sha256 upload key, lihat di bawah>
AutoUpdateMode: None
UpdateCheckMode: None
CurrentVersion: '1.0'
CurrentVersionCode: 1
```

`AllowedAPKSigningKeys` wajib kalau APK-nya kamu tanda tangan sendiri (bukan dengan key repo). Ambil nilainya:

```bash
keytool -printcert -jarfile repo/app-release.apk | sed -n 's/[[:space:]]*SHA256: //p' | tr -d ':' | tr '[:upper:]' '[:lower:]'
```

Lalu:

```bash
fdroid update --create-key   # kalau belum ada key
fdroid update
```

Hasilnya `repo/index-v1.jar`, `repo/index.xml`, dan daftar APK.

**Hosting.** Kamu sudah punya GitHub Pages dari `/docs`. Taruh isi `repo/` di `docs/fdroid/repo/`, commit, push:

```
docs/fdroid/repo/index-v1.jar
docs/fdroid/repo/index.xml
docs/fdroid/repo/dev.cleantv_1.apk
```

URL repo untuk user: `https://bigmaxx168.github.io/tv-cleaner/fdroid/repo`

**Cara user memasang.** F-Droid → Settings → Repositories → Add repository → tempel URL, atau buka
`fdroidrepos://bigmaxx168.github.io/tv-cleaner/fdroid/repo?fingerprint=<fingerprint>` di browser HP. Setelah itu
cari "TV Cleaner" di F-Droid seperti app biasa.

Batas GitHub Pages: 1 GB per site, 100 MB per file. APK 25 MB, aman. Tiap rilis baru menambah ~25 MB ke riwayat
git — kalau mulai berat, pindahkan `repo/` ke repo git terpisah atau ke GitHub Releases dengan `index` yang menunjuk
ke sana.

Update rilis berikutnya: `bash cp APK baru → fdroid update → push`.

---

## Jalur B — repo utama F-Droid

1. Fork `https://gitlab.com/fdroid/fdroiddata`, buat branch `dev.cleantv`.
2. Tambah `metadata/dev.cleantv.yml`:

```yaml
Categories:
  - System
License: GPL-3.0-only
AuthorName: Elzy Labs
AuthorEmail: elzylabs999@gmail.com
WebSite: https://bigmaxx168.github.io/tv-cleaner/
SourceCode: https://github.com/bigmaxx168/tv-cleaner
IssueTracker: https://github.com/bigmaxx168/tv-cleaner/issues
Name: TV Cleaner
Summary: Bersihkan Android TV dari HP, tanpa root
Description: |
  ...
  .
RepoType: git
Repo: https://github.com/bigmaxx168/tv-cleaner
Builds:
  - versionName: '1.0'
    versionCode: 1
    commit: <sha lengkap, bukan nama branch/tag>
    gradle: yes
    output: app/build/outputs/apk/release/*.apk
AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: '1.0'
CurrentVersionCode: 1
MaintainerNotes: |
  :home (launcher TV) ikut dibangun oleh task copyHomeRelease dan masuk ke assets app.
  Launcher itu di-sign dengan debug key yang dibuat buildserver saat build — itu normal,
  APK yang dipasang ke TV hanya butuh signature valid, bukan signature rilis.
```

3. Cek lokal sebelum MR:

```bash
fdroid lint dev.cleantv
fdroid rewritemeta dev.cleantv
fdroid build --verbose dev.cleantv     # paling lambat: build dari nol
```

4. Buka MR ke `fdroiddata` dengan template "New app". CI mereka mencoba build; kalau gagal, log-nya ada di MR.

Yang mungkin muncul di buildserver:

- Platform SDK 36 harus terpasang. Kalau `fdroid build` mengeluh soal `platforms;android-36`, tambahkan
  `sudo: sdkmanager "platforms;android-36"`.
- `android.experimental.disableCompileSdkChecks=true` sudah ada di `gradle.properties` — ini yang membuat Kadb
  (dikompilasi terhadap compileSdk 37) bisa dipakai. Jangan dihapus.
- Gradle 8.14.3 diunduh wrapper. Buildserver punya cache untuk versi umum; kalau lambat, itu saja masalahnya.

Review biasanya beberapa minggu dan bisa beberapa putaran. Setelah diterima, rilis otomatis di-build dan
ditandatangani dengan key F-Droid; kamu tinggal push tag untuk versi berikutnya (`AutoUpdateMode: Version`).

---

## Yang tidak perlu dikerjakan

- Tidak perlu men-vendor Kadb atau spake2. JitPack dan Maven Central diterima.
- Tidak perlu membuang unduhan TizenTube / FLauncher / Lite Launcher / LTvLauncher. Semua FOSS (BSD-3 / GPL-3.0),
  dan semuanya sudah di belakang dialog konfirmasi.
- Tidak perlu menghapus `WRITE_SECURE_SETTINGS`, accessibility, atau notification listener di `:home` — itu
  deklarasi manifest di app yang dipasang ke TV, bukan izin yang dipakai app HP.
- Tidak perlu mematikan minify lebih lanjut, atau mengubah minSdk/targetSdk.
