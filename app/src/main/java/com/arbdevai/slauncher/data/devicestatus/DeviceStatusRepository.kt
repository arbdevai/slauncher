package com.arbdevai.slauncher.data.devicestatus

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import com.arbdevai.slauncher.feature.diagnostics.AppLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

/**
 * Status pengisian baterai, dipetakan dari [BatteryManager.EXTRA_STATUS]
 * (lihat [DeviceStatusRepository.batteryFromIntent]).
 */
enum class BatteryStatus {
    CHARGING,
    DISCHARGING,
    PAUSED,
    FULL,
    UNKNOWN
}

/** Status keseluruhan perangkat untuk kartu Device Status. */
enum class DeviceStatusLevel {
    OK,
    WARNING
}

/**
 * Satu snapshot status perangkat untuk kartu Device Status di Home
 * (mockup Volt v1.3.0: baterai, penyimpanan, memori; indikator
 * "All systems OK" saat OK dihapus dari UI di v1.3.1 Bagian 6/8 —
 * data layer tidak berubah, hanya presentasinya).
 *
 * Angka di mockup (36% / 62GB / 128GB / 3,2GB) HANYA contoh — semua
 * nilai di sini dibaca langsung dari perangkat, tidak ada yang
 * di-hardcode:
 * - baterai: [BatteryManager] lewat broadcast ACTION_BATTERY_CHANGED.
 * - penyimpanan: [StatFs] pada [Environment.getDataDirectory].
 * - memori: [ActivityManager.getMemoryInfo] (totalMem/availMem).
 *
 * Status keseluruhan [level] adalah OK kecuali ada peringatan:
 * baterai <= 15% ("Baterai lemah") atau penyimpanan terpakai >= 90%
 * ("Penyimpanan hampir penuh"). Warna indikator diputuskan di UI
 * (Bagian 2) dari [level] / [isBatteryLow] / [isStorageNearlyFull] —
 * data layer hanya membawa flag + pesan, bukan warna.
 */
data class DeviceStatus(
    val batteryPercent: Int = 0,
    val batteryStatus: BatteryStatus = BatteryStatus.UNKNOWN,
    val storageUsedBytes: Long = 0L,
    val storageTotalBytes: Long = 0L,
    val memoryUsedBytes: Long = 0L,
    val memoryTotalBytes: Long = 0L,
    val level: DeviceStatusLevel = DeviceStatusLevel.OK,
    val isBatteryLow: Boolean = false,
    val isStorageNearlyFull: Boolean = false,
    /** Pesan peringatan gabungan, null bila [level] OK. */
    val warningMessage: String? = null
) {
    /** True bila ada peringatan apa pun (baterai lemah dan/atau penyimpanan hampir penuh). */
    val hasWarning: Boolean get() = level == DeviceStatusLevel.WARNING

    /** Persen penyimpanan terpakai (0..100), 0 bila total tidak diketahui. */
    val storageUsedPercent: Int
        get() = percentOf(storageUsedBytes, storageTotalBytes)

    /** Persen memori terpakai (0..100), 0 bila total tidak diketahui. */
    val memoryUsedPercent: Int
        get() = percentOf(memoryUsedBytes, memoryTotalBytes)
}

/**
 * Persen pemakaian (0..100) dari [used] terhadap [total]. Nol bila
 * total tidak diketahui (<= 0) — tidak pernah membagi nol.
 */
internal fun percentOf(used: Long, total: Long): Int {
    if (total <= 0L) return 0
    return ((used * 100L) / total).toInt().coerceIn(0, 100)
}

/**
 * Format tampilan nilai [DeviceStatus] mengikuti bahasa UI proyek
 * (Indonesia) — dipakai kartu Device Status (Bagian 2), bukan di
 * repository, supaya satu sumber kebenaran untuk semua label.
 *
 * GB memakai 1 desimal dengan pemisah desimal Indonesia (koma):
 * 62 GB -> "62,0 GB", 3,2 GB -> "3,2 GB".
 */
object DeviceStatusFormat {

    private val INDONESIAN_LOCALE = Locale("id", "ID")

    /** 1 GB dalam byte (1024^3) — dipakai pembagi, bukan pembulatan desimal. */
    private const val BYTES_PER_GB = 1024L * 1024L * 1024L

    /** Satu nilai byte sebagai "62,0 GB". */
    fun formatGigabytes(bytes: Long): String {
        return String.format(
            INDONESIAN_LOCALE,
            "%.1f GB",
            bytes.toDouble() / BYTES_PER_GB
        )
    }

    /** Pasangan terpakai/total sebagai "62,0 GB / 128,0 GB terpakai". */
    fun formatUsedTotal(usedBytes: Long, totalBytes: Long): String {
        return "${formatGigabytes(usedBytes)} / ${formatGigabytes(totalBytes)} terpakai"
    }

    /** Persen baterai sebagai "36%". */
    fun formatBatteryPercent(percent: Int): String = "$percent%"

    /** Label Indonesia untuk satu status baterai. */
    fun formatBatteryStatus(status: BatteryStatus): String {
        return when (status) {
            BatteryStatus.CHARGING -> "Mengisi daya"
            BatteryStatus.DISCHARGING -> "Tidak mengisi daya"
            BatteryStatus.PAUSED -> "Pengisian dijeda"
            BatteryStatus.FULL -> "Penuh"
            BatteryStatus.UNKNOWN -> "Tidak diketahui"
        }
    }

    /** Satu baris baterai seperti mockup: "36% · Pengisian dijeda". */
    fun formatBattery(percent: Int, status: BatteryStatus): String {
        return "${formatBatteryPercent(percent)} · ${formatBatteryStatus(status)}"
    }
}

/** Baterai hasil baca satu intent ACTION_BATTERY_CHANGED. */
private data class BatteryInfo(
    val percent: Int,
    val status: BatteryStatus
)

/** Penyimpanan + memori hasil satu kali baca (StatFs + ActivityManager). */
private data class StorageMemory(
    val storageUsedBytes: Long,
    val storageTotalBytes: Long,
    val memoryUsedBytes: Long,
    val memoryTotalBytes: Long
)

/**
 * Sumber data nyata kartu Device Status di Home (v1.3.0 Bagian 1/4).
 *
 * Satu-satunya API yang diekspos: [deviceStatus] — StateFlow yang
 * digabung dari dua sumber:
 * - Baterai: [callbackFlow] di atas broadcast sticky
 *   ACTION_BATTERY_CHANGED. Receiver hanya terdaftar selagi ada
 *   yang mengumpulkan flow (lihat [SharingStarted.WhileSubscribed]
 *   di bawah): begitu Home tidak lagi tampil / layar mati, tidak
 *   ada lagi receiver aktif dan tidak ada polling baterai.
 * - Penyimpanan + memori: dibaca ulang saat Home tampil dan tiap
 *   [STORAGE_MEMORY_REFRESH_MS] selama Home aktif (loop delay di
 *   dalam flow, bukan polling global) — StatFs + getMemoryInfo
 *   adalah syscall/binder murah, tidak ada wake lock.
 *
 * Konstruktor @Inject + @Singleton: Hilt membangun repository ini
 * langsung tanpa provider di modul DI (pola yang sama dengan
 * WallpaperRepository). Nilai awal [deviceStatus] dibaca sinkron
 * sekali saat konstruksi (intent sticky baterai + StatFs +
 * getMemoryInfo — semuanya panggilan cepat, tanpa IO berat),
 * sehingga kolektor pertama langsung mendapat snapshot nyata,
 * bukan nilai kosong.
 */
@Singleton
class DeviceStatusRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Sekali saja: snapshot pertama dicatat ke log Diagnostik (sumber "perangkat"). */
    private val firstSnapshotLogged = AtomicBoolean(false)

    /**
     * Status perangkat terkini. Upstream (receiver baterai + ticker
     * 30 detik) hanya berjalan selagi ada kolektor, dan berhenti
     * [STOP_TIMEOUT_MS] setelah kolektor terakhir pergi — Home
     * mengumpulkan flow ini lewat collectAsStateWithLifecycle, jadi
     * saat Home masuk background / layar mati, receiver dilepas dan
     * ticker berhenti sendiri.
     */
    val deviceStatus: StateFlow<DeviceStatus> = combine(
        batteryFlow(),
        storageMemoryFlow()
    ) { battery, storageMemory ->
        buildStatus(battery, storageMemory)
    }.stateIn(
        scope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        readCurrentStatus()
    )

    /**
     * Baterai sebagai flow dingin: receiver didaftarkan saat flow
     * mulai dikumpulkan dan dilepas di [awaitClose]. Broadcast ini
     * sticky, jadi onReceive langsung dipanggil sekali dengan
     * intent terakhir begitu receiver terdaftar — tidak ada jeda
     * menunggu perubahan baterai berikutnya.
     */
    private fun batteryFlow(): Flow<BatteryInfo> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(batteryFromIntent(intent))
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        awaitClose {
            try {
                context.unregisterReceiver(receiver)
            } catch (e: IllegalArgumentException) {
                // Receiver sudah dilepas (tidak pernah terjadi di
                // jalur normal — daftar/lepas berpasangan di sini):
                // jangan lempar dari awaitClose.
                AppLogger.log(
                    "perangkat",
                    "Lepas receiver baterai gagal: ${e.message}",
                    AppLogger.LogLevel.PERINGATAN
                )
            }
        }
    }

    /**
     * Penyimpanan + memori sebagai flow dingin: baca sekali saat
     * mulai dikumpulkan, lalu tiap [STORAGE_MEMORY_REFRESH_MS].
     * Loop delay ini hanya hidup selagi ada kolektor (lihat
     * [deviceStatus]) — bukan polling global.
     */
    private fun storageMemoryFlow(): Flow<StorageMemory> = flow {
        while (true) {
            emit(readStorageMemory())
            delay(STORAGE_MEMORY_REFRESH_MS)
        }
    }

    /**
     * Memetakan satu intent ACTION_BATTERY_CHANGED ke [BatteryInfo].
     *
     * Persen = level * 100 / scale (keduanya selalu ada di broadcast
     * ini; bila hilang, persen 0 dan status UNKNOWN — tidak pernah
     * crash karena pembagi nol).
     *
     * Status dari EXTRA_STATUS: CHARGING / DISCHARGING / FULL
     * dipetakan langsung; NOT_CHARGING berarti pengisian dijeda
     * (PAUSED) bila perangkat masih tercolok (EXTRA_PLUGGED != 0),
     * dan DISCHARGING bila tidak tercolok — perangkat yang tidak
     * tercolok dan tidak mengisi daya memang sedang dipakai.
     */
    private fun batteryFromIntent(intent: Intent): BatteryInfo {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val percent = if (level < 0 || scale <= 0) {
            0
        } else {
            (level * 100 / scale).coerceIn(0, 100)
        }
        val status = intent.getIntExtra(
            BatteryManager.EXTRA_STATUS,
            BatteryManager.BATTERY_STATUS_UNKNOWN
        )
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        val batteryStatus = when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING -> BatteryStatus.CHARGING
            BatteryManager.BATTERY_STATUS_DISCHARGING -> BatteryStatus.DISCHARGING
            BatteryManager.BATTERY_STATUS_FULL -> BatteryStatus.FULL
            BatteryManager.BATTERY_STATUS_NOT_CHARGING ->
                if (plugged) BatteryStatus.PAUSED else BatteryStatus.DISCHARGING
            else -> BatteryStatus.UNKNOWN
        }
        return BatteryInfo(percent, batteryStatus)
    }

    /**
     * Satu kali baca penyimpanan + memori.
     *
     * Penyimpanan: StatFs pada direktori data aplikasi (partisi
     * data pengguna): total = blockCount * blockSize, terpakai =
     * total - available. Memori: ActivityManager.getMemoryInfo:
     * totalMem / availMem, terpakai = total - avail. Tidak ada
     * izin baru yang dibutuhkan (bukan /proc, bukan dumpsys).
     */
    private fun readStorageMemory(): StorageMemory {
        val statFs = StatFs(Environment.getDataDirectory().absolutePath)
        val storageTotal = statFs.blockCountLong * statFs.blockSizeLong
        val storageAvailable = statFs.availableBlocksLong * statFs.blockSizeLong
        val storageUsed = (storageTotal - storageAvailable).coerceAtLeast(0L)
        val activityManager = context.getSystemService(ActivityManager::class.java)
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memoryInfo)
        val memoryTotal = memoryInfo.totalMem
        val memoryUsed = (memoryTotal - memoryInfo.availMem).coerceAtLeast(0L)
        return StorageMemory(
            storageUsedBytes = storageUsed,
            storageTotalBytes = storageTotal,
            memoryUsedBytes = memoryUsed,
            memoryTotalBytes = memoryTotal
        )
    }

    /**
     * Menggabungkan satu info baterai + satu baca penyimpanan/memori
     * menjadi [DeviceStatus] lengkap dengan status keseluruhan.
     *
     * Peringatan: baterai <= [BATTERY_LOW_PERCENT] ("Baterai lemah")
     * atau penyimpanan terpakai >= [STORAGE_NEARLY_FULL_PERCENT]
     * ("Penyimpanan hampir penuh"). Bila keduanya menyala, pesan
     * digabung ("Baterai lemah • Penyimpanan hampir penuh") supaya
     * UI cukup menampilkan satu baris; flag [DeviceStatus.isBatteryLow]
     * / [DeviceStatus.isStorageNearlyFull] tetap terpisah supaya UI
     * bisa mewarnai tiap baris sendiri. Baterai yang statusnya
     * UNKNOWN tidak pernah memicu "Baterai lemah" (persen 0 di situ
     * artinya tidak terbaca, bukan baterai habis).
     */
    private fun buildStatus(
        battery: BatteryInfo,
        storageMemory: StorageMemory
    ): DeviceStatus {
        val isBatteryLow = battery.status != BatteryStatus.UNKNOWN &&
            battery.percent <= BATTERY_LOW_PERCENT
        val isStorageNearlyFull = storageMemory.storageTotalBytes > 0L &&
            percentOf(
                storageMemory.storageUsedBytes,
                storageMemory.storageTotalBytes
            ) >= STORAGE_NEARLY_FULL_PERCENT
        val warnings = buildList {
            if (isBatteryLow) add("Baterai lemah")
            if (isStorageNearlyFull) add("Penyimpanan hampir penuh")
        }
        val status = DeviceStatus(
            batteryPercent = battery.percent,
            batteryStatus = battery.status,
            storageUsedBytes = storageMemory.storageUsedBytes,
            storageTotalBytes = storageMemory.storageTotalBytes,
            memoryUsedBytes = storageMemory.memoryUsedBytes,
            memoryTotalBytes = storageMemory.memoryTotalBytes,
            level = if (warnings.isEmpty()) {
                DeviceStatusLevel.OK
            } else {
                DeviceStatusLevel.WARNING
            },
            isBatteryLow = isBatteryLow,
            isStorageNearlyFull = isStorageNearlyFull,
            warningMessage = warnings.joinToString(" • ").takeIf { it.isNotEmpty() }
        )
        if (firstSnapshotLogged.compareAndSet(false, true)) {
            AppLogger.log(
                "perangkat",
                "Device Status: baterai ${status.batteryPercent}% " +
                    "(${status.batteryStatus}), penyimpanan " +
                    DeviceStatusFormat.formatUsedTotal(
                        status.storageUsedBytes,
                        status.storageTotalBytes
                    ) + ", memori " +
                    DeviceStatusFormat.formatUsedTotal(
                        status.memoryUsedBytes,
                        status.memoryTotalBytes
                    )
            )
        }
        return status
    }

    /**
     * Snapshot sinkron saat ini (untuk nilai awal [deviceStatus]):
     * intent sticky baterai dibaca tanpa mendaftarkan receiver
     * (registerReceiver dengan receiver null mengembalikan intent
     * sticky terakhir) + satu kali baca penyimpanan/memori.
     */
    private fun readCurrentStatus(): DeviceStatus {
        val sticky = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val battery = sticky?.let { batteryFromIntent(it) }
            ?: BatteryInfo(0, BatteryStatus.UNKNOWN)
        return buildStatus(battery, readStorageMemory())
    }

    companion object {
        /** Baterai dianggap lemah pada persen ini ke bawah. */
        const val BATTERY_LOW_PERCENT = 15

        /** Penyimpanan dianggap hampir penuh pada persen terpakai ini ke atas. */
        const val STORAGE_NEARLY_FULL_PERCENT = 90

        /** Interval refresh penyimpanan/memori selagi Home aktif. */
        const val STORAGE_MEMORY_REFRESH_MS = 30_000L

        /** Jeda setelah kolektor terakhir pergi sebelum upstream berhenti. */
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
