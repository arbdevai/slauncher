package com.arbdevai.slauncher.core.icons

import android.content.ComponentName
import android.graphics.Bitmap
import kotlinx.coroutines.flow.StateFlow

/**
 * Informasi satu icon pack yang terinstal.
 *
 * @param packageName package name icon pack.
 * @param label label aplikasi icon pack seperti yang tampil di launcher.
 */
data class IconPackInfo(
    val packageName: String,
    val label: String
)

/**
 * Satu-satunya jalur untuk memuat ikon aplikasi di Slauncher.
 *
 * Semua ikon melewati pipeline yang sama: ikon mentah (dari icon pack aktif
 * atau dari PackageManager) di-render ulang ke satu plate squircle seragam
 * dengan isi 70% dari ukuran plate, lalu hasilnya di-cache ke disk.
 * Tidak ada jalur di UI yang menampilkan ikon mentah dari PackageManager.
 */
interface IconEngine {

    /**
     * Menghitung setiap pembatalan cache ikon. Naik saat icon pack diganti
     * atau cache dibatalkan; UI memakai nilai ini sebagai kunci muat ulang
     * ikon agar pergantian pack langsung terlihat tanpa restart aplikasi.
     */
    val iconGeneration: StateFlow<Long>

    /**
     * Memuat ikon aplikasi yang sudah dinormalisasi ke plate squircle.
     *
     * @param packageName package name aplikasi.
     * @param componentName komponen launcher activity aplikasi.
     * @param versionCode versionCode aplikasi, dipakai sebagai bagian dari kunci cache
     * sehingga ikon di-render ulang setelah aplikasi di-update.
     * @param sizePx ukuran sisi bitmap hasil dalam piksel.
     * @return bitmap persegi [sizePx] x [sizePx] berisi plate squircle beserta ikon.
     * Tidak pernah melempar: bila semua sumber ikon gagal, yang dikembalikan
     * adalah plate squircle berisi ikon aplikasi sistem bawaan.
     */
    suspend fun loadIcon(
        packageName: String,
        componentName: ComponentName,
        versionCode: Long,
        sizePx: Int
    ): Bitmap

    /**
     * Mengganti icon pack global yang aktif. Hanya satu pack yang aktif
     * dalam satu waktu. Nilai null berarti tidak ada pack aktif dan semua
     * ikon diambil dari PackageManager lalu dinormalisasi.
     * Memanggil fungsi ini dengan pack yang BERBEDA membatalkan seluruh
     * isi cache ikon; memanggilnya dengan pack yang sama dengan yang
     * aktif (termasuk penerapan ulang pack tersimpan saat proses restart)
     * tidak melakukan apa-apa, supaya cache disk tidak terhapus di setiap
     * cold start.
     */
    fun setIconPack(packageName: String?)

    /**
     * Membatalkan entri cache untuk satu aplikasi. Implementasi saat ini
     * membatalkan seluruh isi cache karena kunci cache adalah hash satu arah
     * yang tidak bisa diurai balik per package; operasi ini jarang terjadi
     * (saat aplikasi di-update atau di-uninstall) sehingga biaya
     * render ulang penuh dapat diterima.
     */
    fun invalidate(packageName: String)

    /**
     * Membatalkan seluruh isi cache ikon: menaikkan [iconGeneration]
     * (UI me-render ulang ikon yang tampil) dan mengosongkan cache
     * memori. Cache disk SENGAJA tidak dihapus: kuncinya sudah memuat
     * pack + versionCode + versi render, jadi entri lama tidak pernah
     * kena-hit; file basi terhapus sendiri oleh trim saat cache melewati
     * batas. Menghapus disk di sini memaksa render ulang semua ikon
     * saat drawer pertama dibuka setelah ganti pack / restart proses.
     */
    fun invalidateAll()
}
