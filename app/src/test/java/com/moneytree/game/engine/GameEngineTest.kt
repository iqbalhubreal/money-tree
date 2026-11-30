package com.moneytree.game.engine

import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    private val config = GameConfig.parse(File("src/main/assets/game_config.json").readText())
    private val engine = GameEngine(config)
    private val delta = 1e-6

    @Test fun configHasFiveUpgrades() {
        assertEquals(5, config.upgrades.size)
    }

    @Test fun firstUpgradeCostsTenCoins() {
        val water = config.upgrades.first { it.id == "water" }
        assertEquals(10.0, engine.upgradeCost(water, 0), delta)
    }

    @Test fun costGrowsExponentially() {
        val sun = config.upgrades.first { it.id == "sunlight" }
        // ceil(50 * 1.15^10) = ceil(202.27...) = 203
        assertEquals(203.0, engine.upgradeCost(sun, 10), delta)
        assertTrue(engine.upgradeCost(sun, 11) > engine.upgradeCost(sun, 10))
    }

    @Test fun tapEarnsCoins() {
        val s = engine.tap(GameState())
        assertEquals(1.0, s.coins, delta)
        assertEquals(1.0, s.runCoins, delta)
    }

    @Test fun buyDeductsCostAndRaisesLevel() {
        val s = engine.buy(GameState(coins = 25.0), "water")!!
        assertEquals(15.0, s.coins, delta)
        assertEquals(1, engine.level(s, "water"))
        assertEquals(1.5, engine.tapValue(s), delta)
    }

    @Test fun cannotBuyWithoutCoins() {
        assertNull(engine.buy(GameState(coins = 9.0), "water"))
        assertNull(engine.buy(GameState(coins = 1000.0), "nope"))
    }

    @Test fun passiveIncomeAndMultiplier() {
        val s = GameState(levels = mapOf("sunlight" to 10, "branches" to 2))
        // flat 5.0 * (1 + 0.1) = 5.5
        assertEquals(5.5, engine.coinsPerSecond(s), delta)
        assertEquals(5.5, engine.tick(s, 1.0).coins, delta)
    }

    @Test fun autoHarvestUsesTapValue() {
        val s = GameState(levels = mapOf("auto" to 8, "water" to 2))
        // 8 * 0.125 = 1 auto-tap/sec * tap value (1 + 2*0.5 = 2)
        assertEquals(2.0, engine.coinsPerSecond(s), delta)
    }

    @Test fun replantGivesFloorSqrtSeeds() {
        val s = GameState(coins = 5.0, runCoins = 4_000_000.0, lifetimeCoins = 4_000_000.0,
            levels = mapOf("water" to 3))
        val r = engine.replant(s)!!
        assertEquals(2, r.seeds)
        assertEquals(0.0, r.coins, delta)
        assertEquals(0.0, r.runCoins, delta)
        assertTrue(r.levels.isEmpty())
        assertEquals(1, r.replants)
        assertEquals(4_000_000.0, r.lifetimeCoins, delta)
    }

    @Test fun replantRefusedBelowOneMillion() {
        assertNull(engine.replant(GameState(runCoins = 999_999.0)))
        assertNotNull(engine.replant(GameState(runCoins = 1_000_000.0)))
    }

    @Test fun seedsMultiplyIncome() {
        val s = GameState(seeds = 4, levels = mapOf("sunlight" to 10))
        assertEquals(5.0 * 1.2, engine.coinsPerSecond(s), delta)
    }

    @Test fun offlineEarningsPaidAtHalfRate() {
        val s = GameState(levels = mapOf("sunlight" to 10), lastSavedMs = 1_000_000L)
        val r = engine.offlineEarnings(s, 1_000_000L + 100_000L)
        assertEquals(250.0, r.coins, delta) // 5/sec * 100s * 0.5
        assertEquals(false, r.capped)
    }

    @Test fun offlineEarningsAreCapped() {
        val s = GameState(levels = mapOf("sunlight" to 10), lastSavedMs = 1_000_000L)
        val r = engine.offlineEarnings(s, 1_000_000L + 24L * 3600_000L)
        assertEquals(8 * 3600.0, r.seconds, delta)
        assertEquals(5.0 * 8 * 3600 * 0.5, r.coins, delta)
        assertTrue(r.capped)
    }

    @Test fun clockSetBackwardsPaysNothing() {
        val s = GameState(levels = mapOf("sunlight" to 10), lastSavedMs = 5_000_000L)
        assertEquals(0.0, engine.offlineEarnings(s, 1_000_000L).coins, delta)
        assertEquals(0.0, engine.offlineEarnings(GameState(), 1_000_000L).coins, delta)
    }

    @Test fun treeStageFollowsRunCoins() {
        assertEquals(0, engine.stage(GameState(runCoins = 0.0)))
        assertEquals(1, engine.stage(GameState(runCoins = 150.0)))
        assertEquals(4, engine.stage(GameState(runCoins = 500_000.0)))
    }

    @Test fun numbersNeverOverflowOrGoNegative() {
        val huge = GameState(coins = 1e299, runCoins = 1e299, levels = mapOf("fertilizer" to 100_000))
        val after = engine.tick(huge, 1e9)
        assertTrue(after.coins.isFinite() && after.coins >= 0.0)
        val fert = config.upgrades.first { it.id == "fertilizer" }
        val cost = engine.upgradeCost(fert, 100_000)
        assertTrue(cost.isFinite() && cost > 0.0)
        assertTrue(engine.seedsOnReplant(after) >= 0)
        assertTrue(engine.tick(GameState(), -5.0).coins >= 0.0)
    }

    // ---- species ----

    @Test fun fourSpeciesWithBanyanAsStarter() {
        assertEquals(listOf("banyan", "neem", "mango", "bonsai"), config.species.map { it.id })
        assertEquals("banyan", engine.species(GameState()).id)
    }

    @Test fun speciesUnlockAfterReplants() {
        val neem = config.species.first { it.id == "neem" }
        val mango = config.species.first { it.id == "mango" }
        assertEquals(false, engine.isUnlocked(GameState(replants = 0), neem))
        assertEquals(true, engine.isUnlocked(GameState(replants = 1), neem))
        assertEquals(false, engine.isUnlocked(GameState(replants = 1), mango))
        assertEquals(true, engine.isUnlocked(GameState(replants = 2), mango))
    }

    @Test fun cannotSelectLockedOrUnknownSpecies() {
        assertNull(engine.selectSpecies(GameState(replants = 0), "neem"))
        assertNull(engine.selectSpecies(GameState(replants = 5), "oak"))
        assertEquals("neem", engine.selectSpecies(GameState(replants = 1), "neem")!!.species)
    }

    @Test fun speciesMultipliersApply() {
        val base = GameState(levels = mapOf("sunlight" to 10))
        assertEquals(5.0, engine.coinsPerSecond(base), delta)
        val neem = base.copy(species = "neem", replants = 1)
        assertEquals(5.0 * 1.3, engine.coinsPerSecond(neem), delta)
        assertEquals(0.8, engine.tapValue(neem), delta)
        val mango = GameState(species = "mango", replants = 2)
        assertEquals(1.5, engine.tapValue(mango), delta)
    }

    @Test fun speciesHaveTheirOwnGrowthCurve() {
        // 150 coins reaches stage 1 for Banyan (x1.0) but not for Mango (x1.5 => needs 225).
        assertEquals(1, engine.stage(GameState(runCoins = 150.0)))
        assertEquals(0, engine.stage(GameState(runCoins = 150.0, species = "mango", replants = 2)))
        assertEquals(1, engine.stage(GameState(runCoins = 225.0, species = "mango", replants = 2)))
    }

    @Test fun replantKeepsSelectedSpecies() {
        val s = GameState(runCoins = 1_000_000.0, species = "neem", replants = 1)
        assertEquals("neem", engine.replant(s)!!.species)
    }

    // ---- weather and festivals ----

    @Test fun rainBonusLastsForTheDayItRained() {
        val s = engine.recordRain(GameState(), "2026-11-30")
        assertTrue(engine.isRainBonusActive(s, "2026-11-30"))
        assertEquals(1.2, engine.worldBonus(s, "2026-11-30"), delta)
        assertEquals(false, engine.isRainBonusActive(s, "2026-12-01"))
        assertEquals(1.0, engine.worldBonus(s, "2026-12-01"), delta)
    }

    @Test fun noRainRecordedMeansNoBonus() {
        assertEquals(false, engine.isRainBonusActive(GameState(), ""))
        assertEquals(1.0, engine.worldBonus(GameState(), "2026-11-30"), delta)
    }

    @Test fun festivalsAreActiveOnlyInsideTheirWindows() {
        assertEquals("christmas", engine.activeFestival("2026-12-25")?.id)
        assertEquals("diwali", engine.activeFestival("2027-10-29")?.id)
        assertEquals("holi", engine.activeFestival("2027-03-22")?.id)
        assertNull(engine.activeFestival("2026-12-10"))
        assertNull(engine.activeFestival("2026-12-27"))
    }

    @Test fun rainAndFestivalStack() {
        val s = engine.recordRain(GameState(), "2026-12-25")
        assertEquals(1.2 * 1.1, engine.worldBonus(s, "2026-12-25"), delta)
    }

    @Test fun worldBonusBoostsPassiveIncome() {
        val s = GameState(levels = mapOf("sunlight" to 10))
        assertEquals(5.0, engine.tick(s, 1.0).coins, delta)
        assertEquals(6.0, engine.tick(s, 1.0, 1.2).coins, delta)
    }

    @Test fun bonsaiUnlocksAfterThreeReplants() {
        val bonsai = config.species.first { it.id == "bonsai" }
        assertEquals(false, engine.isUnlocked(GameState(replants = 2), bonsai))
        assertEquals(true, engine.isUnlocked(GameState(replants = 3), bonsai))
    }

    @Test fun configCitiesAndFestivalsAreValid() {
        assertTrue(config.cities.size >= 10)
        config.cities.forEach {
            assertTrue(it.lat in -90.0..90.0 && it.lon in -180.0..180.0)
        }
        assertEquals(config.cities.size, config.cities.map { it.id }.toSet().size)
        config.festivals.flatMap { it.windows }.forEach { assertTrue(it.start <= it.end) }
    }

    // ---- harvest fruit ----

    @Test fun fruitRipensAfterItsTimer() {
        val s = GameState(fruitTimer = 1.0)
        assertEquals(false, engine.tickEvents(s, 0.5, Random(1)).fruitReady)
        assertTrue(engine.tickEvents(s, 2.0, Random(1)).fruitReady)
    }

    @Test fun harvestPaysAndResetsTimer() {
        val s = GameState(levels = mapOf("sunlight" to 10), fruitReady = true)
        val r = engine.harvestFruit(s, Random(1))!!
        assertEquals(900.0, r.coins, delta) // 5/sec * 180s
        assertEquals(false, r.fruitReady)
        assertEquals(1, r.harvests)
        assertTrue(r.fruitTimer in 126.0..234.0)
        assertNull(engine.harvestFruit(GameState(), Random(1)))
    }

    @Test fun fruitHasAMinimumRewardForNewPlayers() {
        val r = engine.harvestFruit(GameState(fruitReady = true), Random(1))!!
        assertEquals(30.0, r.coins, delta) // 30 taps' worth, no income yet
    }

    @Test fun autoHarvestCollectsForHalfReward() {
        val s = GameState(levels = mapOf("sunlight" to 10, "auto" to 8), fruitTimer = 1.0)
        val r = engine.tickEvents(s, 2.0, Random(1))
        assertEquals(false, r.fruitReady)
        assertEquals(1, r.harvests)
        assertTrue(r.coins > 0.0)
    }

    // ---- pests and storms ----

    @Test fun hazardsWaitUntilTheRunHasSomeProgress() {
        val s = GameState(runCoins = 100.0, hazardTimer = 1.0)
        assertEquals("", engine.tickEvents(s, 5.0, Random(1)).hazardId)
    }

    @Test fun hazardSpawnsAndTimesOutWithoutPenalty() {
        val s = GameState(runCoins = 1000.0, coins = 1000.0, hazardTimer = 1.0)
        val spawned = engine.tickEvents(s, 2.0, Random(1))
        assertTrue(spawned.hazardId.isNotEmpty())
        assertTrue(spawned.hazardTapsLeft > 0)
        val expired = engine.tickEvents(spawned, 100.0, Random(1))
        assertEquals("", expired.hazardId)
        assertEquals(1000.0, expired.coins, delta) // nothing is taken away
    }

    @Test fun pestSlowsIncomeUntilResolved() {
        val base = GameState(levels = mapOf("sunlight" to 10))
        assertEquals(5.0, engine.coinsPerSecond(base), delta)
        val pest = base.copy(hazardId = "pest", hazardTapsLeft = 6, hazardTimeLeft = 30.0)
        assertEquals(3.5, engine.coinsPerSecond(pest), delta)
    }

    @Test fun tappingResolvesAHazardAndPays() {
        var s = GameState(levels = mapOf("sunlight" to 10), hazardId = "pest", hazardTapsLeft = 6, hazardTimeLeft = 30.0)
        repeat(5) { s = engine.hazardTap(s)!!; assertEquals("pest", s.hazardId) }
        s = engine.hazardTap(s)!!
        assertEquals("", s.hazardId)
        assertEquals(1, s.hazardsResolved)
        assertEquals(300.0, s.coins, delta) // 5/sec * 60s
        assertNull(engine.hazardTap(s))
    }

    @Test fun offlineEarningsIgnoreActivePests() {
        val s = GameState(levels = mapOf("sunlight" to 10), hazardId = "pest", hazardTapsLeft = 6, hazardTimeLeft = 30.0)
        assertEquals(250.0, engine.offlineFor(s, 100.0).coins, delta)
    }

    @Test fun replantClearsActiveHazard() {
        val s = GameState(runCoins = 1_000_000.0, hazardId = "storm", hazardTapsLeft = 3, hazardTimeLeft = 5.0)
        assertEquals("", engine.replant(s)!!.hazardId)
    }

    // ---- daily streak ----

    @Test fun firstEverLoginStartsStreakAtOne() {
        val s = engine.checkIn(GameState(), "2026-12-01", "2026-11-30")
        assertEquals(1, s.streakDay)
        assertTrue(s.streakPending)
    }

    @Test fun consecutiveDaysGrowTheStreakAndItWrapsAfterSeven() {
        var s = GameState()
        for (d in 1..7) s = engine.checkIn(s, "2026-12-0$d", "2026-12-0${d - 1}")
        assertEquals(7, s.streakDay)
        assertEquals(7, s.bestStreak)
        s = engine.checkIn(s, "2026-12-08", "2026-12-07")
        assertEquals(1, s.streakDay)
        assertEquals(7, s.bestStreak)
    }

    @Test fun missingADayResetsTheStreak() {
        val s = GameState(streakDay = 4, lastLoginDay = "2026-12-01")
        assertEquals(1, engine.checkIn(s, "2026-12-05", "2026-12-04").streakDay)
    }

    @Test fun sameDayOrBackwardsClockGivesNoReward() {
        val s = GameState(streakDay = 3, lastLoginDay = "2026-12-05")
        assertEquals(s, engine.checkIn(s, "2026-12-05", "2026-12-04"))
        assertEquals(s, engine.checkIn(s, "2026-12-01", "2026-11-30"))
    }

    @Test fun streakRewardGrowsAndCanBeClaimedOnce() {
        val d1 = GameState(streakDay = 1, streakPending = true)
        val d7 = GameState(streakDay = 7, streakPending = true)
        assertTrue(engine.streakReward(d7) > engine.streakReward(d1))
        val claimed = engine.claimStreak(d1)!!
        assertEquals(50.0, claimed.coins, delta)
        assertEquals(false, claimed.streakPending)
        assertNull(engine.claimStreak(claimed))
    }

    // ---- achievements ----

    @Test fun thereAreTwentyUniqueAchievements() {
        assertEquals(20, config.achievements.size)
        assertEquals(20, config.achievements.map { it.id }.toSet().size)
        assertEquals(7, config.streakRewards.size)
    }

    @Test fun tapsAndPurchasesAreCounted() {
        var s = engine.tap(engine.tap(GameState(coins = 100.0)))
        assertEquals(2L, s.totalTaps)
        s = engine.buy(s, "water")!!
        assertEquals(1, s.upgradesBought)
        assertEquals(1, s.maxLevelEver)
    }

    @Test fun achievementClaimFlow() {
        val s = engine.tap(GameState())
        val first = config.achievements.first { it.id == "first_tap" }
        assertTrue(engine.isAchieved(s, first))
        assertEquals(1, engine.claimableCount(s))
        val claimed = engine.claimAchievement(s, "first_tap")!!
        assertTrue(engine.isClaimed(claimed, first))
        assertTrue(claimed.coins > s.coins)
        assertEquals(0, engine.claimableCount(claimed))
        assertNull(engine.claimAchievement(claimed, "first_tap"))
        assertNull(engine.claimAchievement(GameState(), "taps_100"))
        assertNull(engine.claimAchievement(GameState(), "nope"))
    }

    @Test fun achievementProgressIsFractional() {
        val def = config.achievements.first { it.id == "taps_100" }
        assertEquals(0.25, engine.achievementProgress(GameState(totalTaps = 25), def), delta)
        assertEquals(1.0, engine.achievementProgress(GameState(totalTaps = 5000), def), delta)
    }

    @Test fun botanistNeedsAllSpecies() {
        val def = config.achievements.first { it.id == "all_species" }
        assertEquals(false, engine.isAchieved(GameState(replants = 2), def))
        assertEquals(true, engine.isAchieved(GameState(replants = 3), def))
    }
}
