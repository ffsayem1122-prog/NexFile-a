package com.example.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.example.data.DisplayMode
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun NexAmbientBackground(
    displayMode: DisplayMode,
    customBgUri: String?,
    modifier: Modifier = Modifier
) {
    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val context = LocalContext.current

    var customBitmap by remember(customBgUri) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    LaunchedEffect(customBgUri, displayMode) {
        if (displayMode == DisplayMode.CUSTOM_BG && !customBgUri.isNullOrBlank()) {
            customBitmap = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(Uri.parse(customBgUri))?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                } catch (_: Exception) {
                    null
                }
            }
        } else {
            customBitmap = null
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "ambient_bg")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Box(modifier = modifier.fillMaxSize().background(bg)) {
        if (displayMode == DisplayMode.CUSTOM_BG && customBitmap != null) {
            Image(
                bitmap = customBitmap!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xCC070C14),
                                Color(0xB3070C14),
                                Color(0xE6070C14)
                            )
                        )
                    )
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                when (displayMode) {
                    DisplayMode.DARK_CLEAN -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(primary.copy(alpha = 0.06f), Color.Transparent),
                                center = Offset(w * 0.2f, h * 0.1f),
                                radius = w * 0.8f
                            ),
                            center = Offset(w * 0.2f, h * 0.1f),
                            radius = w * 0.8f
                        )
                    }

                    DisplayMode.AURORA_3D -> {
                        // Perspective neon horizon grid
                        val horizonY = h * 0.62f
                        val gridColor = NeonCyan.copy(alpha = 0.14f)
                        for (i in -6..6) {
                            drawLine(
                                color = gridColor,
                                start = Offset(w * 0.5f + i * w * 0.03f, horizonY),
                                end = Offset(w * 0.5f + i * w * 0.22f, h),
                                strokeWidth = 1.5f
                            )
                        }
                        val scroll = (phase / (Math.PI * 2).toFloat())
                        for (j in 0..8) {
                            val t = ((j / 8f) + scroll) % 1f
                            val y = horizonY + (h - horizonY) * (t * t)
                            drawLine(
                                color = CyberEmerald.copy(alpha = 0.04f + 0.16f * t),
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = 1.2f
                            )
                        }
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(NeonCyan.copy(alpha = 0.20f), Color.Transparent),
                                center = Offset(w * 0.5f, horizonY),
                                radius = w * 0.65f
                            ),
                            center = Offset(w * 0.5f, horizonY),
                            radius = w * 0.65f
                        )
                    }

                    DisplayMode.BUTTERFLY_3D -> {
                        // Floating neon luminous orbs drifting gracefully
                        val orbColors = listOf(NeonCyan, CyberEmerald, ElectricViolet)
                        for (i in 0 until 12) {
                            val angle = phase + i * 0.62f
                            val x = w * (0.12f + ((i * 37) % 80) / 100f) + cos(angle) * 44f
                            val y = h * (0.08f + ((i * 53) % 85) / 100f) + sin(angle * 1.3f) * 58f
                            val r = 24f + (i % 4) * 20f
                            val c = orbColors[i % orbColors.size]
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(c.copy(alpha = 0.20f), Color.Transparent),
                                    center = Offset(x, y),
                                    radius = r * 2.2f
                                ),
                                center = Offset(x, y),
                                radius = r * 2.2f
                            )
                            drawCircle(
                                color = c.copy(alpha = 0.55f),
                                center = Offset(x, y),
                                radius = 4f + (i % 3) * 2f
                            )
                        }
                    }

                    else -> {
                        // Signature NexFileO Default / Auto Ambient Neon Glass Glow
                        val cx1 = w * (0.20f + 0.08f * sin(phase))
                        val cy1 = h * 0.14f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(primary.copy(alpha = 0.18f), Color.Transparent),
                                center = Offset(cx1, cy1),
                                radius = w * 0.72f
                            ),
                            center = Offset(cx1, cy1),
                            radius = w * 0.72f
                        )
                        val cx2 = w * (0.85f + 0.06f * cos(phase))
                        val cy2 = h * 0.78f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(secondary.copy(alpha = 0.12f), Color.Transparent),
                                center = Offset(cx2, cy2),
                                radius = w * 0.65f
                            ),
                            center = Offset(cx2, cy2),
                            radius = w * 0.65f
                        )
                    }
                }
            }
        }
    }
}
