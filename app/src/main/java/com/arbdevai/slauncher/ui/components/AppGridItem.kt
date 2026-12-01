package com.arbdevai.slauncher.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arbdevai.slauncher.core.touch.TouchLogger
import com.arbdevai.slauncher.data.model.AppInfo

/**
 * Satu item aplikasi di grid home: ikon polos 56dp + label.
 * Klik meluncurkan aplikasi, long-press membuka menu konteks.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppGridItem(
    app: AppInfo,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    showLabel: Boolean = true
) {
    Column(
        modifier = modifier
            .combinedClickable(
                // Wave 4: dicatat logger sentuhan sementara (mati bila
                // sakelar diagnosis mati — TouchLogger.log langsung
                // kembali tanpa kerja). Tanpa koordinat: onClick tidak
                // membawa posisi; korelasi lewat waktu + event
                // press/release dari pointer-observer.
                onClick = {
                    TouchLogger.log("tap-item", "tap")
                    onClick()
                },
                onLongClick = {
                    TouchLogger.log("tap-item", "long-press")
                    onLongClick()
                }
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIcon(
            packageName = app.packageName,
            componentName = app.componentName,
            versionCode = app.versionCode,
            size = 56.dp,
            contentDescription = app.label
        )
        if (showLabel) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = app.label,
                // Label boleh 2 baris (v1.1.2 Bagian 2/4): sebelumnya
                // maxLines = 1 memotong nama panjang di tengah kata
                // ("APKMirror I...", "Mobile Lege...") padahal sel
                // grid masih punya ruang vertikal. Ellipsis tetap
                // aktif untuk nama yang bahkan 2 baris tidak muat.
                // v1.2.0 Bagian 4/6: 13sp/16sp -> 12sp/15sp. Sel grid
                // 5 kolom hanya ~58dp lebarnya, jadi di 13sp nama
                // 19 huruf ("APKMirror Installer") tidak muat 2
                // baris; di 12sp tiap baris memuat ~9 huruf sehingga
                // nama itu tampil penuh ("APKMirror" / "Installer").
                // Nama yang butuh 3 baris ("Bus Simulator
                // Indonesia", 23 huruf) tetap terpotong ellipsis di
                // baris kedua — batas grid 5 kolom, bukan bug: kolom
                // tidak dikecilkan demi nama panjang.
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                // Label duduk langsung di atas wallpaper di grid
                // Home/drawer: bayangan tipis lokal menjamin kontras
                // di wallpaper terang tanpa mengubah layout/warna.
                // v1.1.3 Bagian 5/5: 12sp -> 13sp Medium, lineHeight
                // 16sp — label terbaca tanpa terlihat seperti
                // catatan kaki; konsisten dengan nama folder.
                // v1.2.0 Bagian 4/6: kembali ke 12sp (alasan di
                // atas) — item ini dipakai Home dan drawer bersama,
                // jadi label Home ikut 12sp, tetap konsisten.
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 15.sp,
                    shadow = AppLabelShadow
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * Bayangan teks lokal untuk label ikon (12sp): label duduk langsung
 * di atas wallpaper, bayangan tipis menjamin kontras di wallpaper
 * terang.
 */
private val AppLabelShadow = Shadow(
    color = Color.Black.copy(alpha = 0.5f),
    offset = Offset(0f, 1f),
    blurRadius = 6f
)
