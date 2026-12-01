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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

@Singleton
class LauncherAppsRepository @Inject constructor(
    @ApplicationContext private val context: Context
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
     * tetap selalu memanggil [loadApps] langsung, jadi instalasi
     * atau hapus aplikasi tidak pernah terlewat oleh flag ini.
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
     * True bila ada permintaan [loadApps] yang dilewati karena
     * pemuatan sedang berjalan. Pemuatan yang berjalan mengulang
     * sekali di akhir bila flag ini menyala, supaya perubahan paket
     * (instal/hapus) yang terjadi selagi pemuatan berjalan tidak
     * hilang — permintaan digabung, bukan dibuang.
     */
    private val reloadRequested = AtomicBoolean(false)

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            scope.launch { loadApps() }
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

    private fun loadApps() {
        // Pemuatan sudah berjalan (init vs refresh HomeViewModel vs
        // receiver paket): lewati, jangan tumpuk pemindaian penuh
        // kedua; pemuatan yang berjalan mengulang sekali di akhir
        // bila ada permintaan reload (lihat finally di bawah).
        if (!loadInProgress.compareAndSet(false, true)) {
            reloadRequested.set(true)
            AppLogger.log("performa", "loadApps dilewati: pemuatan sedang berjalan")
            return
        }
        val startMs = SystemClock.uptimeMillis()
        try {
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
            val loaded = activities
                .filter { it.applicationInfo.packageName != SELF_PACKAGE }
                .filter { it.applicationInfo.packageName != ownPackage }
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
            AppLogger.log(
                "performa",
                "loadApps: ${loaded.size} aplikasi dalam " +
                    "${SystemClock.uptimeMillis() - startMs} ms " +
                    "(versionCode batch: ${versionCodes.size} paket)"
            )
        } finally {
            loadInProgress.set(false)
            if (reloadRequested.compareAndSet(true, false)) {
                scope.launch { loadApps() }
            }
        }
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
    }
}
