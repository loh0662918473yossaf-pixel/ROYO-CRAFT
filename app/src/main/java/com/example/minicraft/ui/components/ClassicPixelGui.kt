package com.example.minicraft.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Authentic classic pixel-beveled gray UI palette & reusable Chrome components
 * crafted for ROYO CRAFT ™ V7.
 */
object ClassicPixelColors {
    val OuterBorder = Color(0xFF000000)
    val PanelFill = Color(0xFFC6C6C6)
    val PanelFillDim = Color(0xFFB4B4B4)
    val BevelLight = Color(0xFFFFFFFF)
    val BevelDark = Color(0xFF555555)
    val SlotFill = Color(0xFF8B8B8B)
    val SlotShadow = Color(0xFF373737)
    val SlotHighlight = Color(0xFFFFFFFF)
    val SlotHoverTint = Color(0xFF9EA6B8)
    val GreenActive = Color(0xFF39A845)
    val GreenDark = Color(0xFF1F6E2A)
    val GreenOrb = Color(0xFF7BFF47)
    val GreenOrbDark = Color(0xFF2E7D1B)
    val TextDark = Color(0xFF3F3F3F)
    val TextMuted = Color(0xFF5E5E5E)
    val SearchBg = Color(0xFF2E2E2E)
    val EnchantRowBg = Color(0xFFA0917E)
    val EnchantRowSelected = Color(0xFF9C7CB8)
    val EnchantRowDisabled = Color(0xFF6B6560)
    val EnchantTooltipBg = Color(0xF0100010)
    val EnchantTooltipInner = Color(0xFF5000FF)
    val EnchantTooltipOuter = Color(0xFF240046)
    val LapisBlue = Color(0xFF345CE0)
    val ArrowGray = Color(0xFF828282)
}

fun Modifier.pixelBevelRaised(
    fill: Color = ClassicPixelColors.PanelFill,
    bevel: Dp = 3.dp,
    border: Dp = 2.dp,
): Modifier = drawBehind {
    val b = border.toPx()
    val bv = bevel.toPx()
    val w = size.width
    val h = size.height
    drawRect(ClassicPixelColors.OuterBorder, Offset.Zero, Size(w, h))
    drawRect(fill, Offset(b, b), Size((w - b * 2).coerceAtLeast(0f), (h - b * 2).coerceAtLeast(0f)))
    // Top & Left bright bevel
    drawRect(ClassicPixelColors.BevelLight, Offset(b, b), Size((w - b * 2).coerceAtLeast(0f), bv))
    drawRect(ClassicPixelColors.BevelLight, Offset(b, b), Size(bv, (h - b * 2).coerceAtLeast(0f)))
    // Bottom & Right dark bevel
    drawRect(ClassicPixelColors.BevelDark, Offset(b, (h - b - bv).coerceAtLeast(b)), Size((w - b * 2).coerceAtLeast(0f), bv))
    drawRect(ClassicPixelColors.BevelDark, Offset((w - b - bv).coerceAtLeast(b), b), Size(bv, (h - b * 2).coerceAtLeast(0f)))
}

fun Modifier.pixelBevelRecessed(
    fill: Color = ClassicPixelColors.SlotFill,
    bevel: Dp = 2.dp,
): Modifier = drawBehind {
    val bv = bevel.toPx()
    val w = size.width
    val h = size.height
    drawRect(fill, Offset.Zero, Size(w, h))
    // Top & Left dark inner shadow
    drawRect(ClassicPixelColors.SlotShadow, Offset.Zero, Size(w, bv))
    drawRect(ClassicPixelColors.SlotShadow, Offset.Zero, Size(bv, h))
    // Bottom & Right light inner highlight
    drawRect(ClassicPixelColors.SlotHighlight, Offset(0f, (h - bv).coerceAtLeast(0f)), Size(w, bv))
    drawRect(ClassicPixelColors.SlotHighlight, Offset((w - bv).coerceAtLeast(0f), 0f), Size(bv, h))
}

@Composable
fun PixelBevelPanel(
    modifier: Modifier = Modifier,
    fill: Color = ClassicPixelColors.PanelFill,
    contentPadding: Dp = 10.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .pixelBevelRaised(fill = fill, bevel = 3.dp, border = 2.dp)
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun PixelBevelSlot(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    accentBorder: Color? = null,
    enabled: Boolean = true,
    contentDesc: String? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val bg = if (highlighted) ClassicPixelColors.SlotHoverTint else ClassicPixelColors.SlotFill
    var mod = modifier.pixelBevelRecessed(fill = bg, bevel = 2.dp)
    if (accentBorder != null) {
        mod = mod.drawBehind {
            drawRect(accentBorder, Offset.Zero, size, style = Stroke(width = 2.dp.toPx()))
        }
    }
    if (contentDesc != null) {
        mod = mod.semantics { contentDescription = contentDesc }
    }
    if (onClick != null && enabled) {
        mod = mod.clickable(onClick = onClick)
    }
    Box(modifier = mod, contentAlignment = Alignment.Center, content = content)
}

@Composable
fun PixelBevelButton(
    modifier: Modifier = Modifier,
    fill: Color = ClassicPixelColors.PanelFill,
    enabled: Boolean = true,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val actualFill = if (enabled) fill else ClassicPixelColors.PanelFillDim
    Box(
        modifier = modifier
            .pixelBevelRaised(fill = actualFill, bevel = 2.dp, border = 1.5.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun PixelStackText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    fontSize: TextUnit = 11.sp,
) {
    Box(modifier = modifier) {
        Text(
            text = text,
            color = Color(0xFF1A1A1A),
            fontSize = fontSize,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(start = 1.dp, top = 1.dp),
        )
        Text(
            text = text,
            color = color,
            fontSize = fontSize,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
fun EnchantTooltipPanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .drawBehind {
                val outer = 2.dp.toPx()
                val inner = 2.dp.toPx()
                drawRect(ClassicPixelColors.EnchantTooltipOuter, Offset.Zero, size)
                drawRect(
                    ClassicPixelColors.EnchantTooltipBg,
                    Offset(outer, outer),
                    Size((size.width - outer * 2).coerceAtLeast(0f), (size.height - outer * 2).coerceAtLeast(0f)),
                )
                drawRect(
                    ClassicPixelColors.EnchantTooltipInner,
                    Offset(outer + inner * 0.5f, outer + inner * 0.5f),
                    Size(
                        (size.width - outer * 2 - inner).coerceAtLeast(0f),
                        (size.height - outer * 2 - inner).coerceAtLeast(0f),
                    ),
                    style = Stroke(width = inner),
                )
            }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        content = content,
    )
}

/**
 * Recessed black live voxel character preview inside the classic inventory window.
 * Dynamically tints chestplate/helmet/boots based on player's current armor level.
 */
@Composable
fun PixelPlayerPortrait(
    armorValue: Float,
    modifier: Modifier = Modifier,
) {
    val armorColor = when {
        armorValue >= 18f -> Color(0xFF2FE4FF) // Diamond / Warden sheen
        armorValue >= 11f -> Color(0xFFDDE3EA) // Iron armor
        armorValue >= 5f -> Color(0xFFA36234)  // Leather armor
        else -> null
    }
    Box(
        modifier = modifier
            .background(Color.Black)
            .pixelBevelRecessed(fill = Color(0xFF000000), bevel = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(width = 70.dp, height = 96.dp)) {
            val w = size.width
            val h = size.height
            // Subtle floor shadow
            drawOval(Color(0xFF1E1E1E), Offset(w * 0.16f, h * 0.87f), Size(w * 0.68f, h * 0.08f))
            // Legs / Boots
            val legCol = armorColor ?: Color(0xFF2C3440)
            drawRect(legCol, Offset(w * 0.30f, h * 0.61f), Size(w * 0.19f, h * 0.28f))
            drawRect(legCol.copy(alpha = 0.82f), Offset(w * 0.51f, h * 0.61f), Size(w * 0.19f, h * 0.28f))
            drawRect(Color(0xFF14181F), Offset(w * 0.30f, h * 0.82f), Size(w * 0.19f, h * 0.08f))
            drawRect(Color(0xFF14181F), Offset(w * 0.51f, h * 0.82f), Size(w * 0.19f, h * 0.08f))

            // Torso / Jacket / Equipped Armor
            val torsoCol = armorColor ?: Color(0xFF1F7A8C)
            drawRect(torsoCol, Offset(w * 0.27f, h * 0.33f), Size(w * 0.46f, h * 0.29f))
            if (armorColor != null) {
                drawRect(Color.White.copy(alpha = 0.35f), Offset(w * 0.27f, h * 0.33f), Size(w * 0.46f, h * 0.05f))
                drawRect(Color.Black.copy(alpha = 0.3f), Offset(w * 0.47f, h * 0.43f), Size(w * 0.06f, h * 0.10f))
            } else {
                // Iconic ROYO teal/emerald chest emblem
                drawRect(Color(0xFF39D353), Offset(w * 0.42f, h * 0.39f), Size(w * 0.16f, h * 0.14f))
            }

            // Arms
            val sleeveCol = armorColor ?: Color(0xFF1B2430)
            drawRect(sleeveCol, Offset(w * 0.12f, h * 0.33f), Size(w * 0.14f, h * 0.22f))
            drawRect(sleeveCol, Offset(w * 0.74f, h * 0.33f), Size(w * 0.14f, h * 0.22f))
            drawRect(Color(0xFFF0C6A2), Offset(w * 0.12f, h * 0.54f), Size(w * 0.14f, h * 0.08f))
            drawRect(Color(0xFFF0C6A2), Offset(w * 0.74f, h * 0.54f), Size(w * 0.14f, h * 0.08f))

            // Head (skin, hair, expressive eyes)
            drawRect(Color(0xFFF0C6A2), Offset(w * 0.28f, h * 0.08f), Size(w * 0.44f, h * 0.25f))
            // Hair or Helmet
            val hairCol = armorColor ?: Color(0xFF5D3A1E)
            drawRect(hairCol, Offset(w * 0.26f, h * 0.05f), Size(w * 0.48f, h * 0.10f))
            drawRect(hairCol, Offset(w * 0.26f, h * 0.10f), Size(w * 0.07f, h * 0.10f))
            drawRect(hairCol, Offset(w * 0.67f, h * 0.10f), Size(w * 0.07f, h * 0.10f))
            // Eyes
            drawRect(Color.White, Offset(w * 0.35f, h * 0.20f), Size(w * 0.08f, h * 0.06f))
            drawRect(Color.White, Offset(w * 0.57f, h * 0.20f), Size(w * 0.08f, h * 0.06f))
            drawRect(Color(0xFF283593), Offset(w * 0.39f, h * 0.20f), Size(w * 0.04f, h * 0.06f))
            drawRect(Color(0xFF283593), Offset(w * 0.57f, h * 0.20f), Size(w * 0.04f, h * 0.06f))
        }
    }
}

/**
 * Pixel-styled open Enchanting Book graphic matching the Enchanting Table reference.
 */
@Composable
fun PixelEnchantBook(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 76.dp, height = 54.dp)) {
        val w = size.width
        val h = size.height
        // Gold leather cover
        val cover = Path().apply {
            moveTo(w * 0.06f, h * 0.20f)
            lineTo(w * 0.48f, h * 0.32f)
            lineTo(w * 0.94f, h * 0.20f)
            lineTo(w * 0.90f, h * 0.86f)
            lineTo(w * 0.48f, h * 0.96f)
            lineTo(w * 0.10f, h * 0.86f)
            close()
        }
        drawPath(cover, Color(0xFFA86F24))
        // Cream left & right pages
        val leftPage = Path().apply {
            moveTo(w * 0.10f, h * 0.14f)
            lineTo(w * 0.48f, h * 0.26f)
            lineTo(w * 0.48f, h * 0.82f)
            lineTo(w * 0.14f, h * 0.72f)
            close()
        }
        val rightPage = Path().apply {
            moveTo(w * 0.90f, h * 0.14f)
            lineTo(w * 0.52f, h * 0.26f)
            lineTo(w * 0.52f, h * 0.82f)
            lineTo(w * 0.86f, h * 0.72f)
            close()
        }
        drawPath(leftPage, Color(0xFFF6E9B8))
        drawPath(rightPage, Color(0xFFEAD9A0))
        // Center spine
        drawLine(Color(0xFF6B4214), Offset(w * 0.50f, h * 0.26f), Offset(w * 0.50f, h * 0.86f), strokeWidth = 3.dp.toPx())
        // Faint rune lines on pages
        val runeCol = Color(0xFF9E8762)
        for (i in 0..3) {
            val y = h * (0.34f + i * 0.11f)
            drawLine(runeCol, Offset(w * 0.19f, y), Offset(w * 0.43f, y + h * 0.05f), strokeWidth = 1.6.dp.toPx())
            drawLine(runeCol, Offset(w * 0.57f, y + h * 0.05f), Offset(w * 0.81f, y), strokeWidth = 1.6.dp.toPx())
        }
    }
}

/**
 * Pixel-styled green Recipe Book toggle icon.
 */
@Composable
fun PixelRecipeBookIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        drawRect(Color(0xFF1F6E2A), Offset(w * 0.10f, h * 0.12f), Size(w * 0.80f, h * 0.76f))
        drawRect(Color(0xFF4AD957), Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.54f))
        drawRect(Color(0xFFF5F0DE), Offset(w * 0.22f, h * 0.68f), Size(w * 0.58f, h * 0.14f))
        drawRect(Color(0xFF2B2B2B), Offset(w * 0.10f, h * 0.12f), Size(w * 0.80f, h * 0.76f), style = Stroke(1.5.dp.toPx()))
    }
}
