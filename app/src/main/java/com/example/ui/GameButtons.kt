package com.example.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LampAmber
import com.example.ui.theme.LampAmberBright
import com.example.ui.theme.MistGrey
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.VoidBlack

enum class GameButtonStyle {
    PRIMARY_AMBER,
    ARCANE_CYAN,
    DANGER_CRIMSON,
    OBSIDIAN_IRON,
}

private fun chamferShape(cutPx: Float) = GenericShape { size, _ ->
    val c = cutPx.coerceAtMost(minOf(size.width, size.height) * 0.35f)
    moveTo(c, 0f)
    lineTo(size.width - c, 0f)
    lineTo(size.width, c)
    lineTo(size.width, size.height - c)
    lineTo(size.width - c, size.height)
    lineTo(c, size.height)
    lineTo(0f, size.height - c)
    lineTo(0f, c)
    close()
}

/**
 * Tactile 3D chamfered game button with raised metallic bevel lip, glossy highlight,
 * riveted corner accents, engraved inner frame, and spring depression feedback.
 */
@Composable
fun VoidGameButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GameButtonStyle = GameButtonStyle.PRIMARY_AMBER,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 54.dp,
    testTag: String? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(stiffness = 650f, dampingRatio = 0.6f),
        label = "btn_scale",
    )

    val (topColor, botColor, bevelColor, borderColor, textColor) = when {
        !enabled -> listOf(Color(0xFF1D2330), Color(0xFF121620), Color(0xFF0A0D14), Color(0xFF2B3345), MistGrey)
        style == GameButtonStyle.PRIMARY_AMBER -> listOf(Color(0xFFFFD57A), Color(0xFFC87D1D), Color(0xFF6B3E07), Color(0xFFFFEAB5), VoidBlack)
        style == GameButtonStyle.ARCANE_CYAN -> listOf(Color(0xFF5AE8FF), Color(0xFF1789A8), Color(0xFF094254), Color(0xFFB8F6FF), VoidBlack)
        style == GameButtonStyle.DANGER_CRIMSON -> listOf(Color(0xFFF05E70), Color(0xFF9E1E32), Color(0xFF520B17), Color(0xFFFF9FAA), StarlightWhite)
        else -> listOf(Color(0xFF26334D), Color(0xFF111829), Color(0xFF070B14), Color(0xFF506794), StarlightWhite)
    }

    val bevelDp = if (pressed && enabled) 1.dp else 4.dp
    val pressOffsetY = if (pressed && enabled) 3.dp else 0.dp
    val shape = remember { chamferShape(26f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .height(height)
            .scale(scale)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .drawBehind {
                val cut = 10.dp.toPx()
                val lip = bevelDp.toPx()
                // Bottom solid raised bevel base
                val basePath = Path().apply {
                    moveTo(cut, lip)
                    lineTo(size.width - cut, lip)
                    lineTo(size.width, cut + lip)
                    lineTo(size.width, size.height)
                    lineTo(size.width - cut, size.height + 2.dp.toPx())
                    lineTo(cut, size.height + 2.dp.toPx())
                    lineTo(0f, size.height)
                    lineTo(0f, cut + lip)
                    close()
                }
                drawPath(basePath, color = bevelColor)

                // Raised metallic face plate
                val yOff = pressOffsetY.toPx()
                val fh = size.height - 4.dp.toPx()
                val facePath = Path().apply {
                    moveTo(cut, yOff)
                    lineTo(size.width - cut, yOff)
                    lineTo(size.width, cut + yOff)
                    lineTo(size.width, fh - cut + yOff)
                    lineTo(size.width - cut, fh + yOff)
                    lineTo(cut, fh + yOff)
                    lineTo(0f, fh - cut + yOff)
                    lineTo(0f, cut + yOff)
                    close()
                }
                drawPath(
                    path = facePath,
                    brush = Brush.verticalGradient(listOf(topColor, botColor), startY = yOff, endY = yOff + fh),
                )
                // Glossy top strip
                drawLine(
                    color = Color.White.copy(alpha = if (enabled) 0.42f else 0.08f),
                    start = Offset(cut + 2f, yOff + 2.dp.toPx()),
                    end = Offset(size.width - cut - 2f, yOff + 2.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                )
                // Engraved outer rim
                drawPath(facePath, color = borderColor.copy(alpha = if (enabled) 0.85f else 0.4f), style = Stroke(width = 1.6.dp.toPx()))
                // Corner rivets
                val rivetColor = borderColor.copy(alpha = 0.72f)
                drawCircle(rivetColor, radius = 2.2.dp.toPx(), center = Offset(cut + 6.dp.toPx(), yOff + fh * 0.5f))
                drawCircle(rivetColor, radius = 2.2.dp.toPx(), center = Offset(size.width - cut - 6.dp.toPx(), yOff + fh * 0.5f))
            }
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White.copy(alpha = 0.35f)),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .offset(y = pressOffsetY - 2.dp)
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = textColor, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                ),
                color = textColor,
            )
        }
    }
}

/**
 * Tactile circular bronze/obsidian RPG action medallion for combat & abilities.
 */
@Composable
fun GameActionMedallion(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    cooldownFrac: Float,
    enabled: Boolean,
    onClick: () -> Unit,
    sizeDp: Int,
    tag: String,
    badgeCount: Int? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.90f else 1f,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.55f),
        label = "med_scale",
    )

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(sizeDp.dp)
            .scale(scale)
            .testTag(tag)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = accentColor),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.5f
            // Raised shadow rim
            drawCircle(color = Color.Black.copy(alpha = 0.55f), radius = r, center = Offset(center.x, center.y + 3f))
            // Metallic outer ring
            drawCircle(
                brush = Brush.verticalGradient(
                    if (enabled) listOf(accentColor.copy(alpha = 0.95f), Color(0xFF1A2233))
                    else listOf(ObsidianBorder, Color(0xFF101520))
                ),
                radius = r - 1.dp.toPx(),
            )
            // Inner recessed obsidian core
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (enabled) ObsidianSurface.copy(alpha = 0.95f) else Color(0xFF0E131D),
                        Color(0xFF05070D),
                    ),
                    center = Offset(center.x, center.y - r * 0.25f),
                    radius = r,
                ),
                radius = r - 4.dp.toPx(),
            )
            // Cooldown sweep
            if (cooldownFrac > 0f) {
                drawArc(
                    color = accentColor.copy(alpha = 0.75f),
                    startAngle = -90f,
                    sweepAngle = 360f * (1f - cooldownFrac),
                    useCenter = false,
                    topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                    size = Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            // Glossy top crescent
            drawRoundRect(
                color = Color.White.copy(alpha = if (enabled) 0.16f else 0.04f),
                topLeft = Offset(r * 0.45f, 6.dp.toPx()),
                size = Size(r * 1.1f, r * 0.36f),
                cornerRadius = CornerRadius(r * 0.3f, r * 0.3f),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) accentColor else MistGrey,
                modifier = Modifier.size((sizeDp * 0.36f).dp),
            )
            Text(
                text = badgeCount?.toString() ?: label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = if (enabled) StarlightWhite else MistGrey,
                letterSpacing = 0.6.sp,
            )
        }
    }
}
