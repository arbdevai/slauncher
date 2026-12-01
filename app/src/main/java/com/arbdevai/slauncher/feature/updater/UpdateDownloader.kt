package com.arbdevai.slauncher.feature.updater

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Mengunduh APK dengan OkHttp streaming ke file `.part` di
 * cacheDir/updates. File `.apk` hanya muncul setelah unduhan selesai
 * penuh (rename dari `.part`); bila koneksi putus atau gagal, file
 * `.part` dihapus seketika agar tidak ada file setengah jadi.
 */
class UpdateDownloader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val client: OkHttpClient
) {
    val updatesDir: File
        get() = File(context.cacheDir, "updates")

    /** Hapus semua file .apk dan .part lama sebelum mengunduh yang baru. */
    fun cleanUpdatesDir() {
        val dir = updatesDir
        if (!dir.exists()) return
        dir.listFiles()?.forEach { file ->
            if (file.name.endsWith(".apk") || file.name.endsWith(".part")) {
                file.delete()
            }
        }
    }

    /**
     * Unduh [url] ke `<updatesDir>/<fileName>.apk` lewat `<fileName>.part`.
     * [onProgress] menerima 0f..1f dari Content-Length; bila server tidak
     * mengirim Content-Length, progres dilaporkan -1f (tak tentu).
     */
    suspend fun download(
        url: String,
        fileName: String,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val dir = updatesDir.apply { mkdirs() }
        val partFile = File(dir, "$fileName.part")
        val apkFile = File(dir, "$fileName.apk")
        try {
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Unduhan gagal: HTTP ${response.code}")
                }
                val body = response.body
                val totalBytes = body.contentLength()
                var downloadedBytes = 0L
                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            if (totalBytes > 0) {
                                onProgress(downloadedBytes.toFloat() / totalBytes.toFloat())
                            } else {
                                onProgress(-1f)
                            }
                        }
                        output.flush()
                    }
                }
            }
            if (!partFile.renameTo(apkFile)) {
                partFile.copyTo(apkFile, overwrite = true)
                partFile.delete()
            }
            apkFile
        } catch (e: Exception) {
            partFile.delete()
            apkFile.delete()
            throw e
        }
    }
}
