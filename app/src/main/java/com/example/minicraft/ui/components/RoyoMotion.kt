package com.example.minicraft.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.minicraft.core.GameMode
import com.example.ui.theme.AmberGold
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GlassCardBackdrop
import com.example.ui.theme.GlassHighlightBottom
import com.example.ui.theme.GlassHighlightTop
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.TerracottaRed
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * Unified v4.0.0 Motion Design tokens & Dark Fantasy Glassmorphism primitives.
 */
object RoyoSprings {
    fun crispFloat() = spring<Float>(dampingRatio = 0.78f, stiffness = 520f)
    fun gentleFloat() = spring<Float>(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
}

@Composable
fun RoyoGlassPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    accentBorder: Color = SlateBorder,
    fillAlpha: Float = 0.86f,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = Brush.verticalGradient(
        listOf(
            GlassHighlightTop.copy(alpha = 0.34f),
            accentBorder.copy(alpha = 0.75f),
            GlassHighlightBottom.copy(alpha = 0.45f),
        )
    )
    Surface(
        color = Color.Transparent,
        shape = shape,
        border = BorderStroke(1.dp, borderBrush),
        modifier = modifier
            .shadow(12.dp, shape, ambientColor = ObsidianDeep, spotColor = accentBorder.copy(alpha = 0.35f))
            .background(
                Brush.verticalGradient(
                    listOf(
                        GlassCardBackdrop.copy(alpha = (fillAlpha + 0.08f).coerceAtMost(0.96f)),
                        ObsidianDeep.copy(alpha = fillAlpha),
                    )
                ),
                shape = shape,
            ),
    ) {
        Box(content = content)
    }
}

@Composable
fun RoyoGlowButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 52.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = RoyoSprings.crispFloat(),
        label = "glowBtnScale",
    )
    val shape = RoundedCornerShape(14.dp)
    val darker = Color(
        red = (accent.red * 0.65f).coerceIn(0f, 1f),
        green = (accent.green * 0.68f).coerceIn(0f, 1f),
        blue = (accent.blue * 0.72f).coerceIn(0f, 1f),
        alpha = 1f,
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .scale(scale)
            .height(height.coerceAtLeast(48.dp))
            .shadow(14.dp, shape, ambientColor = accent.copy(alpha = 0.55f), spotColor = accent.copy(alpha = 0.7f))
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(accent, darker)),
                shape = shape,
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = ObsidianDeep.copy(alpha = 0.28f)),
                onClick = onClick,
            )
            .testTag(tag),
    ) {
        // Subtle inner top specular gleam
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 8.dp, vertical = 2.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(Color.White.copy(alpha = 0.42f))
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = ObsidianDeep, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = ObsidianDeep,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun RoyoActionCard(
    label: String,
    icon: ImageVector,
    tint: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    lockedBadge: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1f,
        animationSpec = RoyoSprings.crispFloat(),
        label = "actionCardScale",
    )
    val shape = RoundedCornerShape(12.dp)
    val borderCol = when {
        pressed -> tint.copy(alpha = 0.92f)
        lockedBadge != null -> AmberGold.copy(alpha = 0.52f)
        else -> SlateBorder.copy(alpha = 0.85f)
    }

    Surface(
        color = Color.Transparent,
        shape = shape,
        border = BorderStroke(1.dp, borderCol),
        modifier = modifier
            .scale(scale)
            .height(48.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        GlassCardBackdrop.copy(alpha = 0.88f),
                        ObsidianDeep.copy(alpha = 0.78f),
                    )
                ),
                shape = shape,
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = tint.copy(alpha = 0.30f)),
                onClick = onClick,
            )
            .testTag(tag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (lockedBadge != null) {
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Default.Lock, contentDescription = lockedBadge, tint = AmberGold, modifier = Modifier.size(13.dp))
            }
        }
    }
}

@Composable
fun RoyoStaggeredReveal(
    delayMillis: Int,
    content: @Composable () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (delayMillis > 0) delay(delayMillis.toLong())
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240, easing = FastOutSlowInEasing)) +
            slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it / 4 },
    ) {
        content()
    }
}

/**
 * Custom geometric voxel-crystal emblem rendered natively on Compose Canvas for ROYO CRAFT ™.
 */
@Composable
fun RoyoEmblemLogo(
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val pulse by rememberInfiniteTransition(label = "emblemGlow").animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "emblemAlpha",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(54.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.minDimension * 0.44f
                // Soft emerald/cyan halo
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(EmeraldPrimary.copy(alpha = 0.36f * pulse), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = size.minDimension * 0.56f,
                    )
                )
                // Isometric voxel cube
                val top = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r * 0.88f, cy - r * 0.46f)
                    lineTo(cx, cy + r * 0.04f)
                    lineTo(cx - r * 0.88f, cy - r * 0.46f)
                    close()
                }
                val left = Path().apply {
                    moveTo(cx - r * 0.88f, cy - r * 0.46f)
                    lineTo(cx, cy + r * 0.04f)
                    lineTo(cx, cy + r)
                    lineTo(cx - r * 0.88f, cy + r * 0.48f)
                    close()
                }
                val right = Path().apply {
                    moveTo(cx + r * 0.88f, cy - r * 0.46f)
                    lineTo(cx, cy + r * 0.04f)
                    lineTo(cx, cy + r)
                    lineTo(cx + r * 0.88f, cy + r * 0.48f)
                    close()
                }
                drawPath(top, brush = Brush.linearGradient(listOf(EmeraldPrimary, DiamondCyan)))
                drawPath(left, color = EmeraldDark)
                drawPath(right, color = Color(0xFF0E4F6B))
                drawPath(top, color = Color.White.copy(alpha = 0.6f), style = Stroke(width = 1.6f))
                drawPath(left, color = ObsidianDeep.copy(alpha = 0.5f), style = Stroke(width = 1.2f))
                drawPath(right, color = ObsidianDeep.copy(alpha = 0.5f), style = Stroke(width = 1.2f))
                // Small crown spark
                drawRoundRect(
                    color = AmberGold.copy(alpha = 0.9f * pulse),
                    topLeft = Offset(cx - 4f, cy - r * 0.68f),
                    size = Size(8f, 8f),
                    cornerRadius = CornerRadius(2f, 2f),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = "ROYO CRAFT ™",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 36.sp,
                    shadow = Shadow(
                        color = ObsidianDeep.copy(alpha = 0.96f),
                        offset = Offset(3f, 5f),
                        blurRadius = 12f,
                    ),
                ),
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = DiamondCyan.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Deterministic miniature biome preview banner rendered purely from a world's seed and mode.
 */
@Composable
fun WorldBiomePreviewBanner(
    seed: Long,
    mode: GameMode,
    modifier: Modifier = Modifier,
) {
    val palette = remember(seed, mode) {
        val h = abs((seed * 2654435761L).toInt())
        val variant = h % 4
        when (variant) {
            0 -> arrayOf(Color(0xFF143652), Color(0xFF3E8FB8), Color(0xFF2E6B47), Color(0xFF1B4534), AmberGold) // Lush Emerald Valley
            1 -> arrayOf(Color(0xFF2C1E38), Color(0xFFD17A45), Color(0xFF8C683E), Color(0xFF4F3824), AmberGold) // Golden Sunset Desert
            2 -> arrayOf(Color(0xFF102438), Color(0xFF5D92B8), Color(0xFFDCEBF5), Color(0xFF7FA3BD), Color(0xFFEAF6FF)) // Alpine Snow Peaks
            else -> arrayOf(Color(0xFF0E1D2E), Color(0xFF225B70), Color(0xFF1B7D72), Color(0xFF0C3E4A), DiamondCyan) // Mystic Lagoon
        }
    }
    val modeTint = when (mode) {
        GameMode.SURVIVAL -> EmeraldPrimary
        GameMode.CREATIVE -> DiamondCyan
        GameMode.HARDCORE -> TerracottaRed
    }

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette[0])
    ) {
        val w = size.width
        val h = size.height
        val sHash = abs((seed xor (seed shr 17)).toInt())
        // Sky gradient
        drawRect(Brush.verticalGradient(listOf(palette[0], palette[1])))
        // Sun / Moon disc
        val sunX = w * (0.22f + ((sHash % 56) / 100f))
        val sunY = h * 0.28f
        drawCircle(palette[4].copy(alpha = 0.28f), radius = h * 0.28f, center = Offset(sunX, sunY))
        drawCircle(palette[4], radius = h * 0.13f, center = Offset(sunX, sunY))
        // Far ridge
        val farPath = Path().apply {
            moveTo(0f, h)
            val steps = 6
            for (i in 0..steps) {
                val x = w * (i / steps.toFloat())
                val peak = h * (0.42f + (((sHash + i * 37) % 28) / 100f))
                lineTo(x, peak)
            }
            lineTo(w, h)
            close()
        }
        drawPath(farPath, color = palette[3])
        // Near hills
        val nearPath = Path().apply {
            moveTo(0f, h)
            val steps = 5
            for (i in 0..steps) {
                val x = w * (i / steps.toFloat())
                val peak = h * (0.60f + (((sHash + i * 53) % 22) / 100f))
                lineTo(x, peak)
            }
            lineTo(w, h)
            close()
        }
        drawPath(nearPath, color = palette[2])
        // Tiny voxel tree silhouettes
        for (t in 0..2) {
            val tx = w * (0.16f + t * 0.30f + ((sHash + t * 19) % 10) * 0.01f)
            val ty = h * 0.72f
            drawRect(Color(0xFF3E2723), topLeft = Offset(tx - 2f, ty), size = Size(4f, h * 0.16f))
            drawRect(modeTint.copy(alpha = 0.85f), topLeft = Offset(tx - 7f, ty - 9f), size = Size(14f, 10f))
        }
        // Subtle mode accent bottom line
        drawRect(modeTint, topLeft = Offset(0f, h - 4f), size = Size(w, 4f))
    }
}

@Composable
fun RoyoStatusPulse(
    active: Boolean,
    activeColor: Color = EmeraldPrimary,
    idleColor: Color = DiamondCyan,
    modifier: Modifier = Modifier,
) {
    val scale by rememberInfiniteTransition(label = "pulseDot").animateFloat(
        initialValue = 0.82f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulseScale",
    )
    val col = if (active) activeColor else idleColor
    Box(contentAlignment = Alignment.Center, modifier = modifier.size(16.dp)) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .scale(scale)
                .clip(CircleShape)
                .background(col.copy(alpha = 0.35f))
        )
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(col)
        )
    }
}
