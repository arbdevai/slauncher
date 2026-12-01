package com.arbdevai.slauncher.feature.diagnostics

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arbdevai.slauncher.BuildConfig
import com.arbdevai.slauncher.core.touch.TouchLogger
import com.arbdevai.slauncher.data.settings.LauncherSettings
import com.arbdevai.slauncher.data.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel layar Diagnostik: menyusun teks log gabungan (log
 * aplikasi in-app + event sentuhan yang dicerminkan ke AppLogger),
 * sakelar pencatatan sentuhan, dan ekspor log ke file .txt lewat SAF.
 *
 * Log yang ditampilkan adalah log in-app Slauncher sendiri, BUKAN
 * logcat sistem: aplikasi biasa tidak bisa membaca logcat sistem
 * tanpa izin READ_LOGS.
 */
@HiltViewModel
class DiagnosticsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val settings: StateFlow<LauncherSettings> = settingsRepository.settings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LauncherSettings()
        )

    /** Teks log lengkap siap tampil, disalin, dibagikan, atau disimpan. */
    private val _logText = MutableStateFlow("Memuat log...")
    val logText: StateFlow<String> = _logText.asStateFlow()

    /** Filter tampilan log: null = semua. Diubah dari layar Diagnostik. */
    private val _sourceFilter = MutableStateFlow<String?>(null)
    val sourceFilter: StateFlow<String?> = _sourceFilter.asStateFlow()

    private val _levelFilter = MutableStateFlow<AppLogger.LogLevel?>(null)
    val levelFilter: StateFlow<AppLogger.LogLevel?> = _levelFilter.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    /** Sumber log yang ada di buffer (untuk chip filter), terurut. */
    private val _availableSources = MutableStateFlow<List<String>>(emptyList())
    val availableSources: StateFlow<List<String>> = _availableSources.asStateFlow()

    /** Pesan status sekali tampil (disimpan, dibersihkan, gagal). */
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    /** Baris identitas perangkat + versi, tampil di atas layar log. */
    val appHeader: String =
        "Slauncher v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})" +
            " — ${Build.MODEL}, Android ${Build.VERSION.RELEASE}" +
            " (SDK ${Build.VERSION.SDK_INT})"

    init {
        AppLogger.log("diagnostik", "Layar Diagnostik dibuka.")
        refreshLog()
    }

    /** Nama file default saat menyimpan log lewat SAF. */
    fun logFileName(): String {
        val stamp = LocalDateTime.now()
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss"))
        return "Slauncher-log-$stamp.txt"
    }

    /**
     * Menyusun ulang teks log: header identitas + waktu pembuatan +
     * catatan batas logcat + jumlah entri yang tampil, lalu entri
     * AppLogger yang lolos filter sumber, level, dan pencarian teks.
     * Filter benar-benar memfilter tampilan: entri yang tidak cocok
     * tidak dirender sama sekali (bukan disembunyikan visual).
     */
    fun refreshLog() {
        val madeAt = LocalDateTime.now()
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
        val entries = AppLogger.snapshot()
        _availableSources.value = entries.map { it.source }.distinct().sorted()
        val source = _sourceFilter.value
        val level = _levelFilter.value
        val query = _query.value.trim()
        val filtered = entries.filter { entry ->
            (source == null || entry.source == source) &&
                (level == null || entry.level == level) &&
                (query.isEmpty() ||
                    entry.message.contains(query, ignoreCase = true) ||
                    entry.source.contains(query, ignoreCase = true))
        }
        val body = if (entries.isEmpty()) {
            "Belum ada log aplikasi tercatat."
        } else if (filtered.isEmpty()) {
            "Tidak ada log yang cocok dengan filter."
        } else {
            AppLogger.formatEntries(filtered)
        }
        val header = "$appHeader\n" +
            "Log dibuat: $madeAt\n" +
            "Catatan: ini log in-app Slauncher, bukan logcat sistem.\n" +
            "Log sentuhan hanya tercatat bila sakelar di bawah menyala.\n" +
            "Menampilkan ${filtered.size} dari ${entries.size} entri."
        _logText.value = "$header\n\n$body"
    }

    /** Filter sumber (null = semua sumber), lalu susun ulang tampilan. */
    fun setSourceFilter(source: String?) {
        _sourceFilter.value = source
        refreshLog()
    }

    /** Filter level (null = semua level), lalu susun ulang tampilan. */
    fun setLevelFilter(level: AppLogger.LogLevel?) {
        _levelFilter.value = level
        refreshLog()
    }

    /** Teks pencarian (cocok di pesan atau sumber), lalu susun ulang. */
    fun setQuery(text: String) {
        _query.value = text
        refreshLog()
    }

    /**
     * Menghidupkan/mematikan pencatat event sentuhan. Langsung
     * diterapkan ke TouchLogger supaya berlaku tanpa menunggu Home
     * dibuka lagi; sakelarnya tersimpan di DataStore.
     */
    fun setTouchLoggingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setTouchLoggingEnabled(enabled)
            TouchLogger.setEnabled(enabled)
            AppLogger.log(
                "diagnostik",
                "Pencatatan sentuhan " +
                    if (enabled) "dinyalakan." else "dimatikan."
            )
            refreshLog()
        }
    }

    /** Mengosongkan log aplikasi (buffer + file) dan log sentuhan. */
    fun clearLog() {
        AppLogger.clear()
        TouchLogger.clear()
        AppLogger.log("diagnostik", "Log dibersihkan.")
        _statusMessage.value = "Log dibersihkan."
        refreshLog()
    }

    /** Menulis teks log saat ini ke URI yang dipilih pengguna lewat SAF. */
    fun exportLog(uri: Uri) {
        viewModelScope.launch {
            try {
                val text = _logText.value
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(text.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("Tidak bisa membuka file tujuan.")
                }
                AppLogger.log("diagnostik", "Log disimpan sebagai file teks.")
                _statusMessage.value = "Log tersimpan sebagai file teks."
                refreshLog()
            } catch (e: Exception) {
                _statusMessage.value = "Menyimpan log gagal: ${e.message}"
            }
        }
    }

    /** Membersihkan pesan status setelah ditampilkan sebagai snackbar. */
    fun clearStatus() {
        _statusMessage.value = null
    }
}
