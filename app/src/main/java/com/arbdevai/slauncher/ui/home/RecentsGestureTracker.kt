package com.arbdevai.slauncher.ui.home

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Pelacak gesture "geser ke atas lalu tahan" untuk membuka aplikasi
 * terkini (overview sistem).
 *
 * Cara kerja: [HomeScreen] memberi makan pelacak ini HANYA dari sisa
 * scroll ke atas yang tidak termakan grid (onPostScroll
 * NestedScrollConnection) — jadi selama grid masih bisa di-scroll,
 * pelacak tidak pernah menerima apa pun dan gesture ini tidak bisa
 * terpicu saat scroll biasa. Setelah jarak overscroll kumulatif
 * melewati [armDistancePx], setiap gerakan ke atas memulai ulang timer
 * [holdMillis]: bila jari diam selama itu DAN jari masih menempel di
 * layar (dilaporkan [onPointerDown]/[onPointerUp] oleh pengamat pointer
 * yang tidak mengonsumsi event), [onOpenRecents] dipanggil sekali.
 *
 * Pemisah dari drawer: ambang drawer (72dp di HomeScreen) LEBIH BESAR
 * dari jarak arm (48dp). Geser cepat melewati arm lalu mencapai ambang
 * drawer sebelum timer habis -> drawer terbuka dan [disarm] membatalkan
 * timer, jadi tidak ada pemicu ganda. Geser lambat lalu tahan -> timer
 * habis duluan -> recent terbuka, dan HomeScreen mereset sisa scroll
 * lewat [consumeFired] supaya drawer tidak ikut terbuka dari gesture
 * yang sama. Geser ke bawah ([onOverscrollDown]) dan jari terangkat
 * ([onPointerUp]) juga membatalkan timer.
 */
class RecentsGestureTracker(
    private val scope: CoroutineScope,
    private val armDistancePx: Float,
    private val holdMillis: Long = HOLD_MILLIS,
    var onOpenRecents: () -> Unit = {}
) {
    private var holdJob: Job? = null
    private var pointerDown = false
    private var armed = false
    private var fired = false

    /** Jari menyentuh layar (pointer mana pun). */
    fun onPointerDown() {
        pointerDown = true
    }

    /**
     * Semua jari terangkat dari layar. Membatalkan timer: gesture
     * "tahan" mensyaratkan jari masih menempel saat timer habis.
     */
    fun onPointerUp() {
        pointerDown = false
        disarm()
    }

    /**
     * Sisa scroll ke atas (dalam px, kumulatif, positif) yang tidak
     * termakan grid. Di bawah jarak arm tidak terjadi apa-apa; di atas
     * jarak arm, tiap panggilan memulai ulang timer tahan.
     */
    fun onOverscrollUp(cumulativeDistancePx: Float) {
        if (cumulativeDistancePx < armDistancePx || fired) return
        armed = true
        holdJob?.cancel()
        holdJob = scope.launch {
            delay(holdMillis)
            if (armed && pointerDown && !fired) {
                fired = true
                disarm()
                onOpenRecents()
            }
        }
    }

    /** Overscroll ke bawah (arah search): batalkan timer recent. */
    fun onOverscrollDown() {
        disarm()
    }

    /** Batalkan timer dan keluar dari kondisi armed. */
    fun disarm() {
        armed = false
        holdJob?.cancel()
        holdJob = null
    }

    /**
     * True sekali setelah [onOpenRecents] dipanggil, lalu kembali false.
     * Dipakai HomeScreen untuk mereset sisa scroll drawer dari gesture
     * yang sama.
     */
    fun consumeFired(): Boolean {
        val wasFired = fired
        fired = false
        return wasFired
    }

    companion object {
        /** Jari harus diam selama ini sebelum recent dibuka (350-400ms). */
        const val HOLD_MILLIS = 375L
    }
}
