package com.example.ui

import android.app.Application
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SaveRepository
import com.example.data.VoidboundDatabase
import com.example.game.engine.AudioEngine
import com.example.game.engine.GameEngine
import com.example.game.engine.GameRenderer
import com.example.game.engine.LightingEngine
import com.example.game.model.AppScreen
import com.example.game.model.GameSettings
import com.example.game.model.HudSnapshot
import com.example.game.model.PlanetId
import com.example.game.model.SaveData
import com.example.game.model.SaveSummary
import com.example.game.world.WorldBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val saveRepository = SaveRepository(VoidboundDatabase.getInstance(application).saveDao())
    val worldBuilder = WorldBuilder()
    val audioEngine = AudioEngine()
    val lightingEngine = LightingEngine()
    val renderer = GameRenderer(lightingEngine)

    private val _screen = MutableStateFlow(AppScreen.MENU)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _hud = MutableStateFlow(HudSnapshot())
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    private val _saveSummary = MutableStateFlow(SaveSummary())
    val saveSummary: StateFlow<SaveSummary> = _saveSummary.asStateFlow()

    private val _settings = MutableStateFlow(GameSettings())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    private val _pauseOpen = MutableStateFlow(false)
    val pauseOpen: StateFlow<Boolean> = _pauseOpen.asStateFlow()

    private val _inventoryOpen = MutableStateFlow(false)
    val inventoryOpen: StateFlow<Boolean> = _inventoryOpen.asStateFlow()

    private val _inventoryInitialTab = MutableStateFlow(0)
    val inventoryInitialTab: StateFlow<Int> = _inventoryInitialTab.asStateFlow()

    private val _settingsOpen = MutableStateFlow(false)
    val settingsOpen: StateFlow<Boolean> = _settingsOpen.asStateFlow()

    private val _portalPickerOpen = MutableStateFlow(false)
    val portalPickerOpen: StateFlow<Boolean> = _portalPickerOpen.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val engine: GameEngine = GameEngine(
        worldBuilder = worldBuilder,
        audioEngine = audioEngine,
        onAutoSave = { data -> persistSave(data) },
        onHaptic = { heavy -> performHaptic(heavy) },
        onOpenShrineUpgrades = { openInventory(tab = 1) },
        onOpenPortalPicker = { openPortalPicker() },
    )

    private var cachedSave: SaveData? = null

    init {
        viewModelScope.launch {
            try {
                saveRepository.saveStateFlow.collect { save ->
                    cachedSave = save
                    _saveSummary.value = buildSummary(save)
                }
            } catch (_: Throwable) {
                cachedSave = null
                _saveSummary.value = SaveSummary(exists = false)
            }
        }
        viewModelScope.launch {
            try {
                saveRepository.settingsFlow.collect { s ->
                    _settings.value = s
                    engine.settings = s
                    audioEngine.updateSettings(s)
                }
            } catch (_: Throwable) {
            }
        }
    }

    private fun buildSummary(save: SaveData?): SaveSummary {
        if (save == null) return SaveSummary(exists = false)
        val area = worldBuilder.getArea(save.areaId)
        val bits = save.exploredBitsets[save.areaId]
        var pct = 0
        if (bits != null) {
            var seen = 0
            for (y in 0 until area.height) {
                for (x in 0 until area.width) {
                    val idx = y * area.width + x
                    if (!com.example.game.model.TileType.isSolid(area.tiles[idx])) {
                        val b = bits[idx ushr 3].toInt()
                        if ((b and (1 shl (idx and 7))) != 0) seen++
                    }
                }
            }
            pct = ((seen * 100f) / area.totalWalkableTiles).toInt().coerceIn(0, 100)
        }
        return SaveSummary(
            exists = true,
            planetName = save.planetId.displayName,
            areaName = area.name,
            explorationPercent = pct,
            treasuresFound = save.collectedTreasureIds.size,
            totalTreasures = worldBuilder.totalTreasureCount(),
            starShards = save.starShards,
            coins = save.coins,
        )
    }

    fun continueExpedition() {
        val save = cachedSave
        if (save != null) {
            engine.loadFromSave(save)
        } else {
            engine.startNewGame()
        }
        syncPauseState()
        _pauseOpen.value = false
        _inventoryOpen.value = false
        _settingsOpen.value = false
        _portalPickerOpen.value = false
        _screen.value = AppScreen.PLAYING
        audioEngine.resume()
        refreshHud()
    }

    fun startNewExpedition() {
        engine.startNewGame()
        _pauseOpen.value = false
        _inventoryOpen.value = false
        _settingsOpen.value = false
        _portalPickerOpen.value = false
        _screen.value = AppScreen.PLAYING
        syncPauseState()
        audioEngine.resume()
        refreshHud()
    }

    fun refreshHud() {
        _hud.value = engine.buildHudSnapshot(portalPickerOpen = _portalPickerOpen.value)
    }

    fun setJoystick(x: Float, y: Float) {
        engine.joyX = x
        engine.joyY = y
    }

    fun triggerInteract() {
        engine.triggerInteract()
        refreshHud()
    }

    fun triggerFlare() {
        engine.triggerFlare()
        refreshHud()
    }

    fun triggerStrike() {
        engine.triggerStrike()
        refreshHud()
    }

    fun triggerMedkit() {
        engine.useMedkit()
        refreshHud()
    }

    fun openPause() {
        _pauseOpen.value = true
        _inventoryOpen.value = false
        _portalPickerOpen.value = false
        syncPauseState()
    }

    fun closePause() {
        _pauseOpen.value = false
        syncPauseState()
    }

    fun openInventory(tab: Int = 0) {
        _inventoryInitialTab.value = tab
        _inventoryOpen.value = true
        _pauseOpen.value = false
        _portalPickerOpen.value = false
        syncPauseState()
        refreshHud()
    }

    fun closeInventory() {
        _inventoryOpen.value = false
        syncPauseState()
    }

    fun openSettings() {
        _settingsOpen.value = true
        syncPauseState()
    }

    fun closeSettings() {
        _settingsOpen.value = false
        syncPauseState()
    }

    fun openPortalPicker() {
        _portalPickerOpen.value = true
        _pauseOpen.value = false
        _inventoryOpen.value = false
        syncPauseState()
        refreshHud()
    }

    fun closePortalPicker() {
        _portalPickerOpen.value = false
        syncPauseState()
    }

    fun travelToPlanet(planetId: PlanetId) {
        _portalPickerOpen.value = false
        _inventoryOpen.value = false
        syncPauseState()
        engine.travelToPlanet(planetId)
        refreshHud()
    }

    fun buyUpgrade(kind: String) {
        engine.buyUpgrade(kind)
        refreshHud()
    }

    fun craftMedkit() {
        engine.craftMedkit()
        refreshHud()
    }

    fun saveNow() {
        val data = engine.buildSaveData()
        persistSave(data)
        _statusBanner.value = "Progress saved to expedition log"
        viewModelScope.launch {
            kotlinx.coroutines.delay(2200)
            _statusBanner.value = null
        }
    }

    fun returnToMainMenu() {
        persistSave(engine.buildSaveData())
        _pauseOpen.value = false
        _inventoryOpen.value = false
        _settingsOpen.value = false
        _portalPickerOpen.value = false
        engine.paused = true
        audioEngine.pause()
        _screen.value = AppScreen.MENU
    }

    fun respawnAtBeacon() {
        engine.respawnAtBeacon()
        refreshHud()
    }

    fun continueAfterVictory() {
        engine.continueAfterVictory()
        refreshHud()
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        engine.settings = next
        audioEngine.updateSettings(next)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                saveRepository.saveSettings(next)
            } catch (_: Throwable) {
            }
        }
    }

    fun onAppPause() {
        if (_screen.value == AppScreen.PLAYING) {
            persistSave(engine.buildSaveData())
        }
        audioEngine.pause()
    }

    fun onAppResume() {
        if (_screen.value == AppScreen.PLAYING) {
            audioEngine.resume()
        }
    }

    private fun syncPauseState() {
        engine.paused = _pauseOpen.value || _inventoryOpen.value || _settingsOpen.value || _portalPickerOpen.value
    }

    private fun persistSave(data: SaveData) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                saveRepository.saveGame(data)
            } catch (_: Throwable) {
            }
        }
    }

    private fun performHaptic(heavy: Boolean) {
        if (!_settings.value.hapticsEnabled) return
        val ctx = getApplication<Application>()
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ctx.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Vibrator::class.java)
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val dur = if (heavy) 65L else 24L
                    val amp = if (heavy) 210 else 110
                    vibrator.vibrate(VibrationEffect.createOneShot(dur, amp))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(if (heavy) 60L else 22L)
                }
            }
        } catch (_: Throwable) {
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.stop()
        lightingEngine.release()
    }
}
