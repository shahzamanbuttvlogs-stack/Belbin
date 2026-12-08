package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TeamRole
import com.example.ui.AppVisualTheme
import com.example.ui.theme.CyberAmberTertiary
import com.example.ui.theme.CyberCyanGlow
import com.example.ui.theme.CyberCyanPrimary
import com.example.ui.theme.CyberEmeraldSecondary
import com.example.ui.theme.CyberHudElevated
import com.example.ui.theme.CyberHudGridLine
import com.example.ui.theme.CyberHudSurface
import com.example.ui.theme.CyberObsidianBg
import com.example.ui.theme.CyberOutline
import com.example.ui.theme.CyberTerminateDark
import com.example.ui.theme.CyberTerminateRed
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

fun chamferedHudShape(cutSize: Dp = 12.dp): Shape = GenericShape { size, _ ->
    val cut = (size.minDimension * 0.18f).coerceAtMost(cutSize.value * 3f)
    moveTo(cut, 0f)
    lineTo(size.width - cut, 0f)
    lineTo(size.width, cut)
    lineTo(size.width, size.height - cut)
    lineTo(size.width - cut, size.height)
    lineTo(cut, size.height)
    lineTo(0f, size.height - cut)
    lineTo(0f, cut)
    close()
}

private data class HologramParticle(
    val nx: Float,
    val ny: Float,
    val radiusFactor: Float,
    val phaseOffset: Float,
    val brightness: Float,
    val isCore: Boolean
)

private fun buildHologramParticles(): List<HologramParticle> {
    val rng = Random(42091)
    val list = ArrayList<HologramParticle>(480)

    fun addRegion(count: Int, generator: () -> Pair<Float, Float>, isCore: Boolean) {
        repeat(count) {
            val (px, py) = generator()
            list.add(
                HologramParticle(
                    nx = px.coerceIn(0.06f, 0.94f),
                    ny = py.coerceIn(0.06f, 0.96f),
                    radiusFactor = if (isCore) 0.8f + rng.nextFloat() * 1.4f else 0.5f + rng.nextFloat() * 1.0f,
                    phaseOffset = rng.nextFloat() * (2f * PI.toFloat()),
                    brightness = if (isCore) 0.55f + rng.nextFloat() * 0.45f else 0.25f + rng.nextFloat() * 0.45f,
                    isCore = isCore
                )
            )
        }
    }

    // Head oval silhouette (center 0.50, 0.36)
    addRegion(185, {
        val angle = rng.nextFloat() * (2f * PI.toFloat())
        val r = sqrt(rng.nextFloat())
        val rx = 0.145f * r
        val ry = 0.205f * r
        val x = 0.50f + cos(angle) * rx
        val y = 0.35f + sin(angle) * ry
        x to y
    }, isCore = true)

    // Bright cranial crown / face feature highlights (eyes, nose bridge, brow)
    addRegion(75, {
        val angle = rng.nextFloat() * (2f * PI.toFloat())
        val r = 0.45f + rng.nextFloat() * 0.55f
        val x = 0.50f + cos(angle) * 0.125f * r
        val y = 0.33f + sin(angle) * 0.165f * r
        x to y
    }, isCore = true)

    // Neck column
    addRegion(45, {
        val x = 0.44f + rng.nextFloat() * 0.12f
        val y = 0.52f + rng.nextFloat() * 0.13f
        x to y
    }, isCore = true)

    // Shoulders & upper torso dome
    addRegion(130, {
        val t = (rng.nextFloat() - 0.5f) * 2f // -1..1
        val x = 0.50f + t * 0.34f
        val shoulderCurve = 0.63f + (t * t) * 0.13f
        val y = shoulderCurve + rng.nextFloat() * 0.24f
        x to y
    }, isCore = true)

    // Atmospheric holographic aura / particle dispersion sparks
    addRegion(65, {
        val angle = rng.nextFloat() * (2f * PI.toFloat())
        val dist = 0.20f + rng.nextFloat() * 0.26f
        val x = 0.50f + cos(angle) * dist
        val y = 0.46f + sin(angle) * (dist * 1.15f)
        x to y
    }, isCore = false)

    return list
}

@Composable
fun HolographicParticleCore(
    accentColor: Color,
    isSpeaking: Boolean,
    isThinking: Boolean,
    isBossRecording: Boolean,
    amplitude: Float,
    statusText: String,
    modifier: Modifier = Modifier,
    actionButtonRow: (@Composable () -> Unit)? = null
) {
    val particles = remember { buildHologramParticles() }
    val infiniteTransition = rememberInfiniteTransition(label = "hud_core_anim")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particle_phase"
    )
    val scanline by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scanline"
    )

    val effectiveColor = when {
        isBossRecording -> CyberTerminateRed
        isSpeaking -> accentColor
        isThinking -> CyberCyanGlow
        else -> CyberCyanPrimary
    }
    val hudShape = chamferedHudShape(14.dp)

    Surface(
        shape = hudShape,
        color = CyberHudSurface,
        border = BorderStroke(
            width = if (isSpeaking || isBossRecording) 1.5.dp else 1.dp,
            color = effectiveColor.copy(alpha = if (isSpeaking || isBossRecording) 0.85f else 0.42f)
        ),
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Background radial ambient glow behind silhouette
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            effectiveColor.copy(alpha = if (isSpeaking || isBossRecording) 0.24f else 0.14f),
                            CyberHudSurface,
                            CyberObsidianBg
                        ),
                        center = Offset(w * 0.5f, h * 0.42f),
                        radius = size.minDimension * 0.65f
                    )
                )

                // Subtle Cyber Blueprint Grid
                val step = (size.minDimension / 11f).coerceAtLeast(18f)
                var gx = step
                while (gx < w) {
                    drawLine(
                        color = CyberHudGridLine.copy(alpha = 0.55f),
                        start = Offset(gx, 0f),
                        end = Offset(gx, h),
                        strokeWidth = 1f
                    )
                    gx += step
                }
                var gy = step
                while (gy < h) {
                    drawLine(
                        color = CyberHudGridLine.copy(alpha = 0.55f),
                        start = Offset(0f, gy),
                        end = Offset(w, gy),
                        strokeWidth = 1f
                    )
                    gy += step
                }

                // Pulsing sonar rings during speaking / thinking / boss mic
                if (isSpeaking || isBossRecording || isThinking) {
                    val pulseScale = 1f + 0.10f * sin(phase * 2f) + (amplitude * 0.14f)
                    drawCircle(
                        color = effectiveColor.copy(alpha = 0.22f),
                        radius = size.minDimension * 0.30f * pulseScale,
                        center = Offset(w * 0.5f, h * 0.40f),
                        style = Stroke(width = 2f)
                    )
                    drawCircle(
                        color = effectiveColor.copy(alpha = 0.11f),
                        radius = size.minDimension * 0.40f * pulseScale,
                        center = Offset(w * 0.5f, h * 0.40f),
                        style = Stroke(width = 1.5f)
                    )
                }

                // Draw Holographic Particle Silhouette
                val motionScale = when {
                    isBossRecording -> 0.012f + amplitude * 0.020f
                    isSpeaking -> 0.010f
                    isThinking -> 0.006f
                    else -> 0.003f
                }
                val baseDot = (size.minDimension / 135f).coerceIn(1.5f, 3.2f)

                particles.forEach { p ->
                    val driftX = sin(phase + p.phaseOffset) * motionScale
                    val driftY = cos(phase * 0.8f + p.phaseOffset) * (motionScale * 0.7f)
                    val cx = (p.nx + driftX) * w
                    val cy = (p.ny + driftY) * (h * 0.86f)
                    val twinkle = 0.55f + 0.45f * sin(phase * 1.5f + p.phaseOffset)
                    val dotAlpha = (p.brightness * twinkle).coerceIn(0.18f, 0.98f)
                    val dotColor = if (p.isCore) {
                        if (twinkle > 0.85f) Color.White else effectiveColor
                    } else {
                        effectiveColor
                    }
                    drawCircle(
                        color = dotColor.copy(alpha = dotAlpha),
                        radius = baseDot * p.radiusFactor,
                        center = Offset(cx, cy)
                    )
                }

                // Hologram vertical scanline sweep
                val scanY = scanline * h * 0.85f
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            effectiveColor.copy(alpha = 0.45f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(w * 0.12f, scanY),
                    end = Offset(w * 0.88f, scanY),
                    strokeWidth = 2f
                )
            }

            // Bottom Status & HUD Controls
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, CyberObsidianBg.copy(alpha = 0.92f))
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(effectiveColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CyberTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (actionButtonRow != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    actionButtonRow()
                }
            }
        }
    }
}

@Composable
fun CoreModeTogglePill(
    visualTheme: AppVisualTheme,
    onSelectCore: () -> Unit,
    onSelectClassic: () -> Unit,
    onCycleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCore = visualTheme == AppVisualTheme.CYBER_CORE
    val containerColor = if (isCore) CyberHudSurface else MaterialTheme.colorScheme.surfaceVariant
    val borderColor = if (isCore) CyberOutline else MaterialTheme.colorScheme.outline

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModeChipOption(
                    label = "core",
                    selected = isCore,
                    dotColor = CyberCyanGlow,
                    onClick = onSelectCore,
                    modifier = Modifier.testTag("theme_mode_core")
                )
                ModeChipOption(
                    label = "classic",
                    selected = !isCore,
                    dotColor = if (visualTheme == AppVisualTheme.NIGHT_STUDY) CyberEmeraldSecondary else MaterialTheme.colorScheme.primary,
                    onClick = onSelectClassic,
                    modifier = Modifier.testTag("theme_mode_classic")
                )
            }
        }

        Surface(
            shape = chamferedHudShape(7.dp),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
                .size(34.dp)
                .clip(chamferedHudShape(7.dp))
                .clickable(onClick = onCycleTheme)
                .testTag("dashboard_theme_toggle")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Cycle visual theme",
                    tint = if (isCore) CyberCyanPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ModeChipOption(
    label: String,
    selected: Boolean,
    dotColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = if (selected) dotColor.copy(alpha = 0.16f) else Color.Transparent,
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (selected) dotColor else Color.Gray.copy(alpha = 0.5f))
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun TerminateHudButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "TERMINATE"
) {
    val shape = chamferedHudShape(10.dp)
    Surface(
        shape = shape,
        color = CyberTerminateDark,
        border = BorderStroke(1.2.dp, CyberTerminateRed),
        modifier = modifier
            .height(40.dp)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                letterSpacing = 1.6.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFCA5A5)
            )
        }
    }
}

@Composable
fun CircularHudMicButton(
    isRecording: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (isRecording) CyberTerminateRed else CyberCyanPrimary
    Surface(
        shape = CircleShape,
        color = if (isRecording) CyberTerminateDark else CyberHudElevated,
        border = BorderStroke(1.4.dp, accent),
        modifier = modifier
            .size(42.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                contentDescription = if (isRecording) "Stop and send voice" else "Speak live",
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun CyberCoreCommandWidget(
    activeRole: TeamRole,
    bookmarkedCount: Int,
    onOpenMemory: () -> Unit,
    onOpenSkills: () -> Unit,
    onOpenTeamMeeting: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenVoiceTalk: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val traceHeightPx = with(density) { 216.dp.toPx() }
    val infiniteTransition = rememberInfiniteTransition(label = "circuit_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_t"
    )

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val showCircuitWires = maxWidth >= 340.dp

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(228.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Neural Module Nodes (MEMORY, SKILLS, TEAM, ALERTS)
                Column(
                    modifier = Modifier
                        .weight(if (showCircuitWires) 0.40f else 0.44f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    HudCircuitNodeCard(
                        icon = Icons.Rounded.Psychology,
                        title = "MEMORY",
                        subtitle = "$bookmarkedCount saved",
                        accentColor = CyberCyanPrimary,
                        onClick = onOpenMemory,
                        modifier = Modifier.testTag("hud_node_memory")
                    )
                    HudCircuitNodeCard(
                        icon = Icons.Rounded.AutoStories,
                        title = "SKILLS",
                        subtitle = "Study Hub",
                        accentColor = CyberEmeraldSecondary,
                        onClick = onOpenSkills,
                        modifier = Modifier.testTag("hud_node_skills")
                    )
                    HudCircuitNodeCard(
                        icon = Icons.Rounded.Groups,
                        title = "MEETING",
                        subtitle = "Voice Call",
                        accentColor = CyberTerminateRed,
                        onClick = onOpenTeamMeeting,
                        modifier = Modifier.testTag("hud_node_meeting")
                    )
                    HudCircuitNodeCard(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "ALERTS",
                        subtitle = "Auto & Apps",
                        accentColor = CyberAmberTertiary,
                        onClick = onOpenAlerts,
                        modifier = Modifier.testTag("hud_node_alerts")
                    )
                }

                // Glowing Circuit Trace Bridge
                if (showCircuitWires) {
                    Canvas(
                        modifier = Modifier
                            .width(34.dp)
                            .fillMaxHeight()
                    ) {
                        val w = size.width
                        val h = size.height.coerceAtLeast(traceHeightPx)
                        val nodeColors = listOf(
                            CyberCyanPrimary,
                            CyberEmeraldSecondary,
                            CyberTerminateRed,
                            CyberAmberTertiary
                        )
                        val startYFractions = listOf(0.11f, 0.37f, 0.63f, 0.89f)
                        val endYFractions = listOf(0.41f, 0.47f, 0.53f, 0.59f)

                        startYFractions.forEachIndexed { idx, syFrac ->
                            val eyFrac = endYFractions[idx]
                            val color = nodeColors[idx]
                            val sy = h * syFrac
                            val ey = h * eyFrac
                            val midX1 = w * 0.32f
                            val midX2 = w * 0.68f

                            val path = Path().apply {
                                moveTo(0f, sy)
                                lineTo(midX1, sy)
                                lineTo(midX2, ey)
                                lineTo(w, ey)
                            }
                            drawPath(
                                path = path,
                                color = color.copy(alpha = 0.55f),
                                style = Stroke(width = 2.2f, cap = StrokeCap.Round)
                            )

                            // Animated data packet traveling along each trace
                            val localT = ((pulse + idx * 0.23f) % 1f)
                            val dotPos = when {
                                localT < 0.33f -> Offset(midX1 * (localT / 0.33f), sy)
                                localT < 0.66f -> {
                                    val seg = (localT - 0.33f) / 0.33f
                                    Offset(
                                        midX1 + (midX2 - midX1) * seg,
                                        sy + (ey - sy) * seg
                                    )
                                }
                                else -> {
                                    val seg = (localT - 0.66f) / 0.34f
                                    Offset(midX2 + (w - midX2) * seg, ey)
                                }
                            }
                            drawCircle(
                                color = Color.White.copy(alpha = 0.9f),
                                radius = 2.6f,
                                center = dotPos
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }

                // Right Hologram Particle Core Chamber
                HolographicParticleCore(
                    accentColor = CyberCyanPrimary,
                    isSpeaking = false,
                    isThinking = true,
                    isBossRecording = false,
                    amplitude = 0.25f,
                    statusText = "${activeRole.displayName} Core Ready",
                    modifier = Modifier
                        .weight(0.56f)
                        .fillMaxHeight()
                        .clickable(onClick = onOpenTeamMeeting),
                    actionButtonRow = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = chamferedHudShape(8.dp),
                                color = CyberCyanContainerCompat,
                                border = BorderStroke(1.dp, CyberCyanPrimary),
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(chamferedHudShape(8.dp))
                                    .clickable(onClick = onOpenTeamMeeting)
                                    .testTag("hud_live_call_cta")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "LIVE CALL",
                                        fontSize = 11.sp,
                                        letterSpacing = 1.1.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CyberCyanGlow
                                    )
                                }
                            }

                            CircularHudMicButton(
                                isRecording = false,
                                onClick = onOpenVoiceTalk,
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("hud_quick_mic_button")
                            )
                        }
                    }
                )
            }
        }
    }
}

private val CyberCyanContainerCompat = Color(0xFF0A2A3D)

@Composable
private fun HudCircuitNodeCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = chamferedHudShape(8.dp)
    Surface(
        shape = shape,
        color = CyberHudSurface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            accentColor.copy(alpha = 0.14f),
                            CyberHudSurface
                        )
                    )
                )
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                        .background(accentColor.copy(alpha = 0.12f), RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = title,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        fontSize = 9.sp,
                        color = CyberTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
        }
    }
}
