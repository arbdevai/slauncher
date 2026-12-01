package com.arbdevai.slauncher.core.icons

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import dagger.hilt.android.qualifiers.ApplicationContext
import org.xmlpull.v1.XmlPullParser
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Membaca icon pack yang terinstal dan mengambil drawable pengganti dari
 * satu pack untuk satu komponen aplikasi.
 *
 * Format yang didukung adalah format icon pack standar (ADW / Launcher3):
 * pack mendeklarasikan intent `org.adw.launcher.THEMES` (dengan fallback
 * `com.anddoes.launcher.THEME`) dan memetakan komponen ke nama drawable
 * di `res/xml/appfilter.xml` lewat elemen:
 * `<item component="ComponentInfo{com.contoh/com.contoh.AppActivity}" drawable="nama_ikon" />`.
 *
 * Semua kegagalan (pack tidak ada, appfilter.xml hilang, drawable tidak
 * ditemukan) mengembalikan null atau daftar kosong, tidak pernah melempar.
 */
@Singleton
class IconPackRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val packageManager: PackageManager
        get() = context.packageManager

    /**
     * Daftar semua icon pack yang terinstal, diurutkan berdasarkan label.
     * Pack dikenali dari intent filter tema launcher standar.
     */
    fun listInstalledIconPacks(): List<IconPackInfo> {
        val seen = LinkedHashSet<String>()
        val packs = mutableListOf<IconPackInfo>()
        val themeIntents = listOf(
            Intent("org.adw.launcher.THEMES"),
            Intent("com.anddoes.launcher.THEME")
        )
        for (intent in themeIntents) {
            val resolved = try {
                packageManager.queryIntentActivities(intent, 0)
            } catch (e: Exception) {
                continue
            }
            for (info in resolved) {
                val packageName = info.activityInfo.packageName
                if (!seen.add(packageName)) continue
                val label = try {
                    info.loadLabel(packageManager).toString()
                } catch (e: Exception) {
                    packageName
                }
                packs.add(IconPackInfo(packageName = packageName, label = label))
            }
        }
        return packs.sortedBy { it.label }
    }

    /**
     * Mengambil drawable pengganti dari [packPackage] untuk [component].
     * Mengembalikan null bila pack tidak menyediakan ikon untuk komponen
     * ini, atau bila ada kegagalan apa pun saat membaca pack.
     */
    fun getPackDrawable(packPackage: String, component: ComponentName): Drawable? {
        return try {
            val resources = packageManager.getResourcesForApplication(packPackage)
            val drawableName = findDrawableName(resources, packPackage, component)
                ?: return null
            val drawableId = resources.getIdentifier(drawableName, "drawable", packPackage)
            if (drawableId == 0) return null
            val density = context.resources.displayMetrics.densityDpi
            resources.getDrawableForDensity(drawableId, density, null)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Memindai appfilter.xml milik pack dan mencari nama drawable untuk
     * [component]. Atribut component dibandingkan setelah dinormalisasi:
     * prefix `ComponentInfo{...}` dilepas dan nama class relatif yang
     * diawali titik dilengkapi dengan package name.
     */
    private fun findDrawableName(
        resources: Resources,
        packPackage: String,
        component: ComponentName
    ): String? {
        val xmlId = resources.getIdentifier("appfilter", "xml", packPackage)
        if (xmlId == 0) return null
        val parser = try {
            resources.getXml(xmlId)
        } catch (e: Exception) {
            return null
        }
        try {
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG && parser.name == "item") {
                    val componentValue = parser.getAttributeValue(null, "component")
                    val drawableName = parser.getAttributeValue(null, "drawable")
                    if (componentValue != null && drawableName != null) {
                        val itemComponent = parseComponentInfo(componentValue)
                        if (itemComponent != null && itemComponent == component) {
                            return drawableName
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (e: Exception) {
            return null
        } finally {
            try {
                parser.close()
            } catch (e: Exception) {
                // Parser sudah tertutup atau tidak bisa ditutup; abaikan.
            }
        }
        return null
    }

    /**
     * Mengurai nilai atribut component dari appfilter.xml menjadi
     * [ComponentName]. Menerima bentuk `ComponentInfo{paket/aktivitas}`
     * maupun `paket/aktivitas` polos.
     */
    private fun parseComponentInfo(value: String): ComponentName? {
        val trimmed = value.trim()
        val inner = when {
            trimmed.startsWith("ComponentInfo{") && trimmed.endsWith("}") ->
                trimmed.removePrefix("ComponentInfo{").removeSuffix("}")
            else -> trimmed
        }
        val slash = inner.indexOf('/')
        if (slash <= 0 || slash == inner.length - 1) return null
        val packageName = inner.substring(0, slash)
        var className = inner.substring(slash + 1)
        if (className.startsWith(".")) {
            className = packageName + className
        }
        return try {
            ComponentName(packageName, className)
        } catch (e: Exception) {
            null
        }
    }
}
