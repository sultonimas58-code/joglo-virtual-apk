# JOGLO Virtual — APK Android

Aplikasi Android (WebView/Capacitor) untuk web JOGLO Virtual (versi Netlify/Vercel). Generate gambar/video memakai akun AI milik user (Muse/Manus); video hanya tautan asli dari server AI.

## Fitur APK
- Layar penuh, tanpa address bar; tombol back Android = kembali halaman web.
- **Unduh video/gambar**: tautan `/api/stream/...` diunduh lewat DownloadManager ke folder `Download/JOGLO` (cookie sesi ikut dikirim).
- **Unggah gambar karakter** (file picker + kamera).
- Menu (⋮): **Tentang JOGLO** (kredit), **Buka di browser**, **Ganti alamat server** (tanpa rebuild APK).
- Splash dan ikon JOGLO.

## Alamat server
Bawaan: `https://joglo-virtual-vercel.netlify.app` (ubah di `capacitor.config.json` → `server.url`).
Di HP: menu ⋮ → *Ganti alamat server* → isi URL web Anda (harus https dan bisa diakses publik; situs Netlify private/password-protected akan gagal dengan 401).
Kalau ganti domain, ganti juga `SITE` di `android/app/src/main/java/com/joglo/virtual/MainActivity.java`.

## Membuat APK sendiri
Prasyarat: JDK 17+ (21 disarankan), Android SDK (platform 36, build-tools 36), Node.js 20+.
```bash
# 1) perangkat lunak dasar
npm install                                  # @capacitor/core, android, cli (8.6.3)
npm i -g @capacitor/cli

# 2) Android SDK (sekali saja; di Linux)
export ANDROID_HOME=$HOME/android-sdk        # berisi cmdline-tools, platforms;android-36, build-tools;36.0.0
# paket SDK: sdkmanager "platforms;android-36" "build-tools;36.0.0" "platform-tools"

# 3) build (jangan pakai `npx cap sync` bila tidak mengubah www/ atau plugin)
echo "sdk.dir=$ANDROID_HOME" > android/local.properties
cd android
./gradlew assembleRelease                    # APK: android/app/build/outputs/apk/release/app-release.apk
./gradlew assembleDebug                      # versi debug
```
Di Android Studio: buka folder `android/`, **Build → Generate Signed App Bundle / APK**.

## Menandatangani (release)
APK di repo ini ditandatangani dengan `joglo-release.keystore` (untuk pemakaian sendiri). **Untuk Play Store, buat keystore baru dan simpan di tempat rahasia:**
```bash
keytool -genkeypair -v -keystore baru.keystore -alias joglo -keyalg RSA -keysize 2048 -validity 10000 -storepass RAHASIA -keypass RAHASIA
```
Lalu ganti `storeFile/storePassword/keyAlias/keyPassword` di `android/app/build.gradle` (dan `.gitignore` keystore baru).

## Struktur
```
capacitor.config.json   appId, nama, alamat server, warna splash
www/                    halaman cadangan (tidak dipakai karena server.url)
android/                proyek Android (Gradle, MainActivity.java)
joglo-release.keystore  kunci tanda tangan (pemakaian pribadi)
```

## Kredit
- **Dibuat oleh:** BD Studios
- **Web:** Next.js (JOGLO Virtual, repo `joglo-virtual-vercel`)
- **Framework APK:** Capacitor (Ionic)
- **Server AI:** Meta Muse, Manus
- **Ikon & splash:** dibuat khusus untuk JOGLO
- **WA admin:** 089607895115
