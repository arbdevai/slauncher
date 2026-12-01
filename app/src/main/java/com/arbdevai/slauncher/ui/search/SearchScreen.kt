package com.arbdevai.slauncher.ui.search

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arbdevai.slauncher.core.touch.TouchLogger
import com.arbdevai.slauncher.data.model.AppInfo
import com.arbdevai.slauncher.data.model.ShortcutInfo
import com.arbdevai.slauncher.ui.components.AppIcon
import com.arbdevai.slauncher.ui.theme.SlauncherSearchBar
import com.arbdevai.slauncher.ui.theme.WallpaperBackground

/**
 * Pencarian aplikasi + shortcut (dibangun ulang v1.2.0 Bagian 4/6).
 * TextField autofocus dengan keyboard langsung tampil; hasil
 * menampilkan label dan package name. Bilah pencarian memakai token
 * solid Bagian 1/6, ikon hasil polos Bagian 2/6 (AppIcon langsung,
 * tanpa plate/border), chip shortcut solid tanpa border (bukan
 * AssistChip outline bawaan). Logika filter + dedup + kunci lazy
 * list tidak berubah (lihat SearchViewModel + DrawerViewModel).
 */
@Composable
fun SearchScreen(
    viewModel: SearchViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        WallpaperBackground(modifier = Modifier.fillMaxSize())

        Scaffold(containerColor = Color.Transparent) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
            ) {
                SlauncherSearchBar(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    TextField(
                        value = uiState.query,
                        onValueChange = { viewModel.setQuery(it) },
                        placeholder = { Text("Cari aplikasi") },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                }

            if (uiState.query.isBlank()) {
                // v1.1.3 Bagian 5/5: petunjuk awal berjenjang (ikon +
                // judul + hint) di tengah layar, bukan satu baris
                // teks polos menempel di bawah bilah pencarian.
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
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
                            text = "Cari aplikasi",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Ketik nama aplikasi untuk " +
                                "melihat hasil",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (uiState.results.isEmpty()) {
                // v1.1.3 Bagian 5/5: sebelumnya query tanpa hasil
                // menampilkan layar kosong tanpa penjelasan apa pun.
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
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
                            text = "Tidak ditemukan",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tidak ada hasil untuk " +
                                "\"${uiState.query}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(
                        uiState.results,
                        // Kunci = componentName (unik per activity),
                        // bukan packageName — lihat DrawerScreen.
                        key = { it.componentName.flattenToString() },
                        contentType = { "app" }
                    ) { app ->
                        val isFirst = uiState.results.firstOrNull() == app
                        SearchRow(
                            app = app,
                            shortcuts = when {
                                uiState.selectedApp == app -> uiState.selectedShortcuts
                                isFirst -> uiState.firstResultShortcuts
                                else -> emptyList()
                            },
                            onClick = { viewModel.launch(context, app) },
                            onLongClick = { viewModel.showShortcuts(app) },
                            onShortcutClick = { shortcutId ->
                                viewModel.launchShortcut(context, app, shortcutId)
                            }
                        )
                    }
                }
            }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchRow(
    app: AppInfo,
    shortcuts: List<ShortcutInfo>,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onShortcutClick: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                // Wave 4: lihat AppGridItem — dicatat logger sentuhan
                // sementara, tanpa koordinat (onClick tidak membawanya).
                onClick = {
                    TouchLogger.log("tap-search", "tap")
                    onClick()
                },
                onLongClick = {
                    TouchLogger.log("tap-search", "long-press")
                    onLongClick()
                }
            )
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(
                packageName = app.packageName,
                componentName = app.componentName,
                versionCode = app.versionCode,
                size = 48.dp,
                contentDescription = app.label
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = app.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    // v1.1.3 Bagian 5/5: label hasil SemiBold supaya
                    // hierarki label vs package name terbaca; package
                    // name turun ke bodySmall.
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = app.packageName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (shortcuts.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                for (shortcut in shortcuts) {
                    AssistChip(
                        onClick = { onShortcutClick(shortcut.id) },
                        label = { Text(shortcut.shortLabel) },
                        // v1.2.0 Bagian 4/6: chip shortcut solid
                        // tanpa border — AssistChip bawaan adalah
                        // chip outline (border outlineVariant);
                        // permukaan solid surfaceContainerHigh
                        // (#1E1E1E tema gelap) + border null sesuai
                        // aturan token Bagian 1/6.
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme
                                .surfaceContainerHigh
                        ),
                        border = null,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
            }
        }
    }
}
