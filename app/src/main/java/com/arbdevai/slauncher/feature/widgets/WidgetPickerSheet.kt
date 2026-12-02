package com.arbdevai.slauncher.feature.widgets

import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Pemilih provider widget baru (v1.3.1 Bagian 5/8): ModalBottomSheet
 * pengganti `WidgetProviderPickerDialog` lama (AlertDialog daftar
 * datar, dihapus) — mengikuti tangkapan layar referensi user
 * (1000003520_5_3qk1.png, 1000003521_6_y021.png): judul "Widget",
 * kolom pencarian "Telusuri", grup per aplikasi (ikon + nama +
 * jumlah "N widget", alfabetis, expandable), kartu preview tiap
 * widget (gambar preview + label + ukuran "C x R").
 *
 * Desain mengikat (spek DrxTool): container sheet solid #1E1E1E
 * eksplisit (tidak bergantung tema), grup solid #2A2A2A, kartu
 * preview solid #1E1E1E — TANPA border/tint/shadow/gradien. Lime
 * #C6F135 hanya kursor kolom cari.
 *
 * Pencarian: kolom "Telusuri" memfilter grup berdasarkan nama
 * aplikasi ATAU label widget (contains, case-insensitive). Bila
 * query cocok dengan nama aplikasi, seluruh provider grup itu
 * tampil; bila hanya label widget yang cocok, hanya provider yang
 * cocok yang tampil. Saat query tidak kosong, grup yang cocok
 * tampil terbuka semua; query kosong kembali ke daftar grup
 * tertutup seperti semula.
 *
 * Penempatan — tap (tetap) + seret (baru): tap kartu preview =
 * alur lama `WidgetAddLauncher.addProvider` (alokasi id -> bind ->
 * konfigurasi bila ada -> simpan placement di akhir daftar).
 * Seret: tekan lama kartu lalu seret KE ATAS keluar dari area
 * sheet (offset vertikal kumulatif melewati ambang
 * [DRAG_EXIT_THRESHOLD_DP]) -> sheet ditutup dan widget
 * ditempatkan lewat `addProvider` yang sama; bila jari dilepas
 * saat masih di dalam sheet, seret dibatalkan (kartu kembali,
 * tidak ada yang ditempatkan). Selama diseret, kartu mengikuti
 * jari (ghost sederhana via graphicsLayer). Penempatan selalu di
 * AKHIR daftar widget (WidgetPlacement tidak punya koordinat
 * grid; posisi ditentukan urutan daftar).
 *
 * BATAS SCOPE (keputusan koordinator, ditulis di STATE.md):
 * subtitle grup HANYA menampilkan jumlah widget ("N widget").
 * Jumlah pintasan TIDAK ditampilkan dan kartu pintasan TIDAK
 * dibuat di bagian ini — menempatkan pintasan butuh tipe item
 * Home baru (grid Home hanya mengenal AppItem/FolderItem);
 * memanggil `ShortcutManager.requestPinShortcut` tanpa tipe itu
 * akan membuat pintasan "terpasang" tapi tidak pernah tampil di
 * Home (fitur rusak yang tidak terlihat). Penempatan pintasan
 * adalah kandidat follow-up setelah tipe item shortcut ada.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetProviderPickerSheet(
    providers: List<AppWidgetProviderInfo>,
    onDismiss: () -> Unit,
    onSelect: (AppWidgetProviderInfo) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var expandedPackages by remember { mutableStateOf<Set<String>>(emptySet()) }

    val groups = remember(providers) { buildWidgetAppGroups(context, providers) }
    val trimmedQuery = query.trim()
    val isSearching = trimmedQuery.isNotEmpty()
    val visibleGroups = remember(groups, trimmedQuery) {
        if (!isSearching) {
            groups
        } else {
            groups.mapNotNull { group -> group.filteredBy(trimmedQuery) }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF1E1E1E),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .navigationBarsPadding()
                .padding(bottom = 8.dp)
        ) {
            Text(
                text = "Widget",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            TextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                placeholder = { Text("Telusuri") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Hapus pencarian"
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFF2A2A2A),
                    unfocusedContainerColor = Color(0xFF2A2A2A),
                    disabledContainerColor = Color(0xFF2A2A2A),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = Color(0xFFC6F135),
                    focusedPlaceholderColor = Color(0xFF9E9E9E),
                    unfocusedPlaceholderColor = Color(0xFF9E9E9E),
                    focusedLeadingIconColor = Color(0xFF9E9E9E),
                    unfocusedLeadingIconColor = Color(0xFF9E9E9E),
                    focusedTrailingIconColor = Color(0xFF9E9E9E),
                    unfocusedTrailingIconColor = Color(0xFF9E9E9E)
                )
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (visibleGroups.isEmpty()) {
                Text(
                    text = if (isSearching) {
                        "Tidak ada widget yang cocok"
                    } else {
                        "Tidak ada widget yang bisa ditambahkan"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF9E9E9E),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        visibleGroups,
                        key = { group -> group.packageName },
                        contentType = { "widget-app-group" }
                    ) { group ->
                        // Saat mencari, grup yang cocok tampil terbuka
                        // semua; saat tidak mencari, ikut state
                        // expand/collapse per grup.
                        val expanded = isSearching ||
                            group.packageName in expandedPackages
                        WidgetAppGroupItem(
                            group = group,
                            expanded = expanded,
                            onToggleExpand = {
                                expandedPackages = if (expanded) {
                                    expandedPackages - group.packageName
                                } else {
                                    expandedPackages + group.packageName
                                }
                            },
                            onSelect = onSelect
                        )
                    }
                }
            }
        }
    }
}

/** Satu grup aplikasi di pemilih widget: header + kartu preview. */
@Composable
private fun WidgetAppGroupItem(
    group: WidgetAppGroup,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onSelect: (AppWidgetProviderInfo) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF2A2A2A))
            .clickable(onClick = onToggleExpand)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val appIcon = group.appIcon
            if (appIcon != null) {
                AndroidView(
                    factory = { viewContext ->
                        ImageView(viewContext).apply {
                            setImageDrawable(appIcon)
                        }
                    },
                    modifier = Modifier.size(40.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Widgets,
                    contentDescription = null,
                    tint = Color(0xFF9E9E9E),
                    modifier = Modifier.size(40.dp)
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
            ) {
                Text(
                    text = group.appName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )
                Text(
                    text = widgetCountLabel(group.providers.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF9E9E9E)
                )
            }
            Icon(
                imageVector = if (expanded) {
                    Icons.Filled.ExpandLess
                } else {
                    Icons.Filled.ExpandMore
                },
                contentDescription = if (expanded) {
                    "Tutup grup ${group.appName}"
                } else {
                    "Buka grup ${group.appName}"
                },
                tint = Color(0xFF9E9E9E)
            )
        }
        if (expanded) {
            Spacer(modifier = Modifier.height(12.dp))
            for (provider in group.providers) {
                WidgetPreviewCard(
                    item = provider,
                    onSelect = onSelect
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

/**
 * Kartu preview satu widget: gambar preview + label + ukuran
 * "C x R". Tap = tempatkan lewat `onSelect` (alur addProvider
 * lama). Tekan lama lalu seret ke atas melewati ambang =
 * tempatkan juga (sheet ditutup pemanggil `onSelect`); lepas di
 * dalam sheet = batal, kartu kembali ke tempatnya.
 */
@Composable
private fun WidgetPreviewCard(
    item: WidgetProviderItem,
    onSelect: (AppWidgetProviderInfo) -> Unit
) {
    val density = LocalDensity.current
    val dragExitThresholdPx = with(density) { DRAG_EXIT_THRESHOLD_DP.toPx() }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationX = dragOffset.x
                translationY = dragOffset.y
            }
            .pointerInput(item.info.provider.flattenToString()) {
                var placed = false
                detectDragGesturesAfterLongPress(
                    onDragStart = { dragOffset = Offset.Zero },
                    onDrag = { _, dragAmount ->
                        if (placed) return@detectDragGesturesAfterLongPress
                        dragOffset += dragAmount
                        if (dragOffset.y <= -dragExitThresholdPx) {
                            placed = true
                            onSelect(item.info)
                        }
                    },
                    onDragEnd = { dragOffset = Offset.Zero },
                    onDragCancel = { dragOffset = Offset.Zero }
                )
            }
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1E1E1E))
            .clickable { onSelect(item.info) }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        ) {
            AndroidView(
                factory = { viewContext ->
                    ImageView(viewContext).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        adjustViewBounds = true
                        setImageDrawable(
                            resolveWidgetPreviewDrawable(viewContext, item.info)
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            Text(
                text = item.label,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, bottom = 8.dp)
            )
        }
        Text(
            text = item.label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        )
        Text(
            text = item.cellsLabel,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF9E9E9E),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        )
    }
}

private data class WidgetProviderItem(
    val info: AppWidgetProviderInfo,
    val label: String,
    val cellsLabel: String
)

private data class WidgetAppGroup(
    val packageName: String,
    val appName: String,
    val appIcon: Drawable?,
    val providers: List<WidgetProviderItem>
) {
    /**
     * Filter grup untuk query pencarian: cocok bila nama aplikasi
     * mengandung query (seluruh provider tampil) atau bila label
     * widget mengandung query (hanya provider yang cocok yang
     * tampil). Null bila tidak ada yang cocok.
     */
    fun filteredBy(query: String): WidgetAppGroup? {
        val normalizedQuery = query.lowercase()
        if (appName.lowercase().contains(normalizedQuery)) return this
        val matched = providers.filter { item ->
            item.label.lowercase().contains(normalizedQuery)
        }
        return if (matched.isEmpty()) null else copy(providers = matched)
    }
}

/**
 * Kelompokkan provider berdasarkan packageName; grup diurutkan
 * alfabetis berdasarkan nama aplikasi, provider di dalam grup
 * diurutkan alfabetis berdasarkan label widget.
 */
private fun buildWidgetAppGroups(
    context: Context,
    providers: List<AppWidgetProviderInfo>
): List<WidgetAppGroup> {
    val packageManager = context.packageManager
    return providers
        .groupBy { info -> info.provider.packageName }
        .map { (packageName, infos) ->
            val appName = try {
                val appInfo = packageManager.getApplicationInfo(packageName, 0)
                packageManager.getApplicationLabel(appInfo).toString()
            } catch (e: PackageManager.NameNotFoundException) {
                packageName
            }
            val appIcon = try {
                packageManager.getApplicationIcon(packageName)
            } catch (e: PackageManager.NameNotFoundException) {
                null
            }
            WidgetAppGroup(
                packageName = packageName,
                appName = appName,
                appIcon = appIcon,
                providers = infos
                    .map { info ->
                        WidgetProviderItem(
                            info = info,
                            label = info.loadLabel(packageManager).toString(),
                            cellsLabel = widgetCellsLabel(info)
                        )
                    }
                    .sortedBy { item -> item.label.lowercase() }
            )
        }
        .sortedBy { group -> group.appName.lowercase() }
}

private fun widgetCountLabel(count: Int): String {
    return if (count == 1) "1 widget" else "$count widget"
}

/**
 * Ukuran sel widget dari minWidth/minHeight provider (dp) dengan
 * rumus standar Android: kolom = (minWidthDp + 30) / 70, baris =
 * (minHeightDp + 30) / 70 (pembagian bilangan bulat, minimal 1).
 * Contoh: Chrome Dino 2 x 2.
 */
private fun widgetCellsLabel(info: AppWidgetProviderInfo): String {
    val columns = ((info.minWidth + 30) / 70).coerceAtLeast(1)
    val rows = ((info.minHeight + 30) / 70).coerceAtLeast(1)
    return "$columns × $rows"
}

/**
 * Gambar preview widget, rantai fallback: (1)
 * `AppWidgetProviderInfo.loadPreviewImage` (API 31+); (2) drawable
 * `previewImage` provider (resource di paket provider, bukan paket
 * aplikasi ini); (3) ikon provider. Null bila ketiganya tidak ada.
 */
private fun resolveWidgetPreviewDrawable(
    context: Context,
    info: AppWidgetProviderInfo
): Drawable? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        try {
            info.loadPreviewImage(
                context,
                context.resources.displayMetrics.densityDpi
            )?.let { return it }
        } catch (e: Exception) {
            // Jatuh ke fallback di bawah.
        }
    }
    if (info.previewImage != 0) {
        try {
            val providerResources = context.packageManager
                .getResourcesForApplication(info.provider.packageName)
            return providerResources.getDrawable(info.previewImage, null)
        } catch (e: Exception) {
            // Jatuh ke fallback di bawah.
        }
    }
    return try {
        info.loadIcon(context, context.resources.displayMetrics.densityDpi)
    } catch (e: Exception) {
        null
    }
}

/** Ambang seret ke atas keluar sheet untuk menempatkan widget. */
private const val DRAG_EXIT_THRESHOLD_DP = 120f
