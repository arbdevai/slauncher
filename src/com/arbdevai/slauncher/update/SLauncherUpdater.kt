package com.arbdevai.slauncher.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * In-app update from GitHub Releases (arbdevai/slauncher, public, no
 * token). Adapted from the proven DrxTool UpdateManager pattern
 * (releases/latest, numeric semver compare, streaming download to
 * .part, multi-layer APK verification, FileProvider install), with
 * HttpURLConnection + org.json instead of OkHttp/serialization so no
 * new dependency enters the launcher.
 *
 * Verification layers before install is offered:
 * 1. physical size (expected asset size, minimum floor),
 * 2. PackageManager archive parse (deep archive/DEX check),
 * 3. package name identical to the installed app,
 * 4. versionCode strictly higher than installed,
 * 5. signing certificates identical to the installed app.
 */
object SLauncherUpdater {

    private const val RELEASE_API_URL =
        "https://api.github.com/repos/arbdevai/slauncher/releases/latest"
    private const val MIN_APK_BYTES = 5_000_000L

    sealed interface State {
        data object Idle : State
        data object Checking : State
        data class UpToDate(val currentVersion: String) : State
        data class Available(
            val versionName: String,
            val notes: String,
            val downloadUrl: String,
            val assetSize: Long,
        ) : State

        data class Downloading(
            val progress: Float,
            val downloadedBytes: Long,
            val totalBytes: Long,
        ) : State

        data class ReadyToInstall(val apkFile: File, val versionName: String) : State
        data class Error(val message: String) : State
    }

    fun installedVersionName(ctx: Context): String = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "?"
    } catch (e: Exception) {
        "?"
    }

    private fun installedVersionCode(ctx: Context): Long = try {
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode
        else @Suppress("DEPRECATION") info.versionCode.toLong()
    } catch (e: Exception) {
        0L
    }

    suspend fun check(ctx: Context): State = withContext(Dispatchers.IO) {
        val current = installedVersionName(ctx)
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(RELEASE_API_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "SLauncher-App")
            }
            when (val code = conn.responseCode) {
                404 -> return@withContext State.Error(
                    "Belum ada rilis di GitHub, pembaruan belum bisa dicek."
                )
                !in 200..299 -> return@withContext State.Error(
                    "Gagal mengambil data rilis (HTTP $code)."
                )
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            if (body.isBlank()) {
                return@withContext State.Error("Respons rilis kosong.")
            }
            val release = JSONObject(body)
            val tag = release.optString("tag_name")
            val remoteVersion = tag.removePrefix("v")
            if (remoteVersion.isBlank()) {
                return@withContext State.Error("Data rilis tidak valid.")
            }
            if (compareSemVer(remoteVersion, current) <= 0) {
                return@withContext State.UpToDate(current)
            }
            val assets = release.optJSONArray("assets")
            var apkUrl: String? = null
            var apkSize = 0L
            var fallbackUrl: String? = null
            var fallbackSize = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    if (!name.endsWith(".apk")) continue
                    val url = asset.optString("browser_download_url")
                    if (url.isBlank()) continue
                    if (name == "SLauncher-v$remoteVersion.apk") {
                        apkUrl = url
                        apkSize = asset.optLong("size")
                    } else if (fallbackUrl == null) {
                        fallbackUrl = url
                        fallbackSize = asset.optLong("size")
                    }
                }
            }
            val url = apkUrl ?: fallbackUrl
                ?: return@withContext State.Error(
                    "File APK tidak ditemukan pada rilis $tag."
                )
            State.Available(
                versionName = remoteVersion,
                notes = release.optString("body").trim(),
                downloadUrl = url,
                assetSize = if (apkUrl != null) apkSize else fallbackSize,
            )
        } catch (e: Exception) {
            State.Error("Gagal memeriksa: ${e.message ?: "koneksi terganggu"}")
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun download(
        ctx: Context,
        available: State.Available,
        onProgress: (State.Downloading) -> Unit,
    ): State = withContext(Dispatchers.IO) {
        val dir = File(ctx.cacheDir, "updates").apply { mkdirs() }
        val partFile = File(dir, "slauncher-update.part")
        val finalFile = File(dir, "SLauncher-v${available.versionName}.apk")
        partFile.delete()
        finalFile.delete()
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(available.downloadUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 60_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "SLauncher-App")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext State.Error("Gagal mengunduh (HTTP $code).")
            }
            val total = if (conn.contentLengthLong > 0) conn.contentLengthLong
            else available.assetSize
            var downloaded = 0L
            var lastPercent = -1
            conn.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(65_536)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val progress = if (total > 0) downloaded.toFloat() / total else 0f
                        val percent = (progress * 100).toInt()
                        if (percent != lastPercent) {
                            lastPercent = percent
                            withContext(Dispatchers.Main) {
                                onProgress(State.Downloading(progress, downloaded, total))
                            }
                        }
                    }
                    output.flush()
                }
            }
            if (!partFile.renameTo(finalFile)) {
                partFile.delete()
                return@withContext State.Error("Gagal memindahkan file unduhan.")
            }
            val problem = verifyApk(ctx, finalFile, total)
            if (problem != null) {
                finalFile.delete()
                return@withContext State.Error("Verifikasi APK gagal: $problem")
            }
            State.ReadyToInstall(finalFile, available.versionName)
        } catch (e: Exception) {
            partFile.delete()
            State.Error("Unduhan gagal: ${e.message ?: "koneksi terganggu"}")
        } finally {
            conn?.disconnect()
        }
    }

    /** Returns a human-readable problem, or null when the APK is valid. */
    private fun verifyApk(ctx: Context, apkFile: File, expectedBytes: Long): String? {
        if (!apkFile.isFile || apkFile.length() < MIN_APK_BYTES) {
            return "file terlalu kecil atau tidak ada"
        }
        if (expectedBytes > 0 && kotlin.math.abs(apkFile.length() - expectedBytes) > 8192L) {
            return "ukuran file tidak cocok dengan rilis"
        }
        val flags = PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_ACTIVITIES
        val archive: PackageInfo = try {
            ctx.packageManager.getPackageArchiveInfo(apkFile.absolutePath, flags)
        } catch (e: Exception) {
            null
        } ?: return "file bukan APK yang valid"
        if (archive.packageName != ctx.packageName) {
            return "nama paket berbeda (${archive.packageName})"
        }
        val remoteCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archive.longVersionCode
        } else {
            @Suppress("DEPRECATION") archive.versionCode.toLong()
        }
        if (remoteCode <= installedVersionCode(ctx)) {
            return "versi unduhan tidak lebih baru dari yang terpasang"
        }
        val installed = try {
            ctx.packageManager.getPackageInfo(
                ctx.packageName, PackageManager.GET_SIGNING_CERTIFICATES
            )
        } catch (e: Exception) {
            null
        } ?: return "tidak bisa membaca tanda tangan aplikasi terpasang"
        if (!sameSigners(installed, archive)) {
            return "tanda tangan berbeda dari aplikasi terpasang"
        }
        return null
    }

    private fun sameSigners(a: PackageInfo, b: PackageInfo): Boolean {
        val signersA = a.signingInfo?.apkContentsSigners ?: return false
        val signersB = b.signingInfo?.apkContentsSigners ?: return false
        if (signersA.isEmpty() || signersA.size != signersB.size) return false
        val bytesA = signersA.map { it.toByteArray().toList() }.toSet()
        val bytesB = signersB.map { it.toByteArray().toList() }.toSet()
        return bytesA == bytesB
    }

    fun canRequestPackageInstalls(ctx: Context): Boolean =
        ctx.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(ctx: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${ctx.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(intent)
    }

    fun triggerInstall(ctx: Context, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            ctx, "${ctx.packageName}.fileprovider", apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(intent)
    }

    /** Numeric semver compare ("0.4.10" > "0.4.2"); suffixes ignored. */
    internal fun compareSemVer(v1: String, v2: String): Int {
        fun parts(v: String) = v.removePrefix("v")
            .substringBefore('-')
            .split('.')
            .map { it.toIntOrNull() ?: 0 }
        val p1 = parts(v1)
        val p2 = parts(v2)
        for (i in 0 until maxOf(p1.size, p2.size)) {
            val n1 = p1.getOrElse(i) { 0 }
            val n2 = p2.getOrElse(i) { 0 }
            if (n1 != n2) return n1.compareTo(n2)
        }
        return 0
    }
}
