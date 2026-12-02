package com.arbdevai.slauncher.ui.home

import android.content.Context
import android.os.Process
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arbdevai.slauncher.core.device.ScreenLockManager
import com.arbdevai.slauncher.core.icons.IconEngine
import com.arbdevai.slauncher.core.icons.VoltIconPack
import com.arbdevai.slauncher.core.recents.RecentsManager
import com.arbdevai.slauncher.core.touch.TouchLogger
import com.arbdevai.slauncher.data.devicestatus.DeviceStatus
import com.arbdevai.slauncher.data.devicestatus.DeviceStatusRepository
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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Satu baris grid Home: aplikasi biasa atau satu folder. */
sealed interface HomeGridItem {
    data class AppItem(val app: AppInfo) : HomeGridItem
    data class FolderItem(val folder: FolderWithApps) : HomeGridItem
}

data class HomeUiState(
    val gridItems: List<HomeGridItem> = emptyList(),
    val allApps: List<AppInfo> = emptyList(),
    val folders: List<FolderWithApps> = emptyList(),
    val gridColumns: Int = 4,
    val recentsGestureEnabled: Boolean = false,
    val dockApps: List<AppInfo> = emptyList(),
    val favoriteApps: List<AppInfo> = emptyList(),
    val loading: Boolean = true
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val appRepository: AppRepository,
    private val settingsRepository: SettingsRepository,
    private val launcherDataRepository: LauncherDataRepository,
    private val iconEngine: IconEngine,
    private val screenLockManager: ScreenLockManager,
    private val recentsManager: RecentsManager,
    private val deviceStatusRepository: DeviceStatusRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    /**
     * Status perangkat (baterai/penyimpanan/memori) untuk kartu Device
     * Status di Home (v1.3.0 Bagian 1/4) — flow repository yang
     * diteruskan apa adanya, supaya Bagian 2 tinggal mengumpulkannya
     * (collectAsStateWithLifecycle) di kartu Device Status.
     *
     * Sengaja TIDAK digabung ke [HomeUiState]: flow ini berdenyut
     * (baterai berubah + refresh penyimpanan/memori tiap 30 detik
     * selagi Home aktif), dan menggabungkannya ke combine uiState
     * akan memicu rekomposisi seluruh grid Home di tiap denyut.
     * Flow terpisah berarti hanya kartu Device Status yang
     * rekomposisi. Upstream repository (receiver baterai + ticker)
     * hanya berjalan selagi kartu mengumpulkannya — saat Home
     * masuk background / layar mati, receiver dilepas dan ticker
     * berhenti sendiri (WhileSubscribed 5 detik).
     */
    val deviceStatus: StateFlow<DeviceStatus> = deviceStatusRepository.deviceStatus

    private val _refreshDone = MutableStateFlow(false)

    /** Sekali saja: pencatatan waktu Home pertama tampil (lihat collect di bawah). */
    private val homeShownLogged = AtomicBoolean(false)

    /**
     * Waktu mulai Home (v1.3.1 Bagian 4/8): uptime saat ViewModel
     * dibangun — HomeViewModel dibuat saat HomeScreen pertama
     * dikomposisi, jadi ini patokan waktu muat Home yang
     * sesungguhnya. BUKAN umur proses: `SystemClock.uptimeMillis()
     * - Process.getStartUptimeMillis()` mengukur sejak proses
     * lahir (bisa 112 detik bila aplikasi sudah lama hidup di
     * background), bukan sejak Home mulai dimuat.
     */
    private val homeInitUptimeMs = SystemClock.uptimeMillis()

    init {
        viewModelScope.launch {
            appRepository.refresh()
            _refreshDone.value = true
        }
        viewModelScope.launch {
            combine(
                appRepository.apps,
                settingsRepository.settings,
                launcherDataRepository.folders,
                launcherDataRepository.hiddenPackages,
                _refreshDone
            ) { apps, settings, folders, hidden, refreshDone ->
                val folderPackages = folders
                    .flatMap { folder -> folder.packages }
                    .toSet()
                val allApps = apps.filter { app ->
                    app.packageName !in hidden
                }
                val dock = resolveDock(allApps, settings.dockApps, settings.dockAppsSet)
                // Home baru (Wave 2): grid hanya berisi folder + favorit.
                // Semua aplikasi pindah ke drawer. Aturan folder tetap:
                // aplikasi yang sudah di folder tidak tampil di grid
                // favorit (juga tidak bisa jadi favorit — lihat
                // resolveFavorites), hidden tetap disembunyikan
                // (allApps sudah mengecualikannya).
                val favorites = resolveFavorites(
                    allApps,
                    settings.favoriteApps,
                    settings.favoriteAppsSet,
                    folderPackages
                )
                HomeUiState(
                    gridItems = folders.map { folder ->
                        HomeGridItem.FolderItem(folder)
                    } + favorites.map { app ->
                        HomeGridItem.AppItem(app)
                    },
                    allApps = allApps,
                    folders = folders,
                    gridColumns = settings.gridColumns,
                    recentsGestureEnabled = settings.recentsGestureEnabled,
                    dockApps = dock,
                    favoriteApps = favorites,
                    loading = apps.isEmpty() && !refreshDone
                )
            }.collect { state ->
                _uiState.value = state
                // Pengukuran cold start (hotfix v1.1.2, diperbaiki
                // v1.3.1 Bagian 4/8): sekali saja, saat Home pertama
                // kali punya daftar aplikasi — angka tampil di layar
                // Diagnostik (sumber "performa"). X = waktu sejak
                // Home dimulai (waktu muat Home yang sesungguhnya);
                // Y = umur proses, hanya konteks — sebelumnya HANYA
                // Y yang dicatat dengan label "sejak proses mulai",
                // sehingga log user menampilkan 112283 ms (112 detik
                // umur proses) yang terlihat seperti Home lambat,
                // padahal drawer membuka 64 aplikasi dalam 187–282
                // ms dan loadApps v1.2.0 tercatat 900 ms.
                if (!state.loading && state.allApps.isNotEmpty() &&
                    homeShownLogged.compareAndSet(false, true)
                ) {
                    val nowMs = SystemClock.uptimeMillis()
                    val homeElapsedMs = nowMs - homeInitUptimeMs
                    val processAgeMs = nowMs -
                        Process.getStartUptimeMillis()
                    AppLogger.log(
                        "performa",
                        "home: ${state.allApps.size} aplikasi, " +
                            "grid tampil ${homeElapsedMs} ms sejak " +
                            "Home dimulai (umur proses " +
                            "${processAgeMs} ms)"
                    )
                }
            }
        }
        // Terapkan icon pack tersimpan ke IconEngine saat aplikasi mulai:
        // tanpa ini, pack kembali ke bawaan sistem setiap proses restart
        // karena IconEngine menyimpan pack aktif hanya di memori.
        //
        // Migrasi default Volt sekali saja (v1.4.0 Bagian 3/4): pada
        // cold start pertama setelah upgrade, bila flag
        // voltDefaultApplied belum pernah diset DAN pack tersimpan
        // adalah null (Sistem / belum pernah memilih), pack diset ke
        // "volt" dan flag disimpan — pengguna lama yang belum pernah
        // memilih pack langsung mendapat tampilan Volt. Bila pack
        // tersimpan adalah pack eksternal (non-null), pack dibiarkan
        // apa adanya dan flag hanya ditandai: pilihan eksplisit
        // pengguna dipertahankan. Pilihan "Sistem" yang dibuat
        // pengguna SETELAH v1.4.0 juga tetap bertahan, karena flag
        // sudah true dan migrasi tidak pernah berjalan lagi.
        // Flag terpisah wajib dipakai: menulis null ke DataStore
        // Preferences MENGHAPUS key-nya, jadi keberadaan key
        // icon_pack_package tidak bisa membedakan "belum pernah
        // memilih" dari "memilih Sistem". Pack efektif langsung
        // diterapkan ke engine di emisi yang sama (bukan menunggu
        // emisi berikutnya) supaya cold start pertama sudah Volt;
        // setIconPack engine idempotent (return bila pack sama),
        // jadi emisi susulan dengan pack "volt" tidak membatalkan
        // cache dua kali.
        viewModelScope.launch {
            settingsRepository.settings
                .map { settings ->
                    settings.iconPackPackage to settings.voltDefaultApplied
                }
                .distinctUntilChanged()
                .collect { (pack, voltDefaultApplied) ->
                    val effectivePack =
                        if (!voltDefaultApplied && pack == null) {
                            VoltIconPack.VOLT_ICON_PACK_ID
                        } else {
                            pack
                        }
                    if (!voltDefaultApplied) {
                        if (pack == null) {
                            settingsRepository.setIconPack(
                                VoltIconPack.VOLT_ICON_PACK_ID
                            )
                        }
                        settingsRepository.setVoltDefaultApplied(true)
                    }
                    iconEngine.setIconPack(effectivePack)
                }
        }
        // Sinkronkan sakelar logger sentuhan sementara ke TouchLogger
        // (Wave 4): logger hidup begitu sakelar menyala — termasuk
        // setelah proses restart dengan sakelar sudah menyala — dan
        // mati total begitu sakelar dimatikan.
        viewModelScope.launch {
            settingsRepository.settings
                .map { settings -> settings.touchLoggingEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    TouchLogger.setEnabled(enabled)
                }
        }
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

    /**
     * Mengunci layar bila admin perangkat sudah aktif. Mengembalikan false
     * bila admin belum aktif, sehingga pemanggil memakai fallback.
     */
    fun tryLockScreen(): Boolean {
        return screenLockManager.lockNow()
    }

    /**
     * Membuka layar aplikasi terkini bila gesture Recent diaktifkan dan
     * service aksesibilitas sedang aktif. Mengembalikan false bila
     * pengaturan mati atau service belum aktif, sehingga pemanggil
     * (RecentsGestureTracker) tidak melakukan apa-apa.
     */
    fun tryOpenRecents(): Boolean {
        if (!_uiState.value.recentsGestureEnabled) return false
        return recentsManager.openRecents()
    }

    fun createFolder(name: String, firstApp: AppInfo? = null) {
        viewModelScope.launch {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return@launch
            val folderId = launcherDataRepository.createFolder(trimmed)
            if (firstApp != null) {
                launcherDataRepository.addAppToFolder(folderId, firstApp.packageName)
            }
        }
    }

    fun addToFolder(folderId: Long, app: AppInfo) {
        viewModelScope.launch {
            launcherDataRepository.addAppToFolder(folderId, app.packageName)
        }
    }

    fun removeFromFolder(folderId: Long, app: AppInfo) {
        viewModelScope.launch {
            launcherDataRepository.removeAppFromFolder(folderId, app.packageName)
        }
    }

    fun renameFolder(folderId: Long, name: String) {
        viewModelScope.launch {
            val trimmed = name.trim()
            if (trimmed.isNotEmpty()) {
                launcherDataRepository.renameFolder(folderId, trimmed)
            }
        }
    }

    fun deleteFolder(folderId: Long) {
        viewModelScope.launch {
            launcherDataRepository.deleteFolder(folderId)
        }
    }

    fun hideApp(app: AppInfo) {
        viewModelScope.launch {
            launcherDataRepository.hideApp(app.packageName)
        }
    }

    /**
     * Menambah aplikasi ke dock (maksimal 5). Bila dock sudah penuh,
     * aplikasi yang paling lama ditambahkan diganti.
     */
    fun addToDock(app: AppInfo) {
        viewModelScope.launch {
            val current = settingsRepository.settings.first().dockApps.toMutableList()
            if (current.contains(app.packageName)) return@launch
            if (current.size >= MAX_DOCK_APPS) {
                current.removeAt(0)
            }
            current.add(app.packageName)
            settingsRepository.setDockApps(current)
        }
    }

    fun removeFromDock(app: AppInfo) {
        viewModelScope.launch {
            val current = settingsRepository.settings.first().dockApps.toMutableList()
            if (current.remove(app.packageName)) {
                settingsRepository.setDockApps(current)
            }
        }
    }

    /**
     * Menambah aplikasi ke favorit Home. Aplikasi yang sudah di folder
     * tidak bisa jadi favorit (aturan folder menang: satu aplikasi
     * hanya tampil di satu tempat di Home), dan aplikasi tersembunyi
     * juga tidak bisa.
     */
    fun addToFavorite(app: AppInfo) {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            val folderPackages = launcherDataRepository.folders.first()
                .flatMap { folder -> folder.packages }
                .toSet()
            val hidden = launcherDataRepository.hiddenPackages.first()
            if (app.packageName in folderPackages) return@launch
            if (app.packageName in hidden) return@launch
            val current = settings.favoriteApps.toMutableList()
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

    /**
     * Mengubah daftar paket favorit tersimpan menjadi daftar [AppInfo].
     * Bila belum ada favorit tersimpan dan daftar aplikasi sudah
     * tersedia, favorit default dihitung dari paket terkenal lalu
     * disimpan — pola yang sama dengan dock default. Seed default
     * HANYA bila kunci favorite_apps belum pernah ditulis sama
     * sekali ([favoritesSet] false): daftar kosong yang sudah
     * pernah ditulis berarti pengguna sengaja mengosongkan favorit
     * (hapus satu per satu sampai nol, atau restore backup kosong),
     * dan itu nilai yang valid — TIDAK di-seed ulang. Sebelum
     * perbaikan ini, daftar kosong selalu dianggap "belum
     * diinisialisasi", sehingga menghapus favorit terakhir langsung
     * mengembalikan 4 favorit default (Telepon, Message, Chrome,
     * kamera) — bug hotfix v1.2.1.
     *
     * Keputusan default (Wave 2): favorit awal = 4 aplikasi default
     * dock (telepon, pesan, browser, kamera — computeDefaultDock yang
     * sama). Alasan: dock dan favorit adalah dua permukaan Home yang
     * sama-sama "aplikasi yang paling sering dipakai"; pengguna baru
     * langsung melihat Home yang terisi aplikasi yang ia kenal, bukan
     * grid kosong, dan tetap bisa mengubahnya lewat long-press.
     * Aplikasi yang sudah di folder dikeluarkan: aturan folder menang.
     */
    private suspend fun resolveFavorites(
        apps: List<AppInfo>,
        storedFavoritePackages: List<String>,
        favoritesSet: Boolean,
        folderPackages: Set<String>
    ): List<AppInfo> {
        val byPackage = apps.associateBy { it.packageName }
        if (storedFavoritePackages.isNotEmpty()) {
            return storedFavoritePackages.mapNotNull { byPackage[it] }
                .filter { app -> app.packageName !in folderPackages }
        }
        if (favoritesSet) return emptyList()
        if (apps.isEmpty()) return emptyList()
        val computed = computeDefaultDock(apps)
            .filter { app -> app.packageName !in folderPackages }
        settingsRepository.setFavoriteApps(computed.map { it.packageName })
        return computed
    }

    /**
     * Mengubah daftar package dock tersimpan menjadi daftar [AppInfo].
     * Bila belum ada dock tersimpan dan daftar aplikasi sudah tersedia,
     * dock default dihitung dari paket terkenal lalu disimpan. Seed
     * default HANYA bila kunci dock_apps belum pernah ditulis sama
     * sekali ([dockSet] false): daftar kosong yang sudah pernah
     * ditulis berarti pengguna sengaja mengosongkan dock, dan itu
     * nilai yang valid — TIDAK di-seed ulang (bug yang sama dengan
     * favorit, lihat resolveFavorites).
     */
    private suspend fun resolveDock(
        apps: List<AppInfo>,
        storedDockPackages: List<String>,
        dockSet: Boolean
    ): List<AppInfo> {
        if (storedDockPackages.isNotEmpty()) {
            val byPackage = apps.associateBy { it.packageName }
            return storedDockPackages.mapNotNull { byPackage[it] }
        }
        if (dockSet) return emptyList()
        if (apps.isEmpty()) return emptyList()
        val computed = computeDefaultDock(apps)
        settingsRepository.setDockApps(computed.map { it.packageName })
        return computed
    }

    /**
     * Dock default: satu aplikasi per kategori (telepon, pesan, browser,
     * kamera) dari paket terkenal, dilengkapi dari aplikasi pertama
     * menurut abjad bila kurang dari 4.
     */
    private fun computeDefaultDock(apps: List<AppInfo>): List<AppInfo> {
        val byPackage = apps.associateBy { it.packageName }
        val dock = mutableListOf<AppInfo>()
        val categories = listOf(
            listOf("com.google.android.dialer", "com.android.dialer"),
            listOf(
                "com.google.android.apps.messaging",
                "com.android.mms",
                "com.samsung.android.messaging"
            ),
            listOf(
                "com.android.chrome",
                "org.mozilla.firefox",
                "com.google.android.apps.chrome"
            ),
            listOf("com.google.android.GoogleCamera", "com.android.camera")
        )
        for (category in categories) {
            val found = category.firstNotNullOfOrNull { byPackage[it] }
            if (found != null) dock.add(found)
        }
        for (app in apps) {
            if (dock.size >= DEFAULT_DOCK_SIZE) break
            if (app !in dock) dock.add(app)
        }
        return dock
    }

    companion object {
        private const val MAX_DOCK_APPS = 5
        private const val DEFAULT_DOCK_SIZE = 4
    }
}
