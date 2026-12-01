package com.arbdevai.slauncher.feature.updater

import kotlinx.serialization.Serializable

/** Satu aset file dari GitHub Release API (hanya field yang dipakai). */
@Serializable
data class GithubAsset(
    val name: String = "",
    val size: Long = 0L,
    val browser_download_url: String = ""
)

/** Respons GitHub Release API (hanya field yang dipakai). */
@Serializable
data class GithubRelease(
    val tag_name: String = "",
    val assets: List<GithubAsset> = emptyList()
)

/** Hasil pemeriksaan update dari [UpdateChecker]. */
sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class Available(
        val versionName: String,
        val sizeBytes: Long,
        val downloadUrl: String,
        val assetName: String
    ) : UpdateCheckResult
}

/** Status updater yang ditampilkan di Settings. */
sealed interface UpdateState {
    data object NotChecked : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(
        val versionName: String,
        val sizeBytes: Long,
        val downloadUrl: String,
        val assetName: String
    ) : UpdateState
    data class Downloading(val progress: Float) : UpdateState
    data object Downloaded : UpdateState
    data class Failed(val reason: String) : UpdateState
}

/** Kupas prefix 'v' dari tag release, mis. "v1.2.0" -> "1.2.0". */
fun stripVersionPrefix(tag: String): String = tag.trim().removePrefix("v")

/**
 * Bandingkan dua versi SemVer secara NUMERIK (major -> minor -> patch).
 * Jangan pernah membandingkan sebagai string: "1.10.0" < "1.9.0" secara
 * leksikografis. Mengembalikan negatif bila [a] < [b], 0 bila sama,
 * positif bila [a] > [b]. Segmen yang hilang dianggap 0.
 */
fun compareSemVer(a: String, b: String): Int {
    val partsA = stripVersionPrefix(a).split(".")
    val partsB = stripVersionPrefix(b).split(".")
    val length = maxOf(partsA.size, partsB.size)
    for (i in 0 until length) {
        val numA = partsA.getOrNull(i)?.toIntOrNull() ?: 0
        val numB = partsB.getOrNull(i)?.toIntOrNull() ?: 0
        if (numA != numB) return numA.compareTo(numB)
    }
    return 0
}
