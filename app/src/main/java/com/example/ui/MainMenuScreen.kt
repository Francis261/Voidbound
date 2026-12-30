package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.model.SaveSummary
import com.example.ui.theme.EclipseCyan
import com.example.ui.theme.LampAmber
import com.example.ui.theme.LampAmberBright
import com.example.ui.theme.MistGrey
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.VoidBlack
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun MainMenuScreen(
    saveSummary: SaveSummary,
    onContinue: () -> Unit,
    onNewExpedition: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "menu_atmosphere")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing), RepeatMode.Restart),
        label = "drift",
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(3400), RepeatMode.Reverse),
        label = "pulse",
    )

    val motes = remember {
        val rng = Random(77)
        List(32) {
            Triple(rng.nextFloat(), rng.nextFloat(), 1.5f + rng.nextFloat() * 3.0f)
        }
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_menu_hero)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack),
    ) {
        // Full-bleed painterly key art loaded asynchronously with Coil
        AsyncImage(
            model = R.drawable.img_menu_hero,
            contentDescription = "Lone explorer holding a glowing lamp before ancient ruins",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Atmospheric gradient veil + breathing lantern bloom + floating embers/spores
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xD804060D),
                        Color(0x3304060D),
                        Color(0x2204060D),
                        Color(0xE804060D),
                    ),
                )
            )

            // Warm lantern radial glow breathing near lower center
            if (size.width > 2f && size.height > 2f) {
                val lampCenter = Offset(size.width * 0.42f, size.height * 0.72f)
                val glowRadius = (size.width * 0.48f).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x55F6B74E).copy(alpha = 0.24f * glowPulse),
                            Color.Transparent,
                        ),
                        center = lampCenter,
                        radius = glowRadius,
                    ),
                    radius = glowRadius,
                    center = lampCenter,
                )
            }

            // Drifting dust motes / cyan portal spores
            motes.forEachIndexed { idx, (fx, fy, rad) ->
                val y = ((fy - drift * (0.28f + (idx % 3) * 0.08f)) % 1f + 1f) % 1f
                val x = fx + sin((drift * 6.28f + idx).toDouble()).toFloat() * 0.018f
                val color = if (idx % 3 == 0) LampAmberBright else EclipseCyan
                drawCircle(
                    color = color.copy(alpha = (0.25f + 0.45f * glowPulse) * (0.4f + (idx % 5) * 0.12f)),
                    radius = rad * density,
                    center = Offset(x * size.width, y * size.height),
                )
            }
        }

        // Foreground Menu Layout
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 24.dp)
                .widthIn(max = 500.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(42.dp))

            // Subtle crest badge
            Surface(
                shape = RoundedCornerShape(50),
                color = ObsidianSurface.copy(alpha = 0.68f),
                border = BorderStroke(1.dp, EclipseCyan.copy(alpha = 0.42f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = EclipseCyan,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "EXPLORATION · SURVIVAL · MYSTERY",
                        style = MaterialTheme.typography.labelSmall,
                        color = EclipseCyan,
                        letterSpacing = 1.6.sp,
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = stringResource(R.string.game_title),
                style = MaterialTheme.typography.displayLarge.copy(
                    shadow = Shadow(
                        color = LampAmber.copy(alpha = 0.55f),
                        offset = Offset(0f, 0f),
                        blurRadius = 30f,
                    )
                ),
                color = StarlightWhite,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.game_tagline),
                style = MaterialTheme.typography.labelSmall,
                color = LampAmberBright.copy(alpha = 0.88f),
                letterSpacing = 1.8.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp),
            )

            Spacer(modifier = Modifier.weight(1f))

            if (saveSummary.exists) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianSurface.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = saveSummary.areaName.uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                color = LampAmberBright,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${saveSummary.planetName} · ${saveSummary.explorationPercent}% explored",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MistGrey,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${saveSummary.treasuresFound}/${saveSummary.totalTreasures}",
                                style = MaterialTheme.typography.titleMedium,
                                color = StarlightWhite,
                            )
                            Text(
                                text = "RELICS",
                                style = MaterialTheme.typography.labelSmall,
                                color = EclipseCyan,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onContinue,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LampAmber,
                        contentColor = VoidBlack,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("continue_expedition_button"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.menu_continue), style = MaterialTheme.typography.labelLarge)
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onNewExpedition,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObsidianBorder.copy(alpha = 0.9f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianSurface.copy(alpha = 0.65f),
                        contentColor = StarlightWhite,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("new_expedition_button"),
                ) {
                    Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.menu_new_expedition), style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Button(
                    onClick = onNewExpedition,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LampAmber,
                        contentColor = VoidBlack,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("new_expedition_button"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.menu_new_expedition), style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ObsidianBorder.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ObsidianSurface.copy(alpha = 0.45f),
                    contentColor = MistGrey,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("menu_settings_button"),
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.menu_settings), style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
