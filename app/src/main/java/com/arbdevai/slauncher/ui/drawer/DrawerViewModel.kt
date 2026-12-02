package com.arbdevai.slauncher.ui.drawer

import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arbdevai.slauncher.data.model.AppInfo
import com.arbdevai.slauncher.data.repository.AppRepository
import com.arbdevai.slauncher.data.repository.FolderWithApps
import com.arbdevai.slauncher.data.repository.LauncherDataRepository
import com.arbdevai.slauncher.data.settings.SettingsRepository
import com.arbdevai.slauncher.feature.diagnostics.AppLogger
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

data class DrawerUiState(
    val apps: List<AppInfo> = emptyList(),
    val query: String = "",
    val favoritePackages: Set<String> = emptySet(),
    val loading: Boolean = true
)

@HiltViewModel
class DrawerViewModel @Inject constructor(
    private val appRepository: AppRepository,
    private val launcherDataRepository: LauncherDataRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    // v1.4.1 Bagian 2/4 — seed sinkron dari cache repository:
    // `appRepository.apps` adalah StateFlow milik
    // LauncherAppsRepository @Singleton yang sudah hangat (loadApps
    // sekali per proses, warm-up ikon sekali per proses), jadi nilai
    // saat ini bisa dibaca langsung di sini tanpa menunggu emisi
    // combine pertama. Bila daftar sudah ada (buka ulang drawer),
    // `_loading` langsung false DAN `_uiState` langsung terisi —
    // komposisi pertama sudah menampilkan grid, tanpa skeleton.
    // Bila daftar masih kosong (cold start), keduanya tetap seperti
    // semula: skeleton sampai korutin di bawah menyelesaikan
    // pemuatan pertama. Seed ini BELUM menerapkan filter aplikasi
    // tersembunyi / favorit — itu datang dari emisi combine pertama
    // (Room + DataStore) beberapa milidetik kemudian dan mengoreksi
    // state; jedanya terlalu singkat untuk terlihat, dan tidak ada
    // sumber sinkron untuk kedua filter itu.
    private val _query = MutableStateFlow("")
    private val _loading = MutableStateFlow(appRepository.apps.value.isEmpty())

    // v1.4.3 — filter (tersembunyi + favorit) TIDAK LAGI menahan
    // emisi combine pertama: dulu combine menunggu hiddenPackages
    // (Room, baca DB) + settings (DataStore, baca disk) walau apps
    // sudah hangat dari seed, jadi emisi pertama mendarat 258–522ms
    // setelah drawer dibuka. Sekarang combine memakai dua StateFlow
    // di bawah yang langsung punya nilai (di-seed dari cache
    // proses [DrawerFilterCache]), dan Room/DataStore dikumpulkan
    // di korutin terpisah yang memperbarui cache + StateFlow itu —
    // koreksi filter mendarat sebagai emisi combine berikutnya.
    // Kebenaran akhir tetap terjaga: buka pertama per proses frame
    // pertama boleh tampil belum terfilter (perilaku v1.4.1 yang
    // didokumentasikan), buka ulang sudah benar sejak frame pertama
    // karena cache hangat; filter itu sendiri tidak diubah.
    private val _hiddenPackages = MutableStateFlow(DrawerFilterCache.hidden)
    private val _favoritePackages = MutableStateFlow(DrawerFilterCache.favorites)

    /** Uptime saat ViewModel dibuat (= saat drawer mulai dibuka). */
    private val drawerOpenedUptimeMs = SystemClock.uptimeMillis()

    /** Sekali saja: pencatatan waktu drawer pertama tampil (lihat collect di bawah). */
    private val drawerShownLogged = AtomicBoolean(false)

    private val _uiState = MutableStateFlow(
        DrawerUiState(
            apps = appRepository.apps.value,
            loading = appRepository.apps.value.isEmpty()
        )
    )
    val uiState: StateFlow<DrawerUiState> = _uiState.asStateFlow()

    val folders: StateFlow<List<FolderWithApps>> = launcherDataRepository.folders
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            // StateFlow.first() langsung kembali dengan nilai SAAT INI —
            // emptyList saat cold start — jadi jangan jadikan itu tanda
            // "selesai dimuat": tunggu daftar pertama yang tidak kosong,
            // dengan batas waktu supaya perangkat yang benar-benar tanpa
            // aplikasi tetap menampilkan empty state, bukan skeleton
            // selamanya.
            withTimeoutOrNull(DRAWER_FIRST_LOAD_TIMEOUT_MS) {
                appRepository.apps.first { it.isNotEmpty() }
            }
            _loading.value = false
        }
        viewModelScope.launch {
            // v1.4.3: Room + DataStore dikumpulkan di sini (bukan di
            // combine utama) supaya keterlambatan baca disk/DB tidak
            // menahan tampilnya daftar aplikasi. Tiap emisi
            // memperbarui cache proses + StateFlow filter, yang
            // memicu emisi combine berikutnya dengan filter benar.
            launcherDataRepository.hiddenPackages.collect { hidden ->
                DrawerFilterCache.hidden = hidden
                _hiddenPackages.value = hidden
            }
        }
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                val favorites = settings.favoriteApps.toSet()
                DrawerFilterCache.favorites = favorites
                _favoritePackages.value = favorites
            }
        }
        viewModelScope.launch {
            combine(
                appRepository.apps,
                _query,
                _loading,
                _hiddenPackages,
                _favoritePackages
            ) { apps, query, loading, hidden, favorites ->
                val base = apps.filter { app ->
                    app.packageName !in hidden
                }
                val visible = if (query.isBlank()) {
                    base
                } else {
                    // Filter live memakai FuzzySearch yang sama dengan
                    // layar Search (pencocokan subsequence + bonus
                    // awalan/awal kata, diurutkan skor) — bukan contains
                    // polos — supaya typo kecil dan singkatan tetap
                    // menemukan aplikasi, dan hasil paling relevan
                    // muncul paling atas.
                    appRepository.search(query).filter { app ->
                        app.packageName !in hidden
                    }
                }
                DrawerUiState(
                    apps = visible,
                    query = query,
                    favoritePackages = favorites,
                    loading = loading
                )
            }.collect { state ->
                _uiState.value = state
                // Pengukuran buka drawer (hotfix v1.1.2): sekali saja,
                // saat drawer pertama kali punya daftar aplikasi —
                // angka tampil di layar Diagnostik (sumber "performa").
                // Yang diukur di sini: data siap tampil. Pemuatan ikon
                // tiap sel grid terjadi sesudahnya di komposisi
                // (AppIcon, milik worker ikon) dan tidak tercakup
                // angka ini.
                if (state.apps.isNotEmpty() &&
                    drawerShownLogged.compareAndSet(false, true)
                ) {
                    AppLogger.log(
                        "performa",
                        "drawer: ${state.apps.size} aplikasi tampil " +
                            "${SystemClock.uptimeMillis() - drawerOpenedUptimeMs} ms " +
                            "setelah drawer dibuka"
                    )
                }
            }
        }
    }

    fun setQuery(query: String) {
        _query.value = query
    }

    fun launch(context: Context, app: AppInfo) {
        appRepository.launch(context, app)
    }

    fun openAppInfo(context: Context, app: AppInfo) {
        appRepository.openAppInfo(context, app)
    }

    fun uninstall(context: Context, app: AppInfo) {
        appRepository.uninstall(context, app)
    }

    fun hideApp(app: AppInfo) {
        viewModelScope.launch {
            launcherDataRepository.hideApp(app.packageName)
        }
    }

    /**
     * Favorit dari drawer (aturan yang sama dengan HomeViewModel):
     * aplikasi yang sudah di folder tidak bisa jadi favorit.
     */
    fun addToFavorite(app: AppInfo) {
        viewModelScope.launch {
            val folderPackages = launcherDataRepository.folders.first()
                .flatMap { folder -> folder.packages }
                .toSet()
            if (app.packageName in folderPackages) return@launch
            val current = settingsRepository.settings.first().favoriteApps.toMutableList()
            if (current.contains(app.packageName)) return@launch
            current.add(app.packageName)
            settingsRepository.setFavoriteApps(current)
        }
    }

    fun removeFromFavorite(app: AppInfo) {
        viewModelScope.launch {
            val current = settingsRepository.settings.first().favoriteApps.toMutableList()
            if (current.remove(app.packageName)) {
                settingsRepository.setFavoriteApps(current)
            }
        }
    }

    fun addToFolder(folderId: Long, app: AppInfo) {
        viewModelScope.launch {
            launcherDataRepository.addAppToFolder(folderId, app.packageName)
        }
    }

    fun createFolder(name: String, app: AppInfo) {
        viewModelScope.launch {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return@launch
            val folderId = launcherDataRepository.createFolder(trimmed)
            launcherDataRepository.addAppToFolder(folderId, app.packageName)
        }
    }
}

/**
 * Batas waktu menunggu daftar aplikasi pertama yang tidak kosong saat
 * drawer dibuka (cold start): sesudahnya skeleton diganti empty state
 * bila daftar memang kosong.
 */
private const val DRAWER_FIRST_LOAD_TIMEOUT_MS = 10_000L

/**
 * Cache filter drawer sekali per proses (v1.4.3, lihat komentar di
 * DrawerViewModel): nilai terakhir aplikasi tersembunyi + favorit
 * yang pernah dibaca dari Room/DataStore. Dipakai sebagai seed
 * StateFlow filter supaya emisi combine pertama tidak menunggu baca
 * disk/DB. Hanya ditulis dari korutin ViewModel (main thread) dan
 * dibaca saat ViewModel dibuat — tidak ada isu konkurensi. Reset
 * hanya saat proses mati (cold start berikutnya seed kosong seperti
 * semula, lalu dikoreksi emisi Room/DataStore pertama).
 */
private object DrawerFilterCache {
    var hidden: Set<String> = emptySet()
    var favorites: Set<String> = emptySet()
}
