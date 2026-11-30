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
import androidx.compose.material3.LinearProgressIndicator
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

@Composable
fun GoalsScreen(state: GameState, engine: GameEngine, onClaim: (String) -> Unit) {
    val claimed = state.claimedAchievements.size
    val total = engine.config.achievements.size
    // Claimable first, then in progress, then claimed.
    val sorted = engine.config.achievements.sortedBy {
        when {
            engine.isClaimed(state, it) -> 2
            engine.isAchieved(state, it) -> 0
            else -> 1
        }
    }
    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Goals", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("$claimed / $total achievements", fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
            Text(
                "🔥 Daily streak: day ${state.streakDay.coerceAtLeast(1)} of 7. Come back every day for bigger rewards.",
                fontSize = 13.sp,
            )
        }
        items(sorted, key = { it.id }) { def ->
            val achieved = engine.isAchieved(state, def)
            val isClaimed = engine.isClaimed(state, def)
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (achieved && !isClaimed) MaterialTheme.colorScheme.surfaceVariant
                    else MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(2.dp),
            ) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(def.emoji, fontSize = 30.sp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(def.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(def.description, fontSize = 13.sp)
                        LinearProgressIndicator(
                            progress = { engine.achievementProgress(state, def).toFloat() },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        val cur = minOf(engine.statValue(state, def.stat), def.target)
                        Text(
                            "${formatNumber(cur)} / ${formatNumber(def.target)}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        )
                    }
                    when {
                        isClaimed -> OutlinedButton(
                            onClick = {}, enabled = false, modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text("✓") }
                        achieved -> Button(
                            onClick = { onClaim(def.id) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text("Claim\n🪙 ${formatNumber(engine.achievementReward(state, def))}", fontSize = 12.sp) }
                    }
                }
            }
        }
    }
}
