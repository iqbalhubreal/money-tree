package com.moneytree.game.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneytree.game.engine.GameEngine
import com.moneytree.game.engine.GameState
import com.moneytree.game.engine.UpgradeDef
import com.moneytree.game.engine.UpgradeKind

private fun effectText(def: UpgradeDef): String {
    val n = formatNumber(def.perLevel)
    return when (def.kind) {
        UpgradeKind.TAP_FLAT -> "+$n coins per tap each level"
        UpgradeKind.CPS_FLAT -> "+$n coins/sec each level"
        UpgradeKind.CPS_MULT -> "+${formatNumber(def.perLevel * 100)}% passive income each level"
        UpgradeKind.AUTO_TAP -> "+$n auto-taps/sec each level"
    }
}

@Composable
fun UpgradesScreen(state: GameState, engine: GameEngine, onBuy: (String) -> Unit) {
    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Upgrades", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(
                "🪙 ${formatNumber(state.coins)}",
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        items(engine.config.upgrades, key = { it.id }) { def ->
            val lvl = engine.level(state, def.id)
            val cost = engine.upgradeCost(state, def)
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(2.dp),
            ) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(def.emoji, fontSize = 32.sp)
                    Column(Modifier.weight(1f)) {
                        Text("${def.name}  ·  Lv $lvl", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(def.description, fontSize = 13.sp)
                        Text(
                            effectText(def),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        )
                    }
                    Button(
                        onClick = { onBuy(def.id) },
                        enabled = state.coins >= cost,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("🪙 ${formatNumber(cost)}") }
                }
            }
        }
    }
}
