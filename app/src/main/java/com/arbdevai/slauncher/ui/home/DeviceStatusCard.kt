package com.arbdevai.slauncher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arbdevai.slauncher.data.devicestatus.DeviceStatusFormat
import com.arbdevai.slauncher.data.devicestatus.DeviceStatusLevel

/**
 * Kartu Device Status di Home (v1.3.0 Bagian 2/4, mockup Volt).
 *
 * Kartu bawaan di PALING ATAS Home, di atas WidgetArea dan seksi
 * Favorit — BUKAN AppWidget, selalu tampil di bagian ini (toggle
 * on/off adalah Bagian 3). Permukaan solid `surfaceContainerHigh`
 * (#1E1E1E di tema gelap), radius 24dp, tanpa border, tanpa tint,
 * tanpa shadow, tanpa gradien — spek DrxTool v1.2.0.
 *
 * `deviceStatus` dikumpulkan DI DALAM kartu ini dengan
 * [collectAsStateWithLifecycle] (bukan di root HomeScreen), supaya
 * hanya kartu yang rekomposisi saat data berdenyut (baterai berubah +
 * refresh penyimpanan/memori tiap 30 detik selagi Home aktif) dan
 * upstream repository (receiver baterai + ticker) hanya berjalan
 * selagi kartu tampil — lihat Bagian 1/4. Semua format nilai dari
 * [DeviceStatusFormat], satu-satunya sumber kebenaran (jangan bikin
 * format sendiri).
 *
 * Indikator status: saat OK tidak ada indikator di kanan header
 * (v1.3.1 Bagian 6/8: titik lime + "All systems OK" dihapus atas
 * keputusan user 2026-12-02 12:59 WIB — "template AI banget");
 * WARNING = titik + [DeviceStatus.warningMessage] dengan warna
 * peringatan tema (`error`) — bukan lime. Nilai tiap baris yang
 * menyala peringatannya (baterai lemah / penyimpanan hampir penuh)
 * juga memakai warna `error`; baris normal memakai
 * `onSurfaceVariant` (abu-abu).
 *
 * Kartu BUKAN area kosong Home: ia menelan sentuhannya sendiri lewat
 * `detectTapGestures` kosong — long-press di atas kartu tidak
 * membuka Opsi Home dan double-tap di atas kartu tidak mengunci
 * layar (mekanisme yang sama dengan `combinedClickable` di item
 * grid/dock dan `AppWidgetHostView` di widget: sentuhan yang
 * dikonsumsi anak tidak sampai ke detector area kosong di root
 * HomeScreen). Sapuan vertikal TIDAK ditelan: drag yang dimulai di
 * atas kartu diteruskan ke koneksi nested-scroll Home oleh
 * `forwardVerticalDragToNestedScroll` di HomeScreen (v1.3.0 Bagian
 * 3/4), jadi geser ke atas/bawah dari area kartu tetap membuka
 * drawer/search seperti dari grid — berbeda dengan widget, yang
 * sapuannya memang tidak diteruskan.
 */
@Composable
fun DeviceStatusCard(
    viewModel: HomeViewModel,
    modifier: Modifier = Modifier
) {
    val deviceStatus by viewModel.deviceStatus.collectAsStateWithLifecycle()
    val colorScheme = MaterialTheme.colorScheme
    val isWarning = deviceStatus.level == DeviceStatusLevel.WARNING

    Box(
        modifier = modifier
            .background(
                color = colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(24.dp)
            )
            // Menelan sentuhan sendiri (lihat KDoc di atas): tanpa
            // ini long-press/double-tap di atas kartu jatuh ke
            // detector area kosong di root HomeScreen.
            .pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = {},
                    onDoubleTap = {}
                )
            }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Device Status",
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                // Hanya WARNING yang menampilkan indikator kanan
                // (titik + pesan peringatan, warna error tema).
                // Saat OK area kanan header kosong — tidak ada titik,
                // teks, atau spacer sisa (v1.3.1 Bagian 6/8).
                if (isWarning) {
                    deviceStatus.warningMessage?.let { warning ->
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(color = colorScheme.error, shape = CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = warning,
                            style = MaterialTheme.typography.labelLarge,
                            color = colorScheme.error,
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 16.dp),
                thickness = 1.dp,
                color = colorScheme.outlineVariant
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DeviceStatusRow(
                    icon = Icons.Filled.BatteryStd,
                    label = "Battery",
                    value = DeviceStatusFormat.formatBattery(
                        deviceStatus.batteryPercent,
                        deviceStatus.batteryStatus
                    ),
                    isWarning = deviceStatus.isBatteryLow
                )
                DeviceStatusRow(
                    icon = Icons.Filled.Storage,
                    label = "Storage",
                    value = DeviceStatusFormat.formatUsedTotal(
                        deviceStatus.storageUsedBytes,
                        deviceStatus.storageTotalBytes
                    ),
                    isWarning = deviceStatus.isStorageNearlyFull
                )
                DeviceStatusRow(
                    icon = Icons.Filled.Memory,
                    label = "Memory",
                    value = DeviceStatusFormat.formatUsedTotal(
                        deviceStatus.memoryUsedBytes,
                        deviceStatus.memoryTotalBytes
                    ),
                    isWarning = false
                )
            }
        }
    }
}

/**
 * Satu baris kartu Device Status: ikon lime 24dp + label putih kiri +
 * nilai abu-abu kanan (atau warna peringatan tema bila [isWarning]).
 * Ikon dekoratif tanpa contentDescription — label teks di sebelahnya
 * sudah menyampaikan artinya.
 */
@Composable
private fun DeviceStatusRow(
    icon: ImageVector,
    label: String,
    value: String,
    isWarning: Boolean,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = colorScheme.primary
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = colorScheme.onSurface
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isWarning) {
                colorScheme.error
            } else {
                colorScheme.onSurfaceVariant
            },
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}
