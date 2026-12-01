package com.arbdevai.slauncher.feature.updater

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.arbdevai.slauncher.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject

/**
 * Verifikasi APK 4 lapis (persis referensi in_app_updater.md) dan
 * pemicuan instalasi lewat FileProvider.
 *
 * minSdk 30 membuat cabang legacy referensi (GET_SIGNATURES /
 * versionCode untuk API < 28) tidak terjangkau, jadi hanya jalur
 * GET_SIGNING_CERTIFICATES / longVersionCode yang dipakai.
 */
class UpdateInstaller @Inject constructor(
    @ApplicationContext private val context: Context
) {
    /**
     * Lapis 1: ukuran > 10 MB dan (bila diketahui) selisih dengan ukuran
     * API <= 2 KB. Lapis 2: getPackageArchiveInfo tidak null (memaksa
     * baca tabel DEX + sertifikat; file rusak/terpotong menghasilkan
     * null). Lapis 3: packageName persis sama. Lapis 4: versionCode
     * remote > versionCode terinstal.
     */
    fun isApkValid(apkFile: File, expectedBytes: Long = 0L): Boolean {
        if (!apkFile.exists() || !apkFile.isFile || apkFile.length() < 10_000_000) {
            return false
        }
        if (expectedBytes > 0L && kotlin.math.abs(apkFile.length() - expectedBytes) > 2048L) {
            return false
        }
        return try {
            val flags = PackageManager.GET_SIGNING_CERTIFICATES or
                PackageManager.GET_ACTIVITIES
            val pkg = context.packageManager.getPackageArchiveInfo(
                apkFile.absolutePath, flags
            ) ?: return false
            if (pkg.packageName != context.packageName) return false
            val remoteVersionCode = pkg.longVersionCode
            remoteVersionCode > BuildConfig.VERSION_CODE
        } catch (_: Exception) {
            false
        }
    }

    /** Izin instal dari sumber tak dikenal (API 26+; minSdk 30). */
    fun canInstall(): Boolean {
        return context.packageManager.canRequestPackageInstalls()
    }

    /** Buka halaman pengaturan "Izinkan dari sumber ini" untuk aplikasi ini. */
    fun openUnknownSourcesSettings() {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    /**
     * Instal APK terverifikasi via FileProvider
     * (authority "${packageName}.provider", sudah dideklarasi di manifest
     * dan mencakup cache-path). Jangan panggil sebelum [isApkValid].
     */
    fun install(apkFile: File) {
        if (!apkFile.exists() || apkFile.length() < 10_000_000) return
        val authority = "${context.packageName}.provider"
        val contentUri = FileProvider.getUriForFile(context, authority, apkFile)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_GRANT_READ_URI_PERMISSION
        }
        context.startActivity(installIntent)
    }
}
