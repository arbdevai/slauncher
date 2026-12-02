package com.arbdevai.slauncher.ui.drawer

import android.view.Choreographer
import com.arbdevai.slauncher.feature.diagnostics.AppLogger

/**
 * Pengukur frame time scroll drawer (v1.4.1 Bagian 2/4).
 *
 * Frame time scroll drawer belum pernah diukur (batas jujur di
 * STATE.md): video review user 2026-12-02 menunjukkan drawer
 * kosong ~0,5–1 detik tiap dibuka, tapi tidak ada angka berapa
 * lama satu frame saat scroll — jadi tidak bisa dibedakan apakah
 * scrollnya sendiri patah atau hanya rakitan ulangnya yang lama.
 *
 * Cara kerja: satu [Choreographer.FrameCallback] yang dipasang
 * selama DrawerScreen aktif ([start]/[stop] dari DisposableEffect
 * di DrawerScreen). Tiap frame vsync, selisih terhadap frame
 * sebelumnya dihitung; selisih hanya dihitung sebagai frame scroll
 * bila grid sedang digulir ([isScrolling] — dibaca dari
 * `LazyGridState.isScrollInProgress`, tanpa alokasi dan tanpa
 * snapshotFlow). Frame di atas ambang [SLOW_FRAME_THRESHOLD_MS]
 * dihitung lambat; frame terlama dicatat. Saat drawer ditutup,
 * ringkasan ditulis sekali ke log Diagnostik (sumber "performa",
 * lewat AppLogger yang sudah ada — layar Diagnostik sudah
 * menampilkan entri per sumber, jadi ringkasan ini langsung tampil
 * di sana). Bila drawer dibuka tapi tidak pernah di-scroll, tidak
 * ada entri yang ditulis.
 *
 * Overhead: satu callback per frame vsync + beberapa operasi
 * aritmetika Long — tanpa alokasi per frame (semua penghitung field
 * primitif), tanpa pembacaan state Compose yang memicu rekomposisi
 * (hanya baca nilai boolean saat ini). Callback TIDAK berjalan saat
 * DrawerScreen tidak aktif (di-stop di onDispose), jadi tidak ada
 * pengukuran berjalan di latar saat pengguna di Home.
 */
class DrawerScrollFrameTracker(
    private val isScrolling: () -> Boolean
) : Choreographer.FrameCallback {

    private var lastFrameTimeNanos = 0L
    private var frames = 0
    private var slowFrames = 0
    private var maxFrameMs = 0L
    private var active = false

    /** Mulai mengukur; pemanggilan kedua selagi aktif diabaikan. */
    fun start() {
        if (active) return
        active = true
        lastFrameTimeNanos = 0L
        Choreographer.getInstance().postFrameCallback(this)
    }

    /**
     * Berhenti mengukur dan tulis ringkasan ke log Diagnostik bila
     * ada frame scroll yang tercatat. Penghitung di-reset supaya
     * tracker yang sama aman dipakai ulang di pembukaan drawer
     * berikutnya.
     */
    fun stop() {
        if (!active) return
        active = false
        Choreographer.getInstance().removeFrameCallback(this)
        if (frames > 0) {
            AppLogger.log(
                "performa",
                "drawer scroll: $frames frame, $slowFrames lambat " +
                    "(>${SLOW_FRAME_THRESHOLD_MS}ms), " +
                    "maks ${maxFrameMs}ms"
            )
        }
        frames = 0
        slowFrames = 0
        maxFrameMs = 0L
        lastFrameTimeNanos = 0L
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!active) return
        // Selisih selalu diperbarui, juga saat tidak scroll, supaya
        // frame pertama setelah scroll dimulai tidak membawa jeda
        // idle (waktu drawer diam terbuka) sebagai frame lambat.
        if (lastFrameTimeNanos != 0L && isScrolling()) {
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
 * terlewat (atau lebih) dihitung lambat.
 */
private const val SLOW_FRAME_THRESHOLD_MS = 32L
