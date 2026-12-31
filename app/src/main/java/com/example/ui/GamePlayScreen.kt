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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DoorFront
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.R
import com.example.game.engine.GameEngine
import com.example.game.engine.GameRenderer
import com.example.game.engine.VoidboundGameView
import com.example.game.model.GameSettings
import com.example.game.model.HudSnapshot
import com.example.game.model.InteractTarget
import com.example.game.model.LevelHazard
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
    onSpell: () -> Unit,
    onMedkit: () -> Unit,
    onSpeedPotion: () -> Unit,
    onOilPotion: () -> Unit,
    onOpenMap: () -> Unit,
    onPause: () -> Unit,
    onOpenInventory: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack),
    ) {
        AndroidView(
            factory = { ctx -> VoidboundGameView(ctx, engine, renderer, onHudTick) },
            modifier = Modifier.fillMaxSize().testTag("game_viewport"),
        )

        // Top HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianSurface.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, if (hud.lampInterference) RelicViolet else ObsidianBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(30.dp)) {
                                val lampTint = if (hud.lampInterference) RelicViolet else if (hud.oilBoostActive) RarityMythic else LampAmber
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawCircle(Color.White.copy(alpha = 0.14f), style = Stroke(3.dp.toPx()))
                                    drawArc(lampTint, -90f, 360f * (hud.lampCharge / 100f).coerceIn(0f, 1f), false, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                                }
                                Icon(Icons.Rounded.LightMode, contentDescription = "Lamp energy", tint = lampTint, modifier = Modifier.size(15.dp))
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                val hpFrac = (hud.hp / hud.maxHp).coerceIn(0f, 1f)
                                Box(Modifier.width(90.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.12f))) {
                                    Box(Modifier.fillMaxWidth(hpFrac).height(8.dp).clip(RoundedCornerShape(4.dp)).background(if (hpFrac < 0.3f) AbyssCrimson else VerdantSpore))
                                }
                                val stamFrac = (hud.stamina / 100f).coerceIn(0f, 1f)
                                Box(Modifier.width(90.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.10f))) {
                                    Box(Modifier.fillMaxWidth(stamFrac).height(3.dp).background(if (hud.speedBoostActive) RarityMythic else EclipseCyan))
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = ObsidianSurface.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, ObsidianBorder.copy(alpha = 0.7f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            ResourceMini(Icons.Rounded.MonetizationOn, LampAmber, hud.coins)
                            ResourceMini(Icons.Rounded.Diamond, EclipseCyan, hud.crystals)
                            if (hud.keys > 0) ResourceMini(Icons.Rounded.Key, RelicViolet, hud.keys)
                            if (hud.starShards > 0) ResourceMini(Icons.Rounded.AutoAwesome, RarityMythic, hud.starShards)
                        }
                    }

                    // Active Sector Quest Tracker Pill
                    val qTitle = hud.questTitle
                    if (qTitle != null) {
                        val qCol = if (hud.questCompleted) VerdantSpore else LampAmberBright
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = ObsidianSurface.copy(alpha = 0.74f),
                            border = BorderStroke(1.dp, qCol.copy(alpha = 0.55f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Rounded.TaskAlt, contentDescription = null, tint = qCol, modifier = Modifier.size(12.dp))
                                Text(
                                    text = if (hud.questCompleted) "COMPLETE · $qTitle" else "$qTitle · ${hud.questProgressText ?: ""}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = qCol,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onOpenMap,
                        colors = IconButtonDefaults.iconButtonColors(containerColor = ObsidianSurface.copy(alpha = 0.80f), contentColor = EclipseCyan),
                        modifier = Modifier.testTag("hud_map_button"),
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = "Galactic World Map", modifier = Modifier.size(20.dp))
                    }
                    Box {
                        IconButton(
                            onClick = onOpenInventory,
                            colors = IconButtonDefaults.iconButtonColors(containerColor = ObsidianSurface.copy(alpha = 0.80f), contentColor = if (hud.upgradeHintAvailable) LampAmberBright else StarlightWhite),
                            modifier = Modifier.testTag("hud_inventory_button"),
                        ) {
                            Icon(Icons.Rounded.Backpack, contentDescription = "Arsenal & Upgrades", modifier = Modifier.size(20.dp))
                        }
                        if (hud.upgradeHintAvailable) {
                            Box(Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 8.dp).size(8.dp).background(LampAmber, CircleShape))
                        }
                    }
                    IconButton(
                        onClick = onPause,
                        colors = IconButtonDefaults.iconButtonColors(containerColor = ObsidianSurface.copy(alpha = 0.80f), contentColor = StarlightWhite),
                        modifier = Modifier.testTag("hud_pause_button"),
                    ) {
                        Icon(Icons.Rounded.Pause, contentDescription = "Pause", modifier = Modifier.size(21.dp))
                    }
                }
            }

            // World hazard countdown / magma warning chip
            if (hud.activeHazard != LevelHazard.NONE) {
                Spacer(modifier = Modifier.height(6.dp))
                val hzColor = Color(hud.activeHazard.badgeColorInt)
                val hzText = when (hud.activeHazard) {
                    LevelHazard.COLLAPSE_TIMER -> {
                        val s = hud.hazardTimeRemainingSec.toInt().coerceAtLeast(0)
                        "COLLAPSE IN %d:%02d".format(s / 60, s % 60)
                    }
                    LevelHazard.RISING_LAVA -> "MAGMA RISING · ${(hud.hazardProgressFrac * 100).toInt()}%"
                    else -> hud.activeHazard.label.uppercase()
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianSurface.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, hzColor.copy(alpha = 0.8f)),
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = hzColor, modifier = Modifier.size(14.dp))
                        Text(hzText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = hzColor, letterSpacing = 1.2.sp)
                    }
                }
            }

            // Urgent Mimic trap warning!
            AnimatedVisibility(visible = hud.isGrabbedByMimic) {
                Box(Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AbyssCrimson.copy(alpha = 0.9f),
                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f)),
                    ) {
                        Text(
                            "MIMIC TRAP! STRIKE OR FLARE TO BREAK FREE!",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // Boss Encounter Reveal Banner (with atmospheric boss art!)
            AnimatedVisibility(visible = hud.bossBannerTitle != null, enter = fadeIn() + slideInVertically(), exit = fadeOut() + slideOutVertically()) {
                val bTitle = hud.bossBannerTitle
                if (bTitle != null) {
                    val previewBoss = if (LocalInspectionMode.current) painterResource(R.drawable.img_boss_citadel) else null
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, start = 14.dp, end = 14.dp)
                            .height(74.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianSurface),
                    ) {
                        AsyncImage(
                            model = R.drawable.img_boss_citadel,
                            contentDescription = "Boss encounter banner",
                            placeholder = previewBoss,
                            error = previewBoss,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xAA0C040A)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(bTitle, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = AbyssCrimson, letterSpacing = 1.6.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                hud.bossBannerSubtitle?.let { sub ->
                                    Text(sub, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), color = StarlightWhite.copy(alpha = 0.9f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            // Boss Health Bar with Phase Badge
            AnimatedVisibility(visible = hud.activeBossName != null, enter = fadeIn() + slideInVertically(), exit = fadeOut() + slideOutVertically()) {
                hud.activeBossName?.let { bossName ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianSurface.copy(alpha = 0.88f),
                        border = BorderStroke(1.2.dp, if (hud.activeBossPhase >= 2) RarityMythic.copy(alpha = 0.85f) else AbyssCrimson.copy(alpha = 0.8f)),
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 18.dp, end = 18.dp),
                    ) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(bossName.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp), color = AbyssCrimson, letterSpacing = 1.4.sp)
                                if (hud.activeBossPhase >= 2) {
                                    Text("PHASE II", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = RarityMythic)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.14f))) {
                                Box(Modifier.fillMaxWidth(hud.activeBossHpFrac).height(8.dp).background(if (hud.activeBossPhase >= 2) Color(0xFFFF6842) else AbyssCrimson))
                            }
                        }
                    }
                }
            }

            // Treasure / Status toast
            AnimatedVisibility(visible = hud.toast != null || statusBanner != null, enter = fadeIn() + slideInVertically(), exit = fadeOut() + slideOutVertically()) {
                Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                    val toast = hud.toast
                    if (toast != null) {
                        val rc = when (toast.rarity) {
                            TreasureRarity.COMMON -> RarityCommon
                            TreasureRarity.RARE -> RarityRare
                            TreasureRarity.EPIC -> RarityEpic
                            TreasureRarity.MYTHIC -> RarityMythic
                        }
                        Surface(shape = RoundedCornerShape(12.dp), color = ObsidianSurface.copy(alpha = 0.9f), border = BorderStroke(1.dp, rc.copy(alpha = 0.8f))) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = rc, modifier = Modifier.size(16.dp))
                                Column {
                                    Text("${toast.rarity.label.uppercase()} · ${toast.name}", style = MaterialTheme.typography.labelLarge, color = rc, fontSize = 12.sp)
                                    Text(toast.subtitle, style = MaterialTheme.typography.bodyMedium, color = MistGrey, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    } else if (statusBanner != null) {
                        Surface(shape = RoundedCornerShape(10.dp), color = ObsidianSurface.copy(alpha = 0.88f), border = BorderStroke(1.dp, VerdantSpore.copy(alpha = 0.7f))) {
                            Text(statusBanner, style = MaterialTheme.typography.labelSmall, color = VerdantSpore, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                        }
                    }
                }
            }
        }

        // Bottom Controls Layer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            if (!settings.leftHandedControls) {
                VirtualJoystick(onMove = onJoystick)
                ActionCluster(hud, onInteract, onFlare, onStrike, onSpell, onMedkit, onSpeedPotion, onOilPotion)
            } else {
                ActionCluster(hud, onInteract, onFlare, onStrike, onSpell, onMedkit, onSpeedPotion, onOilPotion)
                VirtualJoystick(onMove = onJoystick)
            }
        }
    }
}

@Composable
private fun ResourceMini(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, value: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        Text(value.toString(), style = MaterialTheme.typography.labelSmall, color = StarlightWhite)
    }
}

@Composable
private fun VirtualJoystick(onMove: (Float, Float) -> Unit) {
    var active by remember { mutableStateOf(false) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var knob by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .size(148.dp)
            .testTag("virtual_joystick")
            .pointerInput(Unit) {
                val maxRadius = 54.dp.toPx()
                val restCenter = Offset(size.width * 0.46f, size.height * 0.56f)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    active = true
                    origin = Offset(down.position.x.coerceIn(maxRadius * 0.5f, size.width - maxRadius * 0.5f), down.position.y.coerceIn(maxRadius * 0.5f, size.height - maxRadius * 0.5f))
                    knob = origin
                    onMove(0f, 0f)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            active = false; origin = restCenter; knob = restCenter; onMove(0f, 0f); break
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
            val rest = Offset(size.width * 0.46f, size.height * 0.56f)
            val basePos = if (active) origin else rest
            val knobPos = if (active) knob else rest
            drawCircle(ObsidianSurface.copy(alpha = if (active) 0.58f else 0.36f), 52.dp.toPx(), basePos)
            drawCircle((if (active) LampAmber else StarlightWhite).copy(alpha = if (active) 0.65f else 0.28f), 52.dp.toPx(), basePos, style = Stroke(2.dp.toPx()))
            drawCircle((if (active) LampAmberBright else StarlightWhite).copy(alpha = if (active) 0.85f else 0.42f), 22.dp.toPx(), knobPos)
        }
    }
}

@Composable
private fun ActionCluster(
    hud: HudSnapshot,
    onInteract: () -> Unit,
    onFlare: () -> Unit,
    onStrike: () -> Unit,
    onSpell: () -> Unit,
    onMedkit: () -> Unit,
    onSpeedPotion: () -> Unit,
    onOilPotion: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AnimatedVisibility(visible = hud.interactTarget != null, enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut() + slideOutVertically { it / 2 }) {
            hud.interactTarget?.let { target ->
                val accent = when (target) {
                    is InteractTarget.Portal -> if (target.activated) EclipseCyan else LampAmber
                    is InteractTarget.Door -> if (target.locked) RelicViolet else LampAmberBright
                    is InteractTarget.Shrine -> VerdantSpore
                    is InteractTarget.Merchant -> LampAmberBright
                }
                val icon = when (target) {
                    is InteractTarget.Portal -> Icons.Rounded.AutoAwesome
                    is InteractTarget.Door -> if (target.locked) Icons.Rounded.Key else Icons.Rounded.DoorFront
                    is InteractTarget.Shrine -> Icons.Rounded.WbSunny
                    is InteractTarget.Merchant -> Icons.Rounded.Storefront
                }
                Surface(
                    onClick = onInteract,
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianSurface.copy(alpha = 0.90f),
                    border = BorderStroke(1.5.dp, accent),
                    modifier = Modifier.testTag("interact_button"),
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(icon, contentDescription = target.label, tint = accent, modifier = Modifier.size(18.dp))
                        Column {
                            Text(target.label, style = MaterialTheme.typography.labelLarge, color = accent)
                            Text(target.subLabel, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = MistGrey)
                        }
                    }
                }
            }
        }

        // Quick Potion Belt (Medkit + Haste + Lamp Oil)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (hud.speedPotions > 0) {
                GameActionMedallion("HASTE", Icons.Rounded.Speed, EclipseCyan, 0f, true, onSpeedPotion, 48, "speed_potion_button", badgeCount = hud.speedPotions)
            }
            if (hud.oilPotions > 0) {
                GameActionMedallion("OIL", Icons.Rounded.LocalFireDepartment, LampAmberBright, 0f, true, onOilPotion, 48, "oil_potion_button", badgeCount = hud.oilPotions)
            }
            if (hud.medkits > 0) {
                GameActionMedallion("HEAL", Icons.Rounded.LocalHospital, VerdantSpore, 0f, hud.hp < hud.maxHp, onMedkit, 48, "medkit_button", badgeCount = hud.medkits)
            }
        }

        // Primary RPG Combat Medallions: Flare, Magic Spell, Weapon Attack
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.Bottom) {
            GameActionMedallion(
                label = "FLARE",
                icon = Icons.Rounded.FlashOn,
                accentColor = LampAmberBright,
                cooldownFrac = hud.flareCooldownFrac,
                enabled = hud.flareCooldownFrac <= 0f && hud.lampCharge >= 20f,
                onClick = onFlare,
                sizeDp = 54,
                tag = "flare_button",
            )
            GameActionMedallion(
                label = "MAGIC",
                icon = Icons.Rounded.AutoFixHigh,
                accentColor = Color(hud.equippedSpell.colorInt),
                cooldownFrac = hud.spellCooldownFrac,
                enabled = hud.spellCooldownFrac <= 0f,
                onClick = onSpell,
                sizeDp = 58,
                tag = "spell_button",
            )
            GameActionMedallion(
                label = if (hud.equippedWeapon.isRanged) "FIRE" else "STRIKE",
                icon = if (hud.equippedWeapon.isRanged) Icons.Rounded.GpsFixed else Icons.Rounded.Bolt,
                accentColor = Color(hud.equippedWeapon.colorInt),
                cooldownFrac = hud.strikeCooldownFrac,
                enabled = hud.strikeCooldownFrac <= 0f,
                onClick = onStrike,
                sizeDp = 70,
                tag = "strike_button",
            )
        }
    }
}
