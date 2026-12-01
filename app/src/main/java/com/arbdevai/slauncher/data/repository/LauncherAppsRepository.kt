package com.arbdevai.slauncher.data.repository

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.LauncherApps.ShortcutQuery
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import com.arbdevai.slauncher.core.icons.IconEngine
import com.arbdevai.slauncher.data.model.AppInfo
import com.arbdevai.slauncher.data.model.ShortcutInfo
import com.arbdevai.slauncher.data.search.FuzzySearch
import com.arbdevai.slauncher.feature.diagnostics.AppLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.Collator
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

@Singleton
class LauncherAppsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val iconEngine: IconEngine
) : AppRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val launcherApps: LauncherApps? =
        runCatching {
            context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        }.getOrNull()

    private val packageManager: PackageManager = context.packageManager

    private val labelCollator: Collator = Collator.getInstance()

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    override val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    /**
     * True setelah satu pemuatan awal selesai dan mengisi [_apps].
     * Pemuatan awal sudah dijalankan konstruktor (init) di
     * [Dispatchers.Default]; [refresh] yang dipanggil HomeViewModel
     * sesaat sesudahnya tidak perlu mengulang pemindaian
     * getActivityList + getPackageInfo yang sama. Receiver paket
     * tetap selalu memanggil [loadApps] dengan force=true, jadi
     * instalasi atau hapus aplikasi tidak pernah terlewat oleh
     * flag ini.
     */
    private val initialLoadCompleted = AtomicBoolean(false)

    /**
     * Penjaga pemuatan bersamaan (hotfix v1.1.2): `initialLoadCompleted`
     * di atas baru true di AKHIR [loadApps], jadi [refresh] dari
     * HomeViewModel yang datang selagi pemuatan init masih berjalan
     * dulu ikut memulai pemindaian penuh KEDUA secara konkuren —
     * dua kali getActivityList + dua kali N getPackageInfo di cold
     * start. Flag ini menandai pemuatan yang SEDANG berjalan:
     * pemanggil kedua dilewati, bukan ditumpuk.
     */
    private val loadInProgress = AtomicBoolean(false)

    /**
     * True bila ada permintaan muat ulang PAKSA ([loadApps] dengan
     * force=true, yaitu dari receiver perubahan paket) yang dilewati
     * karena pemuatan sedang berjalan. Pemuatan yang berjalan mengulang
     * sekali di akhir bila flag ini menyala, supaya perubahan paket
     * (instal/hapus) yang terjadi selagi pemuatan berjalan tidak
     * hilang — permintaan digabung, bukan dibuang.
     *
     * v1.2.0 Bagian 4/6: flag ini HANYA boleh disetel pemanggil paksa.
     * Sebelumnya SETIAP pemanggil yang dilewati menyetelnya, termasuk
     * [refresh] duplikat saat startup — akibatnya satu pemuatan awal
     * selalu diikuti satu pemindaian penuh kedua yang tidak perlu
     * (log v1.1.5: loadApps 3-4x per launch), dan tiap broadcast paket
     * yang datang selagi pemuatan berjalan menambah satu pemindaian
     * lagi. Pemanggil non-paksa yang dilewati kini diam-diam memakai
     * hasil pemuatan yang sedang berjalan, tanpa meminta ulang.
     */
    private val reloadRequested = AtomicBoolean(false)

    /**
     * Pemanasan cache ikon ([warmUpIcons]) hanya sekali per proses:
     * pemuatan ulang karena instal/hapus aplikasi tidak memanaskan
     * ulang seluruh daftar — ikon aplikasi baru itu di-render saat
     * tampil di drawer (satu ikon, murah), sementara pemanasan penuh
     * yang berulang hanya membuang CPU di background.
     */
    private val iconWarmUpStarted = AtomicBoolean(false)

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            // Perubahan paket nyata (instal/hapus/ubah): muat ulang
            // paksa — pemuatan ulang yang sah, bukan duplikat startup.
            scope.launch { loadApps(force = true) }
        }
    }

    init {
        val packageFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        val externalFilter = IntentFilter().apply {
            addAction(Intent.ACTION_EXTERNAL_APPLICATIONS_AVAILABLE)
            addAction(Intent.ACTION_EXTERNAL_APPLICATIONS_UNAVAILABLE)
        }
        runCatching { context.registerReceiver(packageReceiver, packageFilter) }
        runCatching { context.registerReceiver(packageReceiver, externalFilter) }
        scope.launch { loadApps() }
    }

    override suspend fun refresh() {
        withContext(Dispatchers.Default) {
            if (!initialLoadCompleted.get()) loadApps()
        }
    }

    override fun search(query: String): List<AppInfo> {
        return FuzzySearch.rankApps(_apps.value, query)
    }

    override fun launch(context: Context, app: AppInfo) {
        runCatching {
            launcherApps?.startMainActivity(app.componentName, app.user, null, null)
        }
    }

    override fun openAppInfo(context: Context, app: AppInfo) {
        runCatching {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", app.packageName, null)
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    override fun uninstall(context: Context, app: AppInfo) {
        runCatching {
            val intent = Intent(
                Intent.ACTION_DELETE,
                Uri.fromParts("package", app.packageName, null)
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    override fun getShortcuts(app: AppInfo): List<ShortcutInfo> {
        val query = ShortcutQuery().apply {
            setActivity(app.componentName)
            setQueryFlags(
                ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    ShortcutQuery.FLAG_MATCH_PINNED or
                    ShortcutQuery.FLAG_MATCH_MANIFEST
            )
        }
        val result = runCatching {
            launcherApps?.getShortcuts(query, app.user).orEmpty()
        }.getOrElse { return emptyList() }
        return result.map { shortcut ->
            ShortcutInfo(
                id = shortcut.id,
                shortLabel = shortcut.shortLabel?.toString() ?: shortcut.id,
                longLabel = shortcut.longLabel?.toString()
            )
        }
    }

    override fun launchShortcut(context: Context, app: AppInfo, shortcutId: String) {
        runCatching {
            launcherApps?.startShortcut(app.packageName, shortcutId, null, null, app.user)
        }
    }

    private fun loadApps(force: Boolean = false) {
        // Pemuatan awal sudah selesai dan ini bukan muat ulang paksa:
        // tidak ada yang perlu dipindai lagi.
        if (!force && initialLoadCompleted.get()) return
        // Pemuatan sudah berjalan (init vs refresh HomeViewModel vs
        // receiver paket): lewati, jangan tumpuk pemindaian penuh
        // kedua. Hanya pemanggil PAKSA (receiver perubahan paket)
        // yang meminta ulang sekali di akhir; pemanggil non-paksa
        // (init/refresh) memakai hasil pemuatan yang sedang berjalan
        // — v1.2.0 Bagian 4/6: sebelum perbaikan, refresh duplikat
        // saat startup ikut menyetel reloadRequested sehingga satu
        // pemuatan awal selalu diikuti satu pemindaian penuh kedua,
        // dan tiap broadcast paket selagi memuat menambah satu lagi
        // (log v1.1.5: loadApps 3-4x per launch).
        if (!loadInProgress.compareAndSet(false, true)) {
            if (force) {
                reloadRequested.set(true)
                AppLogger.log(
                    "performa",
                    "loadApps dilewati: pemuatan sedang berjalan " +
                        "(muat ulang dijadwalkan sekali di akhir)"
                )
            } else {
                AppLogger.log(
                    "performa",
                    "loadApps dilewati: pemuatan awal sedang berjalan"
                )
            }
            return
        }
        val startMs = SystemClock.uptimeMillis()
        try {
            // Balapan: pemuatan awal selesai di antara pemeriksaan
            // completed di atas dan CAS — jangan memindai ulang
            // daftar yang baru saja selesai dimuat.
            if (!force && initialLoadCompleted.get()) return
            val activities = runCatching {
                launcherApps?.getActivityList(null, Process.myUserHandle()).orEmpty()
            }.getOrElse { return }
            val ownPackage = context.packageName
            // versionCode dibaca SEKALI untuk semua paket terpasang
            // (satu IPC getInstalledPackages), bukan satu
            // getPackageInfo per aplikasi: N IPC -> 1 IPC di jalur
            // cold start. Paket yang tak ada di peta (seharusnya
            // tidak ada — visibilitasnya sama dengan getActivityList)
            // jatuh ke getPackageInfo per aplikasi sebagai cadangan.
            val versionCodes = loadVersionCodes()
            // Satu entri per paket: getActivityList mengembalikan satu
            // entri per LAUNCHER ACTIVITY, bukan per aplikasi — paket
            // dengan dua activity launcher (mis. dua entri launcher
            // terpisah) menghasilkan dua AppInfo dengan packageName
            // yang sama, dan grid drawer/search/folder yang memakai
            // packageName sebagai key lazy list langsung crash
            // (IllegalArgumentException: duplicate key) saat drawer
            // pertama dikomposisi. Aktivitas pertama dipertahankan;
            // yang kedua tidak pernah bisa diluncurkan dari drawer
            // (kunci + target luncur sama per paket).
            val loaded = activities
                .filter { it.applicationInfo.packageName != SELF_PACKAGE }
                .filter { it.applicationInfo.packageName != ownPackage }
                .distinctBy { it.applicationInfo.packageName }
                .mapNotNull { activity ->
                    runCatching {
                        val applicationInfo = activity.applicationInfo
                        val flags = applicationInfo.flags
                        val isSystem = (flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                            (flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                        AppInfo(
                            packageName = applicationInfo.packageName,
                            label = activity.label?.toString()
                                ?: applicationInfo.packageName,
                            componentName = activity.componentName,
                            versionCode = versionCodes[applicationInfo.packageName]
                                ?: readVersionCode(applicationInfo.packageName),
                            isSystemApp = isSystem,
                            user = Process.myUserHandle()
                        )
                    }.getOrNull()
                }
                .sortedWith { first, second ->
                    labelCollator.compare(first.label, second.label)
                }
            _apps.value = loaded
            initialLoadCompleted.set(true)
            maybeStartIconWarmUp(loaded)
            AppLogger.log(
                "performa",
                "loadApps: ${loaded.size} aplikasi dalam " +
                    "${SystemClock.uptimeMillis() - startMs} ms " +
                    "(versionCode batch: ${versionCodes.size} paket)"
            )
        } finally {
            loadInProgress.set(false)
            if (reloadRequested.compareAndSet(true, false)) {
                // Muat ulang HARUS paksa: initialLoadCompleted kini
                // true, jadi loadApps() biasa langsung kembali tanpa
                // memindai — perubahan paket yang dijadwalkan ulang
                // akan hilang bila tidak paksa.
                scope.launch { loadApps(force = true) }
            }
        }
    }

    /**
     * Memulai pemanasan cache ikon sekali per proses, setelah pemuatan
     * awal aplikasi selesai (lihat [warmUpIcons]).
     */
    private fun maybeStartIconWarmUp(apps: List<AppInfo>) {
        if (!iconWarmUpStarted.compareAndSet(false, true)) return
        scope.launch { warmUpIcons(apps) }
    }

    /**
     * Pemanasan cache ikon drawer (v1.1.3 Bagian 4/5): me-render semua
     * ikon sekali di background, BERURUTAN, supaya saat drawer pertama
     * dibuka ikon sudah ada di cache disk + memori dan grid tampil penuh
     * tanpa menunggu render per ikon.
     *
     * Kenapa berurutan, bukan paralel: [IconEngine.loadIcon] sendiri
     * sudah memakai Dispatchers.Default; 25 ikon drawer yang dibuka
     * bersamaan saja sudah memenuhi semua core saat cache dingin —
     * pemanasan paralel ~150 ikon akan berebut CPU dengan UI dan dengan
     * pemuatan ikon drawer itu sendiri bila pengguna membuka drawer di
     * tengah pemanasan. Berurutan hanya memakai satu thread Default:
     * pemanasan penuh (~150 ikon) selesai dalam hitungan detik di
     * background, dan tiap [loadIcon] adalah titik suspensi sehingga
     * loop ini kooperatif (tidak memblokir thread).
     *
     * Ukuran pemanasan = ukuran ikon drawer/Home (56dp, AppGridItem):
     * kunci cache memuat ukuran px, jadi pemanasan pada ukuran lain
     * tidak akan kena-hit di drawer. Ikon baris search (48dp) tidak
     * ikut dipanaskan — bukan keluhan bagian ini, dan di-render saat
     * tampil (baris hasil sedikit).
     */
    private suspend fun warmUpIcons(apps: List<AppInfo>) {
        // Beri waktu HomeViewModel menerapkan icon pack tersimpan ke
        // IconEngine (baca DataStore pertama) supaya pemanasan memakai
        // pack yang benar, bukan bawaan sistem.
        delay(ICON_WARM_UP_START_DELAY_MS)
        val sizePx = (DRAWER_ICON_SIZE_DP *
            context.resources.displayMetrics.density).toInt().coerceAtLeast(1)
        AppLogger.log("performa", "pemanasan ikon mulai: ${apps.size} aplikasi")
        val startMs = SystemClock.uptimeMillis()
        var slowLoads = 0
        for (app in apps) {
            val itemStartMs = SystemClock.uptimeMillis()
            runCatching {
                iconEngine.loadIcon(
                    app.packageName,
                    app.componentName,
                    app.versionCode,
                    sizePx
                )
            }
            // Hit cache (memori/disk) hanya butuh beberapa ms; di atas
            // ambang ini diduga render ulang dari cache dingin.
            if (SystemClock.uptimeMillis() - itemStartMs > SLOW_ICON_LOAD_MS) {
                slowLoads++
            }
        }
        AppLogger.log(
            "performa",
            "pemanasan ikon selesai: ${apps.size} ikon dalam " +
                "${SystemClock.uptimeMillis() - startMs} ms " +
                "($slowLoads di antaranya >$SLOW_ICON_LOAD_MS ms, " +
                "diduga render ulang)"
        )
    }

    /**
     * Satu panggilan getInstalledPackages untuk seluruh paket
     * terpasang -> peta packageName ke longVersionCode. Satu IPC
     * pengganti N panggilan getPackageInfo di [loadApps]. Peta kosong
     * bila panggilan gagal — pemanggil jatuh ke [readVersionCode]
     * per aplikasi seperti sebelumnya.
     */
    private fun loadVersionCodes(): Map<String, Long> {
        return runCatching {
            val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getInstalledPackages(
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getInstalledPackages(0)
            }
            packages.associate { it.packageName to it.longVersionCode }
        }.getOrElse { emptyMap() }
    }

    private fun readVersionCode(packageName: String): Long {
        return runCatching {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }
            packageInfo.longVersionCode
        }.getOrDefault(0L)
    }

    companion object {
        private const val SELF_PACKAGE = "com.arbdevai.slauncher"

        /**
         * Ukuran ikon drawer/Home dalam dp (AppGridItem: 56dp).
         * Pemanasan memakai ukuran yang sama persis supaya kena-hit
         * di drawer; kunci cache memuat ukuran px.
         */
        private const val DRAWER_ICON_SIZE_DP = 56f

        /**
         * Jeda sebelum pemanasan ikon mulai: beri waktu HomeViewModel
         * menerapkan icon pack tersimpan ke IconEngine.
         */
        private const val ICON_WARM_UP_START_DELAY_MS = 1_000L

        /**
         * Ambang "lambat" per ikon saat pemanasan (ms): di atas ini
         * diduga render ulang dari cache dingin, bukan hit cache.
         */
        private const val SLOW_ICON_LOAD_MS = 25L
    }
}
