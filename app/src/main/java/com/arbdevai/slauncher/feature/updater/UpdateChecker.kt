package com.arbdevai.slauncher.feature.updater

import android.os.Build
import com.arbdevai.slauncher.BuildConfig
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import javax.inject.Inject
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.http.GET
import java.util.concurrent.TimeUnit

/** GitHub Release API untuk Slauncher. */
interface GithubApi {
    @GET("repos/arbdevai/slauncher/releases/latest")
    suspend fun latestRelease(): GithubRelease
}

/** Membangun [GithubApi] dari [Json] dan [OkHttpClient] yang sama. */
fun createGithubApi(json: Json, client: OkHttpClient): GithubApi {
    return Retrofit.Builder()
        .baseUrl("https://api.github.com/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(GithubApi::class.java)
}

/** OkHttpClient updater: timeout sesuai referensi, ikuti redirect GitHub ke CDN. */
fun createUpdateHttpClient(): OkHttpClient {
    return OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
}

/**
 * Memeriksa release terbaru di GitHub dan membandingkannya dengan versi
 * terinstal. Pemilihan aset mengikuti ABI perangkat: aset yang namanya
 * memuat "-<abi>-" (mis. Slauncher-arm64-v8a-v1.0.0.apk); bila tidak ada
 * yang cocok, jatuh ke aset universal, lalu ke APK pertama. Pencocokan
 * memakai pembatas "-" agar "x86" tidak salah mengambil aset "x86_64",
 * dan perangkat armeabi-v7a tidak pernah mengunduh APK arm64-v8a.
 */
class UpdateChecker @Inject constructor(
    private val api: GithubApi
) {
    suspend fun checkForUpdate(): UpdateCheckResult {
        val release = api.latestRelease()
        val remoteVersion = stripVersionPrefix(release.tag_name)
        if (remoteVersion.isEmpty()) return UpdateCheckResult.UpToDate
        if (compareSemVer(remoteVersion, BuildConfig.VERSION_NAME) <= 0) {
            return UpdateCheckResult.UpToDate
        }
        val asset = selectAsset(release.assets, Build.SUPPORTED_ABIS)
            ?: return UpdateCheckResult.UpToDate
        return UpdateCheckResult.Available(
            versionName = remoteVersion,
            sizeBytes = asset.size,
            downloadUrl = asset.browser_download_url,
            assetName = asset.name
        )
    }

    /**
     * Pilih aset APK sesuai ABI. Dipakai juga oleh worker berkala lewat
     * [createDefault] agar logika pemilihan hanya ada di satu tempat.
     */
    fun selectAsset(assets: List<GithubAsset>, supportedAbis: Array<String>): GithubAsset? {
        val apks = assets.filter { it.name.endsWith(".apk") }
        if (apks.isEmpty()) return null
        for (abi in supportedAbis) {
            apks.firstOrNull { "-$abi-" in it.name }?.let { return it }
        }
        apks.firstOrNull { "-universal-" in it.name }?.let { return it }
        return apks.first()
    }

    companion object {
        /** Checker mandiri untuk [UpdateCheckWorker] (tanpa Hilt). */
        fun createDefault(): UpdateChecker {
            val json = Json { ignoreUnknownKeys = true }
            return UpdateChecker(createGithubApi(json, createUpdateHttpClient()))
        }
    }
}
