# App Uninstaller (native Android)

Small Java-only Android application. It has no AndroidX or third-party runtime dependencies.

## Features
- Lists installed user apps (system apps are excluded), alphabetically.
- Search filters by app label or package name.
- Tapping an app opens Android's own uninstall confirmation screen.
- Multi-select mode exposes checkboxes; **Uninstall Terpilih** opens system uninstall confirmations one by one. Android still requires the user to confirm each uninstall; this app does not and cannot silently remove apps.
- `targetSdk` 34, `minSdk` 23.

## Build
Install JDK 17+ and Android SDK Platform 34 plus Android Build Tools (34.x), then run:

```bash
./build.sh
```

The build uses the included `app/debug.keystore` (password `android`, alias `androiddebugkey`) and copies the signed debug APK to `Uninstaller.apk`.

The app declares `QUERY_ALL_PACKAGES`; Google Play restricts broad package visibility and may require a permitted core use case/declaration. This is intended for direct installation/testing, not a claim of Play approval.


## Build APK melalui GitHub Actions

Jika komputer tidak memiliki Android SDK, unggah isi folder proyek ini ke repository GitHub. Workflow `.github/workflows/build-apk.yml` akan membangun dan memverifikasi APK secara otomatis setiap kali ada push ke `main`/`master`, atau dapat dijalankan manual melalui tab **Actions**. Setelah selesai, unduh artifact bernama **Uninstaller-apk**. File di dalam artifact bernama `Uninstaller.apk`.

## Catatan perbaikan workflow (13 Desember 2026)

Workflow menggunakan `android-actions/setup-android@v4` dengan `packages: platform-tools` secara eksplisit agar paket SDK lama bernama `tools` tidak ikut diminta. Pada log build sebelumnya, `setup-android@v3` memanggil `sdkmanager tools`; paket tersebut sudah tidak tersedia dan menyebabkan proses berhenti sebelum Gradle menjalankan task aplikasi. Versi Actions lainnya diperbarui ke major yang mendukung Node.js 24.

Versi Android Gradle Plugin proyek adalah 8.6.1, sehingga workflow mempertahankan Gradle 8.7 yang merupakan versi minimum pasangannya. APK debug ditandatangani dengan debug keystore proyek, lalu diuji menggunakan `zipalign` dan `apksigner` sebelum diunggah sebagai artifact `Uninstaller-apk`.
