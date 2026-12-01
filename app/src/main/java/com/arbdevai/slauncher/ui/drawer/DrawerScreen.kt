package com.arbdevai.slauncher.ui.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arbdevai.slauncher.core.icons.SquircleShape
import com.arbdevai.slauncher.core.touch.TouchLogger
import com.arbdevai.slauncher.data.model.AppInfo
import com.arbdevai.slauncher.ui.components.AppGridItem
import com.arbdevai.slauncher.ui.components.AppLongPressMenu
import com.arbdevai.slauncher.ui.components.SkeletonBox
import com.arbdevai.slauncher.ui.components.longPressMenuOffset
import com.arbdevai.slauncher.ui.folder.AddToFolderDialog
import com.arbdevai.slauncher.ui.theme.SlauncherSearchBar
import com.arbdevai.slauncher.ui.theme.WallpaperBackground

/**
 * App drawer (Wave 2, dibangun ulang v1.2.0 Bagian 4/6): grid 5 kolom
 * solid, scroll vertikal, tiap sel ikon polos + label (AppGridItem
 * yang sama dengan Home — tanpa wrapper plate/border/shadow di item
 * grid, ikon langsung dari AppIcon Bagian 2/6). Bilah pencarian
 * solid token Bagian 1/6 di atas memfilter grid secara live lewat
 * FuzzySearch yang sama dengan layar Search (lihat DrawerViewModel).
 * Wallpaper ditampilkan di belakang grid. Menu long-press di-hoist
 * (satu menu per layar, di luar grid), animasi vertikal diatur di
 * SlauncherNav (buka bawah->atas, tutup atas->bawah).
 *
 * Tutup drawer (v1.2.1 Bagian 1/4): fling cepat ke bawah menutup
 * drawer dari posisi scroll mana pun lewat DrawerCloseScrollConnection
 * (onPreFling, ambang 1000 px/dtk — sama dengan ambang fling Home);
 * drag pelan ke bawah TIDAK ditutup dan tetap menggulir grid, karena
 * bila semua geser ke bawah menutup, daftar tidak bisa digulir balik
 * ke atas. Tombol back sistem tetap menutup lewat pop back stack
 * (SlauncherNav, tidak diubah).
 */
@Composable
fun DrawerScreen(
    viewModel: DrawerViewModel = hiltViewModel(),
    onOpenSearch: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onCloseDrawer: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var menuApp by remember { mutableStateOf<AppInfo?>(null) }
    var addToFolderApp by remember { mutableStateOf<AppInfo?>(null) }
    // v1.2.1 Bagian 3/4: posisi tekan (koordinat window) + koordinat
    // Box root untuk jangkar menu long-press — lihat AppLongPressMenu.
    var menuAnchor by remember { mutableStateOf<Offset?>(null) }
    var menuParentCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // Koneksi tutup drawer: hanya mencegat fling (onPreFling), drag
    // tidak pernah disentuh — lihat DrawerCloseScrollConnection.
    val closeConnection = remember(onCloseDrawer) {
        DrawerCloseScrollConnection(onCloseDrawer = onCloseDrawer)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { menuParentCoordinates = it }
    ) {
        WallpaperBackground(modifier = Modifier.fillMaxSize())

        Scaffold(containerColor = Color.Transparent) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Judul duduk langsung di atas wallpaper (bukan di
                // atas permukaan): bayangan teks hitam lembut (lokal
                // di file ini) menjamin kontras di wallpaper terang
                // maupun gelap. Adaptasi
                // luminance rata-rata saja tidak cukup: wallpaper
                // yang rata-ratanya gelap bisa punya strip atas
                // terang (langit) tempat judul ini berada.
                // v1.1.3 Bagian 5/5: judul naik ke headlineSmall
                // tebal (tipografi baru) + bar aksen lime 40x4dp di
                // bawahnya — satu-satunya sentuhan lime di drawer,
                // penanda seksi yang tegas tanpa mewarnai grid.
                Text(
                    text = "Semua aplikasi",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        shadow = DrawerTitleShadow
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = 16.dp,
                        bottom = 4.dp
                    )
                )
                Box(
                    modifier = Modifier
                        .padding(start = 20.dp, bottom = 12.dp)
                        .size(width = 40.dp, height = 4.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(2.dp)
                        )
                )
                SlauncherSearchBar(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextField(
                            value = uiState.query,
                            onValueChange = { viewModel.setQuery(it) },
                            placeholder = { Text("Cari aplikasi") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null
                                )
                            },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                disabledIndicatorColor = Color.Transparent,
                                // v1.1.3 Bagian 1/5: fokus search = lime
                                // — ikon kaca pembesar berubah lime saat
                                // kolom aktif; kursor sudah lime lewat
                                // primary tema. Saat tidak fokus ikon
                                // tetap onSurfaceVariant (default).
                                focusedLeadingIconColor =
                                    MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "Pengaturan",
                                // Tint eksplisit: Scaffold di sini
                                // memakai containerColor transparan
                                // sehingga LocalContentColor menjadi
                                // Unspecified dan ikon tanpa tint
                                // jatuh ke hitam bawaan vektor (tidak
                                // terlihat di atas panel gelap).
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                when {
                    uiState.loading -> DrawerSkeletonGrid(
                        columns = DRAWER_COLUMNS,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                    uiState.apps.isEmpty() -> Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        // v1.1.3 Bagian 5/5: empty state berjenjang —
                        // ikon + judul tebal + (bila ada query) kata
                        // kunci yang dicari, bukan satu baris teks
                        // polos di tengah layar kosong.
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (uiState.query.isBlank()) {
                                    "Tidak ada aplikasi"
                                } else {
                                    "Tidak ditemukan"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    shadow = DrawerTitleShadow
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (uiState.query.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Tidak ada hasil untuk " +
                                        "\"${uiState.query}\"",
                                    style = TextStyle(shadow = DrawerTitleShadow),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    else -> LazyVerticalGrid(
                        columns = GridCells.Fixed(DRAWER_COLUMNS),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .nestedScroll(closeConnection),
                        contentPadding = PaddingValues(
                            horizontal = 20.dp,
                            vertical = 12.dp
                        ),
                        // v1.2.0 Bagian 4/6: jarak antar sel 12dp ->
                        // 8dp — sel grid melebar ~54dp -> ~58dp
                        // sehingga label 2 baris 12sp memuat lebih
                        // banyak huruf (lihat AppGridItem); jumlah
                        // kolom tetap 5, padding tepi tidak berubah.
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            uiState.apps,
                            // Kunci = componentName, bukan packageName:
                            // satu paket bisa punya dua activity
                            // launcher (lihat distinctBy di
                            // LauncherAppsRepository) dan kunci
                            // packageName akan duplikat -> crash saat
                            // komposisi grid. ComponentName unik per
                            // activity, jadi kunci tidak pernah duplikat
                            // walau daftar berisi dua entri satu paket.
                            key = { app -> app.componentName.flattenToString() },
                            contentType = { "app" }
                        ) { app ->
                            AppGridItem(
                                app = app,
                                onClick = {
                                    // Repository sudah mengembalikan
                                    // daftar terurut alfabetis
                                    // (drawerSort "name").
                                    viewModel.launch(context, app)
                                },
                                onLongClick = { anchor ->
                                    menuApp = app
                                    menuAnchor = anchor
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Satu menu konteks untuk seluruh drawer, di-render sekali di luar
    // grid: sebelumnya satu DropdownMenu dibuat per baris (ratusan
    // komposisi menu saat scroll) walau hanya satu yang pernah terbuka.
    // v1.2.1 Bagian 3/4: menu dijangkarkan ke ikon yang ditekan lewat
    // offset (sebelumnya tanpa offset sehingga jatuh ke tepi kiri
    // layar); jangkar dibersihkan saat menu ditutup supaya long-press
    // berikutnya tidak memakai posisi lama.
    val currentMenuApp = menuApp
    if (currentMenuApp != null) {
        val isFavoriteApp =
            currentMenuApp.packageName in uiState.favoritePackages
        AppLongPressMenu(
            app = currentMenuApp,
            expanded = true,
            onDismiss = {
                menuApp = null
                menuAnchor = null
            },
            offset = longPressMenuOffset(menuAnchor, menuParentCoordinates),
            onLaunch = { viewModel.launch(context, currentMenuApp) },
            onAppInfo = { viewModel.openAppInfo(context, currentMenuApp) },
            onUninstall = { viewModel.uninstall(context, currentMenuApp) },
            onAddToFavorite = if (!isFavoriteApp) {
                { viewModel.addToFavorite(currentMenuApp) }
            } else {
                null
            },
            onRemoveFromFavorite = if (isFavoriteApp) {
                { viewModel.removeFromFavorite(currentMenuApp) }
            } else {
                null
            },
            onAddToFolder = { addToFolderApp = currentMenuApp },
            onHideApp = { viewModel.hideApp(currentMenuApp) }
        )
    }

    val pendingApp = addToFolderApp
    if (pendingApp != null) {
        AddToFolderDialog(
            app = pendingApp,
            folders = folders,
            onDismiss = { addToFolderApp = null },
            onPickFolder = { folderId -> viewModel.addToFolder(folderId, pendingApp) },
            onCreateFolder = { name -> viewModel.createFolder(name, pendingApp) }
        )
    }
}

/** Grid skeleton 5 kolom saat daftar aplikasi masih dimuat. */
@Composable
private fun DrawerSkeletonGrid(columns: Int, modifier: Modifier = Modifier) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier,
        contentPadding = PaddingValues(
            horizontal = 20.dp,
            vertical = 12.dp
        ),
        // Jarak antar sel sama dengan grid isi (8dp, Bagian 4/6)
        // supaya skeleton sejajar dengan grid saat daftar tampil.
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(15) {
            Column(
                modifier = Modifier.padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SkeletonBox(
                    modifier = Modifier.size(56.dp),
                    shape = SquircleShape()
                )
                Spacer(modifier = Modifier.height(4.dp))
                SkeletonBox(modifier = Modifier.width(48.dp).height(12.dp))
            }
        }
    }
}

private const val DRAWER_COLUMNS = 5

/**
 * Koneksi nested-scroll tutup drawer (v1.2.1 Bagian 1/4).
 *
 * Akar masalah: sebelum bagian ini DrawerScreen TIDAK punya
 * NestedScrollConnection sama sekali — LazyVerticalGrid drawer tidak
 * memakai `.nestedScroll(...)` dan tidak ada callback tutup drawer.
 * Satu-satunya jalan keluar drawer adalah tombol back sistem (pop
 * back stack di SlauncherNav). Semua drag ke bawah dikonsumsi grid
 * sebagai scroll; bahkan saat grid sudah di posisi paling atas pun
 * tidak ada yang mencegat overscroll, karena tidak ada jalur kode
 * yang memanggil popBackStack() dari gesture. Berbeda dengan Home
 * yang punya HomeGestureScrollConnection (onPostScroll/onPostFling).
 *
 * Cara kerja: hanya [onPreFling] yang di-override. onPreFling
 * dipanggil SEBELUM grid mengonsumsi fling, dengan velocity penuh —
 * ini kuncinya. onPostFling TIDAK bisa dipakai: saat grid berada di
 * tengah daftar, grid mengonsumsi hampir seluruh velocity fling
 * untuk menggulir ke atas, sehingga sisa `available` di onPostFling
 * jatuh di bawah ambang dan drawer tidak pernah tertutup (jebakan
 * yang sama dengan perilaku lama). onPreScroll/onPostScroll sengaja
 * TIDAK di-override (default mengembalikan Offset.Zero): drag pelan
 * ke bawah tetap menggulir grid seperti biasa, karena bila semua
 * geser ke bawah menutup drawer, daftar tidak bisa digulir balik ke
 * atas.
 *
 * Ambang 1000 px/dtk sama dengan FLING_VELOCITY_THRESHOLD Home
 * (HomeScreen.kt): sapuan cepat ke bawah yang di tangan terasa
 * sebagai "lempar" menutup drawer, sapuan pelan tetap scroll.
 * Velocity yang dikonsumsi dikembalikan utuh (grid tidak ikut
 * menggulir — drawer sudah ditutup). Penjaga [closeFired]: satu
 * fling hanya menutup sekali, supaya popBackStack tidak dipanggil
 * ganda.
 */
private class DrawerCloseScrollConnection(
    private val onCloseDrawer: () -> Unit
) : NestedScrollConnection {
    private var closeFired = false

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (!closeFired && available.y > DRAWER_CLOSE_FLING_VELOCITY) {
            closeFired = true
            TouchLogger.log(
                "nested-scroll",
                "tutup-drawer",
                detail = "fling ${available.y.toInt()} px/dtk"
            )
            onCloseDrawer()
            return available
        }
        return Velocity.Zero
    }
}

private const val DRAWER_CLOSE_FLING_VELOCITY = 1000f

/**
 * Bayangan teks lokal untuk judul + empty state drawer (lihat
 * komentar di judul): teks terang tetap terbaca di atas wallpaper
 * apa pun tanpa mengubah warna/layout.
 */
private val DrawerTitleShadow = Shadow(
    color = Color.Black.copy(alpha = 0.55f),
    offset = Offset(0f, 2f),
    blurRadius = 12f
)
