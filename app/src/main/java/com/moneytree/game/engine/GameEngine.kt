package com.moneytree.game.engine

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

data class OfflineResult(val coins: Double, val seconds: Double, val capped: Boolean)

/**
 * All game math lives here. It is pure Kotlin (no Android classes), so the economy
 * can be unit tested without a screen. Every function returns a new state.
 */
class GameEngine(val config: GameConfig) {

    companion object {
        /** Numbers are clamped here so they can never overflow to Infinity or go negative. */
        const val MAX_VALUE = 1e300
    }

    private fun safe(x: Double): Double = when {
        x.isNaN() -> 0.0
        x < 0.0 -> 0.0
        x > MAX_VALUE -> MAX_VALUE
        else -> x
    }

    fun level(s: GameState, id: String): Int = s.levels[id] ?: 0

    fun seedMultiplier(s: GameState): Double = 1.0 + config.seedBonusPerSeed * s.seeds

    private fun sumLevels(s: GameState, kind: UpgradeKind): Double =
        config.upgrades.filter { it.kind == kind }.sumOf { it.perLevel * level(s, it.id) }

    fun species(s: GameState): SpeciesDef =
        config.species.firstOrNull { it.id == s.species } ?: config.species.firstOrNull() ?: DefaultSpecies

    fun isUnlocked(s: GameState, def: SpeciesDef): Boolean = s.replants >= def.unlockReplants

    /** Returns the new state, or null if the species is unknown or still locked. */
    fun selectSpecies(s: GameState, id: String): GameState? {
        val def = config.species.firstOrNull { it.id == id } ?: return null
        if (!isUnlocked(s, def)) return null
        return s.copy(species = id)
    }

    private fun baseTapValue(s: GameState): Double =
        (config.baseTapValue + sumLevels(s, UpgradeKind.TAP_FLAT)) * species(s).tapMultiplier

    fun tapValue(s: GameState): Double = safe(baseTapValue(s) * seedMultiplier(s))

    /** Income reduction from an active pest/storm (1.0 = none). */
    private fun hazardFactor(s: GameState): Double {
        if (s.hazardId.isEmpty()) return 1.0
        val penalty = config.hazards.firstOrNull { it.id == s.hazardId }?.incomePenalty ?: 0.0
        return (1.0 - penalty).coerceIn(0.0, 1.0)
    }

    private fun incomeBeforeHazard(s: GameState, worldBonus: Double): Double {
        val flat = sumLevels(s, UpgradeKind.CPS_FLAT) +
            sumLevels(s, UpgradeKind.AUTO_TAP) * baseTapValue(s)
        val mult = 1.0 + sumLevels(s, UpgradeKind.CPS_MULT)
        return safe(flat * mult * seedMultiplier(s) * species(s).cpsMultiplier * worldBonus)
    }

    fun coinsPerSecond(s: GameState, worldBonus: Double = 1.0): Double =
        safe(incomeBeforeHazard(s, worldBonus) * hazardFactor(s))

    fun earn(s: GameState, amount: Double): GameState {
        val a = safe(amount)
        if (a <= 0.0) return s
        return s.copy(
            coins = safe(s.coins + a),
            runCoins = safe(s.runCoins + a),
            lifetimeCoins = safe(s.lifetimeCoins + a),
        )
    }

    fun tap(s: GameState): GameState = earn(s, tapValue(s)).copy(totalTaps = s.totalTaps + 1)

    fun tick(s: GameState, dtSeconds: Double, worldBonus: Double = 1.0): GameState {
        if (dtSeconds <= 0.0 || dtSeconds.isNaN()) return s
        return earn(s, coinsPerSecond(s, worldBonus) * dtSeconds)
    }

    // ---- Weather and festivals ---------------------------------------------

    /** [today] is an ISO date string such as "2026-12-25". */
    fun isRainBonusActive(s: GameState, today: String): Boolean = s.rainDay.isNotEmpty() && s.rainDay == today

    fun recordRain(s: GameState, today: String): GameState = s.copy(rainDay = today)

    fun activeFestival(today: String): FestivalDef? =
        config.festivals.firstOrNull { f -> f.windows.any { today >= it.start && today <= it.end } }

    /** Combined multiplier from rain and festivals (they stack multiplicatively). */
    fun worldBonus(s: GameState, today: String): Double {
        val rain = if (isRainBonusActive(s, today)) config.rainBonus else 0.0
        val fest = activeFestival(today)?.bonus ?: 0.0
        return (1.0 + rain) * (1.0 + fest)
    }

    // ---- Upgrades ---------------------------------------------------------

    /** cost(n) = base * growth^n, rounded up to a whole coin. */
    fun upgradeCost(def: UpgradeDef, level: Int): Double =
        safe(ceil(def.baseCost * config.costGrowth.pow(level)))

    fun upgradeCost(s: GameState, def: UpgradeDef): Double = upgradeCost(def, level(s, def.id))

    /** Returns the new state, or null if the upgrade is unknown or unaffordable. */
    fun buy(s: GameState, id: String): GameState? {
        val def = config.upgrades.firstOrNull { it.id == id } ?: return null
        val lvl = level(s, id)
        val cost = upgradeCost(def, lvl)
        if (s.coins < cost) return null
        return s.copy(
            coins = safe(s.coins - cost),
            levels = s.levels + (id to lvl + 1),
            upgradesBought = s.upgradesBought + 1,
            maxLevelEver = maxOf(s.maxLevelEver, lvl + 1),
        )
    }

    // ---- Tree growth ------------------------------------------------------

    /** Growth stage 0..4 based on coins earned this run. */
    fun stage(s: GameState): Int =
        config.stageThresholds.indexOfLast { s.runCoins >= it * species(s).stageScale }.coerceAtLeast(0)

    // ---- Prestige ---------------------------------------------------------

    /** Seeds gained if the player replants now: floor(sqrt(runCoins / divisor)). */
    fun seedsOnReplant(s: GameState): Int =
        floor(sqrt(safe(s.runCoins) / config.seedDivisor)).coerceAtMost(Int.MAX_VALUE.toDouble()).toInt()

    /** Returns the new state, or null if replanting would give no seeds. */
    fun replant(s: GameState): GameState? {
        val gain = seedsOnReplant(s)
        if (gain < 1) return null
        val newSeeds = (s.seeds.toLong() + gain).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        return s.copy(
            coins = 0.0,
            runCoins = 0.0,
            levels = emptyMap(),
            seeds = newSeeds,
            replants = s.replants + 1,
            hazardId = "",
            hazardTapsLeft = 0,
            hazardTimeLeft = 0.0,
        )
    }

    // ---- Offline earnings -------------------------------------------------

    /** Earnings for [seconds] away: capped, paid at the offline rate, and never reduced by pests. */
    fun offlineFor(s: GameState, seconds: Double): OfflineResult {
        if (seconds.isNaN() || seconds <= 0.0) return OfflineResult(0.0, 0.0, false)
        val cap = config.offlineCapHours * 3600.0
        val secs = seconds.coerceAtMost(cap)
        val coins = safe(incomeBeforeHazard(s, 1.0) * secs * config.offlineRate)
        return OfflineResult(coins, secs, seconds > cap)
    }

    /** Uses the saved timestamp. A clock set backwards gives zero (never negative). */
    fun offlineEarnings(s: GameState, nowMs: Long): OfflineResult {
        if (s.lastSavedMs <= 0L) return OfflineResult(0.0, 0.0, false)
        return offlineFor(s, (nowMs - s.lastSavedMs) / 1000.0)
    }

    fun applyOffline(s: GameState, r: OfflineResult): GameState = earn(s, r.coins)

    // ---- Harvest fruit, pests and storms ------------------------------------

    private fun nextInterval(base: Double, rng: Random): Double = base * (0.7 + 0.6 * rng.nextDouble())

    private fun baselineIncome(s: GameState): Double = incomeBeforeHazard(s, 1.0)

    fun fruitReward(s: GameState): Double =
        safe(maxOf(baselineIncome(s) * config.harvest.rewardIncomeSeconds, tapValue(s) * config.harvest.minRewardTaps))

    fun hazard(s: GameState): HazardDef? =
        if (s.hazardId.isEmpty()) null else config.hazards.firstOrNull { it.id == s.hazardId }

    fun hazardReward(s: GameState, def: HazardDef): Double =
        safe(maxOf(baselineIncome(s) * def.rewardSeconds, tapValue(s) * 20.0))

    /** Advances the fruit and hazard timers. They only run while the app is open, so being away costs nothing. */
    fun tickEvents(s: GameState, dtSeconds: Double, rng: Random = Random.Default): GameState {
        if (dtSeconds <= 0.0 || dtSeconds.isNaN()) return s
        var st = s

        if (!st.fruitReady) {
            val t = st.fruitTimer - dtSeconds
            st = when {
                t > 0.0 -> st.copy(fruitTimer = t)
                sumLevels(st, UpgradeKind.AUTO_TAP) > 0.0 ->
                    // Auto-harvest picks the fruit for a reduced reward.
                    earn(st, fruitReward(st) * config.harvest.autoFactor).copy(
                        fruitTimer = nextInterval(config.harvest.intervalSeconds, rng),
                        harvests = st.harvests + 1,
                    )
                else -> st.copy(fruitTimer = 0.0, fruitReady = true)
            }
        }

        if (config.hazards.isNotEmpty()) {
            if (st.hazardId.isEmpty()) {
                if (st.runCoins >= config.hazardMinRunCoins) {
                    val t = st.hazardTimer - dtSeconds
                    st = if (t > 0.0) {
                        st.copy(hazardTimer = t)
                    } else {
                        val h = config.hazards[rng.nextInt(config.hazards.size)]
                        st.copy(
                            hazardId = h.id,
                            hazardTapsLeft = h.tapsNeeded,
                            hazardTimeLeft = h.timeLimitSeconds,
                            hazardTimer = nextInterval(config.hazardIntervalSeconds, rng),
                        )
                    }
                }
            } else {
                val left = st.hazardTimeLeft - dtSeconds
                // If it isn't resolved in time it simply goes away. No penalty beyond the slowdown it caused.
                st = if (left > 0.0) st.copy(hazardTimeLeft = left)
                else st.copy(hazardId = "", hazardTapsLeft = 0, hazardTimeLeft = 0.0)
            }
        }
        return st
    }

    /** Collects a ripe fruit. Null if none is ripe. */
    fun harvestFruit(s: GameState, rng: Random = Random.Default): GameState? {
        if (!s.fruitReady) return null
        return earn(s, fruitReward(s)).copy(
            fruitReady = false,
            fruitTimer = nextInterval(config.harvest.intervalSeconds, rng),
            harvests = s.harvests + 1,
        )
    }

    /** One tap against the active pest/storm. Null if there isn't one. */
    fun hazardTap(s: GameState): GameState? {
        val def = hazard(s) ?: return null
        val left = s.hazardTapsLeft - 1
        if (left > 0) return s.copy(hazardTapsLeft = left)
        return earn(s, hazardReward(s, def)).copy(
            hazardId = "",
            hazardTapsLeft = 0,
            hazardTimeLeft = 0.0,
            hazardsResolved = s.hazardsResolved + 1,
        )
    }

    // ---- Daily streak -----------------------------------------------------

    /**
     * Call when the app opens or the date changes. [today] and [yesterday] are ISO dates.
     * A clock moved backwards gives no reward.
     */
    fun checkIn(s: GameState, today: String, yesterday: String): GameState {
        if (s.lastLoginDay == today) return s
        if (s.lastLoginDay > today) return s
        val streak = if (s.lastLoginDay == yesterday) (s.streakDay % 7) + 1 else 1
        return s.copy(
            streakDay = streak,
            lastLoginDay = today,
            streakPending = true,
            bestStreak = maxOf(s.bestStreak, streak),
        )
    }

    fun streakReward(s: GameState): Double {
        if (config.streakRewards.isEmpty()) return 0.0
        val r = config.streakRewards[(s.streakDay - 1).coerceIn(0, config.streakRewards.lastIndex)]
        return safe(maxOf(r.minCoins, baselineIncome(s) * r.incomeSeconds))
    }

    fun claimStreak(s: GameState): GameState? {
        if (!s.streakPending) return null
        return earn(s, streakReward(s)).copy(streakPending = false)
    }

    // ---- Achievements -----------------------------------------------------

    fun statValue(s: GameState, stat: String): Double = when (stat) {
        "totalTaps" -> s.totalTaps.toDouble()
        "lifetimeCoins" -> s.lifetimeCoins
        "upgradesBought" -> s.upgradesBought.toDouble()
        "maxLevel" -> s.maxLevelEver.toDouble()
        "replants" -> s.replants.toDouble()
        "harvests" -> s.harvests.toDouble()
        "hazardsResolved" -> s.hazardsResolved.toDouble()
        "bestStreak" -> s.bestStreak.toDouble()
        "speciesUnlocked" -> config.species.count { isUnlocked(s, it) }.toDouble()
        else -> 0.0
    }

    fun achievementProgress(s: GameState, def: AchievementDef): Double =
        if (def.target <= 0.0) 1.0 else (statValue(s, def.stat) / def.target).coerceIn(0.0, 1.0)

    fun isAchieved(s: GameState, def: AchievementDef): Boolean = statValue(s, def.stat) >= def.target

    fun isClaimed(s: GameState, def: AchievementDef): Boolean = def.id in s.claimedAchievements

    fun achievementReward(s: GameState, def: AchievementDef): Double =
        safe(maxOf(def.rewardCoins, baselineIncome(s) * def.rewardSeconds))

    fun claimableCount(s: GameState): Int =
        config.achievements.count { isAchieved(s, it) && !isClaimed(s, it) }

    /** Null if unknown, not yet achieved, or already claimed. */
    fun claimAchievement(s: GameState, id: String): GameState? {
        val def = config.achievements.firstOrNull { it.id == id } ?: return null
        if (!isAchieved(s, def) || isClaimed(s, def)) return null
        return earn(s, achievementReward(s, def)).copy(claimedAchievements = s.claimedAchievements + id)
    }
}
