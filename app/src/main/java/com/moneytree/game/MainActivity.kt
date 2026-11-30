package com.moneytree.game

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneytree.game.data.GameViewModel
import com.moneytree.game.engine.OfflineResult
import com.moneytree.game.ui.GardenScreen
import com.moneytree.game.ui.GoalsScreen
import com.moneytree.game.ui.HomeScreen
import com.moneytree.game.ui.MoneyTreeTheme
import com.moneytree.game.ui.SettingsScreen
import com.moneytree.game.ui.UpgradesScreen
import com.moneytree.game.ui.formatDuration
import com.moneytree.game.ui.formatNumber

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MoneyTreeTheme { App(viewModel) }
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.save()
    }
}

private val tabs = listOf(
    "🌳" to "Tree", "⬆️" to "Upgrades", "🌱" to "Garden", "🏆" to "Goals", "⚙️" to "Settings",
)

@Composable
private fun App(vm: GameViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val welcome by vm.welcomeBack.collectAsStateWithLifecycle()
    val world by vm.world.collectAsStateWithLifecycle()
    val weatherStatus by vm.weatherStatus.collectAsStateWithLifecycle()
    val toast by vm.toast.collectAsStateWithLifecycle()
    val claimable = vm.engine.claimableCount(state)
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { i, (icon, label) ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = {
                            if (i == 3 && claimable > 0) {
                                BadgedBox(badge = { Badge { Text("$claimable") } }) { Text(icon) }
                            } else {
                                Text(icon)
                            }
                        },
                        label = { Text(label) },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                0 -> HomeScreen(state, vm.engine, world, toast, onTap = vm::tap, onHarvest = vm::harvest, onHazardTap = vm::hazardTap)
                1 -> UpgradesScreen(state, vm.engine, onBuy = vm::buy)
                2 -> GardenScreen(state, vm.engine, onReplant = vm::replant, onSelect = vm::selectSpecies)
                3 -> GoalsScreen(state, vm.engine, onClaim = vm::claimAchievement)
                else -> SettingsScreen(
                    state = state,
                    cities = vm.engine.config.cities,
                    weatherStatus = weatherStatus,
                    onSound = vm::setSound,
                    onHaptics = vm::setHaptics,
                    onCity = vm::setCity,
                    onUseLocation = vm::useApproximateLocation,
                )
            }
        }
    }

    welcome?.let { WelcomeBackDialog(it, onDismiss = vm::dismissWelcome) }
    if (welcome == null && state.streakPending) {
        StreakDialog(
            day = state.streakDay,
            reward = vm.engine.streakReward(state),
            onClaim = vm::claimStreak,
        )
    }
}

@Composable
private fun StreakDialog(day: Int, reward: Double, onClaim: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text("Daily reward 🔥") },
        text = {
            Text(
                "Day $day of 7. Your streak keeps growing if you come back tomorrow.\n\n" +
                    "Today's reward: 🪙 ${formatNumber(reward)}"
            )
        },
        confirmButton = { TextButton(onClick = onClaim) { Text("Claim") } },
    )
}

@Composable
private fun WelcomeBackDialog(r: OfflineResult, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Welcome back! 🌳") },
        text = {
            Text(
                "Your tree earned 🪙 ${formatNumber(r.coins)} while you were away " +
                    "(${formatDuration(r.seconds)})." +
                    if (r.capped) "\nOffline earnings are capped at 8 hours." else ""
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Collect") } },
    )
}
