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
import com.example.game.model.PetType
import com.example.game.model.PlanetId
import com.example.game.model.SaveData
import com.example.game.model.SaveSummary
import com.example.game.model.SpellType
import com.example.game.model.TileType
import com.example.game.model.WeaponType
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
        onOpenShrineUpgrades = { openInventory(tab = 2) },
        onOpenPortalPicker = { openWorldMap() },
        onOpenMerchantCamp = { openInventory(tab = 3) },
    )

    private var cachedSave: SaveData? = null
    private var previousScreenBeforeMap: AppScreen = AppScreen.MENU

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
        // Start dark action/mystery menu soundtrack safely
        audioEngine.setMode(AudioEngine.AudioMode.MENU_MUSIC)
        audioEngine.resume()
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
                    if (!TileType.isSolid(area.tiles[idx])) {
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
        if (save != null) engine.loadFromSave(save) else engine.startNewGame()
        enterGameplay()
    }

    fun startNewExpedition() {
        engine.startNewGame()
        enterGameplay()
    }

    private fun enterGameplay() {
        _pauseOpen.value = false
        _inventoryOpen.value = false
        _settingsOpen.value = false
        _portalPickerOpen.value = false
        _screen.value = AppScreen.PLAYING
        syncPauseState()
        audioEngine.setMode(AudioEngine.AudioMode.GAMEPLAY)
        audioEngine.resume()
        refreshHud()
    }

    fun openWorldMap() {
        previousScreenBeforeMap = _screen.value
        if (previousScreenBeforeMap == AppScreen.MENU && cachedSave != null) {
            engine.loadFromSave(cachedSave!!)
        }
        _pauseOpen.value = false
        _inventoryOpen.value = false
        _portalPickerOpen.value = false
        engine.paused = true
        _screen.value = AppScreen.WORLD_MAP
        refreshHud()
    }

    fun closeWorldMap() {
        _screen.value = if (previousScreenBeforeMap == AppScreen.PLAYING) AppScreen.PLAYING else AppScreen.MENU
        if (_screen.value == AppScreen.PLAYING) {
            syncPauseState()
            audioEngine.setMode(AudioEngine.AudioMode.GAMEPLAY)
        } else {
            audioEngine.setMode(AudioEngine.AudioMode.MENU_MUSIC)
        }
        audioEngine.resume()
    }

    fun travelToSector(planetId: PlanetId, sectorIndex: Int) {
        _portalPickerOpen.value = false
        _inventoryOpen.value = false
        _pauseOpen.value = false
        _screen.value = AppScreen.PLAYING
        engine.paused = false
        engine.travelToPlanet(planetId, sectorIndex)
        audioEngine.setMode(AudioEngine.AudioMode.GAMEPLAY)
        audioEngine.resume()
        refreshHud()
    }

    fun travelToPlanet(planetId: PlanetId) = travelToSector(planetId, 1)

    fun refreshHud() {
        _hud.value = engine.buildHudSnapshot(portalPickerOpen = _portalPickerOpen.value)
    }

    fun setJoystick(x: Float, y: Float) { engine.joyX = x; engine.joyY = y }
    fun triggerInteract() { engine.triggerInteract(); refreshHud() }
    fun triggerFlare() { engine.triggerFlare(); refreshHud() }
    fun triggerStrike() { engine.triggerStrike(); refreshHud() }
    fun triggerSpell() { engine.triggerSpell(); refreshHud() }
    fun triggerMedkit() { engine.useMedkit(); refreshHud() }
    fun triggerSpeedPotion() { engine.useSpeedPotion(); refreshHud() }
    fun triggerOilPotion() { engine.useOilPotion(); refreshHud() }

    fun equipOrBuyWeapon(weapon: WeaponType) { engine.equipOrBuyWeapon(weapon); refreshHud() }
    fun equipOrBuySpell(spell: SpellType) { engine.equipOrBuySpell(spell); refreshHud() }
    fun equipOrBuyPet(pet: PetType) { engine.equipOrBuyPet(pet); refreshHud() }

    fun openPause() { _pauseOpen.value = true; _inventoryOpen.value = false; _portalPickerOpen.value = false; syncPauseState() }
    fun closePause() { _pauseOpen.value = false; syncPauseState() }
    fun openInventory(tab: Int = 0) { _inventoryInitialTab.value = tab; _inventoryOpen.value = true; _pauseOpen.value = false; _portalPickerOpen.value = false; syncPauseState(); refreshHud() }
    fun closeInventory() { _inventoryOpen.value = false; syncPauseState() }
    fun openSettings() { _settingsOpen.value = true; syncPauseState() }
    fun closeSettings() { _settingsOpen.value = false; syncPauseState() }
    fun closePortalPicker() { _portalPickerOpen.value = false; syncPauseState() }
    fun buyUpgrade(kind: String) { engine.buyUpgrade(kind); refreshHud() }
    fun craftMedkit() { engine.craftMedkit(); refreshHud() }
    fun craftSpeedPotion() { engine.craftSpeedPotion(); refreshHud() }
    fun craftOilPotion() { engine.craftOilPotion(); refreshHud() }
    fun craftKeySigil() { engine.craftKeySigil(); refreshHud() }
    fun buyFuelRefill() { engine.buyFuelRefill(); refreshHud() }
    fun buyStarShard() { engine.buyStarShardFragment(); refreshHud() }

    fun saveNow() {
        persistSave(engine.buildSaveData())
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
        _screen.value = AppScreen.MENU
        audioEngine.setMode(AudioEngine.AudioMode.MENU_MUSIC)
        audioEngine.resume()
    }

    fun respawnAtBeacon() { engine.respawnAtBeacon(); refreshHud() }
    fun continueAfterVictory() { engine.continueAfterVictory(); refreshHud() }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        engine.settings = next
        audioEngine.updateSettings(next)
        viewModelScope.launch(Dispatchers.IO) {
            try { saveRepository.saveSettings(next) } catch (_: Throwable) {}
        }
    }

    fun onAppPause() {
        if (_screen.value == AppScreen.PLAYING) persistSave(engine.buildSaveData())
        audioEngine.pause()
    }

    fun onAppResume() {
        audioEngine.setMode(if (_screen.value == AppScreen.PLAYING) AudioEngine.AudioMode.GAMEPLAY else AudioEngine.AudioMode.MENU_MUSIC)
        audioEngine.resume()
    }

    private fun syncPauseState() {
        engine.paused = _pauseOpen.value || _inventoryOpen.value || _settingsOpen.value || _portalPickerOpen.value || _screen.value != AppScreen.PLAYING
    }

    private fun persistSave(data: SaveData) {
        viewModelScope.launch(Dispatchers.IO) {
            try { saveRepository.saveGame(data) } catch (_: Throwable) {}
        }
    }

    private fun performHaptic(heavy: Boolean) {
        if (!_settings.value.hapticsEnabled) return
        val ctx = getApplication<Application>()
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ctx.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION") ctx.getSystemService(Vibrator::class.java)
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(if (heavy) 65L else 24L, if (heavy) 210 else 110))
                } else {
                    @Suppress("DEPRECATION") vibrator.vibrate(if (heavy) 60L else 22L)
                }
            }
        } catch (_: Throwable) {}
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.stop()
        lightingEngine.release()
    }
}
