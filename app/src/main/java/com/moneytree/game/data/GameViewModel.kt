package com.moneytree.game.data

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moneytree.game.engine.FestivalDef
import com.moneytree.game.engine.GameConfig
import com.moneytree.game.engine.GameEngine
import com.moneytree.game.engine.GameState
import com.moneytree.game.engine.OfflineResult
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

/** What is boosting growth right now (rain and/or a festival). */
data class WorldInfo(
    val rainActive: Boolean = false,
    val festival: FestivalDef? = null,
    val bonus: Double = 1.0,
)

private data class Place(val name: String, val lat: Double, val lon: Double)

class GameViewModel(app: Application) : AndroidViewModel(app) {

    val engine: GameEngine = GameEngine(
        GameConfig.parse(app.assets.open("game_config.json").bufferedReader().use { it.readText() })
    )
    private val store = SaveStore(app.filesDir)
    private val weather = WeatherClient(engine.config.weatherBaseUrl, engine.config.weatherApiKey)

    private val _state = MutableStateFlow(GameState())
    val state: StateFlow<GameState> = _state

    private val _welcomeBack = MutableStateFlow<OfflineResult?>(null)
    val welcomeBack: StateFlow<OfflineResult?> = _welcomeBack

    private val _world = MutableStateFlow(WorldInfo())
    val world: StateFlow<WorldInfo> = _world

    private val _weatherStatus = MutableStateFlow("")
    val weatherStatus: StateFlow<String> = _weatherStatus

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast

    private val rng = Random.Default
    private var weatherJob: Job? = null
    private var toastJob: Job? = null
    private var checkedDay = ""

    init {
        val saved = store.load() ?: GameState()
        val offline = engine.offlineEarnings(saved, System.currentTimeMillis())
        _state.value = engine.applyOffline(saved, offline)
        if (offline.coins > 0.0) _welcomeBack.value = offline
        checkInToday()
        updateWorld()
        startLoop()
        refreshWeather()
    }

    private fun today(): String = LocalDate.now().toString()

    /** Starts/advances the daily login streak when the date changes. */
    private fun checkInToday() {
        val t = today()
        if (t == checkedDay) return
        checkedDay = t
        val y = LocalDate.now().minusDays(1).toString()
        _state.update { engine.checkIn(it, t, y) }
    }

    private fun showToast(message: String) {
        _toast.value = message
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            delay(2200)
            _toast.value = null
        }
    }

    private fun updateWorld() {
        val s = _state.value
        val t = today()
        _world.value = WorldInfo(
            rainActive = engine.isRainBonusActive(s, t),
            festival = engine.activeFestival(t),
            bonus = engine.worldBonus(s, t),
        )
    }

    private fun startLoop() {
        viewModelScope.launch {
            var last = SystemClock.elapsedRealtime()
            var sinceSave = 0.0
            while (true) {
                delay(100)
                val now = SystemClock.elapsedRealtime()
                val dt = (now - last) / 1000.0
                last = now
                checkInToday()
                updateWorld()
                if (dt > 3.0) {
                    // The app was paused (screen off / backgrounded): pay it as offline time.
                    // elapsedRealtime ignores device clock changes, so this can't be cheated.
                    val r = engine.offlineFor(_state.value, dt)
                    _state.update { engine.applyOffline(it, r) }
                    if (r.coins > 0.0) _welcomeBack.value = r
                } else {
                    val bonus = _world.value.bonus
                    _state.update { engine.tickEvents(engine.tick(it, dt, bonus), dt, rng) }
                }
                sinceSave += dt
                if (sinceSave >= 5.0) {
                    sinceSave = 0.0
                    save()
                }
            }
        }
    }

    // ---- Weather ----------------------------------------------------------

    private fun resolvePlace(s: GameState): Place? {
        if (s.useLocation) {
            val loc = LocationHelper.approximate(getApplication())
            if (loc != null) return Place("your area", loc.first, loc.second)
        }
        val city = engine.config.cities.firstOrNull { it.id == s.cityId }
        return city?.let { Place(it.name, it.lat, it.lon) }
    }

    private suspend fun checkWeather() {
        val s = _state.value
        val place = resolvePlace(s)
        if (place == null) {
            _weatherStatus.value = if (s.useLocation) {
                "Couldn't read your location. Pick a city instead."
            } else {
                "Pick a city to enable the rain bonus."
            }
            return
        }
        _weatherStatus.value = "Checking the weather in ${place.name}…"
        val raining = weather.isRaining(place.lat, place.lon)
        val t = today()
        when (raining) {
            true -> {
                _state.update { engine.recordRain(it, t) }
                _weatherStatus.value = "🌧️ It's raining in ${place.name}: +${(engine.config.rainBonus * 100).toInt()}% growth today."
            }
            false -> {
                _weatherStatus.value = if (engine.isRainBonusActive(_state.value, t)) {
                    "No rain in ${place.name} right now, but today's rain bonus is still active."
                } else {
                    "No rain in ${place.name} right now. Rain gives +${(engine.config.rainBonus * 100).toInt()}% growth for the day."
                }
            }
            null -> _weatherStatus.value = "Couldn't check the weather (are you offline?)."
        }
    }

    /** Checks now, then every 30 minutes. */
    fun refreshWeather() {
        weatherJob?.cancel()
        weatherJob = viewModelScope.launch {
            while (true) {
                checkWeather()
                delay(30 * 60 * 1000L)
            }
        }
    }

    fun setCity(id: String) {
        _state.update { it.copy(cityId = id, useLocation = false) }
        refreshWeather()
    }

    fun useApproximateLocation() {
        _state.update { it.copy(useLocation = true) }
        refreshWeather()
    }

    // ---- Actions ----------------------------------------------------------

    fun save() {
        _state.update { it.copy(lastSavedMs = System.currentTimeMillis()) }
        val snapshot = _state.value
        viewModelScope.launch(Dispatchers.IO) { store.save(snapshot) }
    }

    fun tap() = _state.update { engine.tap(it) }

    fun buy(id: String) = _state.update { engine.buy(it, id) ?: it }

    fun harvest() {
        val reward = engine.fruitReward(_state.value)
        var done = false
        _state.update { s -> engine.harvestFruit(s, rng)?.also { done = true } ?: s }
        if (done) showToast("🍎 Harvest! +${com.moneytree.game.ui.formatNumber(reward)}")
    }

    fun hazardTap() {
        val before = _state.value
        val def = engine.hazard(before) ?: return
        val reward = engine.hazardReward(before, def)
        _state.update { engine.hazardTap(it) ?: it }
        if (engine.hazard(_state.value) == null) {
            showToast("${def.emoji} Resolved! +${com.moneytree.game.ui.formatNumber(reward)}")
        }
    }

    fun claimStreak() {
        val reward = engine.streakReward(_state.value)
        _state.update { engine.claimStreak(it) ?: it }
        showToast("🔥 Daily reward +${com.moneytree.game.ui.formatNumber(reward)}")
    }

    fun claimAchievement(id: String) {
        val def = engine.config.achievements.firstOrNull { it.id == id } ?: return
        val reward = engine.achievementReward(_state.value, def)
        var done = false
        _state.update { s -> engine.claimAchievement(s, id)?.also { done = true } ?: s }
        if (done) showToast("${def.emoji} ${def.name}! +${com.moneytree.game.ui.formatNumber(reward)}")
    }

    fun selectSpecies(id: String) = _state.update { engine.selectSpecies(it, id) ?: it }

    fun replant() = _state.update { engine.replant(it) ?: it }

    fun setSound(on: Boolean) = _state.update { it.copy(soundOn = on) }

    fun setHaptics(on: Boolean) = _state.update { it.copy(hapticsOn = on) }

    fun dismissWelcome() {
        _welcomeBack.value = null
    }
}
