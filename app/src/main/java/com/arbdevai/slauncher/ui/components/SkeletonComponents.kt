package com.arbdevai.slauncher.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

/**
 * Reusable shimmer modifier for skeleton screens in Jetpack Compose.
 * v1.1.5 Bagian 2/2: dulu sapuan gradien linear bergerak (Brush) —
 * itu gradien visual, jadi diganti PULSE SOLID: satu warna solid yang
 * berdenyut halus antara warna dasar dan warna sorot (tanpa kuas
 * gradien apa pun). Tetap animasi loading, bukan spinner dan bukan
 * gambar diam — sesuai aturan skill (skeleton, bukan spinner).
 *
 * v1.4.3: [animated] = false mematikan denyut — skeleton jadi kotak
 * solid statis tanpa infiniteTransition sama sekali. Dipakai gerbang
 * grid drawer selama slide buka 300ms (lihat DrawerScreen): 30
 * SkeletonBox beranimasi masing-masing menjalankan
 * rememberInfiniteTransition sendiri = 30 animasi per frame selama
 * slide; skeleton statis menghilangkan semua kerja itu, gerak slide
 * sendiri sudah memberi sinyal visual, dan layout-nya identik
 * dengan skeleton beranimasi sehingga tidak ada lompatan saat grid
 * tampil. Cabang loading (cold start) tetap beranimasi (default).
 */
fun Modifier.shimmerEffect(
    shape: Shape = RoundedCornerShape(8.dp),
    durationMillis: Int = 1100,
    animated: Boolean = true
): Modifier = composed {
    // Warna shimmer netral sejati (true neutral, tanpa tint hangat):
    // selaras dengan plate ikon solid dan permukaan solid lainnya.
    val isDark = MaterialTheme.colorScheme.surface.run { (red * 0.299 + green * 0.587 + blue * 0.114) < 0.5 }
    val baseColor = if (isDark) Color(0xFF232323) else Color(0xFFF0F0F0)
    val highlightColor = if (isDark) Color(0xFF3A3A3A) else Color(0xFFFFFFFF)

    // v1.4.3: skeleton statis — keluar sebelum rememberInfiniteTransition
    // supaya tidak ada animasi/korutin yang dibuat sama sekali.
    if (!animated) {
        return@composed clip(shape).background(baseColor)
    }

    val transition = rememberInfiniteTransition(label = "shimmerTransition")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmerPulse"
    )

    clip(shape).background(lerp(baseColor, highlightColor, pulse))
}

@Composable
fun SkeletonBox(
    modifier: Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
    animated: Boolean = true
) {
    Box(modifier = modifier.shimmerEffect(shape, animated = animated))
}
