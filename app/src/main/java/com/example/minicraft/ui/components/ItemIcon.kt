package com.example.minicraft.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.minicraft.core.BlockType
import com.example.minicraft.core.ItemType
import com.example.minicraft.core.ToolKind

@Composable
fun ItemIcon(item: ItemType, size: Dp = 28.dp, modifier: Modifier = Modifier) {
    val baseColor = Color(item.colorHex)
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        when {
            item.toolKind == ToolKind.PICKAXE -> {
                // Wooden handle
                drawLine(Color(0xFF8C5B35), Offset(w * 0.2f, h * 0.85f), Offset(w * 0.72f, h * 0.28f), strokeWidth = w * 0.12f, cap = StrokeCap.Round)
                // Pick head arc
                val p = Path().apply {
                    moveTo(w * 0.30f, h * 0.18f)
                    quadraticTo(w * 0.72f, h * 0.12f, w * 0.88f, h * 0.56f)
                    lineTo(w * 0.74f, h * 0.52f)
                    quadraticTo(w * 0.62f, h * 0.28f, w * 0.34f, h * 0.30f)
                    close()
                }
                drawPath(p, baseColor)
                drawPath(p, Color.White.copy(alpha = 0.28f), style = Stroke(w * 0.04f))
            }
            item.toolKind == ToolKind.AXE -> {
                drawLine(Color(0xFF8C5B35), Offset(w * 0.22f, h * 0.86f), Offset(w * 0.70f, h * 0.22f), strokeWidth = w * 0.12f, cap = StrokeCap.Round)
                val blade = Path().apply {
                    moveTo(w * 0.52f, h * 0.14f)
                    lineTo(w * 0.86f, h * 0.24f)
                    lineTo(w * 0.76f, h * 0.56f)
                    lineTo(w * 0.48f, h * 0.40f)
                    close()
                }
                drawPath(blade, baseColor)
            }
            item.toolKind == ToolKind.SHOVEL -> {
                drawLine(Color(0xFF8C5B35), Offset(w * 0.20f, h * 0.86f), Offset(w * 0.64f, h * 0.38f), strokeWidth = w * 0.12f, cap = StrokeCap.Round)
                drawRoundRect(baseColor, topLeft = Offset(w * 0.52f, h * 0.14f), size = Size(w * 0.30f, h * 0.32f), cornerRadius = CornerRadius(w * 0.08f))
            }
            item.toolKind == ToolKind.SWORD -> {
                val blade = Path().apply {
                    moveTo(w * 0.84f, h * 0.14f)
                    lineTo(w * 0.88f, h * 0.24f)
                    lineTo(w * 0.38f, h * 0.72f)
                    lineTo(w * 0.28f, h * 0.62f)
                    close()
                }
                drawPath(blade, baseColor)
                drawLine(Color(0xFFFFB733), Offset(w * 0.22f, h * 0.54f), Offset(w * 0.48f, h * 0.78f), strokeWidth = w * 0.11f, cap = StrokeCap.Round)
                drawLine(Color(0xFF6B4226), Offset(w * 0.16f, h * 0.84f), Offset(w * 0.32f, h * 0.68f), strokeWidth = w * 0.11f, cap = StrokeCap.Round)
            }
            item.toolKind == ToolKind.BOW -> {
                drawArc(
                    color = baseColor,
                    startAngle = -65f,
                    sweepAngle = 155f,
                    useCenter = false,
                    topLeft = Offset(w * 0.14f, h * 0.14f),
                    size = Size(w * 0.68f, h * 0.72f),
                    style = Stroke(w * 0.11f, cap = StrokeCap.Round)
                )
                drawLine(Color.White.copy(alpha = 0.85f), Offset(w * 0.32f, h * 0.20f), Offset(w * 0.32f, h * 0.82f), strokeWidth = w * 0.04f)
            }
            item.toolKind == ToolKind.FISHING_ROD -> {
                drawLine(Color(0xFF8C5B35), Offset(w * 0.16f, h * 0.84f), Offset(w * 0.78f, h * 0.16f), strokeWidth = w * 0.10f, cap = StrokeCap.Round)
                drawLine(Color(0xFFE0F7FA), Offset(w * 0.78f, h * 0.16f), Offset(w * 0.78f, h * 0.74f), strokeWidth = w * 0.04f)
                drawCircle(Color(0xFFEF5350), radius = w * 0.08f, center = Offset(w * 0.78f, h * 0.74f))
            }
            item == ItemType.TORCH -> {
                drawRect(Color(0xFF8C5B35), Offset(w * 0.43f, h * 0.36f), Size(w * 0.14f, h * 0.56f))
                drawCircle(Color(0xFFFF9800), radius = w * 0.16f, center = Offset(w * 0.5f, h * 0.28f))
                drawCircle(Color(0xFFFFF59D), radius = w * 0.09f, center = Offset(w * 0.5f, h * 0.29f))
            }
            item.isBlock -> {
                val topColor = when (item.blockType) {
                    BlockType.GRASS -> Color(0xFF5CE052)
                    BlockType.OAK_WOOD -> Color(0xFFC89B62)
                    else -> baseColor
                }
                val sideLeft = if (item.blockType == BlockType.GRASS) Color(0xFF8C5B35) else baseColor.copy(alpha = 0.88f)
                val sideRight = sideLeft.copy(alpha = 0.72f)
                val topPath = Path().apply {
                    moveTo(w * 0.5f, h * 0.10f)
                    lineTo(w * 0.90f, h * 0.32f)
                    lineTo(w * 0.5f, h * 0.54f)
                    lineTo(w * 0.10f, h * 0.32f)
                    close()
                }
                val leftPath = Path().apply {
                    moveTo(w * 0.10f, h * 0.32f)
                    lineTo(w * 0.5f, h * 0.54f)
                    lineTo(w * 0.5f, h * 0.92f)
                    lineTo(w * 0.10f, h * 0.70f)
                    close()
                }
                val rightPath = Path().apply {
                    moveTo(w * 0.90f, h * 0.32f)
                    lineTo(w * 0.5f, h * 0.54f)
                    lineTo(w * 0.5f, h * 0.92f)
                    lineTo(w * 0.90f, h * 0.70f)
                    close()
                }
                drawPath(leftPath, sideLeft)
                drawPath(rightPath, sideRight)
                drawPath(topPath, topColor)
                // Subtle crystalline sheen for ores/glass
                if (item.blockType in listOf(BlockType.DIAMOND_ORE, BlockType.EMERALD_ORE, BlockType.GOLD_ORE, BlockType.IRON_ORE, BlockType.COAL_ORE)) {
                    drawCircle(baseColor, radius = w * 0.10f, center = Offset(w * 0.30f, h * 0.62f))
                    drawCircle(baseColor, radius = w * 0.08f, center = Offset(w * 0.70f, h * 0.56f))
                }
                drawPath(topPath, Color.White.copy(alpha = 0.22f), style = Stroke(1.5f))
            }
            item.isArmor -> {
                val chest = Path().apply {
                    moveTo(w * 0.24f, h * 0.18f)
                    lineTo(w * 0.42f, h * 0.26f)
                    lineTo(w * 0.58f, h * 0.26f)
                    lineTo(w * 0.76f, h * 0.18f)
                    lineTo(w * 0.88f, h * 0.40f)
                    lineTo(w * 0.74f, h * 0.50f)
                    lineTo(w * 0.70f, h * 0.86f)
                    lineTo(w * 0.30f, h * 0.86f)
                    lineTo(w * 0.26f, h * 0.50f)
                    lineTo(w * 0.12f, h * 0.40f)
                    close()
                }
                drawPath(chest, baseColor)
                drawPath(chest, Color.White.copy(alpha = 0.35f), style = Stroke(2f))
            }
            item.isFood -> {
                drawCircle(baseColor, radius = w * 0.32f, center = Offset(w * 0.5f, h * 0.56f))
                drawCircle(Color.White.copy(alpha = 0.28f), radius = w * 0.10f, center = Offset(w * 0.38f, h * 0.44f))
                if (item == ItemType.APPLE) {
                    drawLine(Color(0xFF5D4037), Offset(w * 0.5f, h * 0.26f), Offset(w * 0.58f, h * 0.10f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                    drawOval(Color(0xFF43A047), Offset(w * 0.52f, h * 0.12f), Size(w * 0.22f, h * 0.12f))
                }
            }
            item == ItemType.DIAMOND || item == ItemType.EMERALD -> {
                val gem = Path().apply {
                    moveTo(w * 0.5f, h * 0.12f)
                    lineTo(w * 0.84f, h * 0.5f)
                    lineTo(w * 0.5f, h * 0.88f)
                    lineTo(w * 0.16f, h * 0.5f)
                    close()
                }
                drawPath(gem, baseColor)
                drawPath(gem, Color.White.copy(alpha = 0.5f), style = Stroke(2f))
            }
            else -> {
                drawRoundRect(baseColor, Offset(w * 0.20f, h * 0.24f), Size(w * 0.60f, h * 0.52f), CornerRadius(w * 0.14f))
                drawRoundRect(Color.White.copy(alpha = 0.25f), Offset(w * 0.20f, h * 0.24f), Size(w * 0.60f, h * 0.52f), CornerRadius(w * 0.14f), style = Stroke(2f))
            }
        }
    }
}
