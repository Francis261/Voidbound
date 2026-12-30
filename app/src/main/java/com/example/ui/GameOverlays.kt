package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.GameSettings
import com.example.game.model.HudSnapshot
import com.example.game.model.PlanetId
import com.example.game.model.TreasureRarity
import com.example.ui.theme.AbyssCrimson
import com.example.ui.theme.EclipseCyan
import com.example.ui.theme.LampAmber
import com.example.ui.theme.LampAmberBright
import com.example.ui.theme.MistGrey
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RarityCommon
import com.example.ui.theme.RarityEpic
import com.example.ui.theme.RarityMythic
import com.example.ui.theme.RarityRare
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.VerdantSpore
import com.example.ui.theme.VoidBlack

@Composable
private fun OverlayBackdrop(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.72f))
            .padding(horizontal = 18.dp, vertical = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
fun PauseOverlay(
    hud: HudSnapshot,
    onResume: () -> Unit,
    onSave: () -> Unit,
    onOpenUpgrades: () -> Unit,
    onOpenSettings: () -> Unit,
    onMainMenu: () -> Unit,
) {
    OverlayBackdrop {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, ObsidianBorder),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.pause_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = StarlightWhite,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "${hud.areaName} · ${hud.explorationPercent}% explored · ${hud.treasuresFound}/${hud.totalTreasures} relics",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EclipseCyan,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = onResume,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LampAmber, contentColor = VoidBlack),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_resume_button"),
                ) {
                    Text(stringResource(R.string.pause_resume), style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onOpenUpgrades,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, LampAmber.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_upgrades_button"),
                ) {
                    Text(stringResource(R.string.pause_upgrades), style = MaterialTheme.typography.labelLarge, color = LampAmberBright)
                }
                OutlinedButton(
                    onClick = onSave,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_save_button"),
                ) {
                    Text(stringResource(R.string.pause_save), style = MaterialTheme.typography.labelLarge, color = VerdantSpore)
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_settings_button"),
                ) {
                    Text(stringResource(R.string.pause_settings), style = MaterialTheme.typography.labelLarge, color = StarlightWhite)
                }
                OutlinedButton(
                    onClick = onMainMenu,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObsidianBorder.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_menu_button"),
                ) {
                    Text(stringResource(R.string.pause_main_menu), style = MaterialTheme.typography.labelLarge, color = MistGrey)
                }
            }
        }
    }
}

@Composable
fun InventoryOverlay(
    hud: HudSnapshot,
    initialTab: Int,
    onBuyUpgrade: (String) -> Unit,
    onCraftMedkit: () -> Unit,
    onTravelPlanet: (PlanetId) -> Unit,
    onClose: () -> Unit,
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    OverlayBackdrop {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, ObsidianBorder),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .heightIn(max = 620.dp),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "EXPEDITION LOG",
                            style = MaterialTheme.typography.titleLarge,
                            color = StarlightWhite,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("${hud.coins} Coins", style = MaterialTheme.typography.labelSmall, color = LampAmberBright)
                            Text("${hud.crystals} Crystals", style = MaterialTheme.typography.labelSmall, color = EclipseCyan)
                            Text("${hud.starShards} Shards", style = MaterialTheme.typography.labelSmall, color = RarityMythic)
                        }
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("inventory_close_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = MistGrey)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = ObsidianElevated,
                    contentColor = LampAmberBright,
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(stringResource(R.string.inventory_tab_pack), style = MaterialTheme.typography.labelSmall) },
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(stringResource(R.string.inventory_tab_lamp), style = MaterialTheme.typography.labelSmall) },
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text(stringResource(R.string.inventory_tab_worlds), style = MaterialTheme.typography.labelSmall) },
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Box(modifier = Modifier.weight(1f, fill = false)) {
                    when (selectedTab) {
                        0 -> RelicsTab(hud)
                        1 -> LampUpgradesTab(hud, onBuyUpgrade, onCraftMedkit)
                        2 -> WorldsTab(hud, onTravelPlanet)
                    }
                }
            }
        }
    }
}

@Composable
private fun RelicsTab(hud: HudSnapshot) {
    if (hud.collectedRelics.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MistGrey, modifier = Modifier.size(34.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "No relics discovered yet",
                style = MaterialTheme.typography.titleMedium,
                color = StarlightWhite,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Explore dark corridors, hidden alcoves, and sealed rooms to uncover ancient treasures.",
                style = MaterialTheme.typography.bodyMedium,
                color = MistGrey,
                textAlign = TextAlign.Center,
            )
        }
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(hud.collectedRelics, key = { it.id }) { relic ->
                val rc = when (relic.rarity) {
                    TreasureRarity.COMMON -> RarityCommon
                    TreasureRarity.RARE -> RarityRare
                    TreasureRarity.EPIC -> RarityEpic
                    TreasureRarity.MYTHIC -> RarityMythic
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianElevated,
                    border = BorderStroke(1.dp, rc.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(relic.name, style = MaterialTheme.typography.titleMedium, color = rc)
                            Text(relic.rarity.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = rc)
                        }
                        Text(relic.description, style = MaterialTheme.typography.bodyMedium, color = MistGrey)
                        Text(relic.planetName, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = EclipseCyan.copy(alpha = 0.78f))
                    }
                }
            }
        }
    }
}

@Composable
private fun LampUpgradesTab(
    hud: HudSnapshot,
    onBuyUpgrade: (String) -> Unit,
    onCraftMedkit: () -> Unit,
) {
    val u = hud.upgrades
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        item {
            UpgradeRow("Illumination Radius", "Expands your beam deeper into darkness", u.radiusLevel, u.maxLevel, u.coinCostFor(u.radiusLevel), u.crystalCostFor(u.radiusLevel), hud.coins, hud.crystals) {
                onBuyUpgrade("radius")
            }
        }
        item {
            UpgradeRow("Lamp Brightness", "Boosts core intensity & flare burn damage", u.brightnessLevel, u.maxLevel, u.coinCostFor(u.brightnessLevel), u.crystalCostFor(u.brightnessLevel), hud.coins, hud.crystals) {
                onBuyUpgrade("brightness")
            }
        }
        item {
            UpgradeRow("Light Stability", "Resists flickering & Wraith interference", u.stabilityLevel, u.maxLevel, u.coinCostFor(u.stabilityLevel), u.crystalCostFor(u.stabilityLevel), hud.coins, hud.crystals) {
                onBuyUpgrade("stability")
            }
        }
        item {
            UpgradeRow("Creature Detection", "Reveals radar pulses around lurking threats", u.creatureSenseLevel, u.maxLevel, u.coinCostFor(u.creatureSenseLevel), u.crystalCostFor(u.creatureSenseLevel), hud.coins, hud.crystals) {
                onBuyUpgrade("creature")
            }
        }
        item {
            UpgradeRow("Treasure Detection", "Pings hidden relics beyond your lamp", u.treasureSenseLevel, u.maxLevel, u.coinCostFor(u.treasureSenseLevel), u.crystalCostFor(u.treasureSenseLevel), hud.coins, hud.crystals) {
                onBuyUpgrade("treasure")
            }
        }
        item {
            UpgradeRow("Lantern-Edge Strike", "Increases melee damage against creatures", u.weaponLevel, u.maxLevel, u.coinCostFor(u.weaponLevel), u.crystalCostFor(u.weaponLevel), hud.coins, hud.crystals) {
                onBuyUpgrade("weapon")
            }
        }
        item {
            HorizontalDivider(color = ObsidianBorder, modifier = Modifier.padding(vertical = 4.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianElevated,
                border = BorderStroke(1.dp, VerdantSpore.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.LocalHospital, contentDescription = null, tint = VerdantSpore, modifier = Modifier.size(16.dp))
                            Text("Field Medkit (${hud.medkits})", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                        }
                        Text("Restores 55% HP immediately", style = MaterialTheme.typography.bodyMedium, color = MistGrey)
                    }
                    val canCraft = hud.coins >= 35 && hud.crystals >= 2
                    Button(
                        onClick = onCraftMedkit,
                        enabled = canCraft,
                        colors = ButtonDefaults.buttonColors(containerColor = VerdantSpore, contentColor = VoidBlack),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("craft_medkit_button"),
                    ) {
                        Text("35c · 2", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun UpgradeRow(
    title: String,
    subtitle: String,
    level: Int,
    maxLevel: Int,
    coinCost: Int,
    crystalCost: Int,
    playerCoins: Int,
    playerCrystals: Int,
    onUpgrade: () -> Unit,
) {
    val maxed = level >= maxLevel
    val canAfford = !maxed && playerCoins >= coinCost && playerCrystals >= crystalCost
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianElevated,
        border = BorderStroke(1.dp, if (canAfford) LampAmber.copy(alpha = 0.55f) else ObsidianBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text("$title · Lv.$level", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MistGrey)
                if (!maxed) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = LampAmber, modifier = Modifier.size(12.dp))
                            Text("$coinCost", style = MaterialTheme.typography.labelSmall, color = if (playerCoins >= coinCost) LampAmberBright else AbyssCrimson)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(Icons.Rounded.Diamond, contentDescription = null, tint = EclipseCyan, modifier = Modifier.size(12.dp))
                            Text("$crystalCost", style = MaterialTheme.typography.labelSmall, color = if (playerCrystals >= crystalCost) EclipseCyan else AbyssCrimson)
                        }
                    }
                }
            }
            Button(
                onClick = onUpgrade,
                enabled = canAfford,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LampAmber,
                    contentColor = VoidBlack,
                    disabledContainerColor = ObsidianSurface,
                    disabledContentColor = MistGrey,
                ),
            ) {
                Text(if (maxed) stringResource(R.string.action_maxed) else stringResource(R.string.action_upgrade), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun WorldsTab(hud: HudSnapshot, onTravelPlanet: (PlanetId) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PlanetId.entries.forEach { planet ->
            val unlocked = hud.unlockedPlanetIds.contains(planet.id)
            val isCurrent = hud.planetId == planet
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianElevated,
                border = BorderStroke(
                    1.dp,
                    when {
                        isCurrent -> EclipseCyan
                        unlocked -> ObsidianBorder
                        else -> ObsidianBorder.copy(alpha = 0.4f)
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = if (unlocked) Icons.Rounded.Public else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (isCurrent) EclipseCyan else if (unlocked) LampAmber else MistGrey,
                            modifier = Modifier.size(22.dp),
                        )
                        Column {
                            Text(planet.displayName, style = MaterialTheme.typography.titleMedium, color = if (unlocked) StarlightWhite else MistGrey)
                            Text(
                                text = if (unlocked) planet.subtitle else "Awaken with ${planet.requiredShardsToUnlock} Star-Shard(s)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MistGrey,
                            )
                        }
                    }
                    if (unlocked && !isCurrent) {
                        Button(
                            onClick = { onTravelPlanet(planet) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EclipseCyan, contentColor = VoidBlack),
                        ) {
                            Text(stringResource(R.string.action_travel), style = MaterialTheme.typography.labelSmall)
                        }
                    } else if (isCurrent) {
                        Text("HERE", style = MaterialTheme.typography.labelSmall, color = EclipseCyan)
                    }
                }
            }
        }
    }
}

@Composable
fun PortalPickerOverlay(
    hud: HudSnapshot,
    onTravel: (PlanetId) -> Unit,
    onClose: () -> Unit,
) {
    OverlayBackdrop {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, EclipseCyan.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.portal_title), style = MaterialTheme.typography.headlineMedium, color = EclipseCyan)
                Text(stringResource(R.string.portal_subtitle), style = MaterialTheme.typography.bodyMedium, color = MistGrey)
                Spacer(modifier = Modifier.height(4.dp))
                WorldsTab(hud = hud, onTravelPlanet = onTravel)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text(stringResource(R.string.action_close), style = MaterialTheme.typography.labelLarge, color = StarlightWhite)
                }
            }
        }
    }
}

@Composable
fun SettingsOverlay(
    settings: GameSettings,
    onUpdate: ((GameSettings) -> GameSettings) -> Unit,
    onClose: () -> Unit,
) {
    OverlayBackdrop {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, ObsidianBorder),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium, color = StarlightWhite)
                SettingToggleRow(stringResource(R.string.settings_ambience), settings.ambienceEnabled) {
                    onUpdate { s -> s.copy(ambienceEnabled = it) }
                }
                SettingToggleRow(stringResource(R.string.settings_sfx), settings.sfxEnabled) {
                    onUpdate { s -> s.copy(sfxEnabled = it) }
                }
                SettingToggleRow(stringResource(R.string.settings_haptics), settings.hapticsEnabled) {
                    onUpdate { s -> s.copy(hapticsEnabled = it) }
                }
                SettingToggleRow(stringResource(R.string.settings_left_handed), settings.leftHandedControls) {
                    onUpdate { s -> s.copy(leftHandedControls = it) }
                }
                SettingToggleRow(stringResource(R.string.settings_high_lighting), settings.highPrecisionLighting) {
                    onUpdate { s -> s.copy(highPrecisionLighting = it) }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onClose,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LampAmber, contentColor = VoidBlack),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_close_button"),
                ) {
                    Text(stringResource(R.string.action_close), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = StarlightWhite)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = VoidBlack, checkedTrackColor = LampAmber),
        )
    }
}

@Composable
fun DeathOverlay(onRespawn: () -> Unit, onMenu: () -> Unit) {
    OverlayBackdrop {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, AbyssCrimson.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth().widthIn(max = 380.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.death_title), style = MaterialTheme.typography.headlineMedium, color = AbyssCrimson, textAlign = TextAlign.Center)
                Text(stringResource(R.string.death_subtitle), style = MaterialTheme.typography.bodyMedium, color = MistGrey, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onRespawn,
                    colors = ButtonDefaults.buttonColors(containerColor = LampAmber, contentColor = VoidBlack),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("death_respawn_button"),
                ) {
                    Text(stringResource(R.string.death_respawn), style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onMenu,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("death_menu_button"),
                ) {
                    Text(stringResource(R.string.death_menu), style = MaterialTheme.typography.labelLarge, color = MistGrey)
                }
            }
        }
    }
}

@Composable
fun VictoryOverlay(hud: HudSnapshot, onContinue: () -> Unit, onNewGame: () -> Unit) {
    OverlayBackdrop {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, RarityMythic.copy(alpha = 0.85f)),
            modifier = Modifier.fillMaxWidth().widthIn(max = 400.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = RarityMythic, modifier = Modifier.size(38.dp))
                Text(stringResource(R.string.victory_title), style = MaterialTheme.typography.headlineMedium, color = RarityMythic, textAlign = TextAlign.Center)
                Text(stringResource(R.string.victory_subtitle), style = MaterialTheme.typography.bodyMedium, color = StarlightWhite, textAlign = TextAlign.Center)
                Text(
                    text = "Relics: ${hud.treasuresFound}/${hud.totalTreasures} · Shards: ${hud.starShards}",
                    style = MaterialTheme.typography.labelSmall,
                    color = EclipseCyan,
                )
                Button(
                    onClick = onContinue,
                    colors = ButtonDefaults.buttonColors(containerColor = LampAmber, contentColor = VoidBlack),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Text(stringResource(R.string.victory_continue), style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onNewGame,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text(stringResource(R.string.victory_new_game), style = MaterialTheme.typography.labelLarge, color = StarlightWhite)
                }
            }
        }
    }
}
