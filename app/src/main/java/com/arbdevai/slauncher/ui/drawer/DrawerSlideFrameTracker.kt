package com.arbdevai.slauncher.ui.drawer

import android.view.Choreographer
import com.arbdevai.slauncher.feature.diagnostics.AppLogger

/**
 * Pengukur frame time slide drawer (v1.4.2 Bagian 3/4).
 *
 * Slide drawer manual (Bagian 1/4) + gerbang grid (Bagian 2/4)
 * menghilangkan dugaan penyebab hilangnya animasi, tapi belum ada
 * angka apakah slide 300ms itu sendiri mulus di Helio G35 —
 * tanpa pengukuran, "slide masih patah" tidak bisa dibedakan dari
 * "slide tidak jalan sama sekali".
 *
 * Cara kerja: meniru [DrawerScrollFrameTracker] sedekat mungkin —
 * satu [Choreographer.FrameCallback] yang dipasang selama satu
 * slide berjalan ([start]/[stop] dari DrawerScreen), semua
 * penghitung field primitif tanpa alokasi per frame. Bedanya dari
 * tracker scroll: TIDAK ada gerbang isScrolling — selama jendela
 * slide aktif, setiap frame vsync dihitung (slide-nya sendiri
 * adalah aktivitasnya). Frame di atas ambang
 * [SLOW_FRAME_THRESHOLD_MS] dihitung lambat; frame terlama
 * dicatat. Saat slide selesai (atau dihentikan di tengah jalan),
 * ringkasan ditulis sekali ke log Diagnostik (sumber "performa",
 * lewat AppLogger yang sudah ada — layar Diagnostik sudah
 * menampilkan entri per sumber, jadi ringkasan ini langsung tampil
 * di sana). Bila slide tidak menghasilkan satu pun frame yang
 * tercatat, tidak ada entri yang ditulis.
 *
 * Label: [start] menerima "buka" atau "tutup" dan label itu yang
 * dipakai di ringkasan. Pemanggilan [start] selagi aktif
 * diabaikan — pemanggil yang mengganti label WAJIB [stop] dulu
 * (lihat requestClose di DrawerScreen: tutup di tengah animasi
 * buka menghentikan "buka" dulu, baru start "tutup"), supaya dua
 * pengukuran tidak berjalan bersamaan dan label tidak tertukar.
 *
 * Overhead: satu callback per frame vsync selama 300ms slide +
 * beberapa operasi aritmetika Long — tanpa alokasi per frame,
 * tanpa pembacaan state Compose yang memicu rekomposisi. Callback
 * TIDAK berjalan di luar jendela slide (di-stop saat slide
 * selesai, saat tutup diminta, dan di onDispose), jadi tidak ada
 * pengukuran berjalan di latar saat pengguna di Home atau saat
 * drawer diam terbuka.
 */
class DrawerSlideFrameTracker : Choreographer.FrameCallback {

    private var label = ""
    private var lastFrameTimeNanos = 0L
    private var frames = 0
    private var slowFrames = 0
    private var maxFrameMs = 0L
    private var active = false

    /**
     * Mulai mengukur slide [label] ("buka" atau "tutup").
     * Pemanggilan kedua selagi aktif diabaikan; [lastFrameTimeNanos]
     * di-reset supaya delta pertama tidak membawa jeda idle
     * sebelum slide dimulai sebagai frame lambat.
     */
    fun start(label: String) {
        if (active) return
        active = true
        this.label = label
        lastFrameTimeNanos = 0L
        Choreographer.getInstance().postFrameCallback(this)
    }

    /**
     * Berhenti mengukur dan tulis ringkasan ke log Diagnostik bila
     * ada frame slide yang tercatat. Penghitung di-reset supaya
     * tracker yang sama aman dipakai ulang di slide berikutnya
     * (buka lalu tutup adalah dua pengukuran terpisah). Bila tidak
     * aktif, no-op.
     */
    fun stop() {
        if (!active) return
        active = false
        Choreographer.getInstance().removeFrameCallback(this)
        if (frames > 0) {
            AppLogger.log(
                "performa",
                "drawer slide $label: $frames frame, $slowFrames lambat " +
                    "(>${SLOW_FRAME_THRESHOLD_MS}ms), " +
                    "maks ${maxFrameMs}ms"
            )
        }
        label = ""
        frames = 0
        slowFrames = 0
        maxFrameMs = 0L
        lastFrameTimeNanos = 0L
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!active) return
        if (lastFrameTimeNanos != 0L) {
            val deltaMs = (frameTimeNanos - lastFrameTimeNanos) / 1_000_000L
            frames++
            if (deltaMs > SLOW_FRAME_THRESHOLD_MS) slowFrames++
            if (deltaMs > maxFrameMs) maxFrameMs = deltaMs
        }
        lastFrameTimeNanos = frameTimeNanos
        Choreographer.getInstance().postFrameCallback(this)
    }
}

/**
 * Ambang frame lambat: 32ms ≈ 2x frame budget 16,7ms — satu frame
 * yang melewatkan satu vsync masih di bawah ambang, dua vsync yang
 * terlewat (atau lebih) dihitung lambat. Sama dengan ambang
 * [DrawerScrollFrameTracker] supaya angka slide dan scroll bisa
 * dibandingkan langsung.
 */
private const val SLOW_FRAME_THRESHOLD_MS = 32L
