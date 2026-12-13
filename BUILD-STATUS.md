# Status build APK

APK belum berhasil dibuat. Saya memeriksa run GitHub Actions terbaru (run #2): checkout, JDK, dan Gradle berhasil, tetapi langkah instalasi Android SDK gagal sebelum Gradle menjalankan build. Penyebabnya adalah `set -o pipefail` menganggap proses `yes` yang menerima SIGPIPE setelah lisensi diterima sebagai kegagalan (exit 141). Karena itu task `:app:assembleDebug` dilewati dan belum ada artifact APK.

Workflow di paket ini sudah diperbaiki dengan menonaktifkan `pipefail` hanya selama pipeline penerimaan lisensi, lalu mengaktifkannya kembali sebelum instalasi SDK.

**Status penting:** file workflow pada repository GitHub belum dapat saya ubah karena integrasi GitHub menolak write dengan HTTP 403 (`Resource not accessible by integration`). Jadi perbaikan sudah tersedia di ZIP, tetapi belum berjalan di repository dan APK belum tersedia.

Setelah mengganti `.github/workflows/build-apk.yml` pada repository dengan versi di ZIP ini, commit/push perubahan tersebut. GitHub Actions akan berjalan otomatis; unduh artifact `Uninstaller-apk` setelah job sukses. Ukuran APK akan dilaporkan di log. Batas 100 KiB adalah target, bukan jaminan.
