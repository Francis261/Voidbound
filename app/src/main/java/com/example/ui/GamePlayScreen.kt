package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DoorFront
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.game.engine.GameEngine
import com.example.game.engine.GameRenderer
import com.example.game.engine.VoidboundGameView
import com.example.game.model.GameSettings
import com.example.game.model.HudSnapshot
import com.example.game.model.InteractTarget
import com.example.game.model.TreasureRarity
import com.example.ui.theme.AbyssCrimson
import com.example.ui.theme.EclipseCyan
import com.example.ui.theme.LampAmber
import com.example.ui.theme.LampAmberBright
import com.example.ui.theme.MistGrey
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RarityCommon
import com.example.ui.theme.RarityEpic
import com.example.ui.theme.RarityMythic
import com.example.ui.theme.RarityRare
import com.example.ui.theme.RelicViolet
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.VerdantSpore
import com.example.ui.theme.VoidBlack
import kotlin.math.hypot

@Composable
fun GamePlayScreen(
    engine: GameEngine,
    renderer: GameRenderer,
    hud: HudSnapshot,
    settings: GameSettings,
    statusBanner: String?,
    onHudTick: () -> Unit,
    onJoystick: (Float, Float) -> Unit,
    onInteract: () -> Unit,
    onFlare: () -> Unit,
    onStrike: () -> Unit,
    onMedkit: () -> Unit,
    onPause: () -> Unit,
    onOpenInventory: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack),
    ) {
        // Full-bleed hardware-accelerated 2D game viewport with real-time raycast lighting
        AndroidView(
            factory = { ctx ->
                VoidboundGameView(
                    context = ctx,
                    engine = engine,
                    renderer = renderer,
                    onHudTick = onHudTick,
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("game_viewport"),
        )

        // Minimal, atmospheric top HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                // Top-left: Health + Lamp status + compact resources
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianSurface.copy(alpha = 0.72f),
                        border = BorderStroke(
                            1.dp,
                            if (hud.lampInterference) RelicViolet.copy(alpha = 0.8f) else ObsidianBorder.copy(alpha = 0.85f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // Lamp stability ring
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(32.dp),
                            ) {
                                val lampTint = if (hud.lampInterference) RelicViolet else LampAmber
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.14f),
                                        style = Stroke(width = 3.dp.toPx()),
                                    )
                                    drawArc(
                                        color = lampTint,
                                        startAngle = -90f,
                                        sweepAngle = 360f * (hud.lampCharge / 100f).coerceIn(0f, 1f),
                                        useCenter = false,
                                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.LightMode,
                                    contentDescription = "Lamp energy",
                                    tint = if (hud.lampInterference) RelicViolet else LampAmberBright,
                                    modifier = Modifier.size(16.dp),
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                // HP Bar
                                val hpFrac = (hud.hp / hud.maxHp).coerceIn(0f, 1f)
                                Box(
                                    modifier = Modifier
                                        .width(96.dp)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.White.copy(alpha = 0.12f)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(hpFrac)
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (hpFrac < 0.3f) AbyssCrimson else VerdantSpore),
                                    )
                                }
                                // Stamina thin bar
                                val stamFrac = (hud.stamina / 100f).coerceIn(0f, 1f)
                                Box(
                                    modifier = Modifier
                                        .width(96.dp)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color.White.copy(alpha = 0.10f)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(stamFrac)
                                            .height(3.dp)
                                            .background(EclipseCyan.copy(alpha = 0.85f)),
                                    )
                                }
                            }
                        }
                    }

                    // Compact resource pill
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianSurface.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, ObsidianBorder.copy(alpha = 0.6f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ResourceMini(Icons.Rounded.MonetizationOn, LampAmber, hud.coins)
                            ResourceMini(Icons.Rounded.Diamond, EclipseCyan, hud.crystals)
                            if (hud.keys > 0) {
                                ResourceMini(Icons.Rounded.Key, RelicViolet, hud.keys)
                            }
                            if (hud.starShards > 0) {
                                ResourceMini(Icons.Rounded.AutoAwesome, RarityMythic, hud.starShards)
                            }
                        }
                    }
                }

                // Top-right: Area info + Pack & Pause buttons (48dp touch targets!)
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianSurface.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, ObsidianBorder.copy(alpha = 0.8f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.End,
                            ) {
                                Text(
                                    text = hud.areaName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StarlightWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${hud.explorationPercent}% · ${if (hud.isInRoom) "INTERIOR" else hud.planetName}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = EclipseCyan.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Box {
                            IconButton(
                                onClick = onOpenInventory,
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = ObsidianSurface.copy(alpha = 0.78f),
                                    contentColor = if (hud.upgradeHintAvailable) LampAmberBright else StarlightWhite,
                                ),
                                modifier = Modifier.testTag("hud_inventory_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Backpack,
                                    contentDescription = "Expedition Pack and Upgrades",
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            if (hud.upgradeHintAvailable) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 8.dp, end = 8.dp)
                                        .size(8.dp)
                                        .background(LampAmber, CircleShape),
                                )
                            }
                        }

                        IconButton(
                            onClick = onPause,
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = ObsidianSurface.copy(alpha = 0.78f),
                                contentColor = StarlightWhite,
                            ),
                            modifier = Modifier.testTag("hud_pause_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Pause,
                                contentDescription = "Pause game",
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    if (hud.lampInterference) {
                        Text(
                            text = "LAMP INTERFERENCE",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = RelicViolet,
                            letterSpacing = 1.4.sp,
                        )
                    }
                }
            }

            // Boss Health Bar when fighting Sentinel / Archon
            AnimatedVisibility(
                visible = hud.activeBossName != null,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically(),
            ) {
                hud.activeBossName?.let { bossName ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, AbyssCrimson.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, start = 20.dp, end = 20.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = bossName.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = AbyssCrimson,
                                letterSpacing = 1.6.sp,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.White.copy(alpha = 0.12f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(hud.activeBossHpFrac)
                                        .height(7.dp)
                                        .background(AbyssCrimson),
                                )
                            }
                        }
                    }
                }
            }

            // Treasure / Status Toast Notification
            AnimatedVisibility(
                visible = hud.toast != null || statusBanner != null,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val toast = hud.toast
                    if (toast != null) {
                        val rarityColor = when (toast.rarity) {
                            TreasureRarity.COMMON -> RarityCommon
                            TreasureRarity.RARE -> RarityRare
                            TreasureRarity.EPIC -> RarityEpic
                            TreasureRarity.MYTHIC -> RarityMythic
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianSurface.copy(alpha = 0.90f),
                            border = BorderStroke(1.dp, rarityColor.copy(alpha = 0.78f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = rarityColor,
                                    modifier = Modifier.size(18.dp),
                                )
                                Column {
                                    Text(
                                        text = "${toast.rarity.label.uppercase()} · ${toast.name}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = rarityColor,
                                    )
                                    Text(
                                        text = toast.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MistGrey,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    } else if (statusBanner != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianSurface.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, VerdantSpore.copy(alpha = 0.6f)),
                        ) {
                            Text(
                                text = statusBanner,
                                style = MaterialTheme.typography.labelSmall,
                                color = VerdantSpore,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
        }

        // Bottom Controls Layer (respects navigationBars!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            if (!settings.leftHandedControls) {
                VirtualJoystick(onMove = onJoystick)
                ActionCluster(
                    hud = hud,
                    onInteract = onInteract,
                    onFlare = onFlare,
                    onStrike = onStrike,
                    onMedkit = onMedkit,
                )
            } else {
                ActionCluster(
                    hud = hud,
                    onInteract = onInteract,
                    onFlare = onFlare,
                    onStrike = onStrike,
                    onMedkit = onMedkit,
                )
                VirtualJoystick(onMove = onJoystick)
            }
        }
    }
}

@Composable
private fun ResourceMini(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    value: Int,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = StarlightWhite,
        )
    }
}

@Composable
private fun VirtualJoystick(onMove: (Float, Float) -> Unit) {
    var active by remember { mutableStateOf(false) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var knob by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .size(152.dp)
            .testTag("virtual_joystick")
            .pointerInput(Unit) {
                val maxRadius = 56.dp.toPx()
                val restCenter = Offset(size.width * 0.48f, size.height * 0.56f)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    active = true
                    origin = Offset(
                        down.position.x.coerceIn(maxRadius * 0.5f, size.width - maxRadius * 0.5f),
                        down.position.y.coerceIn(maxRadius * 0.5f, size.height - maxRadius * 0.5f),
                    )
                    knob = origin
                    onMove(0f, 0f)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            active = false
                            origin = restCenter
                            knob = restCenter
                            onMove(0f, 0f)
                            break
                        }
                        val dx = change.position.x - origin.x
                        val dy = change.position.y - origin.y
                        val dist = hypot(dx, dy)
                        val clamped = dist.coerceAtMost(maxRadius)
                        val nx = if (dist > 0.01f) dx / dist else 0f
                        val ny = if (dist > 0.01f) dy / dist else 0f
                        knob = Offset(origin.x + nx * clamped, origin.y + ny * clamped)
                        onMove(nx * (clamped / maxRadius), ny * (clamped / maxRadius))
                        change.consume()
                    }
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rest = Offset(size.width * 0.48f, size.height * 0.56f)
            val basePos = if (active) origin else rest
            val knobPos = if (active) knob else rest
            val outerR = 54.dp.toPx()
            val innerR = 23.dp.toPx()

            drawCircle(
                color = ObsidianSurface.copy(alpha = if (active) 0.52f else 0.30f),
                radius = outerR,
                center = basePos,
            )
            drawCircle(
                color = (if (active) LampAmber else StarlightWhite).copy(alpha = if (active) 0.55f else 0.22f),
                radius = outerR,
                center = basePos,
                style = Stroke(width = 1.6.dp.toPx()),
            )
            drawCircle(
                color = (if (active) LampAmberBright else StarlightWhite).copy(alpha = if (active) 0.78f else 0.35f),
                radius = innerR,
                center = knobPos,
            )
        }
    }
}

@Composable
private fun ActionCluster(
    hud: HudSnapshot,
    onInteract: () -> Unit,
    onFlare: () -> Unit,
    onStrike: () -> Unit,
    onMedkit: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Contextual Interact Prompt (Door / Portal / Shrine)
        AnimatedVisibility(
            visible = hud.interactTarget != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
        ) {
            val target = hud.interactTarget
            if (target != null) {
                val accent = when (target) {
                    is InteractTarget.Portal -> if (target.activated) EclipseCyan else LampAmber
                    is InteractTarget.Door -> if (target.locked) RelicViolet else LampAmberBright
                    is InteractTarget.Shrine -> VerdantSpore
                }
                val icon = when (target) {
                    is InteractTarget.Portal -> Icons.Rounded.AutoAwesome
                    is InteractTarget.Door -> if (target.locked) Icons.Rounded.Key else Icons.Rounded.DoorFront
                    is InteractTarget.Shrine -> Icons.Rounded.WbSunny
                }
                Surface(
                    onClick = onInteract,
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianSurface.copy(alpha = 0.88f),
                    border = BorderStroke(1.5.dp, accent),
                    modifier = Modifier.testTag("interact_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(icon, contentDescription = target.label, tint = accent, modifier = Modifier.size(18.dp))
                        Column {
                            Text(target.label, style = MaterialTheme.typography.labelLarge, color = accent)
                            Text(target.subLabel, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = MistGrey)
                        }
                    }
                }
            }
        }

        // Quick Medkit chip if carrying medkits and injured
        if (hud.medkits > 0) {
            Surface(
                onClick = onMedkit,
                shape = CircleShape,
                color = ObsidianSurface.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, if (hud.hp < hud.maxHp) VerdantSpore else ObsidianBorder),
                modifier = Modifier.testTag("medkit_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Rounded.LocalHospital, contentDescription = "Use Medkit", tint = VerdantSpore, modifier = Modifier.size(16.dp))
                    Text("${hud.medkits}", style = MaterialTheme.typography.labelSmall, color = StarlightWhite)
                }
            }
        }

        // Primary Combat & Light Flare buttons
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            // Light Flare Burst
            CircularActionButton(
                label = "FLARE",
                icon = Icons.Rounded.FlashOn,
                accentColor = LampAmberBright,
                cooldownFrac = hud.flareCooldownFrac,
                enabled = hud.flareCooldownFrac <= 0f && hud.lampCharge >= 20f,
                onClick = onFlare,
                sizeDp = 58,
                tag = "flare_button",
            )

            // Lantern-Edge Strike
            CircularActionButton(
                label = "STRIKE",
                icon = Icons.Rounded.Bolt,
                accentColor = EclipseCyan,
                cooldownFrac = hud.strikeCooldownFrac,
                enabled = hud.strikeCooldownFrac <= 0f,
                onClick = onStrike,
                sizeDp = 68,
                tag = "strike_button",
            )
        }
    }
}

@Composable
private fun CircularActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    cooldownFrac: Float,
    enabled: Boolean,
    onClick: () -> Unit,
    sizeDp: Int,
    tag: String,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = ObsidianSurface.copy(alpha = if (enabled) 0.80f else 0.48f),
        border = BorderStroke(1.5.dp, if (enabled) accentColor.copy(alpha = 0.82f) else ObsidianBorder),
        modifier = Modifier
            .size(sizeDp.dp)
            .testTag(tag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (cooldownFrac > 0f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = accentColor.copy(alpha = 0.55f),
                        startAngle = -90f,
                        sweepAngle = 360f * (1f - cooldownFrac),
                        useCenter = false,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (enabled) accentColor else MistGrey,
                    modifier = Modifier.size((sizeDp * 0.36f).dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                    color = if (enabled) StarlightWhite else MistGrey,
                    letterSpacing = 0.8.sp,
                )
            }
        }
    }
}
