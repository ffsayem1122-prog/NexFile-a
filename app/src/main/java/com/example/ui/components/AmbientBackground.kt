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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.example.data.DisplayMode
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private data class SwayLeafSpec(
    val offsetX: Float,
    val offsetY: Float,
    val rx: Float,
    val ry: Float,
    val phase: Float,
    val color: Color
)

private data class ButterflySpec(
    val baseX: Float,
    val baseY: Float,
    val ampX: Float,
    val ampY: Float,
    val phase: Float,
    val flapSpeed: Float,
    val scaleFactor: Float,
    val outerColor: Color,
    val innerColor: Color,
    val spotColor: Color
)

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

    val treeLeaves = remember {
        listOf(
            SwayLeafSpec(0.18f, 0.34f, 34f, 18f, 0.2f, Color(0xFF1F9D68)),
            SwayLeafSpec(0.26f, 0.29f, 38f, 20f, 1.1f, Color(0xFF00C9A7)),
            SwayLeafSpec(0.35f, 0.26f, 32f, 17f, 2.0f, Color(0xFF39D98A)),
            SwayLeafSpec(0.30f, 0.40f, 36f, 19f, 2.8f, Color(0xFF188C5E)),
            SwayLeafSpec(0.42f, 0.37f, 34f, 18f, 3.6f, Color(0xFF00F5D4)),
            SwayLeafSpec(0.46f, 0.45f, 28f, 16f, 4.4f, Color(0xFF39FF14)),
            SwayLeafSpec(0.22f, 0.48f, 30f, 16f, 5.1f, Color(0xFF167C56)),
            SwayLeafSpec(0.38f, 0.49f, 32f, 17f, 0.8f, Color(0xFF28B87E)),
            SwayLeafSpec(0.14f, 0.42f, 28f, 15f, 1.9f, Color(0xFF00B8A9))
        )
    }

    val butterflies = remember {
        listOf(
            ButterflySpec(0.28f, 0.31f, 0.14f, 0.06f, 0.0f, 7.0f, 1.05f, Color(0xCC00F5D4), Color(0xCC7C4DFF), Color(0xFFFFFFFF)),
            ButterflySpec(0.68f, 0.24f, 0.16f, 0.08f, 1.8f, 8.5f, 0.90f, Color(0xCC39FF14), Color(0xCC00BFA5), Color(0xFFF4FAFF)),
            ButterflySpec(0.55f, 0.52f, 0.18f, 0.09f, 3.4f, 6.2f, 1.15f, Color(0xCCFF6EC7), Color(0xCC00F5D4), Color(0xFFFFFFFF)),
            ButterflySpec(0.78f, 0.64f, 0.12f, 0.07f, 4.8f, 9.0f, 0.82f, Color(0xCCFFD54F), Color(0xCCFF6E40), Color(0xFFFFFFFF)),
            ButterflySpec(0.34f, 0.62f, 0.15f, 0.08f, 2.5f, 7.6f, 0.78f, Color(0xCC40C4FF), Color(0xCC00F5D4), Color(0xFFFFFFFF))
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "ambient_bg")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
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
                            colors = listOf(Color(0xC0070C14), Color(0xAA070C14), Color(0xDE070C14))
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
                        // Living Curved Tree from left edge + swaying leaves + falling nature particles
                        drawAmbientGlow(w, h, primary, secondary, phase)
                        drawCurvedTreeWithLeaves(w, h, phase, treeLeaves)
                        // Falling glowing nature particles
                        for (i in 0 until 16) {
                            val drift = ((phase / (PI * 2).toFloat()) + i * 0.07f) % 1f
                            val px = w * ((i * 29 + 11) % 92) / 100f + sin(phase * 2f + i) * 24f
                            val py = h * drift
                            drawCircle(
                                color = if (i % 2 == 0) NeonCyan.copy(alpha = 0.45f) else CyberEmerald.copy(alpha = 0.4f),
                                radius = 3.5f + (i % 3) * 1.6f,
                                center = Offset(px, py)
                            )
                        }
                    }

                    DisplayMode.BUTTERFLY_3D -> {
                        // Living Curved Tree + Animated Flapping Cubic-Bezier Butterflies
                        drawAmbientGlow(w, h, primary, ElectricViolet, phase)
                        drawCurvedTreeWithLeaves(w, h, phase, treeLeaves)
                        butterflies.forEach { bf ->
                            val bx = w * (bf.baseX + bf.ampX * sin(phase + bf.phase))
                            val by = h * (bf.baseY + bf.ampY * cos(phase * 1.5f + bf.phase))
                            val flap = 0.24f + 0.76f * abs(cos(phase * bf.flapSpeed + bf.phase))
                            val tilt = sin(phase + bf.phase) * 18f
                            drawAnimatedButterfly(bx, by, flap, tilt, bf.scaleFactor, bf.outerColor, bf.innerColor, bf.spotColor)
                        }
                    }

                    else -> {
                        drawAmbientGlow(w, h, primary, secondary, phase)
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawAmbientGlow(w: Float, h: Float, primary: Color, secondary: Color, phase: Float) {
    val cx1 = w * (0.20f + 0.08f * sin(phase))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(primary.copy(alpha = 0.18f), Color.Transparent),
            center = Offset(cx1, h * 0.14f),
            radius = w * 0.72f
        ),
        center = Offset(cx1, h * 0.14f),
        radius = w * 0.72f
    )
    val cx2 = w * (0.85f + 0.06f * cos(phase))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(secondary.copy(alpha = 0.13f), Color.Transparent),
            center = Offset(cx2, h * 0.78f),
            radius = w * 0.65f
        ),
        center = Offset(cx2, h * 0.78f),
        radius = w * 0.65f
    )
}

private fun DrawScope.drawCurvedTreeWithLeaves(
    w: Float,
    h: Float,
    phase: Float,
    leaves: List<SwayLeafSpec>
) {
    val sway = sin(phase) * 16f
    val trunkPath = Path().apply {
        moveTo(-36f, h * 0.74f)
        quadraticTo(w * 0.22f + sway * 0.5f, h * 0.56f, w * 0.44f + sway, h * 0.36f)
    }
    drawPath(trunkPath, color = Color(0x904E3422), style = Stroke(width = 42f, cap = StrokeCap.Round))
    drawPath(trunkPath, color = Color(0x787F5539), style = Stroke(width = 18f, cap = StrokeCap.Round))

    // Secondary branches
    drawLine(
        color = Color(0x884E3422),
        start = Offset(w * 0.16f, h * 0.60f),
        end = Offset(w * 0.25f + sway, h * 0.31f),
        strokeWidth = 18f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0x884E3422),
        start = Offset(w * 0.26f, h * 0.49f),
        end = Offset(w * 0.43f + sway, h * 0.45f),
        strokeWidth = 14f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0x785C402A),
        start = Offset(w * 0.25f + sway * 0.6f, h * 0.42f),
        end = Offset(w * 0.36f + sway, h * 0.26f),
        strokeWidth = 10f,
        cap = StrokeCap.Round
    )

    // Swaying leaves
    leaves.forEach { leaf ->
        val lx = w * leaf.offsetX + sin(phase * 1.3f + leaf.phase) * 10f
        val ly = h * leaf.offsetY + cos(phase * 1.1f + leaf.phase) * 6f
        val angle = -22f + sin(phase + leaf.phase) * 10f
        translate(left = lx, top = ly) {
            rotate(degrees = angle, pivot = Offset.Zero) {
                val leafPath = Path().apply {
                    moveTo(-leaf.rx, 0f)
                    quadraticTo(0f, -leaf.ry, leaf.rx, 0f)
                    quadraticTo(0f, leaf.ry, -leaf.rx, 0f)
                    close()
                }
                drawPath(leafPath, color = leaf.color.copy(alpha = 0.62f))
            }
        }
    }
}

private fun DrawScope.drawAnimatedButterfly(
    x: Float,
    y: Float,
    flap: Float,
    tiltDeg: Float,
    scaleFactor: Float,
    outerColor: Color,
    innerColor: Color,
    spotColor: Color
) {
    val s = 26f * scaleFactor
    translate(left = x, top = y) {
        rotate(degrees = tiltDeg, pivot = Offset.Zero) {
            // Left Wing
            scale(scaleX = flap, scaleY = 1f, pivot = Offset.Zero) {
                val leftWing = Path().apply {
                    moveTo(0f, -s * 0.1f)
                    cubicTo(-s * 1.25f, -s * 1.15f, -s * 1.3f, s * 0.2f, 0f, s * 0.18f)
                    cubicTo(-s * 0.95f, s * 0.35f, -s * 0.75f, s * 1.05f, 0f, s * 0.55f)
                    close()
                }
                drawPath(leftWing, color = outerColor)
                drawCircle(color = innerColor, radius = s * 0.24f, center = Offset(-s * 0.55f, -s * 0.32f))
                drawCircle(color = spotColor, radius = s * 0.08f, center = Offset(-s * 0.78f, -s * 0.45f))
                drawCircle(color = spotColor, radius = s * 0.08f, center = Offset(-s * 0.48f, s * 0.42f))
            }
            // Right Wing
            scale(scaleX = flap, scaleY = 1f, pivot = Offset.Zero) {
                val rightWing = Path().apply {
                    moveTo(0f, -s * 0.1f)
                    cubicTo(s * 1.25f, -s * 1.15f, s * 1.3f, s * 0.2f, 0f, s * 0.18f)
                    cubicTo(s * 0.95f, s * 0.35f, s * 0.75f, s * 1.05f, 0f, s * 0.55f)
                    close()
                }
                drawPath(rightWing, color = outerColor)
                drawCircle(color = innerColor, radius = s * 0.24f, center = Offset(s * 0.55f, -s * 0.32f))
                drawCircle(color = spotColor, radius = s * 0.08f, center = Offset(s * 0.78f, -s * 0.45f))
                drawCircle(color = spotColor, radius = s * 0.08f, center = Offset(s * 0.48f, s * 0.42f))
            }
            // Body
            drawLine(
                color = Color(0xFF102030),
                start = Offset(0f, -s * 0.35f),
                end = Offset(0f, s * 0.58f),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
        }
    }
}
