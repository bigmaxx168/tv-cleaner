# Upload TV Cleaner ke Google Play — langkah per langkah

Ditulis untuk akun lama/organisasi, jadi tidak ada masa closed testing 12 tester.
Semua label di bawah adalah label asli Play Console (bahasa Inggris).

---

## 0. Yang harus ada sebelum mulai

| Hal | Status | Catatan |
| --- | --- | --- |
| Akun Play Console | punya | pastikan perannya *Admin* atau *Release manager* |
| AAB bertanda tangan | `app/build/outputs/bundle/release/app-release.aab` | 17,2 MB, sudah dibangun |
| Upload key | `keystore/cleantv-release.jks` | **simpan cadangannya** — kalau hilang, app tidak bisa di-update lagi |
| Ikon 512 | `play/icon-512.png` | |
| Feature graphic | `play/feature-graphic-1024x500.png` | |
| Screenshot | `play/screenshots/` | 1080×1920, minimal 2 |
| Privacy policy URL | GitHub Pages | lihat `play/github-pages.md` |
| Email kontak | publik di listing | siapkan satu alamat yang kamu pantau |

---

## 1. Buat aplikasi

1. Buka <https://play.google.com/console> → **Create app**.
2. Isi:
   - **App name**: `TV Cleaner for Android TV`
   - **Default language**: English (United States) — deskripsi kita bahasa Inggris
   - **App or game**: App
   - **Free or paid**: Free
3. Centang dua deklarasi (Developer Program Policies, US export laws) → **Create app**.

> Nama dan package name (`dev.cleantv`) terkunci setelah ini. Package name tidak bisa diubah
> selamanya — pastikan `dev.cleantv` memang yang kamu mau.

---

## 2. App content — semua form wajib

Menu kiri: **Policy → App content**. Kerjakan semuanya sampai semua tanda centang hijau.

### 2.1 Privacy policy
- URL: `https://<username>.github.io/<repo>/privacy.html`

### 2.2 App access
Pilih **All or some functionality is restricted**, lalu tambahkan satu instruksi:

```
No account or login is needed. All features are available without credentials.

The app controls an Android TV over the local network using ADB, so a TV is required to
see the connected screens. To review the app without a TV:

1. Install and open the app. The first screen explains the three steps on the TV.
2. Tap "Reconnect" to see the connection error state.
3. A short screen recording of the app working against a real Android TV:
   <URL video>

The TV side needs: Settings > System > About > tap Build number 7 times, then
Developer options > Network debugging. The phone and the TV must be on the same Wi-Fi.
```

> Ini titik paling rawan ditolak. Reviewer tidak punya Android TV. Rekam video 60–90 detik
> (lihat `play/review-video.md`) dan taruh di YouTube sebagai *Unlisted*.

### 2.3 Ads
**No, my app does not contain ads.**

### 2.4 Content rating
Klik **Start questionnaire**.
- Email: alamat kontakmu
- Category: **Utility, Productivity, Communication, or Other**
- Semua pertanyaan violence / sexuality / language / controlled substances / gambling: **No**
- **Does the app share user location?** No
- **Does the app allow users to interact or exchange content?** No
- **Does the app allow purchases?** No
- **Does the app contain ads?** No
- **Unrestricted web access?** No (tidak ada browser di dalam app)

Hasil yang diharapkan: **Everyone / 3+**.

### 2.5 Target audience and content
- Age groups: centang **13-15, 16-17, 18 and over**. Jangan centang di bawah 13 — itu
  memicu Families Policy yang tidak berlaku untuk app ini.
- **Is your app designed for children?** No
- **Appeals to children?** No

### 2.6 Data safety
- **Does your app collect or share any of the required user data types?** → **No**
- **Is all of the user data encrypted in transit?** → form ini tidak muncul kalau jawabannya No
- **Do you provide a way for users to request that their data is deleted?** → tidak muncul
- **Does your app use any permissions or APIs that require disclosure?** → **No**

Alasannya: backup, alamat TV, dan file yang dikirim semuanya tinggal di perangkat. Tidak ada
yang dikirim ke server kita, tidak ada analytics, tidak ada advertising ID.

### 2.7 Sisanya — semua **No**
- **News apps**: No
- **COVID-19 contact tracing and status apps**: No
- **Government apps**: No
- **Financial features**: No
- **Health apps**: No
- **Advertising ID**: No (app tidak memakai `AD_ID` permission)

---

## 3. Store listing

Menu kiri: **Grow → Store presence → Main store listing**.

| Field | Isi |
| --- | --- |
| App name | `TV Cleaner for Android TV` |
| Short description | `Tidy up your Android TV from your phone. No root, no server.` |
| Full description | blok di `play/listing.md` |
| App icon | `play/icon-512.png` |
| Feature graphic | `play/feature-graphic-1024x500.png` |
| Phone screenshots | 2–8 file dari `play/screenshots/` |
| Tablet screenshots | opsional, lewati |
| Video | URL YouTube *Unlisted* (opsional, tapi sangat membantu review) |

**Store settings** (menu terpisah):
- Category: **Tools**
- Tags: `Android TV`, `Remote control`, `Launcher`
- Contact email: alamat kontakmu
- Website: URL repo GitHub (opsional)

---

## 4. Upload AAB dan rilis

Menu kiri: **Test and release → Production → Create new release**.

1. **App signing**: ikuti **Play App Signing**. Google akan memegang kunci penandatanganan
   akhir; yang kamu upload adalah *upload key* (`keystore/cleantv-release.jks`). Jangan pernah
   kehilangan file itu.
2. **App bundles** → **Upload** → pilih
   `app/build/outputs/bundle/release/app-release.aab`.
3. **Release name**: `1.0 (1)` — dibiarkan otomatis juga tidak masalah.
4. **Release notes** (max 500 karakter per bahasa):

```
First release.

Connect to an Android TV on your Wi-Fi and see what is installed. Switch off the
preinstalled apps you never open, with a backup taken first and one button to put
everything back. Change the home screen, use the phone as a remote, send files, check
storage, set a filtering DNS, and install YouTube+.
```

5. **Countries / regions** → pilih **All countries** (atau daftar yang kamu mau).
6. **Save** → **Review release** → **Start rollout to Production**.

Untuk pertama kali, lebih aman lewat **Testing → Internal testing** dulu: upload AAB yang
sama, tambahkan emailmu sebagai tester, install dari link, jalankan 5 menit. Kalau ada yang
salah, kamu tahu sebelum masuk review publik.

---

## 5. Setelah submit

- Review pertama biasanya 1–7 hari.
- Status ada di **Dashboard** dan **Policy → Policy status**.
- Kalau ditolak, alasannya spesifik per kebijakan; lihat bagian 6 untuk yang paling mungkin.

---

## 6. Risiko review khusus app ini

Ini bukan tebakan umum — semuanya berasal dari isi app yang sebenarnya.

### 6.1 Device and Network Abuse — app mengunduh APK dari GitHub
Kebijakan Play: *"an app may not download executable code (such as dex, JAR, .so files) from a
source other than Google Play."* TV Cleaner mengunduh APK launcher pihak ketiga dan TizenTube
dari GitHub, lalu memasangnya **di TV**, bukan di HP.

Yang membantu: pengguna menekan tombolnya sendiri, file diverifikasi dulu, dan tidak ada
eksekusi di perangkat tempat app berjalan. Yang berisiko: APK berisi `dex`, dan itu bisa
dibaca sebagai "executable code".

Kalau ditolak karena ini, solusinya: buat *product flavor* `play` yang menyembunyikan dua
tombol unduhan itu (YouTube+ dan tiga launcher GitHub), sisakan launcher bawaan yang ikut di
dalam AAB. Fitur lain tidak terpengaruh.

### 6.2 App access — reviewer tidak punya TV
Sudah dijawab di 2.2. Video demo adalah mitigasi terkuat.

### 6.3 `assets/home.apk` di dalam AAB
Launcher TV ikut sebagai aset, dan manifest-nya meminta `WRITE_SECURE_SETTINGS`,
aksesibilitas, dan notification listener. Scanner Play bisa menandainya. Kalau muncul
pertanyaan review, jelaskan: itu APK launcher yang dipasang ke TV lewat ADB, bukan dijalankan
di HP, dan hanya dipasang setelah pengguna menekan tombol.

### 6.4 Lisensi GPL-3.0
Tidak dilarang di Play, tapi GPL mewajibkan source tersedia. Repo publik + link di deskripsi
sudah memenuhi itu.

### 6.5 Nama
Cek dulu di Play: kalau sudah ada app bernama "TV Cleaner", Play bisa menolak karena
kebingungan merek. Kalau bentrok, ganti jadi `TV Cleaner: Android TV` atau nama lain sebelum
membuat app — nama bisa diubah setelahnya, tapi lebih repot.
