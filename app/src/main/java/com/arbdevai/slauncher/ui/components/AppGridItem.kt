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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arbdevai.slauncher.core.touch.TouchLogger
import com.arbdevai.slauncher.data.model.AppInfo

/**
 * Satu item aplikasi di grid home: ikon squircle 56dp + label.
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
            .padding(vertical = 4.dp),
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
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = app.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
