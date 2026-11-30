package com.moneytree.game.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneytree.game.data.LocationHelper
import com.moneytree.game.engine.CityDef
import com.moneytree.game.engine.GameState

@Composable
fun SettingsScreen(
    state: GameState,
    cities: List<CityDef>,
    weatherStatus: String,
    onSound: (Boolean) -> Unit,
    onHaptics: (Boolean) -> Unit,
    onCity: (String) -> Unit,
    onUseLocation: () -> Unit,
) {
    val context = LocalContext.current
    var menuOpen by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) onUseLocation() }

    val subtle = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
    val cityName = cities.firstOrNull { it.id == state.cityId }?.name

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Settings", fontSize = 26.sp, fontWeight = FontWeight.Bold)

        SettingRow("Sound", state.soundOn, onSound)
        SettingRow("Haptics", state.hapticsOn, onHaptics)

        Text("Weather bonus", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "When it rains where you are, your tree grows faster for the day. " +
                "Pick a city, or share your approximate location. The bonus works either way.",
            fontSize = 13.sp,
            color = subtle,
        )
        Box {
            OutlinedButton(
                onClick = { menuOpen = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(
                    when {
                        state.useLocation -> "Using approximate location ▾"
                        cityName != null -> "City: $cityName ▾"
                        else -> "Choose a city ▾"
                    }
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                cities.forEach { c ->
                    DropdownMenuItem(
                        text = { Text(c.name) },
                        onClick = { menuOpen = false; onCity(c.id) },
                    )
                }
            }
        }
        OutlinedButton(
            onClick = {
                if (LocationHelper.hasPermission(context)) onUseLocation()
                else permissionLauncher.launch(android.Manifest.permission.ACCESS_COARSE_LOCATION)
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) { Text("📍 Use my approximate location") }
        if (weatherStatus.isNotEmpty()) Text(weatherStatus, fontSize = 13.sp)
        Text("Weather data by Open-Meteo.com", fontSize = 11.sp, color = subtle)

        Text("Notifications: coming in v1.0", fontSize = 14.sp, color = subtle)

        Text("Stats", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text("Lifetime coins: ${formatNumber(state.lifetimeCoins)}", fontSize = 14.sp)
        Text("Replants: ${state.replants}", fontSize = 14.sp)

        Text(
            "Money Tree uses virtual currency only. Coins and Seeds have no real-world value " +
                "and cannot be cashed out.",
            fontSize = 12.sp,
            color = subtle,
        )
    }
}

@Composable
private fun SettingRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, fontSize = 16.sp)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
