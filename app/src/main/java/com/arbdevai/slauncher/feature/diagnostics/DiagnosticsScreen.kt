package com.arbdevai.slauncher.feature.diagnostics

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Layar Diagnostik / Log. Selalu bisa dibuka dari Settings, tidak
 * tersembunyi di balik sakelar apa pun.
 *
 * Menampilkan log in-app Slauncher terbaru (log aplikasi + event
 * sentuhan yang dicerminkan ke AppLogger bila pencatatannya
 * menyala). Ini BUKAN logcat sistem: aplikasi biasa tidak bisa
 * membaca logcat sistem tanpa izin READ_LOGS. Log bisa disalin ke
 * clipboard, dibagikan sebagai teks, atau disimpan sebagai file
 * .txt lewat pemilih file sistem (SAF).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen(
    viewModel: DiagnosticsViewModel = hiltViewModel(),
    onBack: () -> Unit = {}
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val logText by viewModel.logText.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val sourceFilter by viewModel.sourceFilter.collectAsStateWithLifecycle()
    val levelFilter by viewModel.levelFilter.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val availableSources by viewModel.availableSources.collectAsStateWithLifecycle()
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val logScrollState = rememberScrollState()
    val buttonsScrollState = rememberScrollState()

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) viewModel.exportLog(uri)
    }

    // Muat ulang tampilan log tiap 2 detik selama layar ini terbuka,
    // supaya entri terbaru terlihat tanpa menekan tombol.
    LaunchedEffect(Unit) {
        viewModel.refreshLog()
        while (true) {
            delay(2000)
            viewModel.refreshLog()
        }
    }

    // Pesan status dari ViewModel (disimpan / dibersihkan / gagal)
    // ditampilkan sekali sebagai snackbar.
    LaunchedEffect(statusMessage) {
        val message = statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearStatus()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Diagnostik") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = viewModel.appHeader,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            Text(
                text = "Log in-app Slauncher: event aplikasi dan, bila " +
                    "pencatatan sentuhan menyala, event sentuhan. " +
                    "Bukan logcat sistem — aplikasi biasa tidak bisa " +
                    "membaca logcat sistem.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Catat event sentuhan",
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(
                    checked = settings.touchLoggingEnabled,
                    onCheckedChange = { viewModel.setTouchLoggingEnabled(it) }
                )
            }
            Text(
                text = if (settings.touchLoggingEnabled) {
                    "Pencatatan sentuhan menyala. Mencatat aksi sentuhan " +
                        "(tekan, gerak, lepas), koordinat, waktu, dan " +
                        "handler yang memprosesnya. Tidak merekam isi " +
                        "layar atau teks apa pun."
                } else {
                    "Pencatatan sentuhan mati — log sentuhan tidak " +
                        "tercatat. Log aplikasi di bawah tetap tampil " +
                        "dan tetap bisa disalin."
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            // Filter tampilan log: cari teks, sumber, dan level.
            // Filter benar-benar memfilter entri yang ditampilkan
            // (di ViewModel), bukan sekadar menyorot teks.
            OutlinedTextField(
                value = query,
                onValueChange = { viewModel.setQuery(it) },
                label = { Text("Cari di log") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = sourceFilter == null,
                    onClick = { viewModel.setSourceFilter(null) },
                    label = { Text("Semua sumber") }
                )
                for (source in availableSources) {
                    FilterChip(
                        selected = sourceFilter == source,
                        onClick = { viewModel.setSourceFilter(source) },
                        label = { Text(source) },
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = levelFilter == null,
                    onClick = { viewModel.setLevelFilter(null) },
                    label = { Text("Semua level") }
                )
                for (level in AppLogger.LogLevel.entries) {
                    FilterChip(
                        selected = levelFilter == level,
                        onClick = { viewModel.setLevelFilter(level) },
                        label = { Text(level.label) },
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(buttonsScrollState)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = {
                    clipboardManager.setText(AnnotatedString(logText))
                    scope.launch {
                        snackbarHostState.showSnackbar("Log disalin ke clipboard.")
                    }
                }) {
                    Text("Salin")
                }
                TextButton(onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Log Slauncher")
                        putExtra(Intent.EXTRA_TEXT, logText)
                    }
                    context.startActivity(
                        Intent.createChooser(shareIntent, "Bagikan log")
                    )
                }) {
                    Text("Bagikan")
                }
                TextButton(onClick = {
                    exportLauncher.launch(viewModel.logFileName())
                }) {
                    Text("Simpan")
                }
                TextButton(onClick = { viewModel.clearLog() }) {
                    Text("Bersihkan")
                }
                TextButton(onClick = { viewModel.refreshLog() }) {
                    Text("Muat ulang")
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(logScrollState)
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant,
                        RoundedCornerShape(8.dp)
                    )
                    .padding(8.dp)
            ) {
                Text(
                    text = logText,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
