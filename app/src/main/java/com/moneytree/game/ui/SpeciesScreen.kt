package com.moneytree.game.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneytree.game.engine.GameEngine
import com.moneytree.game.engine.GameState
import java.util.Locale

private fun x(v: Double) = "x" + String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')

@Composable
fun SpeciesScreen(state: GameState, engine: GameEngine, onSelect: (String) -> Unit) {
    val selected = engine.species(state).id
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Trees", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text(
            "New species unlock as you Replant. Pick the one that fits how you play.",
            fontSize = 14.sp,
        )
        engine.config.species.forEach { sp ->
            val unlocked = engine.isUnlocked(state, sp)
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (sp.id == selected) MaterialTheme.colorScheme.surfaceVariant
                    else MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(2.dp),
            ) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(if (unlocked) sp.emoji else "🔒", fontSize = 32.sp)
                    Column(Modifier.weight(1f)) {
                        Text(sp.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(sp.description, fontSize = 13.sp)
                        Text(
                            "Tap ${x(sp.tapMultiplier)}  ·  Passive ${x(sp.cpsMultiplier)}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (!unlocked) {
                            Text(
                                "Unlocks after ${sp.unlockReplants} Replant${if (sp.unlockReplants == 1) "" else "s"} " +
                                    "(you have ${state.replants})",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            )
                        }
                    }
                    if (sp.id == selected) {
                        OutlinedButton(
                            onClick = {}, enabled = false, modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text("Planted") }
                    } else {
                        Button(
                            onClick = { onSelect(sp.id) },
                            enabled = unlocked,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text("Plant") }
                    }
                }
            }
        }
    }
}
