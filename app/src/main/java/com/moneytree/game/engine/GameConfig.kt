package com.moneytree.game.engine

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
enum class UpgradeKind {
    /** Adds to the value of one tap. */
    TAP_FLAT,

    /** Adds flat coins per second. */
    CPS_FLAT,

    /** Adds to the multiplier applied to passive income (0.05 = +5%). */
    CPS_MULT,

    /** Adds automatic taps per second (each worth one tap). */
    AUTO_TAP,
}

@Serializable
data class UpgradeDef(
    val id: String,
    val name: String,
    val description: String,
    val emoji: String = "🌳",
    val kind: UpgradeKind,
    val baseCost: Double,
    val perLevel: Double,
)

@Serializable
data class SpeciesDef(
    val id: String,
    val name: String,
    val emoji: String = "🌳",
    val description: String = "",
    /** Number of Replants needed before this species can be chosen. */
    val unlockReplants: Int = 0,
    val tapMultiplier: Double = 1.0,
    val cpsMultiplier: Double = 1.0,
    /** Stretches the coin thresholds of the 5 growth stages (its own growth curve). */
    val stageScale: Double = 1.0,
    /** Canopy width factor for drawing (1.0 = normal). */
    val canopyWidth: Double = 1.0,
    /** Overall drawing size (Bonsai is small). */
    val size: Double = 1.0,
    val trunkColor: String = "#8B5E3C",
    val leafDark: String = "#4C9A5B",
    val leafLight: String = "#7CC47C",
    val fruitColor: String = "#F5C542",
)

val DefaultSpecies = SpeciesDef(id = "default", name = "Tree")

@Serializable
data class CityDef(val id: String, val name: String, val lat: Double, val lon: Double)

/** Inclusive ISO date range, e.g. "2026-12-24" to "2026-12-26". */
@Serializable
data class DateWindow(val start: String, val end: String)

@Serializable
data class FestivalDef(
    val id: String,
    val name: String,
    val emoji: String = "🎉",
    val fruitColor: String = "#F5C542",
    /** Extra passive income while the festival is on (0.1 = +10%). */
    val bonus: Double = 0.1,
    val windows: List<DateWindow> = emptyList(),
)

@Serializable
data class HarvestConfig(
    val intervalSeconds: Double = 180.0,
    /** Reward = this many seconds of income... */
    val rewardIncomeSeconds: Double = 180.0,
    /** ...but never less than this many taps' worth. */
    val minRewardTaps: Double = 30.0,
    /** Auto-harvest collects ripe fruit for this fraction of the reward. */
    val autoFactor: Double = 0.5,
)

/** A pest or storm: tap [tapsNeeded] times within [timeLimitSeconds] to resolve it. */
@Serializable
data class HazardDef(
    val id: String,
    val name: String,
    val emoji: String,
    val tapsNeeded: Int,
    val timeLimitSeconds: Double,
    /** Income reduction while active (0.3 = -30%). Expires on its own; nothing is lost. */
    val incomePenalty: Double = 0.0,
    val rewardSeconds: Double = 60.0,
)

@Serializable
data class StreakReward(val minCoins: Double, val incomeSeconds: Double)

@Serializable
data class AchievementDef(
    val id: String,
    val name: String,
    val emoji: String = "🏆",
    val description: String,
    /** Which stat to track: totalTaps, lifetimeCoins, upgradesBought, maxLevel, replants, harvests, hazardsResolved, bestStreak, speciesUnlocked. */
    val stat: String,
    val target: Double,
    val rewardCoins: Double = 0.0,
    val rewardSeconds: Double = 0.0,
)

@Serializable
data class GameConfig(
    val baseTapValue: Double = 1.0,
    val costGrowth: Double = 1.15,
    val offlineCapHours: Double = 8.0,
    val offlineRate: Double = 0.5,
    val seedBonusPerSeed: Double = 0.05,
    val seedDivisor: Double = 1_000_000.0,
    val stageThresholds: List<Double> = listOf(0.0, 150.0, 3000.0, 60000.0, 400000.0),
    val upgrades: List<UpgradeDef> = emptyList(),
    val species: List<SpeciesDef> = emptyList(),
    /** Rain in the player's city gives this much extra growth for the day. */
    val rainBonus: Double = 0.2,
    val weatherBaseUrl: String = "https://api.open-meteo.com/v1/forecast",
    /** Leave empty for the free non-commercial API; set for a paid/commercial plan. */
    val weatherApiKey: String = "",
    val cities: List<CityDef> = emptyList(),
    val festivals: List<FestivalDef> = emptyList(),
    val harvest: HarvestConfig = HarvestConfig(),
    val hazardIntervalSeconds: Double = 240.0,
    /** Pests and storms only appear once the run has this many coins. */
    val hazardMinRunCoins: Double = 500.0,
    val hazards: List<HazardDef> = emptyList(),
    /** Day 1..7 login rewards. */
    val streakRewards: List<StreakReward> = emptyList(),
    val achievements: List<AchievementDef> = emptyList(),
) {
    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        fun parse(text: String): GameConfig = json.decodeFromString(serializer(), text)
    }
}
