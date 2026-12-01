# Proguard / R8 rules — DRAF (Fase 4, 2026-12-01).
#
# STATUS: TIDAK AKTIF. `isMinifyEnabled = false` di app/build.gradle.kts
# (keputusan Fase 4, lihat docs/STATE.md): rilis v1.0.0 pertama tidak
# memakai R8 karena kegagalan keep rule hanya terlihat saat runtime di
# HP, bukan di CI. File ini hanya diterapkan bila minify dinyalakan.
# Bila suatu saat `isMinifyEnabled = true`, JANGAN nyalakan tanpa
# smoke test penuh di Pixel 9 Pro XL + Redmi 9C (lihat checklist
# smoke test di docs/STATE.md) — R8 yang salah memotong Hilt, Room,
# atau serialization membuat launcher crash saat dibuka.

# Hilt / Dagger: kelas generated + entry point yang diakses reflektif.
-keep class dagger.hilt.** { *; }
-keep class com.arbdevai.slauncher.**_HiltModules { *; }
-keep class com.arbdevai.slauncher.**_HiltAndroidApp { *; }
-keep class com.arbdevai.slauncher.core.icons.IconEngineEntryPoint { *; }
-keep class com.arbdevai.slauncher.feature.widgets.WidgetHostEntryPoint { *; }
-keepclasseswithmembers class com.arbdevai.slauncher.** {
    @dagger.hilt.android.EntryPoint <methods>;
}

# Room: entity + DAO + implementasi generated.
-keep class com.arbdevai.slauncher.data.db.** { *; }
-keep class androidx.room.** { *; }
-dontwarn androidx.room.**

# kotlinx-serialization: model backup + widget placement dibaca
# lewat refleksi nama field dari JSON.
-keep class com.arbdevai.slauncher.data.backup.** { *; }
-keep class com.arbdevai.slauncher.feature.widgets.WidgetPlacement { *; }
-keepclassmembers class com.arbdevai.slauncher.** {
    *** Companion;
}
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-dontwarn kotlinx.serialization.**

# Kyant0 Backdrop / AGSL: shader dan efek kaca dimuat runtime.
-keep class com.kyant.backdrop.** { *; }
-dontwarn com.kyant.backdrop.**

# Komponen yang dirujuk dari AndroidManifest (bukan dari kode Kotlin):
# DeviceAdminReceiver untuk kunci layar + FileProvider untuk updater.
-keep class com.arbdevai.slauncher.core.device.SlauncherDeviceAdminReceiver { *; }
-keep class androidx.core.content.FileProvider { *; }

# Compose / Material3: aturan bawaan library sudah ikut via
# consumer proguard rules masing-masing; tidak perlu keep manual.
