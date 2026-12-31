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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.model.GameSettings
import com.example.game.model.HudSnapshot
import com.example.game.model.PetType
import com.example.game.model.PlanetId
import com.example.game.model.SpellType
import com.example.game.model.TreasureRarity
import com.example.game.model.WeaponType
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
        modifier = Modifier.fillMaxSize().background(VoidBlack.copy(alpha = 0.74f)).padding(horizontal = 16.dp, vertical = 26.dp),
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
    onOpenMap: () -> Unit,
    onOpenSettings: () -> Unit,
    onMainMenu: () -> Unit,
) {
    OverlayBackdrop {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, ObsidianBorder),
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(stringResource(R.string.pause_title), style = MaterialTheme.typography.headlineMedium, color = StarlightWhite)
                Text("${hud.areaName} · ${hud.explorationPercent}% explored · ${hud.treasuresFound}/${hud.totalTreasures} relics", style = MaterialTheme.typography.bodyMedium, color = EclipseCyan, textAlign = TextAlign.Center)
                Spacer(Modifier.height(4.dp))
                VoidGameButton(stringResource(R.string.pause_resume), onResume, style = GameButtonStyle.PRIMARY_AMBER, icon = Icons.Rounded.PlayArrow, testTag = "pause_resume_button")
                VoidGameButton("Galactic World Map", onOpenMap, style = GameButtonStyle.ARCANE_CYAN, icon = Icons.Rounded.Explore, height = 48.dp, testTag = "pause_map_button")
                VoidGameButton("Arsenal & Lamp Upgrades", onOpenUpgrades, style = GameButtonStyle.OBSIDIAN_IRON, height = 48.dp, testTag = "pause_upgrades_button")
                VoidGameButton(stringResource(R.string.pause_save), onSave, style = GameButtonStyle.OBSIDIAN_IRON, icon = Icons.Rounded.Save, height = 48.dp, testTag = "pause_save_button")
                VoidGameButton(stringResource(R.string.pause_settings), onOpenSettings, style = GameButtonStyle.OBSIDIAN_IRON, icon = Icons.Rounded.Settings, height = 48.dp, testTag = "pause_settings_button")
                VoidGameButton(stringResource(R.string.pause_main_menu), onMainMenu, style = GameButtonStyle.DANGER_CRIMSON, height = 48.dp, testTag = "pause_menu_button")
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
    onCraftSpeedPotion: () -> Unit,
    onCraftOilPotion: () -> Unit,
    onCraftKeySigil: () -> Unit,
    onBuyFuelRefill: () -> Unit,
    onBuyStarShard: () -> Unit,
    onEquipWeapon: (WeaponType) -> Unit,
    onEquipSpell: (SpellType) -> Unit,
    onEquipPet: (PetType) -> Unit,
    onOpenWorldMap: () -> Unit,
    onClose: () -> Unit,
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }

    OverlayBackdrop {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, ObsidianBorder),
            modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp).heightIn(max = 660.dp),
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("EXPEDITION LOG", style = MaterialTheme.typography.titleLarge, color = StarlightWhite)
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
                Spacer(Modifier.height(8.dp))
                PrimaryTabRow(selectedTabIndex = selectedTab, containerColor = ObsidianElevated, contentColor = LampAmberBright) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("RELICS", style = MaterialTheme.typography.labelSmall) })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("ARSENAL", style = MaterialTheme.typography.labelSmall) })
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("LAMP", style = MaterialTheme.typography.labelSmall) })
                    Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("CAMP", style = MaterialTheme.typography.labelSmall) })
                }
                Spacer(Modifier.height(10.dp))
                Box(Modifier.weight(1f, fill = false)) {
                    when (selectedTab) {
                        0 -> RelicsTab(hud)
                        1 -> ArsenalTab(hud, onEquipWeapon, onEquipSpell, onEquipPet)
                        2 -> LampUpgradesTab(hud, onBuyUpgrade, onCraftMedkit)
                        3 -> MerchantCampTab(
                            hud = hud,
                            onCraftMedkit = onCraftMedkit,
                            onCraftSpeedPotion = onCraftSpeedPotion,
                            onCraftOilPotion = onCraftOilPotion,
                            onCraftKeySigil = onCraftKeySigil,
                            onBuyFuelRefill = onBuyFuelRefill,
                            onBuyStarShard = onBuyStarShard,
                            onOpenWorldMap = onOpenWorldMap,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MerchantCampTab(
    hud: HudSnapshot,
    onCraftMedkit: () -> Unit,
    onCraftSpeedPotion: () -> Unit,
    onCraftOilPotion: () -> Unit,
    onCraftKeySigil: () -> Unit,
    onBuyFuelRefill: () -> Unit,
    onBuyStarShard: () -> Unit,
    onOpenWorldMap: () -> Unit,
) {
    val previewCamp = if (LocalInspectionMode.current) painterResource(R.drawable.img_merchant_camp) else null
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianElevated),
            ) {
                AsyncImage(
                    model = R.drawable.img_merchant_camp,
                    contentDescription = "Sanctuary camp merchant and crafting anvil",
                    placeholder = previewCamp,
                    error = previewCamp,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier.fillMaxSize().background(Color(0x66060812)).padding(12.dp),
                    contentAlignment = Alignment.BottomStart,
                ) {
                    Column {
                        Text("SANCTUARY CAMP & CRAFTING", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = LampAmberBright)
                        Text("Forge potions, keys & trade relics for shards", style = MaterialTheme.typography.labelSmall, color = StarlightWhite.copy(alpha = 0.9f))
                    }
                }
            }
        }
        item {
            CraftRow("Full Rest & Lamp Refuel", "Restores 100% HP and Lamp Energy", Icons.Rounded.LocalFireDepartment, LampAmberBright, 15, 0, hud.coins >= 15 && (hud.hp < hud.maxHp || hud.lampCharge < 99f), "REST", onBuyFuelRefill)
        }
        item {
            CraftRow("Health Potion (${hud.medkits})", "Restores 55% HP immediately", Icons.Rounded.LocalHospital, VerdantSpore, 35, 2, hud.coins >= 35 && hud.crystals >= 2, "CRAFT", onCraftMedkit)
        }
        item {
            CraftRow("Haste Potion (${hud.speedPotions})", "+38% move speed for 14 seconds", Icons.Rounded.Speed, EclipseCyan, 25, 4, hud.coins >= 25 && hud.crystals >= 4, "CRAFT", onCraftSpeedPotion)
        }
        item {
            CraftRow("Sun-Oil Flask (${hud.oilPotions})", "Refills lamp + empowers beam 18s", Icons.Rounded.LocalFireDepartment, LampAmber, 30, 5, hud.coins >= 30 && hud.crystals >= 5, "CRAFT", onCraftOilPotion)
        }
        item {
            CraftRow("Vault Key Sigil (${hud.keys})", "Unlocks sealed Sector II vault doors", Icons.Rounded.Key, RarityEpic, 65, 10, hud.coins >= 65 && hud.crystals >= 10, "FORGE", onCraftKeySigil)
        }
        item {
            CraftRow("Star-Shard Fragment (${hud.starShards})", "Unlocks new worlds & portals", Icons.Rounded.AutoAwesome, RarityMythic, 220, 25, hud.coins >= 220 && hud.crystals >= 25, "BUY", onBuyStarShard)
        }
        item {
            HorizontalDivider(color = ObsidianBorder, modifier = Modifier.padding(vertical = 4.dp))
            VoidGameButton("Open Galactic World Map", onOpenWorldMap, style = GameButtonStyle.ARCANE_CYAN, icon = Icons.Rounded.Public, height = 48.dp)
        }
    }
}

@Composable
private fun CraftRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    coinCost: Int,
    crystalCost: Int,
    enabled: Boolean,
    actionLabel: String,
    onClick: () -> Unit,
) {
    Surface(shape = RoundedCornerShape(12.dp), color = ObsidianElevated, border = BorderStroke(1.dp, if (enabled) accent.copy(alpha = 0.55f) else ObsidianBorder), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium, color = StarlightWhite, fontSize = 14.sp)
                }
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MistGrey, fontSize = 11.sp)
                Text(if (crystalCost > 0) "${coinCost}c · $crystalCost crystals" else "${coinCost}c", style = MaterialTheme.typography.labelSmall, color = LampAmberBright, fontSize = 10.sp)
            }
            Button(
                onClick = onClick,
                enabled = enabled,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = VoidBlack, disabledContainerColor = ObsidianSurface, disabledContentColor = MistGrey),
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@Composable
private fun ArsenalTab(
    hud: HudSnapshot,
    onEquipWeapon: (WeaponType) -> Unit,
    onEquipSpell: (SpellType) -> Unit,
    onEquipPet: (PetType) -> Unit,
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        item { Text("WEAPONS & GUNS", style = MaterialTheme.typography.labelLarge, color = LampAmberBright, letterSpacing = 1.4.sp) }
        items(WeaponType.entries, key = { it.id }) { w ->
            val owned = hud.unlockedWeapons.contains(w.id)
            val active = hud.equippedWeapon == w
            ArsenalRow(
                name = w.displayName,
                desc = w.description,
                accent = Color(w.colorInt),
                owned = owned,
                active = active,
                coinCost = w.unlockCoinCost,
                crystalCost = w.unlockCrystalCost,
                canAfford = hud.coins >= w.unlockCoinCost && hud.crystals >= w.unlockCrystalCost,
                onClick = { onEquipWeapon(w) },
            )
        }
        item {
            HorizontalDivider(color = ObsidianBorder, modifier = Modifier.padding(vertical = 4.dp))
            Text("MAGIC SPELLS", style = MaterialTheme.typography.labelLarge, color = EclipseCyan, letterSpacing = 1.4.sp)
        }
        items(SpellType.entries, key = { it.id }) { s ->
            val owned = hud.unlockedSpells.contains(s.id)
            ArsenalRow(
                name = s.displayName,
                desc = s.description,
                accent = Color(s.colorInt),
                owned = owned,
                active = hud.equippedSpell == s,
                coinCost = s.unlockCoinCost,
                crystalCost = s.unlockCrystalCost,
                canAfford = hud.coins >= s.unlockCoinCost && hud.crystals >= s.unlockCrystalCost,
                onClick = { onEquipSpell(s) },
            )
        }
        item {
            HorizontalDivider(color = ObsidianBorder, modifier = Modifier.padding(vertical = 4.dp))
            Text("COMPANION PETS & HELPERS", style = MaterialTheme.typography.labelLarge, color = RarityMythic, letterSpacing = 1.4.sp)
        }
        items(PetType.entries, key = { it.id }) { p ->
            val owned = hud.unlockedPets.contains(p.id)
            ArsenalRow(
                name = p.displayName,
                desc = p.description,
                accent = Color(p.colorInt),
                owned = owned,
                active = hud.equippedPet == p,
                coinCost = p.unlockCoinCost,
                crystalCost = p.unlockCrystalCost,
                canAfford = hud.coins >= p.unlockCoinCost && hud.crystals >= p.unlockCrystalCost,
                onClick = { onEquipPet(p) },
            )
        }
    }
}

@Composable
private fun ArsenalRow(
    name: String,
    desc: String,
    accent: Color,
    owned: Boolean,
    active: Boolean,
    coinCost: Int,
    crystalCost: Int,
    canAfford: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianElevated,
        border = BorderStroke(1.2.dp, if (active) accent else if (owned) ObsidianBorder else ObsidianBorder.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text(name, style = MaterialTheme.typography.titleMedium, color = if (active) accent else StarlightWhite, fontSize = 14.sp)
                Text(desc, style = MaterialTheme.typography.bodyMedium, color = MistGrey, fontSize = 11.sp)
                if (!owned) {
                    Text("${coinCost}c · $crystalCost crystals", style = MaterialTheme.typography.labelSmall, color = if (canAfford) LampAmberBright else AbyssCrimson, fontSize = 10.sp)
                }
            }
            Button(
                onClick = onClick,
                enabled = owned && !active || (!owned && canAfford),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (owned) accent else LampAmber,
                    contentColor = VoidBlack,
                    disabledContainerColor = ObsidianSurface,
                    disabledContentColor = if (active) accent else MistGrey,
                ),
            ) {
                Text(
                    when {
                        active -> "ACTIVE"
                        owned -> "EQUIP"
                        else -> "BUY"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
private fun RelicsTab(hud: HudSnapshot) {
    if (hud.collectedRelics.isEmpty()) {
        Column(Modifier.fillMaxWidth().padding(vertical = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MistGrey, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(10.dp))
            Text("No relics discovered yet", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
            Text("Explore dark corridors, hidden vaults, and loot boxes across all 10 worlds.", style = MaterialTheme.typography.bodyMedium, color = MistGrey, textAlign = TextAlign.Center)
        }
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            items(hud.collectedRelics, key = { it.id }) { relic ->
                val rc = when (relic.rarity) {
                    TreasureRarity.COMMON -> RarityCommon
                    TreasureRarity.RARE -> RarityRare
                    TreasureRarity.EPIC -> RarityEpic
                    TreasureRarity.MYTHIC -> RarityMythic
                }
                Surface(shape = RoundedCornerShape(12.dp), color = ObsidianElevated, border = BorderStroke(1.dp, rc.copy(alpha = 0.45f)), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(relic.name, style = MaterialTheme.typography.titleMedium, color = rc)
                            Text(relic.rarity.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = rc)
                        }
                        Text(relic.description, style = MaterialTheme.typography.bodyMedium, color = MistGrey)
                        Text(relic.planetName, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = EclipseCyan.copy(alpha = 0.8f))
                    }
                }
            }
        }
    }
}

@Composable
private fun LampUpgradesTab(hud: HudSnapshot, onBuyUpgrade: (String) -> Unit, onCraftMedkit: () -> Unit) {
    val u = hud.upgrades
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        item { UpgradeRow("Illumination Radius", "Expands your beam deeper into darkness", u.radiusLevel, u.maxLevel, u.coinCostFor(u.radiusLevel), u.crystalCostFor(u.radiusLevel), hud.coins, hud.crystals) { onBuyUpgrade("radius") } }
        item { UpgradeRow("Lamp Brightness", "Boosts core intensity & flare burn damage", u.brightnessLevel, u.maxLevel, u.coinCostFor(u.brightnessLevel), u.crystalCostFor(u.brightnessLevel), hud.coins, hud.crystals) { onBuyUpgrade("brightness") } }
        item { UpgradeRow("Light Stability", "Resists flickering, storms & Reaper interference", u.stabilityLevel, u.maxLevel, u.coinCostFor(u.stabilityLevel), u.crystalCostFor(u.stabilityLevel), hud.coins, hud.crystals) { onBuyUpgrade("stability") } }
        item { UpgradeRow("Creature Detection", "Reveals radar pulses around lurking threats", u.creatureSenseLevel, u.maxLevel, u.coinCostFor(u.creatureSenseLevel), u.crystalCostFor(u.creatureSenseLevel), hud.coins, hud.crystals) { onBuyUpgrade("creature") } }
        item { UpgradeRow("Mimic & Relic Sense", "Pings treasures — crimson alert on Mimic traps!", u.treasureSenseLevel, u.maxLevel, u.coinCostFor(u.treasureSenseLevel), u.crystalCostFor(u.treasureSenseLevel), hud.coins, hud.crystals) { onBuyUpgrade("treasure") } }
        item { UpgradeRow("Weapon Power", "Increases damage for ALL guns, blades & spells", u.weaponLevel, u.maxLevel, u.coinCostFor(u.weaponLevel), u.crystalCostFor(u.weaponLevel), hud.coins, hud.crystals) { onBuyUpgrade("weapon") } }
        item {
            HorizontalDivider(color = ObsidianBorder, modifier = Modifier.padding(vertical = 4.dp))
            Surface(shape = RoundedCornerShape(12.dp), color = ObsidianElevated, border = BorderStroke(1.dp, VerdantSpore.copy(alpha = 0.45f)), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.LocalHospital, contentDescription = null, tint = VerdantSpore, modifier = Modifier.size(16.dp))
                            Text("Health Potion (${hud.medkits})", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                        }
                        Text("Restores 55% HP immediately", style = MaterialTheme.typography.bodyMedium, color = MistGrey)
                    }
                    Button(onClick = onCraftMedkit, enabled = hud.coins >= 35 && hud.crystals >= 2, colors = ButtonDefaults.buttonColors(containerColor = VerdantSpore, contentColor = VoidBlack), shape = RoundedCornerShape(10.dp), modifier = Modifier.testTag("craft_medkit_button")) {
                        Text("35c · 2", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun UpgradeRow(title: String, subtitle: String, level: Int, maxLevel: Int, coinCost: Int, crystalCost: Int, playerCoins: Int, playerCrystals: Int, onUpgrade: () -> Unit) {
    val maxed = level >= maxLevel
    val canAfford = !maxed && playerCoins >= coinCost && playerCrystals >= crystalCost
    Surface(shape = RoundedCornerShape(12.dp), color = ObsidianElevated, border = BorderStroke(1.dp, if (canAfford) LampAmber.copy(alpha = 0.55f) else ObsidianBorder), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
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
            Button(onClick = onUpgrade, enabled = canAfford, shape = RoundedCornerShape(10.dp), colors = ButtonDefaults.buttonColors(containerColor = LampAmber, contentColor = VoidBlack, disabledContainerColor = ObsidianSurface, disabledContentColor = MistGrey)) {
                Text(if (maxed) stringResource(R.string.action_maxed) else stringResource(R.string.action_upgrade), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun PortalPickerOverlay(hud: HudSnapshot, onTravel: (PlanetId) -> Unit, onClose: () -> Unit) {
    OverlayBackdrop {
        Surface(shape = RoundedCornerShape(22.dp), color = ObsidianSurface, border = BorderStroke(1.dp, EclipseCyan.copy(alpha = 0.7f)), modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.portal_title), style = MaterialTheme.typography.headlineMedium, color = EclipseCyan)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.heightIn(max = 360.dp)) {
                    items(PlanetId.entries) { p ->
                        val unlocked = hud.unlockedPlanetIds.contains(p.id) || hud.starShards >= p.requiredShardsToUnlock
                        VoidGameButton(
                            text = if (unlocked) p.displayName else "${p.displayName} (${p.requiredShardsToUnlock} Shards)",
                            icon = if (unlocked) Icons.Rounded.Public else Icons.Rounded.Lock,
                            style = if (unlocked) GameButtonStyle.ARCANE_CYAN else GameButtonStyle.OBSIDIAN_IRON,
                            enabled = unlocked,
                            height = 48.dp,
                            onClick = { onTravel(p) },
                        )
                    }
                }
                VoidGameButton(stringResource(R.string.action_close), onClose, style = GameButtonStyle.OBSIDIAN_IRON, height = 48.dp)
            }
        }
    }
}

@Composable
fun SettingsOverlay(settings: GameSettings, onUpdate: ((GameSettings) -> GameSettings) -> Unit, onClose: () -> Unit) {
    OverlayBackdrop {
        Surface(shape = RoundedCornerShape(22.dp), color = ObsidianSurface, border = BorderStroke(1.5.dp, ObsidianBorder), modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp).heightIn(max = 640.dp)) {
            LazyColumn(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item { Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium, color = StarlightWhite) }
                item { SettingToggleRow("Music & Ambience", settings.ambienceEnabled) { onUpdate { s -> s.copy(ambienceEnabled = it) } } }
                item { SettingSliderRow("Music Volume", settings.musicVolume, 0f..1f) { onUpdate { s -> s.copy(musicVolume = it) } } }
                item { SettingToggleRow(stringResource(R.string.settings_sfx), settings.sfxEnabled) { onUpdate { s -> s.copy(sfxEnabled = it) } } }
                item { SettingSliderRow("SFX Volume", settings.sfxVolume, 0f..1f) { onUpdate { s -> s.copy(sfxVolume = it) } } }
                item { SettingSliderRow("Joystick Sensitivity", settings.joystickSensitivity, 0.7f..1.4f, "${(settings.joystickSensitivity * 100).toInt()}%") { onUpdate { s -> s.copy(joystickSensitivity = it) } } }
                item { SettingToggleRow(stringResource(R.string.settings_haptics), settings.hapticsEnabled) { onUpdate { s -> s.copy(hapticsEnabled = it) } } }
                item { SettingToggleRow(stringResource(R.string.settings_left_handed), settings.leftHandedControls) { onUpdate { s -> s.copy(leftHandedControls = it) } } }
                item { SettingToggleRow(stringResource(R.string.settings_high_lighting), settings.highPrecisionLighting) { onUpdate { s -> s.copy(highPrecisionLighting = it) } } }
                item { SettingToggleRow("Performance Mode (Budget Phones)", settings.performanceMode) { onUpdate { s -> s.copy(performanceMode = it) } } }
                item {
                    Spacer(Modifier.height(4.dp))
                    VoidGameButton(stringResource(R.string.action_close), onClose, style = GameButtonStyle.PRIMARY_AMBER, height = 48.dp, testTag = "settings_close_button")
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = StarlightWhite, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedThumbColor = VoidBlack, checkedTrackColor = LampAmber))
    }
}

@Composable
private fun SettingSliderRow(label: String, value: Float, range: ClosedFloatingPointRange<Float>, valueLabel: String = "${(value * 100).toInt()}%", onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MistGrey)
            Text(valueLabel, style = MaterialTheme.typography.labelSmall, color = LampAmberBright)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = LampAmberBright, activeTrackColor = LampAmber, inactiveTrackColor = ObsidianElevated),
        )
    }
}

@Composable
fun DeathOverlay(reason: String, onRespawn: () -> Unit, onMenu: () -> Unit) {
    OverlayBackdrop {
        Surface(shape = RoundedCornerShape(22.dp), color = ObsidianSurface, border = BorderStroke(1.5.dp, AbyssCrimson.copy(alpha = 0.8f)), modifier = Modifier.fillMaxWidth().widthIn(max = 380.dp)) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.death_title), style = MaterialTheme.typography.headlineMedium, color = AbyssCrimson, textAlign = TextAlign.Center)
                Text(reason, style = MaterialTheme.typography.bodyMedium, color = MistGrey, textAlign = TextAlign.Center)
                VoidGameButton(stringResource(R.string.death_respawn), onRespawn, style = GameButtonStyle.PRIMARY_AMBER, testTag = "death_respawn_button")
                VoidGameButton(stringResource(R.string.death_menu), onMenu, style = GameButtonStyle.OBSIDIAN_IRON, height = 48.dp, testTag = "death_menu_button")
            }
        }
    }
}

@Composable
fun VictoryOverlay(hud: HudSnapshot, onContinue: () -> Unit, onNewGame: () -> Unit) {
    OverlayBackdrop {
        Surface(shape = RoundedCornerShape(22.dp), color = ObsidianSurface, border = BorderStroke(1.5.dp, RarityMythic.copy(alpha = 0.85f)), modifier = Modifier.fillMaxWidth().widthIn(max = 400.dp)) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = RarityMythic, modifier = Modifier.size(38.dp))
                Text(stringResource(R.string.victory_title), style = MaterialTheme.typography.headlineMedium, color = RarityMythic, textAlign = TextAlign.Center)
                Text(stringResource(R.string.victory_subtitle), style = MaterialTheme.typography.bodyMedium, color = StarlightWhite, textAlign = TextAlign.Center)
                Text("Relics: ${hud.treasuresFound}/${hud.totalTreasures} · Shards: ${hud.starShards}", style = MaterialTheme.typography.labelSmall, color = EclipseCyan)
                VoidGameButton(stringResource(R.string.victory_continue), onContinue, style = GameButtonStyle.PRIMARY_AMBER)
                VoidGameButton(stringResource(R.string.victory_new_game), onNewGame, style = GameButtonStyle.OBSIDIAN_IRON, height = 48.dp)
            }
        }
    }
}
