package com.arbdevai.slauncher.ui.drawer

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arbdevai.slauncher.core.icons.SquircleShape
import com.arbdevai.slauncher.core.touch.TouchLogger
import com.arbdevai.slauncher.data.model.AppInfo
import com.arbdevai.slauncher.ui.components.AppDragDropOverlay
import com.arbdevai.slauncher.ui.components.AppDropTarget
import com.arbdevai.slauncher.ui.components.AppGridItem
import com.arbdevai.slauncher.ui.components.AppLongPressMenu
import com.arbdevai.slauncher.ui.components.SkeletonBox
import com.arbdevai.slauncher.ui.components.rememberAppDragDropState
import com.arbdevai.slauncher.ui.folder.AddToFolderDialog
import com.arbdevai.slauncher.ui.theme.SlauncherSearchBar
import com.arbdevai.slauncher.ui.theme.WallpaperBackground
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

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
 * Tutup drawer (v1.2.1 Bagian 1/4, dikoreksi): drag ke bawah saat
 * daftar sudah di paling atas menutup drawer lewat
 * DrawerCloseScrollConnection (onPostScroll, ambang 72dp — sama
 * dengan ambang sapuan Home). Fling ke bawah TIDAK PERNAH menutup
 * drawer dari posisi mana pun (keputusan user 2026-12-02 05:56 WIB:
 * fling rawan menutup tidak sengaja saat scroll cepat). Tombol back
 * sistem tetap menutup lewat pop back stack (SlauncherNav, tidak
 * diubah). Riwayat: di v1.2.0 drawer TIDAK punya handler tutup
 * gesture sama sekali (tidak ada NestedScrollConnection, tidak ada
 * `.nestedScroll(...)` — terverifikasi dari isi file di commit
 * Release v1.2.0 e52bd51b), jadi "geser ke bawah menutup kalau di
 * paling atas" tidak pernah ada di kode; satu-satunya jalan keluar
 * adalah back sistem. Percobaan pertama Bagian 1/4 (mendarat tanpa
 * dicatat di commit 00b92f4f, Bagian 2/4) hanya mencegat fling
 * (onPreFling, ambang 1000 px/dtk) dari posisi mana pun — drag pelan
 * di atas tetap tidak menutup, dan perilakunya melanggar keputusan
 * 05:56 — jadi dihapus total di bagian terkoreksi ini.
 *
 * Long-press + seret (v1.3.1 Bagian 7/8): tekan lama ikon lalu seret
 * >= 72dp menampilkan dua target drop di atas layar ("Hapus
 * instalasi" + "Info aplikasi") dengan ghost ikon mengikuti jari;
 * lepas di atas target menjalankan aksinya, lepas di tempat lain
 * membatalkan. Tekan lama lalu lepas tanpa bergerak tetap membuka
 * popup long-press (tampil saat jari diangkat). Drag ke ATAS tidak
 * menutup drawer: long-press membatalkan detector scroll grid (jadi
 * tidak ada overscroll untuk DrawerCloseScrollConnection) dan gerakan
 * drag dikonsumsi pengamat AppGridItem.
 *
 * Slide manual (v1.4.2 Bagian 1/4): drawer TIDAK ADA animasi
 * buka/tutup di HP user (Redmi 9C, Helio G35) walau skala animator
 * sistem sudah 1x dan transisi NavHost benar di atas kertas
 * (slide 300ms + fade 200ms). Dugaan terkuat: transisi NavHost
 * kelaparan frame karena komposisi grid 64 aplikasi di main thread
 * dalam jendela 300ms yang sama. Karena itu slide dimainkan MANUAL
 * di sini (graphicsLayer translationY + alpha pada Scaffold,
 * mengikuti pola DrawerStaggerItem: animateFloatAsState, tanpa
 * animateEnterExit) dan route drawer di SlauncherNav kini fade-only.
 * WallpaperBackground TIDAK ikut slide; overlay drag Hapus/Info
 * TIDAK ikut slide. Tutup (gesture swipe-down maupun back sistem
 * lewat DrawerCloseRequest) memainkan slide-turun dulu, baru
 * popBackStack sebagai aksi final — pop terjadi tepat sekali.
 * Navigasi maju ke search/settings tidak memainkan slide-turun dan
 * diabaikan selama closing berjalan, supaya pop yang tertunda tidak
 * mem-pop route yang salah.
 *
 * Gerbang grid (v1.4.2 Bagian 2/4, v1.4.3: gridReady kini terikat
 * selesainya animasi slide, bukan delay tetap): slide manual di atas
 * tetap berbagi jendela 300ms dengan komposisi grid 64 aplikasi di
 * main thread — dugaan terkuat hilangnya animasi adalah transisi
 * yang kelaparan frame karena komposisi itu. Karena itu grid berat
 * TIDAK dikomposisi selama slide buka: state `gridReady` mulai
 * false dan jadi true saat `slideProgress` mencapai 1f (dulu delay
 * tetap DRAWER_SLIDE_MS; v1.4.3 mengikat ke nilai animasi yang
 * sebenarnya, dengan fallback timeout 600ms bila animasi macet —
 * lihat LaunchedEffect gridReady). Selama gerbang tertutup DAN data
 * sudah tersedia, tampil skeleton STATIS (v1.4.3: tanpa animasi
 * denyut, lihat SkeletonComponents) bukan area kosong. Yang ditunda
 * hanya KOMPOSISI — data tidak ditunda (seed sinkron v1.4.1 tetap
 * jalan, filter query tetap jalan di ViewModel). Kasus: cold start
 * — data datang ~900ms, sesudah slide 300ms, jadi gerbang tidak
 * menambah keterlambatan apa pun (gridReady sudah true saat data
 * tiba); buka ulang — data sudah hangat, grid muncul tepat saat
 * slide selesai; query diketik selama slide — filter jalan di
 * ViewModel, grid tampil terfilter saat gerbang terbuka; tutup
 * drawer dalam 300ms pertama — LaunchedEffect gerbang dibatalkan
 * saat dispose, grid tidak pernah dikomposisi, tidak ada kerja
 * sia-sia. Cabang loading (cold start) dan empty state TIDAK
 * digerbangi — loading sudah skeleton seperti semula, empty state
 * murah (ikon + teks) dan tampil langsung.
 *
 * Instrumentasi slide (v1.4.2 Bagian 3/4): slide manual + gerbang
 * grid menghilangkan dugaan penyebab hilangnya animasi, tapi belum
 * ada angka apakah slide 300ms itu sendiri mulus di Helio G35.
 * [DrawerSlideFrameTracker] mengukur tiap frame vsync selama satu
 * slide (label "buka" atau "tutup", ambang lambat 32ms seperti
 * tracker scroll) dan menulis ringkasan ke log Diagnostik sumber
 * "performa": `drawer slide buka: N frame, M lambat (>32ms), maks
 * Xms` / `drawer slide tutup: ...`. Buka: start("buka") bersamaan
 * dengan entered=true, stop saat slide selesai (effect delay
 * sendiri — bukan digabung ke effect gridReady, karena gerbang
 * grid dan pengukuran slide concern-nya berbeda). Tutup: stop
 * "buka" dulu lalu start("tutup") di requestClose (supaya tidak
 * ada dua pengukuran bersamaan), stop tepat sebelum onCloseDrawer.
 * onDispose menghentikan pengukuran yang sedang berjalan supaya
 * navigasi maju di tengah slide tidak membiarkan callback jalan.
 */
@OptIn(ExperimentalFoundationApi::class)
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
    // v1.3.1 Bagian 7/8: status drag long-press (target Hapus/Info +
    // ghost). Satu status untuk seluruh drawer — hanya satu ikon yang
    // bisa diseret dalam satu waktu.
    val dragState = rememberAppDragDropState()
    // v1.2.1 Bagian 3/4: posisi tekan (koordinat window) untuk jangkar
    // menu long-press — lihat AppLongPressMenu. v1.3.1 Bagian 3/8:
    // titik tekan diteruskan langsung sebagai pressPoint (Popup +
    // position provider eksplisit); koordinat induk
    // (menuParentCoordinates) tidak lagi dibutuhkan.
    var menuAnchor by remember { mutableStateOf<Offset?>(null) }
    // v1.4.2 Bagian 3/4 — instrumentasi frame time slide drawer
    // (lihat DrawerSlideFrameTracker): satu tracker untuk buka DAN
    // tutup, dipakai ulang bergantian — dideklarasikan di sini
    // (sebelum requestClose) supaya local fun itu bisa memanggil
    // stop()/start() tanpa forward reference.
    val slideFrameTracker = remember { DrawerSlideFrameTracker() }
    // v1.4.2 Bagian 1/4 — slide drawer MANUAL (lihat KDoc file):
    // transisi NavHost tidak lagi menggeser drawer, jadi masuk dan
    // keluar dimainkan di sini lewat graphicsLayer pada Scaffold.
    // `entered` mulai false, LaunchedEffect membaliknya jadi true
    // (pola yang sama dengan DrawerStaggerItem); `closing` mulai
    // false dan hanya requestClose() yang membaliknya jadi true.
    // slideProgress me-retarget dari nilai saat ini bila tutup
    // diminta di tengah animasi buka, jadi tidak ada lompatan.
    var closing by remember { mutableStateOf(false) }
    var entered by remember { mutableStateOf(false) }
    fun requestClose() {
        if (closing) return
        // v1.4.2 Bagian 3/4 — tutup di tengah animasi buka:
        // hentikan dulu pengukuran slide "buka" (tulis lognya bila
        // ada frame tercatat), baru mulai "tutup" — jangan sampai
        // dua pengukuran berjalan bersamaan atau label tertukar.
        // start() sendiri mengabaikan pemanggilan selagi aktif, jadi
        // stop() di sini wajib, bukan opsional.
        slideFrameTracker.stop()
        closing = true
        slideFrameTracker.start("tutup")
    }
    LaunchedEffect(closing) {
        if (closing) {
            delay(DRAWER_SLIDE_MS.toLong())
            // v1.4.2 Bagian 3/4 — hentikan pengukuran slide "tutup"
            // tepat sebelum pop, supaya ringkasannya tercatat.
            slideFrameTracker.stop()
            onCloseDrawer()
        }
    }
    LaunchedEffect(Unit) {
        entered = true
        // v1.4.2 Bagian 3/4 — mulai pengukuran slide "buka"
        // bersamaan dengan animasi masuk (entered=true).
        slideFrameTracker.start("buka")
        // Back sistem (MainActivity -> DrawerCloseRequest): lewati
        // nilai awal counter, tiap kenaikan berikutnya = satu
        // permintaan tutup.
        DrawerCloseRequest.requests.drop(1).collect { requestClose() }
    }
    val slideProgress by animateFloatAsState(
        targetValue = if (entered && !closing) 1f else 0f,
        animationSpec = tween(
            DRAWER_SLIDE_MS,
            easing = FastOutSlowInEasing
        ),
        label = "drawerSlideProgress"
    )
    val fadeAlpha by animateFloatAsState(
        targetValue = if (entered && !closing) 1f else 0f,
        animationSpec = tween(DRAWER_FADE_MS),
        label = "drawerFadeAlpha"
    )
    // v1.4.2 Bagian 2/4 (v1.4.3: diikat ke animasi, bukan delay) —
    // gerbang komposisi grid (lihat KDoc file): grid berat TIDAK
    // dikomposisi selama slide buka supaya slide kebagian frame di
    // Helio G35. gridReady mulai false, jadi true saat slideProgress
    // mencapai 1f (selesainya animasi slide yang sebenarnya — bila
    // frame melambat, animasi molor dan gerbang ikut molor, bukan
    // membuka grid di tengah slide yang belum selesai). Fallback
    // timeout 600ms (2x durasi slide) menjaga grid tetap tampil
    // bila animasi macet; penjaga `if (!closing)`: bila tutup
    // diminta di tengah animasi buka, slide berbalik arah dan tidak
    // pernah mencapai 1f — gerbang tidak perlu dibuka karena layar
    // sedang ditutup. Bila drawer ditutup sebelum slide selesai,
    // LaunchedEffect ini dibatalkan saat dispose: grid tidak pernah
    // dikomposisi, tidak ada kerja sia-sia. LaunchedEffect terpisah
    // dari LaunchedEffect(Unit) di atas (yang mengumpulkan
    // DrawerCloseRequest) supaya penantian ini tidak menunda
    // langganan back sistem — back dalam 300ms pertama harus tetap
    // menutup.
    var gridReady by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withTimeoutOrNull(DRAWER_SLIDE_WAIT_MS) {
            snapshotFlow { slideProgress to closing }.first { (progress, isClosing) -> progress >= 1f || isClosing }
        }
        if (!closing) gridReady = true
    }
    // v1.4.2 Bagian 3/4 (v1.4.3: diikat ke animasi, bukan delay) —
    // hentikan pengukuran slide "buka" saat slide selesai. Effect
    // SENDIRI (bukan digabung ke LaunchedEffect gridReady di atas):
    // gerbang grid dan pengukuran slide adalah dua concern dengan
    // masa hidup berbeda — gerbang menunda komposisi, pengukuran
    // mengukur animasi; menggabungkannya membuat berhentinya
    // pengukuran bergantung pada gerbang. Penjaga `if (!closing)`:
    // bila tutup diminta di tengah animasi buka, requestClose()
    // sudah menghentikan "buka" dan memulai "tutup" — effect ini
    // tidak boleh menghentikan pengukuran "tutup" yang sedang
    // berjalan. stop() sendiri no-op bila tracker tidak aktif, jadi
    // ketiga jalur stop (effect ini, requestClose, onDispose) aman
    // berdampingan.
    LaunchedEffect(Unit) {
        withTimeoutOrNull(DRAWER_SLIDE_WAIT_MS) {
            snapshotFlow { slideProgress to closing }.first { (progress, isClosing) -> progress >= 1f || isClosing }
        }
        if (!closing) slideFrameTracker.stop()
    }
    // v1.4.2 Bagian 1/4 — navigasi maju (drawer -> settings) tidak
    // boleh memainkan slide-turun dan diabaikan selama closing
    // berjalan: pop yang tertunda (300ms setelah requestClose)
    // bisa mem-pop route settings yang baru dibuka bila ketukan
    // masuk dalam jendela itu. (onOpenSearch tidak punya call site
    // di layar ini — bilah pencarian drawer inline, bukan route
    // search — jadi tidak ada yang perlu dibungkus untuknya.)
    val openSettingsGuarded: () -> Unit = { if (!closing) onOpenSettings() }
    // Koneksi tutup drawer: hanya drag ke bawah saat daftar di
    // paling atas yang menutup (onPostScroll, ambang 72dp); fling
    // tidak pernah menutup — lihat DrawerCloseScrollConnection.
    // v1.4.2: ambang yang tercapai memanggil requestClose()
    // (slide-turun manual dulu), BUKAN onCloseDrawer langsung.
    val density = LocalDensity.current
    val closeThresholdPx = with(density) { DRAWER_CLOSE_SWIPE_DP.toPx() }
    val closeConnection = remember(closeThresholdPx) {
        DrawerCloseScrollConnection(
            swipeThresholdPx = closeThresholdPx,
            onCloseDrawer = ::requestClose
        )
    }
    // v1.3.1 Bagian 4/8 — item grid masuk bertahap (stagger) saat
    // drawer dibuka: fade + geser kecil 10dp, delay berjenjang
    // min(index, 12) * 15ms (maks ~180ms), durasi 250ms,
    // FastOutSlowInEasing, tanpa bounce/overshoot.
    //
    // BUKAN Modifier.animateEnterExit: modifier itu HANYA tersedia
    // di dalam AnimatedVisibilityScope (anak AnimatedVisibility) —
    // di luar scope itu referensinya tidak ter-resolve (CI run
    // 46826960435 gagal compile persis di sini). Pendekatan setara
    // yang paling sedikit invasif: DrawerStaggerItem di bawah —
    // alpha + translationY manual lewat animateFloatAsState dengan
    // delay per indeks yang sama, tanpa mengubah struktur grid.
    //
    // Penjaga entranceStagger: animasi masuk manual juga akan
    // terputar ulang tiap item yang baru masuk komposisi — termasuk
    // saat scroll (item keluar layar dibuang lalu masuk lagi).
    // Tanpa penjaga, scroll cepat akan menampilkan item yang
    // memudar masuk satu per satu — persis pop/blank yang
    // dihilangkan v1.2.1 Bagian 4/4 (intip sinkron AppIcon).
    // Karena itu stagger hanya aktif di jendela masuk awal
    // (delay maks 180ms + durasi 250ms + margin = 600ms); item
    // yang masuk komposisi setelahnya tampil langsung tanpa
    // animasi.
    //
    // v1.4.1 Bagian 2/4 — stagger HANYA di buka pertama per proses:
    // DrawerScreen dikomposisi ulang tiap drawer dibuka (navigasi
    // baru) dan DrawerViewModel dibuat ulang tiap buka, jadi flag
    // di `remember` maupun di ViewModel TIDAK bisa membedakan buka
    // pertama dari buka ulang — keduanya lahir kembali tiap buka.
    // Penjaganya karena itu di level file/proses
    // ([DrawerStaggerGate], AtomicBoolean statis): buka pertama
    // per proses mengonsumsi flag dan stagger jalan seperti
    // sekarang; buka ulang mendapat false dan item tampil langsung
    // tanpa animasi masuk. Stagger TIDAK dihapus — buka pertama
    // tetap beranimasi seperti v1.3.1.
    var entranceStagger by remember {
        mutableStateOf(DrawerStaggerGate.consumeFirstEntrance())
    }
    LaunchedEffect(Unit) {
        if (entranceStagger) {
            delay(ENTRANCE_WINDOW_MS)
            entranceStagger = false
        }
    }
    // v1.4.1 Bagian 2/4 — instrumentasi frame time scroll drawer
    // (lihat DrawerScrollFrameTracker): tracker hidup selama
    // DrawerScreen aktif, mengukur hanya saat grid sedang digulir,
    // dan menulis ringkasannya ke log Diagnostik saat drawer
    // ditutup (onDispose). Grid memakai LazyGridState sendiri
    // supaya tracker bisa membaca `isScrollInProgress`.
    // v1.4.3 — prefetch grid (LazyLayoutCacheWindow, Foundation
    // 1.9 — SUDAH di BOM 2025.09.00, tanpa bump BOM): jendela
    // cache ahead 300dp (~3 baris, ~15 item) + behind 100dp (~1
    // baris) supaya item di bawah viewport sudah terkomposisi saat
    // scroll sampai ke sana, dan scroll balik tidak mengulang
    // komposisi baris yang baru dilewati. Di 1.9 jendela ini
    // dipasang lewat rememberLazyGridState (parameter langsung di
    // LazyVerticalGrid baru ada di 1.13) dan bertanda
    // @ExperimentalFoundationApi — lihat @OptIn di DrawerScreen.
    // Catatan: prefetch 1.9 belum pausable (baru default di 1.10),
    // jadi jendela sengaja tidak lebar — komposisi prefetch yang
    // terlalu besar bisa meniup satu frame sendiri; dengan
    // ringanan item v1.4.3 (#2a: ikon hangat tanpa korutin) biaya
    // per item prefetch sudah kecil.
    val gridState = rememberLazyGridState(
        cacheWindow = LazyLayoutCacheWindow(ahead = 300.dp, behind = 100.dp)
    )
    val frameTracker = remember {
        DrawerScrollFrameTracker(
            isScrolling = { gridState.isScrollInProgress }
        )
    }
    DisposableEffect(Unit) {
        frameTracker.start()
        onDispose {
            frameTracker.stop()
            // v1.4.2 Bagian 3/4 — hentikan juga pengukuran slide yang
            // sedang berjalan (mis. navigasi maju ke search/settings
            // di tengah slide): stop() menulis log sebagian dengan
            // label yang sedang berjalan, dan callback tidak
            // tertinggal berjalan setelah DrawerScreen pergi.
            slideFrameTracker.stop()
        }
    }
    val staggerOffsetPx = with(density) { STAGGER_SLIDE_DP.toPx().toInt() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            // Pengamat pointer pasif untuk koneksi tutup drawer: HANYA
            // mengamati, tidak pernah mengonsumsi event, jadi scroll
            // grid, tap, dan long-press tidak terganggu. Memberi tahu
            // koneksi saat sentuhan baru dimulai / berakhir supaya
            // sisa overscroll parsial tidak menumpuk lintas gesture
            // (pola yang sama dengan Home Wave 4: tanpa reset ini,
            // dua sapuan kecil di bawah ambang bisa menutup drawer
            // di sapuan kedua). try/finally: bila korutin pengamat
            // dibatalkan saat jari masih menempel, sisa scroll
            // dibuang supaya tidak macet.
            .pointerInput(closeConnection) {
                try {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            when (event.type) {
                                PointerEventType.Press -> {
                                    closeConnection.onGestureStart()
                                }
                                PointerEventType.Release -> {
                                    if (event.changes.none { change ->
                                            change.pressed
                                        }
                                    ) {
                                        closeConnection.onGestureEnd()
                                    }
                                }
                                else -> {}
                            }
                        }
                    }
                } finally {
                    closeConnection.onGestureEnd()
                }
            }
    ) {
        WallpaperBackground(modifier = Modifier.fillMaxSize())

        // v1.4.2 Bagian 1/4 — slide + fade MANUAL di Scaffold
        // (konten drawer): translationY = tinggi penuh saat
        // slideProgress 0 (di bawah layar) -> 0 saat 1; alpha 0 -> 1.
        // size.height dari GraphicsLayerScope, tanpa toPx manual.
        // WallpaperBackground di luar Scaffold TIDAK ikut slide;
        // overlay drag AppDragDropOverlay di root Box juga tidak.
        Scaffold(
            modifier = Modifier.graphicsLayer {
                translationY = (1f - slideProgress) * size.height
                alpha = fadeAlpha
            },
            containerColor = Color.Transparent
        ) { innerPadding ->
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
                        IconButton(onClick = openSettingsGuarded) {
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
                    // v1.4.2 Bagian 2/4 — gerbang grid: selama
                    // gridReady==false DAN data sudah tersedia,
                    // tampilkan skeleton yang sama (bukan area
                    // kosong): skeleton 300ms selama slide terbaca
                    // sebagai loading yang disengaja dan tertutup
                    // gerakan slide. v1.4.3: skeleton di sini STATIS
                    // (animated = false) — 30 SkeletonBox beranimasi
                    // masing-masing menjalankan infiniteTransition
                    // sendiri selama slide; skeleton statis
                    // menghilangkan semua kerja itu. Cabang loading
                    // (cold start) dan empty state di atas TIDAK
                    // digerbangi.
                    !gridReady -> DrawerSkeletonGrid(
                        columns = DRAWER_COLUMNS,
                        animated = false,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                    else -> LazyVerticalGrid(
                        columns = GridCells.Fixed(DRAWER_COLUMNS),
                        state = gridState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .nestedScroll(closeConnection),
                        contentPadding = PaddingValues(
                            horizontal = 20.dp,
                            vertical = 12.dp
                        ),
                        // v1.4.3 — prefetch grid: LazyLayoutCacheWindow
                        // dipasang lewat rememberLazyGridState di atas
                        // (Foundation 1.9, sudah di BOM 2025.09.00 —
                        // tanpa bump BOM; beyondViewportItemCount
                        // memang tidak ada di LazyVerticalGrid BOM
                        // ini, tapi cache window adalah jalur
                        // prefetch resmi grid di 1.9). Dulu (v1.2.1):
                        // prefetch DICABUT karena beyondViewportItemCount
                        // tidak ada — CI run 46770839549 gagal compile
                        // persis di parameter itu. Yang menghilangkan
                        // blank saat itu adalah intip sinkron AppIcon
                        // + pemanasan cache sekali per proses.
                        // v1.2.0 Bagian 4/6: jarak antar sel 12dp ->
                        // 8dp — sel grid melebar ~54dp -> ~58dp
                        // sehingga label 2 baris 12sp memuat lebih
                        // banyak huruf (lihat AppGridItem); jumlah
                        // kolom tetap 5, padding tepi tidak berubah.
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(
                            uiState.apps,
                            // Kunci = componentName, bukan packageName:
                            // satu paket bisa punya dua activity
                            // launcher (lihat distinctBy di
                            // LauncherAppsRepository) dan kunci
                            // packageName akan duplikat -> crash saat
                            // komposisi grid. ComponentName unik per
                            // activity, jadi kunci tidak pernah duplikat
                            // walau daftar berisi dua entri satu paket.
                            key = { _, app -> app.componentName.flattenToString() },
                            contentType = { _, _ -> "app" }
                        ) { index, app ->
                            // v1.3.1 Bagian 4/8: stagger masuk item —
                            // delay berjenjang per indeks (dibatasi 12
                            // supaya total tambahan maks ~180ms).
                            // Pembungkus hanya dipakai selama jendela
                            // masuk awal (lihat entranceStagger).
                            val staggerDelayMs =
                                minOf(index, STAGGER_MAX_INDEX) *
                                    STAGGER_DELAY_PER_ITEM_MS
                            val itemContent: @Composable () -> Unit = {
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
                                    },
                                    // v1.3.1 Bagian 7/8: long-press +
                                    // seret -> target drop Hapus/Info.
                                    // handleEvent mengembalikan target
                                    // hanya bila drag dilepas di
                                    // atasnya; aksi memakai jalur
                                    // yang sama dengan item popup
                                    // (uninstall = ACTION_DELETE
                                    // sistem, info = halaman Settings).
                                    onDragEvent = { event ->
                                        val dropped = dragState.handleEvent(
                                            app,
                                            event
                                        )
                                        when (dropped) {
                                            AppDropTarget.Uninstall -> {
                                                viewModel.uninstall(
                                                    context,
                                                    app
                                                )
                                            }
                                            AppDropTarget.AppInfo -> {
                                                viewModel.openAppInfo(
                                                    context,
                                                    app
                                                )
                                            }
                                            null -> {}
                                        }
                                    }
                                )
                            }
                            if (entranceStagger) {
                                DrawerStaggerItem(
                                    delayMs = staggerDelayMs,
                                    slidePx = staggerOffsetPx,
                                    content = itemContent
                                )
                            } else {
                                itemContent()
                            }
                        }
                    }
                }
            }
        }

        // v1.3.1 Bagian 7/8: overlay mode drag (target Hapus/Info +
        // ghost) — dirender TERAKHIR di root Box supaya di atas grid,
        // hanya selama ada aplikasi yang diseret.
        val dragApp = dragState.draggedApp
        if (dragApp != null) {
            AppDragDropOverlay(
                app = dragApp,
                dragPosition = dragState.dragPosition,
                hoveredTarget = dragState.hoveredTarget,
                onTargetBounds = dragState::onTargetBounds
            )
        }
    }

    // Satu menu konteks untuk seluruh drawer, di-render sekali di luar
    // grid: sebelumnya satu DropdownMenu dibuat per baris (ratusan
    // komposisi menu saat scroll) walau hanya satu yang pernah terbuka.
    // v1.2.1 Bagian 3/4: menu dijangkarkan ke ikon yang ditekan lewat
    // titik tekan (sebelumnya tanpa offset sehingga jatuh ke tepi kiri
    // layar); jangkar dibersihkan saat menu ditutup supaya long-press
    // berikutnya tidak memakai posisi lama. v1.3.1 Bagian 3/8: titik
    // tekan diteruskan langsung sebagai pressPoint (Popup + position
    // provider eksplisit).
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
            pressPoint = menuAnchor,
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
private fun DrawerSkeletonGrid(
    columns: Int,
    modifier: Modifier = Modifier,
    animated: Boolean = true
) {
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
                    shape = SquircleShape(),
                    animated = animated
                )
                Spacer(modifier = Modifier.height(4.dp))
                SkeletonBox(
                    modifier = Modifier.width(48.dp).height(12.dp),
                    animated = animated
                )
            }
        }
    }
}

/**
 * Pembungkus animasi masuk item grid drawer (v1.3.1 Bagian 4/8).
 *
 * Setara dengan `Modifier.animateEnterExit` (fadeIn + slide kecil)
 * yang TIDAK bisa dipakai di item lazy grid — modifier itu hanya
 * ada di dalam AnimatedVisibilityScope. Di sini animasinya manual
 * dan eksplisit: item mulai tak terlihat (alpha 0) dan 10dp di
 * bawah posisi akhirnya, lalu setelah [delayMs] (delay berjenjang
 * per indeks) menganimasikan alpha ke 1 dan geseran ke 0 selama
 * 250ms FastOutSlowInEasing. Ukuran layout TIDAK berubah selama
 * animasi (graphicsLayer hanya mengubah gambar, bukan layout),
 * jadi grid tidak mengembang/bergeser saat item muncul — beda
 * dengan AnimatedVisibility yang mengukur konten tak terlihat
 * sebagai 0. Satu pemakaian per item; dipakai hanya selama
 * jendela masuk awal (lihat entranceStagger di DrawerScreen).
 */
@Composable
private fun DrawerStaggerItem(
    delayMs: Int,
    slidePx: Int,
    content: @Composable () -> Unit
) {
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        entered = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(
            DRAWER_ITEM_ENTER_MS,
            easing = FastOutSlowInEasing
        ),
        label = "drawerItemAlpha"
    )
    val offsetY by animateFloatAsState(
        targetValue = if (entered) 0f else slidePx.toFloat(),
        animationSpec = tween(
            DRAWER_ITEM_ENTER_MS,
            easing = FastOutSlowInEasing
        ),
        label = "drawerItemOffset"
    )
    Box(
        modifier = Modifier.graphicsLayer {
            this.alpha = alpha
            translationY = offsetY
        }
    ) {
        content()
    }
}

private const val DRAWER_COLUMNS = 5

/**
 * Durasi slide + fade drawer MANUAL (v1.4.2 Bagian 1/4 — pindah dari
 * SlauncherNav.kt: transisi NavHost tidak lagi menggeser drawer).
 * Slide 300ms FastOutSlowInEasing + fade 200ms, masuk maupun
 * keluar; tutup menunggu tepat DRAWER_SLIDE_MS sebelum pop.
 */
private const val DRAWER_SLIDE_MS = 300
private const val DRAWER_FADE_MS = 200

/**
 * Fallback penantian selesainya slide (v1.4.3): gridReady dan stop
 * tracker "buka" menunggu slideProgress mencapai 1f, tapi bila
 * animasi macet (tidak pernah mencapai 1f) keduanya tetap jalan
 * setelah 600ms (2x durasi slide) supaya grid tidak hilang
 * selamanya dan tracker tidak mengukur tanpa henti.
 */
private const val DRAWER_SLIDE_WAIT_MS = 600L

/**
 * Penjaga stagger sekali per proses (v1.4.1 Bagian 2/4).
 *
 * Flag hidup di level file (object statis), BUKAN di `remember`
 * DrawerScreen dan BUKAN di DrawerViewModel: keduanya dibuat ulang
 * tiap drawer dibuka (navigasi baru + ViewModel per
 * NavBackStackEntry), jadi flag di sana selalu lahir kembali dan
 * tidak bisa membedakan buka pertama dari buka ulang. AtomicBoolean
 * di sini bertahan selama proses hidup: [consumeFirstEntrance]
 * mengembalikan true hanya untuk pemanggil pertama (buka drawer
 * pertama per proses) dan false selamanya sesudah itu — buka ulang
 * tampil langsung tanpa animasi masuk. Reset hanya terjadi saat
 * proses mati (cold start berikutnya stagger jalan lagi, seperti
 * yang diinginkan).
 */
private object DrawerStaggerGate {
    private val played = AtomicBoolean(false)

    /** True hanya sekali per proses (buka drawer pertama). */
    fun consumeFirstEntrance(): Boolean = played.compareAndSet(false, true)
}

/**
 * Stagger masuk item grid drawer (v1.3.1 Bagian 4/8): tiap item
 * fadeIn + slide 10dp selama 250ms, delay berjenjang 15ms per
 * indeks (dibatasi indeks 12 — total tambahan maks ~180ms),
 * easing FastOutSlowInEasing. Jendela masuk awal 600ms = delay
 * maks 180ms + durasi 250ms + margin; setelah itu stagger mati
 * supaya scroll tidak memutar ulang animasi masuk (lihat
 * entranceStagger di DrawerScreen).
 */
private const val DRAWER_ITEM_ENTER_MS = 250
private const val STAGGER_DELAY_PER_ITEM_MS = 15
private const val STAGGER_MAX_INDEX = 12
private const val ENTRANCE_WINDOW_MS = 600L
private val STAGGER_SLIDE_DP = 10.dp

/**
 * Koneksi nested-scroll tutup drawer (v1.2.1 Bagian 1/4, dikoreksi).
 *
 * Akar masalah — dua lapis, keduanya dari kode (bukan tebakan):
 * (1) v1.2.0 (APK yang di-smoke-test user): DrawerScreen TIDAK
 * punya NestedScrollConnection sama sekali — grid tidak memakai
 * `.nestedScroll(...)` dan tidak ada callback tutup drawer
 * (terverifikasi: isi DrawerScreen.kt di commit Release v1.2.0
 * e52bd51b tidak mengandung `nestedScroll` maupun
 * `DrawerCloseScrollConnection`). Semua drag ke bawah dikonsumsi
 * grid sebagai scroll; bahkan saat grid sudah di paling atas pun
 * tidak ada yang mencegat overscroll, karena tidak ada jalur kode
 * yang memanggil popBackStack() dari gesture. Satu-satunya jalan
 * keluar drawer adalah tombol back sistem. Jadi perilaku "geser ke
 * bawah menutup kalau daftar sudah di paling atas" TIDAK PERNAH
 * ADA di kode — itu asumsi, bukan perilaku.
 * (2) Percobaan pertama Bagian 1/4 (mendarat tanpa dicatat di
 * commit 00b92f4f, Bagian 2/4): hanya meng-override onPreFling
 * (ambang 1000 px/dtk) — fling ke bawah menutup drawer dari posisi
 * scroll mana pun, sementara drag pelan ke bawah di paling atas
 * TETAP tidak menutup (onPreScroll/onPostScroll tidak di-override).
 * Jadi kebutuhan user (swipe-down di atas) tetap tidak terpenuhi,
 * dan perilakunya justru melanggar keputusan user 2026-12-02
 * 05:56 WIB (fling dari posisi mana pun rawan menutup tidak
 * sengaja saat scroll cepat).
 *
 * Cara kerja (pola yang sama dengan HomeGestureScrollConnection
 * Wave 4): hanya [onPostScroll] yang di-override, dan hanya drag
 * jari ([NestedScrollSource.Drag]) yang dihitung. `available.y > 0`
 * adalah overscroll yang TIDAK termakan grid — grid mengonsumsi
 * semua scroll ke bawah selagi masih bisa menggulir, jadi sisa ini
 * hanya muncul bila daftar sudah di paling atas. Karena itu ambang
 * 72dp ([DRAWER_CLOSE_SWIPE_DP], sama dengan ambang sapuan Home)
 * HANYA bisa tercapai di posisi paling atas: drag ke bawah dari
 * tengah daftar habis dikonsumsi grid sebagai scroll balik ke atas
 * dan tidak pernah menyentuh ambang. Arah berbalik (overscroll ke
 * atas = daftar di paling bawah) membuang akumulasi.
 *
 * Fling TIDAK PERNAH menutup: onPreFling/onPostFling sengaja tidak
 * di-override (default mengembalikan Velocity.Zero / Offset.Zero)
 * dan sisa scroll dari fling membuang akumulasi drag — persis
 * penjaga ghost-touch Home Wave 4 (fling grid biasa yang mencapai
 * ujung tidak boleh menavigasi sendiri setelah jari terangkat).
 * Penjaga [closeFired]: satu gesture hanya menutup sekali, supaya
 * popBackStack tidak dipanggil ganda. [onGestureStart]/[onGestureEnd]
 * (dipanggil pengamat pointer pasif di Box root) me-reset sisa
 * scroll + penjaga, supaya sapuan parsial tidak menumpuk lintas
 * gesture.
 *
 * Batas yang diketahui: drag yang dimulai di atas judul / bilah
 * pencarian (di luar grid) tidak menghasilkan nested scroll, jadi
 * tidak menutup drawer — hanya drag di atas grid yang dihitung.
 * Back sistem menutup lewat DrawerCloseRequest (v1.4.2 Bagian 1/4):
 * MainActivity meminta, DrawerScreen memainkan slide-turun manual
 * dulu, baru popBackStack sebagai aksi final.
 */
private class DrawerCloseScrollConnection(
    private val swipeThresholdPx: Float,
    private val onCloseDrawer: () -> Unit
) : NestedScrollConnection {
    private var pendingDown = 0f
    private var closeFired = false

    /** Sentuhan baru dimulai: satu tutup per gesture, sisa scroll nol. */
    fun onGestureStart() {
        closeFired = false
        pendingDown = 0f
    }

    /** Jari terangkat / gesture berakhir: buang sisa scroll. */
    fun onGestureEnd() {
        pendingDown = 0f
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource
    ): Offset {
        // Bukan drag jari (momentum fling setelah jari terangkat):
        // jangan pernah dihitung menuju ambang, dan buang sisa
        // pending dari fase drag supaya tidak terbawa ke gesture
        // berikutnya.
        if (source != NestedScrollSource.Drag) {
            pendingDown = 0f
            return Offset.Zero
        }
        if (available.y > 0f) {
            pendingDown += available.y
            if (!closeFired && pendingDown >= swipeThresholdPx) {
                pendingDown = 0f
                closeFired = true
                TouchLogger.log(
                    "nested-scroll",
                    "tutup-drawer",
                    detail = "drag melewati ambang"
                )
                onCloseDrawer()
            }
        } else if (available.y < 0f) {
            pendingDown = 0f
        }
        return Offset.Zero
    }
}

private val DRAWER_CLOSE_SWIPE_DP = 72.dp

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
