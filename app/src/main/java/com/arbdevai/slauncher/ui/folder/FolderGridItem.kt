package com.arbdevai.slauncher.ui.folder

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arbdevai.slauncher.core.touch.TouchLogger
import com.arbdevai.slauncher.data.model.AppInfo
import com.arbdevai.slauncher.data.repository.FolderWithApps
import com.arbdevai.slauncher.ui.components.AppIcon
import com.arbdevai.slauncher.ui.components.IconPlaceholder
import com.arbdevai.slauncher.ui.theme.SlauncherFolder

/**
 * Satu folder di grid Home: permukaan solid berisi mini-grid 2x2
 * ikon aplikasi di dalamnya (maksimal 4 ikon kecil), plus nama folder.
 * Folder kosong menampilkan ikon folder. Klik atau long-press membuka
 * sheet folder.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderGridItem(
    folder: FolderWithApps,
    memberApps: List<AppInfo>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .combinedClickable(
                // Wave 4: lihat AppGridItem — dicatat logger sentuhan
                // sementara, tanpa koordinat (onClick tidak membawanya).
                onClick = {
                    TouchLogger.log("tap-folder", "tap")
                    onClick()
                },
                onLongClick = {
                    TouchLogger.log("tap-folder", "long-press")
                    onLongClick()
                }
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SlauncherFolder(modifier = Modifier.size(56.dp)) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (memberApps.isEmpty()) {
                    Icon(
                        imageVector = Icons.Filled.Folder,
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            FolderMiniIcon(app = memberApps.getOrNull(0))
                            FolderMiniIcon(app = memberApps.getOrNull(1))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            FolderMiniIcon(app = memberApps.getOrNull(2))
                            FolderMiniIcon(app = memberApps.getOrNull(3))
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = folder.name,
            // Sama seperti label aplikasi (v1.1.2 Bagian 2/4): nama
            // folder boleh 2 baris, rata tengah, ellipsis bila tetap
            // tidak muat. 13sp Medium (v1.1.3 Bagian 5/5) dipertahankan:
            // grid Home 4 kolom (label aplikasi 12sp sejak v1.2.0
            // Bagian 4/6 karena sel drawer 5 kolom lebih sempit).
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 16.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** Satu ikon kecil di mini-grid folder; slot kosong memakai kotak polos netral yang sama. */
@Composable
private fun FolderMiniIcon(app: AppInfo?) {
    if (app == null) {
        IconPlaceholder(size = 22.dp)
    } else {
        AppIcon(
            packageName = app.packageName,
            componentName = app.componentName,
            versionCode = app.versionCode,
            size = 22.dp,
            contentDescription = null
        )
    }
}
