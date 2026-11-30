package com.moneytree.game.engine

import kotlinx.serialization.Serializable

@Serializable
data class GameState(
    val version: Int = 1,
    /** Spendable coins. */
    val coins: Double = 0.0,
    /** Coins earned during the current run (reset on Replant). Drives seeds and tree stage. */
    val runCoins: Double = 0.0,
    val lifetimeCoins: Double = 0.0,
    val seeds: Int = 0,
    val replants: Int = 0,
    val levels: Map<String, Int> = emptyMap(),
    /** Id of the selected tree species. */
    val species: String = "banyan",
    /** Local date (yyyy-MM-dd) on which rain was last seen; the rain bonus lasts for that day. */
    val rainDay: String = "",
    /** Chosen city id for the weather bonus ("" = none). */
    val cityId: String = "",
    /** True = use the phone's approximate location instead of a chosen city. */
    val useLocation: Boolean = false,
    /** Wall-clock time of the last save, used for offline earnings. */
    val lastSavedMs: Long = 0L,
    val soundOn: Boolean = true,
    val hapticsOn: Boolean = true,

    // ---- Lifetime stats (drive the achievements) ----
    val totalTaps: Long = 0L,
    val upgradesBought: Int = 0,
    val maxLevelEver: Int = 0,
    val harvests: Int = 0,
    val hazardsResolved: Int = 0,
    val bestStreak: Int = 0,
    val claimedAchievements: List<String> = emptyList(),

    // ---- Daily streak ----
    val streakDay: Int = 0,
    val lastLoginDay: String = "",
    val streakPending: Boolean = false,

    // ---- Harvest fruit (timers count down only while the app is open) ----
    val fruitTimer: Double = 180.0,
    val fruitReady: Boolean = false,

    // ---- Pests and storms ----
    val hazardId: String = "",
    val hazardTapsLeft: Int = 0,
    val hazardTimeLeft: Double = 0.0,
    val hazardTimer: Double = 240.0,
)
