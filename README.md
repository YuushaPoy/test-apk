# RenderDragon Launcher

Eksperimen launcher Android untuk Minecraft Bedrock dengan integrasi MaterialBin Loader 2 (MBL2) milik pengguna dan bridge CustomBuffers.

## Status

**Source prototype — belum dibuild atau dites di perangkat.** Target pengujian yang direncanakan: Android ARM64 dan Minecraft Bedrock 1.26.70.3. Keberhasilan hook/native startup belum terverifikasi.

## Komponen

- Launcher Android sederhana dengan tombol import file dan launch Minecraft.
- JNI bridge untuk API `addCustomFile(String, byte[])` dari MBL2.
- CustomBuffers JNI bridge yang memanggil `customBuffers()`.
- NativeActivity forwarding shim dan workflow GitHub Actions untuk membuat debug APK.

## Library native tidak disertakan

Folder `app/src/main/jniLibs/arm64-v8a/` sengaja tidak berisi binary hasil ekstraksi aplikasi pihak ketiga. Untuk pengujian lokal, masukkan library yang memang kamu punya izin untuk gunakan:

- `libmtbinloader2.so` — library MBL2 milikmu.
- `libmods.so` — hanya jika kamu memiliki hak/izin untuk menggunakan dan mendistribusikan binary CustomBuffers tersebut.
- `libc++_shared.so` — runtime C++ yang cocok dengan library di atas.

Jangan commit atau mendistribusikan binary milik aplikasi lain tanpa izin. Tanpa library native tersebut, APK mungkin dapat dibuild tetapi integrasi MBL2/CustomBuffers tidak akan aktif.

## Build

1. Buka repo ini di Android Studio.
2. Gunakan JDK 17, Android SDK 35, NDK `27.0.12077973`, dan Gradle 8.7.
3. Jalankan `gradle :app:assembleDebug`.
4. Alternatif: buka tab **Actions** lalu jalankan workflow **Build Android APK**.

## Catatan

- Package Minecraft yang dicari: `com.mojang.minecraftpe`.
- ABI: ARM64 saja.
- Hook native belum diuji pada Minecraft 1.26.70.3.
- Backup data Minecraft sebelum eksperimen.
- Launcher ini bukan source code resmi MB Loader dan tidak menggunakan ulang aplikasi MB Loader tertutup.

## Lisensi

NativeActivity shim mengadaptasi konsep dari [MaterialBinLoader-Apk](https://github.com/bambosan/MaterialBinLoader-Apk), GPL-3.0. Library pihak ketiga tetap mengikuti lisensi dan hak pemilik masing-masing.
