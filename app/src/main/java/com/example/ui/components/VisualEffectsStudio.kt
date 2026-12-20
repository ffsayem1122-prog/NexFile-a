package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.VisualEffectType
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VisualEffectCanvas(
    effectType: VisualEffectType,
    isPlaying: Boolean,
    brandLabel: String = "NexFileO",
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "visualizer_fx")
    val animPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fx_phase"
    )
    val beatPulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beat_pulse"
    )
    val energy = if (isPlaying) 0.55f + 0.45f * beatPulse else 0.14f
    val primary = NeonCyan
    val secondary = CyberEmerald
    val accent = ElectricViolet

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val minDim = minOf(w, h)
            val baseR = minDim * 0.25f

            when (effectType) {
                VisualEffectType.BEAT_RING -> {
                    // 1. Hologram Beat Ring — 64 radial beat pillars + hologram arcs + shockwave
                    val shockR = baseR * (1.05f + 0.45f * beatPulse * if (isPlaying) 1f else 0.2f)
                    drawCircle(
                        color = primary.copy(alpha = (1f - beatPulse) * if (isPlaying) 0.38f else 0.08f),
                        radius = shockR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 3f)
                    )
                    // Outer rotating hologram arcs
                    rotate(degrees = animPhase * (180f / PI.toFloat()), pivot = Offset(cx, cy)) {
                        drawArc(
                            brush = Brush.sweepGradient(listOf(primary, secondary, Color.Transparent, primary)),
                            startAngle = 0f,
                            sweepAngle = 210f,
                            useCenter = false,
                            topLeft = Offset(cx - baseR * 1.48f, cy - baseR * 1.48f),
                            size = Size(baseR * 2.96f, baseR * 2.96f),
                            style = Stroke(width = 4f, cap = StrokeCap.Round)
                        )
                    }
                    // 64 radial beat pillars
                    val bars = 64
                    for (i in 0 until bars) {
                        val angle = (i.toFloat() / bars) * (PI * 2).toFloat()
                        val wave = abs(sin(angle * 4f + animPhase * 2f) * cos(angle * 2f - animPhase))
                        val barLen = (12f + wave * minDim * 0.16f * energy)
                        val start = Offset(
                            cx + cos(angle) * (baseR * 1.02f),
                            cy + sin(angle) * (baseR * 1.02f)
                        )
                        val end = Offset(
                            cx + cos(angle) * (baseR * 1.02f + barLen),
                            cy + sin(angle) * (baseR * 1.02f + barLen)
                        )
                        drawLine(
                            color = if (i % 2 == 0) primary else secondary,
                            start = start,
                            end = end,
                            strokeWidth = 4.5f,
                            cap = StrokeCap.Round
                        )
                    }
                    // Glowing core disc
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primary.copy(alpha = 0.28f * energy), Color(0xCC0A1826)),
                            center = Offset(cx, cy),
                            radius = baseR
                        ),
                        radius = baseR * (0.94f + 0.06f * energy),
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        brush = Brush.linearGradient(listOf(primary, secondary)),
                        radius = baseR * (0.94f + 0.06f * energy),
                        center = Offset(cx, cy),
                        style = Stroke(width = 3.5f)
                    )
                }

                VisualEffectType.NEON_PULSE -> {
                    // 2. Neon Dual Pulse — 3-zone bars + dual ring + sparks
                    val rings = listOf(1.1f, 1.32f, 1.54f)
                    rings.forEachIndexed { idx, mul ->
                        drawCircle(
                            color = when (idx) {
                                0 -> primary
                                1 -> secondary
                                else -> accent
                            }.copy(alpha = 0.22f + 0.22f * energy),
                            radius = baseR * mul * (0.95f + 0.08f * energy),
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.8f)
                        )
                    }
                    val bars = 48
                    for (i in 0 until bars) {
                        val angle = (i.toFloat() / bars) * (PI * 2).toFloat() + animPhase * 0.4f
                        val amp = abs(sin(i * 0.55f + animPhase * 3f)) * energy
                        val len = 10f + amp * minDim * 0.14f
                        val color = when (i % 3) {
                            0 -> primary
                            1 -> secondary
                            else -> accent
                        }
                        drawLine(
                            color = color,
                            start = Offset(cx + cos(angle) * baseR, cy + sin(angle) * baseR),
                            end = Offset(cx + cos(angle) * (baseR + len), cy + sin(angle) * (baseR + len)),
                            strokeWidth = 6f,
                            cap = StrokeCap.Round
                        )
                    }
                    // Sparks
                    for (s in 0 until 18) {
                        val a = s * 0.35f - animPhase * 1.4f
                        val dist = baseR * (1.2f + 0.42f * ((beatPulse + s * 0.13f) % 1f))
                        drawCircle(
                            color = if (s % 2 == 0) secondary else primary,
                            radius = 3.5f,
                            center = Offset(cx + cos(a) * dist, cy + sin(a) * dist)
                        )
                    }
                    drawCircle(
                        color = Color(0xD90A1422),
                        radius = baseR * 0.92f,
                        center = Offset(cx, cy)
                    )
                }

                VisualEffectType.AURORA_GLASS -> {
                    // 3. Aurora Glass Wave — frosted core + dual sine halo + floating orbs
                    for (o in 0 until 8) {
                        val a = animPhase + o * (PI * 2 / 8).toFloat()
                        val ox = cx + cos(a) * (baseR * 1.55f)
                        val oy = cy + sin(a * 1.4f) * (baseR * 0.95f)
                        val oc = if (o % 2 == 0) primary else accent
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(oc.copy(alpha = 0.42f * energy), Color.Transparent),
                                center = Offset(ox, oy),
                                radius = 44f
                            ),
                            radius = 44f,
                            center = Offset(ox, oy)
                        )
                    }
                    val path1 = Path()
                    val path2 = Path()
                    val steps = 90
                    for (i in 0..steps) {
                        val x = (i.toFloat() / steps) * w
                        val norm = (i.toFloat() / steps) * (PI * 2).toFloat()
                        val y1 = cy + sin(norm * 2f + animPhase * 2f) * minDim * 0.12f * energy
                        val y2 = cy + cos(norm * 3f - animPhase * 1.5f) * minDim * 0.09f * energy
                        if (i == 0) {
                            path1.moveTo(x, y1)
                            path2.moveTo(x, y2)
                        } else {
                            path1.lineTo(x, y1)
                            path2.lineTo(x, y2)
                        }
                    }
                    drawPath(path1, brush = Brush.horizontalGradient(listOf(primary, secondary, accent)), style = Stroke(6f, cap = StrokeCap.Round))
                    drawPath(path2, brush = Brush.horizontalGradient(listOf(accent, primary, secondary)), style = Stroke(4f, cap = StrokeCap.Round))
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(primary.copy(alpha = 0.25f), Color(0x88102030)),
                            center = Offset(cx, cy),
                            radius = baseR * 0.96f
                        ),
                        radius = baseR * 0.96f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.22f),
                        radius = baseR * 0.96f,
                        center = Offset(cx, cy),
                        style = Stroke(2f)
                    )
                }

                VisualEffectType.CYBER_WAVE_3D -> {
                    // 4. CyberWave 3D Spectrum — tilted elliptical orbit + 36 vertical bars
                    val rx = minDim * 0.36f
                    val ry = minDim * 0.15f
                    drawOval(
                        color = primary.copy(alpha = 0.38f),
                        topLeft = Offset(cx - rx, cy - ry + 26f),
                        size = Size(rx * 2f, ry * 2f),
                        style = Stroke(3.5f)
                    )
                    val bars = 36
                    for (i in 0 until bars) {
                        val angle = (i.toFloat() / bars) * (PI * 2).toFloat() + animPhase
                        val bx = cx + cos(angle) * rx
                        val by = cy + sin(angle) * ry + 26f
                        val depth = (sin(angle) + 1f) / 2f
                        val barH = (16f + abs(sin(i * 0.7f + animPhase * 3f)) * minDim * 0.24f * energy) * (0.6f + 0.5f * depth)
                        drawLine(
                            brush = Brush.verticalGradient(
                                listOf(secondary, primary, accent),
                                startY = by - barH,
                                endY = by
                            ),
                            start = Offset(bx, by),
                            end = Offset(bx, by - barH),
                            strokeWidth = 6f + depth * 3f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                VisualEffectType.AURORA_RIBBON -> {
                    // 5. Aurora Wave Ribbon — flowing multi-layered glowing ribbons
                    for (layer in 0 until 4) {
                        val p = Path()
                        val alpha = 0.85f - layer * 0.18f
                        val amp = (0.14f - layer * 0.02f) * minDim * energy
                        val freq = 1.6f + layer * 0.5f
                        for (i in 0..80) {
                            val t = i / 80f
                            val x = t * w
                            val y = cy + sin(t * PI.toFloat() * 2f * freq + animPhase * (1.2f + layer * 0.3f)) * amp
                            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                        }
                        drawPath(
                            path = p,
                            brush = Brush.horizontalGradient(
                                listOf(
                                    primary.copy(alpha = alpha),
                                    secondary.copy(alpha = alpha),
                                    accent.copy(alpha = alpha)
                                )
                            ),
                            style = Stroke(width = 10f - layer * 1.5f, cap = StrokeCap.Round)
                        )
                    }
                    for (k in 0 until 14) {
                        val sx = ((k * 0.075f + animPhase * 0.06f) % 1f) * w
                        val sy = cy + sin(animPhase * 2f + k) * minDim * 0.22f
                        drawCircle(
                            color = if (k % 2 == 0) secondary else primary,
                            radius = 3.5f,
                            center = Offset(sx, sy)
                        )
                    }
                }

                VisualEffectType.LASER_EQ_GRID -> {
                    // 6. Laser EQ Grid — perspective floor grid + peak-hold neon columns
                    val gridTop = cy + minDim * 0.16f
                    val cols = 14
                    val colW = (w * 0.86f) / cols
                    val startX = w * 0.07f
                    // Perspective floor lines
                    for (i in 0..6) {
                        val gy = gridTop + (h - gridTop) * (i / 6f)
                        drawLine(
                            color = primary.copy(alpha = 0.16f),
                            start = Offset(0f, gy),
                            end = Offset(w, gy),
                            strokeWidth = 1.5f
                        )
                    }
                    for (c in 0 until cols) {
                        val amp = abs(sin(c * 0.65f + animPhase * 3.2f) * cos(c * 0.3f - animPhase)) * energy
                        val barH = (20f + amp * minDim * 0.42f).coerceAtMost(gridTop - 16f)
                        val bx = startX + c * colW + 4f
                        val bw = colW - 8f
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(secondary, primary, accent.copy(alpha = 0.7f)),
                                startY = gridTop - barH,
                                endY = gridTop
                            ),
                            topLeft = Offset(bx, gridTop - barH),
                            size = Size(bw, barH),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                        // Peak-hold cap
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(bx, (gridTop - barH - 12f).coerceAtLeast(8f)),
                            size = Size(bw, 5f),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    }
                }
            }
        }

        if (effectType == VisualEffectType.BEAT_RING ||
            effectType == VisualEffectType.NEON_PULSE ||
            effectType == VisualEffectType.AURORA_GLASS
        ) {
            Text(
                text = brandLabel,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = NeonCyan,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}
