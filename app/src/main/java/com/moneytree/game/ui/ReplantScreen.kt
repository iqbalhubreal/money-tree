package com.moneytree.game.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneytree.game.engine.GameEngine
import com.moneytree.game.engine.GameState
import java.util.Locale

@Composable
fun ReplantScreen(state: GameState, engine: GameEngine, onReplant: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    val gain = engine.seedsOnReplant(state)
    val multiplier = engine.seedMultiplier(state)
    val progress = (state.runCoins / engine.config.seedDivisor).coerceIn(0.0, 1.0).toFloat()

    Column(
        Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Replant", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text(
            "Reset your tree for Seeds. Seeds are a permanent multiplier that makes every run faster.",
            fontSize = 14.sp,
        )
        Text("🌰 Seeds owned: ${state.seeds}", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "Current multiplier: x${String.format(Locale.US, "%.2f", multiplier)}",
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.primary,
        )
        Text("Coins earned this run: ${formatNumber(state.runCoins)}", fontSize = 14.sp)

        if (gain < 1) {
            Text("First Seed at ${formatNumber(engine.config.seedDivisor)} coins this run", fontSize = 14.sp)
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        } else {
            Text("Replant now for +$gain Seeds", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        Button(
            onClick = { confirm = true },
            enabled = gain >= 1,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) { Text("Replant tree") }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Replant your tree?") },
            text = {
                Text("Your coins and upgrades reset. You keep your Seeds and gain $gain more (x${
                    String.format(Locale.US, "%.2f", multiplier + engine.config.seedBonusPerSeed * gain)
                } total).")
            },
            confirmButton = {
                TextButton(onClick = { confirm = false; onReplant() }) { Text("Replant") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
        )
    }
}
