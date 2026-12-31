package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.model.BiomeStyle
import com.example.game.model.HudSnapshot
import com.example.game.model.LevelHazard
import com.example.game.model.PlanetId
import com.example.game.world.WorldBuilder
import com.example.ui.theme.EclipseCyan
import com.example.ui.theme.LampAmber
import com.example.ui.theme.LampAmberBright
import com.example.ui.theme.MistGrey
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RarityMythic
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.VoidBlack
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Interactive Galactic World Map showing all 10 distinct VOIDBOUND worlds,
 * glowing nebula routes, illustrated miniature planet nodes, dominant enemies,
 * sector hazards, and Sector I / II deployment controls.
 */
@Composable
fun WorldMapScreen(
    worldBuilder: WorldBuilder,
    hud: HudSnapshot,
    onSelectSector: (PlanetId, Int) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    var selectedPlanet by remember { mutableStateOf(hud.planetId) }
    var selectedSector by remember { mutableIntStateOf(1) }

    val inf = rememberInfiniteTransition(label = "map_stars")
    val pulse by inf.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse",
    )

    val stars = remember {
        val rng = Random(2049)
        List(90) { Triple(rng.nextFloat(), rng.nextFloat(), 1f + rng.nextFloat() * 2.2f) }
    }

    val previewBg = if (LocalInspectionMode.current) painterResource(R.drawable.img_world_map_bg) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack),
    ) {
        // Generated deep-space nebula backdrop loaded asynchronously with Coil
        AsyncImage(
            model = R.drawable.img_world_map_bg,
            contentDescription = "Deep space galactic atlas backdrop",
            placeholder = previewBg,
            error = previewBg,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle atmospheric veil, twinkling starfield & glowing orbital hyperspace routes
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(Color(0x6604060D))
            // Soft galaxy nebula blooms
            drawCircle(
                Brush.radialGradient(listOf(Color(0x289A4FFF), Color.Transparent), Offset(size.width * 0.25f, size.height * 0.28f), size.width * 0.6f),
                radius = size.width * 0.6f,
                center = Offset(size.width * 0.25f, size.height * 0.28f),
            )
            drawCircle(
                Brush.radialGradient(listOf(Color(0x242CE0E0), Color.Transparent), Offset(size.width * 0.78f, size.height * 0.62f), size.width * 0.55f),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.78f, size.height * 0.62f),
            )
            // Stars
            stars.forEachIndexed { i, (sx, sy, r) ->
                val a = ((0.35f + 0.5f * ((i % 3) / 2f)) * pulse).coerceIn(0.15f, 1f)
                drawCircle(Color.White.copy(alpha = a), radius = r, center = Offset(sx * size.width, sy * size.height))
            }

            // Route lines connecting all 10 worlds in progression order
            val topPad = size.height * 0.13f
            val usableH = size.height * 0.61f
            val sorted = PlanetId.entries.sortedBy { it.order }
            for (i in 0 until sorted.lastIndex) {
                val p1 = sorted[i]; val p2 = sorted[i + 1]
                val a = Offset(p1.mapX * size.width, topPad + p1.mapY * usableH)
                val b = Offset(p2.mapX * size.width, topPad + p2.mapY * usableH)
                val unlocked = hud.unlockedPlanetIds.contains(p2.id) || hud.starShards >= p2.requiredShardsToUnlock
                drawLine(
                    color = if (unlocked) EclipseCyan.copy(alpha = 0.62f) else ObsidianBorder.copy(alpha = 0.55f),
                    start = a,
                    end = b,
                    strokeWidth = if (unlocked) 3.dp.toPx() else 2.dp.toPx(),
                    pathEffect = if (unlocked) null else PathEffect.dashPathEffect(floatArrayOf(14f, 12f)),
                )
            }
        }

        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = onBack,
                colors = IconButtonDefaults.iconButtonColors(containerColor = ObsidianSurface.copy(alpha = 0.85f), contentColor = StarlightWhite),
                modifier = Modifier.testTag("world_map_back_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("GALACTIC ATLAS", style = MaterialTheme.typography.titleMedium, color = StarlightWhite, letterSpacing = 2.sp)
                Text("10 WORLDS · 20 SECTORS", style = MaterialTheme.typography.labelSmall, color = EclipseCyan, fontSize = 10.sp)
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = ObsidianSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, RarityMythic.copy(alpha = 0.65f)),
            ) {
                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = RarityMythic, modifier = Modifier.size(14.dp))
                    Text("${hud.starShards}", style = MaterialTheme.typography.labelLarge, color = RarityMythic)
                }
            }
        }

        // Interactive Illustrated Planet Nodes
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 80.dp, bottom = 215.dp),
        ) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()
            PlanetId.entries.forEach { planet ->
                val unlocked = hud.unlockedPlanetIds.contains(planet.id) || hud.starShards >= planet.requiredShardsToUnlock
                val isSelected = selectedPlanet == planet
                val nodeSizeDp = if (isSelected) 64.dp else 54.dp
                val halfNodePx = with(androidx.compose.ui.platform.LocalDensity.current) { (nodeSizeDp / 2).toPx() }
                val cx = (planet.mapX * wPx - halfNodePx).roundToInt()
                val cy = (planet.mapY * hPx - halfNodePx).roundToInt()

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .offset { IntOffset(cx, cy) }
                        .clickable { selectedPlanet = planet; selectedSector = 1 }
                        .testTag("map_node_${planet.id}"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(nodeSizeDp)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val accent = Color(planet.accentGlowColor)
                            if (isSelected) {
                                drawCircle(accent.copy(alpha = 0.35f * pulse), radius = size.minDimension * 0.56f)
                                drawCircle(accent, radius = size.minDimension * 0.52f, style = Stroke(2.5.dp.toPx()))
                            }
                            val base = Color(planet.groundBaseColor)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(if (unlocked) accent.copy(alpha = 0.85f) else Color(0xFF363C4A), base),
                                    center = Offset(size.width * 0.35f, size.height * 0.32f),
                                    radius = size.minDimension * 0.5f,
                                ),
                                radius = size.minDimension * 0.42f,
                            )
                            // Distinct planetary silhouette ring for Space Station & Lost Civilization
                            if (planet.biome == BiomeStyle.SPACE_STATION || planet.biome == BiomeStyle.ANCIENT_RUINS) {
                                drawOval(
                                    color = accent.copy(alpha = 0.72f),
                                    topLeft = Offset(size.width * 0.04f, size.height * 0.40f),
                                    size = androidx.compose.ui.geometry.Size(size.width * 0.92f, size.height * 0.22f),
                                    style = Stroke(2.dp.toPx()),
                                )
                            }
                        }
                        if (!unlocked) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = StarlightWhite.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(
                        text = planet.displayName.split(" ").first(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium),
                        color = if (isSelected) LampAmberBright else if (unlocked) StarlightWhite else MistGrey,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Bottom World Briefing Card with Sector I / II selector + Deploy Button
        AnimatedVisibility(
            visible = true,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            val unlocked = hud.unlockedPlanetIds.contains(selectedPlanet.id) || hud.starShards >= selectedPlanet.requiredShardsToUnlock
            val sectorArea = remember(selectedPlanet, selectedSector) { worldBuilder.getPlanetSector(selectedPlanet, selectedSector) }
            val accent = Color(selectedPlanet.accentGlowColor)

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.5.dp, if (unlocked) accent.copy(alpha = 0.8f) else ObsidianBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(selectedPlanet.displayName.uppercase(), style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                            Text("Enemies: ${selectedPlanet.dominantEnemies}", style = MaterialTheme.typography.bodyMedium, color = MistGrey, fontSize = 12.sp)
                        }
                        if (sectorArea.hazard != LevelHazard.NONE) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(sectorArea.hazard.badgeColorInt).copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, Color(sectorArea.hazard.badgeColorInt).copy(alpha = 0.7f)),
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = Color(sectorArea.hazard.badgeColorInt), modifier = Modifier.size(12.dp))
                                    Text(sectorArea.hazard.label.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color(sectorArea.hazard.badgeColorInt))
                                }
                            }
                        }
                    }

                    // Sector I / II toggle chips
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(1, 2).forEach { s ->
                            val active = selectedSector == s
                            Surface(
                                onClick = { selectedSector = s },
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) accent.copy(alpha = 0.24f) else VoidBlack.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, if (active) accent else ObsidianBorder),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (s == 1) "SECTOR I" else "SECTOR II · DEEP",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) accent else MistGrey,
                                    )
                                }
                            }
                        }
                    }

                    VoidGameButton(
                        text = if (unlocked) "Deploy to ${sectorArea.name}" else "Requires ${selectedPlanet.requiredShardsToUnlock} Star-Shard(s)",
                        icon = if (unlocked) Icons.Rounded.PlayArrow else Icons.Rounded.Lock,
                        style = if (unlocked) GameButtonStyle.PRIMARY_AMBER else GameButtonStyle.OBSIDIAN_IRON,
                        enabled = unlocked,
                        onClick = { onSelectSector(selectedPlanet, selectedSector) },
                        height = 50.dp,
                        testTag = "deploy_sector_button",
                    )
                }
            }
        }
    }
}
