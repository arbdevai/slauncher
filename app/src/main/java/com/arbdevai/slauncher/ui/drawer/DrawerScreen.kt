package com.arbdevai.slauncher.ui.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arbdevai.slauncher.core.icons.SquircleShape
import com.arbdevai.slauncher.data.model.AppInfo
import com.arbdevai.slauncher.ui.components.AppGridItem
import com.arbdevai.slauncher.ui.components.AppLongPressMenu
import com.arbdevai.slauncher.ui.components.SkeletonBox
import com.arbdevai.slauncher.ui.folder.AddToFolderDialog
import com.arbdevai.slauncher.ui.theme.GlassSearchBar
import com.arbdevai.slauncher.ui.theme.WallpaperBackground

/**
 * App drawer (Wave 2): grid 5 kolom, scroll vertikal, tiap sel ikon +
 * label (AppGridItem yang sama dengan Home). Bilah pencarian kaca di
 * atas memfilter grid secara live lewat FuzzySearch yang sama dengan
 * layar Search (lihat DrawerViewModel). Wallpaper ditampilkan di
 * belakang grid supaya kaca search bar punya sesuatu untuk dibiaskan.
 */
@Composable
fun DrawerScreen(
    viewModel: DrawerViewModel = hiltViewModel(),
    onOpenSearch: () -> Unit = {},
    onOpenSettings: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var menuApp by remember { mutableStateOf<AppInfo?>(null) }
    var addToFolderApp by remember { mutableStateOf<AppInfo?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        WallpaperBackground(modifier = Modifier.fillMaxSize())

        Scaffold(containerColor = Color.Transparent) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Judul duduk langsung di atas wallpaper (bukan di
                // atas kaca): bayangan teks hitam lembut (lokal di
                // file ini — Glass.kt milik worker lain) menjamin
                // kontras di wallpaper terang maupun gelap. Adaptasi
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
                // height(IntrinsicSize.Min): memaksa bilah kaca
                // setinggi kontennya. Workaround call-site untuk bug
                // GlassSurface di Glass.kt (milik worker lain): anak
                // sheen mode SOLID memakai fillMaxSize di dalam Box
                // yang ukurannya ditentukan konten, sehingga bilah
                // membengkak setinggi sisa layar dan grid (weight)
                // mendapat sisa 0. Perbaikan kanonis di Glass.kt
                // adalah matchParentSize pada sheen itu; bila sudah
                // diterapkan, modifier ini jadi no-op yang aman.
                GlassSearchBar(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .height(IntrinsicSize.Min)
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
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            horizontal = 20.dp,
                            vertical = 12.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            uiState.apps,
                            key = { app -> app.packageName },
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
                                onLongClick = { menuApp = app }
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
    val currentMenuApp = menuApp
    if (currentMenuApp != null) {
        val isFavoriteApp =
            currentMenuApp.packageName in uiState.favoritePackages
        AppLongPressMenu(
            app = currentMenuApp,
            expanded = true,
            onDismiss = { menuApp = null },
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
        horizontalArrangement = Arrangement.spacedBy(12.dp),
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
 * Bayangan teks lokal untuk judul + empty state drawer (lihat
 * komentar di judul): teks terang tetap terbaca di atas wallpaper
 * apa pun tanpa mengubah warna/layout. Didefinisikan di file ini
 * karena Glass.kt sedang dimiliki worker lain.
 */
private val DrawerTitleShadow = Shadow(
    color = Color.Black.copy(alpha = 0.55f),
    offset = Offset(0f, 2f),
    blurRadius = 12f
)
