package com.example.minicraft.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Terrain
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.minicraft.core.AppLanguage
import com.example.minicraft.core.Strings
import com.example.minicraft.core.WorldLoadProgress
import com.example.minicraft.ui.components.RoyoEmblemLogo
import com.example.minicraft.ui.components.RoyoGlassPanel
import com.example.minicraft.world.Biome
import com.example.minicraft.world.WorldGenerator
import com.example.ui.theme.AmberGold
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs

/**
 * Cinematic ROYO CRAFT full-screen loading screen driven by real WorldPreloader stages,
 * displaying seed-sampled landscape silhouettes, real progress bar + percentage, active stage,
 * chunk warm-up count, honest calculated ETA, and rotating gameplay tips.
 */
@Composable
fun LoadingScreen(
    language: AppLanguage,
    progress: WorldLoadProgress?,
) {
    val pct = (progress?.progress ?: 0.04f).coerceIn(0f, 1f)
    val animatedPct by animateFloatAsState(
        targetValue = pct,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "loadingBarFill",
    )
    val seed = progress?.seed ?: 202607L
    val stageIdx = progress?.stageIndex ?: 1
    val totalStages = progress?.totalStages ?: 6
    val percentInt = (animatedPct * 100f).toInt().coerceIn(0, 100)

    // Sample real biomes from the actual world seed to paint 3 distinct landscape preview silhouettes
    val previewScene = remember(seed, (stageIdx - 1) / 2) {
        val gen = WorldGenerator(seed)
        val sceneIndex = ((stageIdx - 1) / 2).coerceIn(0, 2)
        val ox = sceneIndex * 96
        val heights = (0..18).map { i ->
            val wx = ox + i * 8
            val b = gen.sampleBiome(wx, sceneIndex * 48)
            gen.sampleHeight(wx, sceneIndex * 48, b)
        }
        val dominantBiome = gen.sampleBiome(ox + 64, sceneIndex * 48)
        dominantBiome to heights
    }

    val shimmer by rememberInfiniteTransition(label = "loadShimmer").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "shimmerOffset",
    )

    val (skyTop, skyMid, hillNear, hillFar) = remember(previewScene.first) {
        when (previewScene.first) {
            Biome.DESERT, Biome.SAVANNA -> listOf(
                Color(0xFF1F1630), Color(0xFF6B3E2E), Color(0xFFC98B44), Color(0xFF7D5128),
            )
            Biome.SNOWY -> listOf(
                Color(0xFF0E1B2E), Color(0xFF284B6E), Color(0xFFD5E9F6), Color(0xFF537896),
            )
            Biome.MOUNTAINS -> listOf(
                Color(0xFF0B1424), Color(0xFF1F3B57), Color(0xFF475B6E), Color(0xFF283747),
            )
            else -> listOf(
                Color(0xFF081922), Color(0xFF123F4B), Color(0xFF1C6B4E), Color(0xFF0E3834),
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(skyTop, skyMid, ObsidianDeep)))
            .testTag("loading_screen"),
    ) {
        // Seed-generated layered landscape preview canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val heights = previewScene.second
            val maxH = heights.maxOrNull()?.coerceAtLeast(32) ?: 40
            val minH = heights.minOrNull() ?: 16
            val span = (maxH - minH).coerceAtLeast(10).toFloat()

            // Glowing moon/sun disc reacting to shimmer
            val sunX = w * (0.28f + 0.44f * shimmer * 0.15f + (((stageIdx - 1) / 2) * 0.18f))
            val sunY = h * 0.24f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(AmberGold.copy(alpha = 0.28f), DiamondCyan.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(sunX, sunY),
                    radius = w * 0.26f,
                ),
                radius = w * 0.26f,
                center = Offset(sunX, sunY),
            )
            drawCircle(
                color = AmberGold.copy(alpha = 0.85f),
                radius = 22.dp.toPx(),
                center = Offset(sunX, sunY),
            )

            // Far mountain ridge sampled from seed
            val farPath = Path().apply {
                moveTo(0f, h)
                heights.forEachIndexed { idx, elev ->
                    val px = (idx.toFloat() / heights.lastIndex) * w
                    val norm = ((elev - minH) / span).coerceIn(0f, 1f)
                    val py = h * (0.64f - norm * 0.20f)
                    lineTo(px, py)
                }
                lineTo(w, h)
                close()
            }
            drawPath(farPath, color = hillFar.copy(alpha = 0.82f))

            // Near ridge
            val nearPath = Path().apply {
                moveTo(0f, h)
                heights.forEachIndexed { idx, elev ->
                    val px = (idx.toFloat() / heights.lastIndex) * w
                    val norm = (((heights[(idx + 4) % heights.size] + elev) * 0.5f - minH) / span).coerceIn(0f, 1f)
                    val py = h * (0.76f - norm * 0.16f)
                    lineTo(px, py)
                }
                lineTo(w, h)
                close()
            }
            drawPath(nearPath, color = hillNear.copy(alpha = 0.90f))

            // Ambient drifting star/ember specks
            val speckSeed = abs((seed xor 0x5A3C9L).toInt())
            for (i in 0 until 20) {
                val sx = ((speckSeed + i * 173) % 1000) / 1000f * w
                val sy = (((speckSeed + i * 97) % 500) / 1000f * h) - (shimmer * 14f)
                drawCircle(
                    color = Color.White.copy(alpha = 0.18f + (i % 4) * 0.08f),
                    radius = (1.2f + (i % 3) * 0.8f).dp.toPx(),
                    center = Offset(sx, sy.coerceAtLeast(8f)),
                )
            }
        }

        // Foreground glassmorphism loading overlay
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top badge showing dominant sampled biome
            Surface(
                color = ObsidianDeep.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, DiamondCyan.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(20.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Default.Terrain, contentDescription = null, tint = DiamondCyan, modifier = Modifier.size(16.dp))
                    Text(
                        text = "${progress?.worldName ?: "ROYO CRAFT"}  •  ${previewScene.first.localizedName(language)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                    )
                }
            }

            // Centerpiece ROYO CRAFT emblem
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RoyoEmblemLogo(
                    subtitle = Strings.loadingPreparing(language),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "SEED #$seed",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                    color = AmberGold.copy(alpha = 0.9f),
                )
            }

            // Bottom real progress glass card
            RoyoGlassPanel(
                cornerRadius = 18.dp,
                accentBorder = EmeraldPrimary.copy(alpha = 0.6f),
                fillAlpha = 0.88f,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (language == AppLanguage.AR)
                                    progress?.stageTitleAr ?: Strings.loadingPreparing(language)
                                else
                                    progress?.stageTitleEn ?: Strings.loadingPreparing(language),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (language == AppLanguage.AR)
                                    progress?.detailAr.orEmpty()
                                else
                                    progress?.detailEn.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                        Text(
                            text = "$percentInt%",
                            style = MaterialTheme.typography.titleLarge,
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("loading_percent_text"),
                        )
                    }

                    // Sleek animated glowing progress bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ObsidianDeep.copy(alpha = 0.9f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedPct.coerceAtLeast(0.03f))
                                .height(12.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(EmeraldPrimary, DiamondCyan, AmberGold)
                                    )
                                ),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${Strings.loadingChunks(language, progress?.chunksDone ?: 0, progress?.chunksTotal ?: 0)}  •  $stageIdx/$totalStages",
                            style = MaterialTheme.typography.labelSmall,
                            color = DiamondCyan,
                        )
                        Text(
                            text = Strings.loadingEta(language, progress?.etaSeconds ?: 2),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }

                    // Rotating gameplay tip
                    AnimatedContent(
                        targetState = if (language == AppLanguage.AR) progress?.tipAr.orEmpty() else progress?.tipEn.orEmpty(),
                        transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
                        label = "loadingTipAnim",
                    ) { tipText ->
                        if (tipText.isNotBlank()) {
                            Surface(
                                color = SlateBorder.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = tipText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        textAlign = TextAlign.Start,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
