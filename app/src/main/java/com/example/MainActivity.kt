package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.model.AppScreen
import com.example.ui.DeathOverlay
import com.example.ui.GamePlayScreen
import com.example.ui.GameViewModel
import com.example.ui.InventoryOverlay
import com.example.ui.MainMenuScreen
import com.example.ui.PauseOverlay
import com.example.ui.PortalPickerOverlay
import com.example.ui.SettingsOverlay
import com.example.ui.VictoryOverlay
import com.example.ui.WorldMapScreen
import com.example.ui.theme.VoidboundTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            VoidboundTheme {
                val screen by viewModel.screen.collectAsStateWithLifecycle()
                val hud by viewModel.hud.collectAsStateWithLifecycle()
                val saveSummary by viewModel.saveSummary.collectAsStateWithLifecycle()
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val pauseOpen by viewModel.pauseOpen.collectAsStateWithLifecycle()
                val inventoryOpen by viewModel.inventoryOpen.collectAsStateWithLifecycle()
                val inventoryTab by viewModel.inventoryInitialTab.collectAsStateWithLifecycle()
                val settingsOpen by viewModel.settingsOpen.collectAsStateWithLifecycle()
                val portalPickerOpen by viewModel.portalPickerOpen.collectAsStateWithLifecycle()
                val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

                BackHandler(enabled = screen == AppScreen.PLAYING || settingsOpen) {
                    when {
                        settingsOpen -> viewModel.closeSettings()
                        portalPickerOpen -> viewModel.closePortalPicker()
                        inventoryOpen -> viewModel.closeInventory()
                        pauseOpen -> viewModel.closePause()
                        else -> viewModel.openPause()
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (screen) {
                        AppScreen.MENU -> {
                            MainMenuScreen(
                                saveSummary = saveSummary,
                                onContinue = viewModel::continueExpedition,
                                onNewExpedition = viewModel::startNewExpedition,
                                onOpenWorldMap = viewModel::openWorldMap,
                                onOpenSettings = viewModel::openSettings,
                            )
                        }

                        AppScreen.WORLD_MAP -> {
                            WorldMapScreen(
                                worldBuilder = viewModel.worldBuilder,
                                hud = hud,
                                onSelectSector = viewModel::travelToSector,
                                onBack = viewModel::closeWorldMap,
                            )
                        }

                        AppScreen.PLAYING -> {
                            GamePlayScreen(
                                engine = viewModel.engine,
                                renderer = viewModel.renderer,
                                hud = hud,
                                settings = settings,
                                statusBanner = statusBanner,
                                onHudTick = viewModel::refreshHud,
                                onJoystick = viewModel::setJoystick,
                                onInteract = viewModel::triggerInteract,
                                onFlare = viewModel::triggerFlare,
                                onStrike = viewModel::triggerStrike,
                                onSpell = viewModel::triggerSpell,
                                onMedkit = viewModel::triggerMedkit,
                                onSpeedPotion = viewModel::triggerSpeedPotion,
                                onOilPotion = viewModel::triggerOilPotion,
                                onOpenMap = viewModel::openWorldMap,
                                onPause = viewModel::openPause,
                                onOpenInventory = { viewModel.openInventory(tab = 0) },
                            )
                        }
                    }

                    if (pauseOpen && screen == AppScreen.PLAYING) {
                        PauseOverlay(
                            hud = hud,
                            onResume = viewModel::closePause,
                            onSave = viewModel::saveNow,
                            onOpenUpgrades = { viewModel.openInventory(tab = 2) },
                            onOpenMap = viewModel::openWorldMap,
                            onOpenSettings = viewModel::openSettings,
                            onMainMenu = viewModel::returnToMainMenu,
                        )
                    }

                    if (inventoryOpen && screen == AppScreen.PLAYING) {
                        InventoryOverlay(
                            hud = hud,
                            initialTab = inventoryTab,
                            onBuyUpgrade = viewModel::buyUpgrade,
                            onCraftMedkit = viewModel::craftMedkit,
                            onCraftSpeedPotion = viewModel::craftSpeedPotion,
                            onCraftOilPotion = viewModel::craftOilPotion,
                            onCraftKeySigil = viewModel::craftKeySigil,
                            onBuyFuelRefill = viewModel::buyFuelRefill,
                            onBuyStarShard = viewModel::buyStarShard,
                            onEquipWeapon = viewModel::equipOrBuyWeapon,
                            onEquipSpell = viewModel::equipOrBuySpell,
                            onEquipPet = viewModel::equipOrBuyPet,
                            onOpenWorldMap = viewModel::openWorldMap,
                            onClose = viewModel::closeInventory,
                        )
                    }

                    if (portalPickerOpen && screen == AppScreen.PLAYING) {
                        PortalPickerOverlay(
                            hud = hud,
                            onTravel = viewModel::travelToPlanet,
                            onClose = viewModel::closePortalPicker,
                        )
                    }

                    if (settingsOpen) {
                        SettingsOverlay(
                            settings = settings,
                            onUpdate = viewModel::updateSettings,
                            onClose = viewModel::closeSettings,
                        )
                    }

                    if (hud.isDead && screen == AppScreen.PLAYING) {
                        DeathOverlay(
                            reason = hud.deathReason,
                            onRespawn = viewModel::respawnAtBeacon,
                            onMenu = viewModel::returnToMainMenu,
                        )
                    }

                    if (hud.isVictory && screen == AppScreen.PLAYING) {
                        VictoryOverlay(
                            hud = hud,
                            onContinue = viewModel::continueAfterVictory,
                            onNewGame = viewModel::startNewExpedition,
                        )
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppPause()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResume()
    }
}
