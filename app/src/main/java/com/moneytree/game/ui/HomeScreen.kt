package com.moneytree.game.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneytree.game.data.WorldInfo
import com.moneytree.game.engine.GameEngine
import com.moneytree.game.engine.GameState
import kotlin.math.roundToInt

private class Floater(val id: Long, val text: String, val origin: Offset)

@Composable
fun HomeScreen(
    state: GameState,
    engine: GameEngine,
    world: WorldInfo,
    toast: String?,
    onTap: () -> Unit,
    onHarvest: () -> Unit,
    onHazardTap: () -> Unit,
) {
    val stage = engine.stage(state)
    val tapText = "+" + formatNumber(engine.tapValue(state))
    val currentTapText by rememberUpdatedState(tapText)
    val haptic = LocalHapticFeedback.current
    val hapticsOn by rememberUpdatedState(state.hapticsOn)

    val floaters = remember { mutableStateListOf<Floater>() }
    var nextId by remember { mutableIntStateOf(0) }
    var bounceKey by remember { mutableIntStateOf(0) }
    val bounce = remember { Animatable(0f) }

    LaunchedEffect(bounceKey) {
        if (bounceKey > 0) {
            bounce.animateTo(1f, tween(60))
            bounce.animateTo(0f, tween(160))
        }
    }

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "🪙 ${formatNumber(state.coins)}",
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                "${formatNumber(engine.coinsPerSecond(state, world.bonus))} coins / sec",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            )
            val perks = buildList {
                if (world.rainActive) add("🌧️ Rain +${formatNumber(engine.config.rainBonus * 100)}%")
                world.festival?.let { add("${it.emoji} ${it.name} +${formatNumber(it.bonus * 100)}%") }
            }
            if (perks.isNotEmpty()) {
                Text(
                    perks.joinToString("   "),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFB8860B),
                )
            }
            Text(
                "${engine.species(state).name} · Stage ${stage + 1}/5 · ${StageNames[stage.coerceIn(0, 4)]}",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        onTap()
                        if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        bounceKey++
                        if (floaters.size > 12) floaters.removeAt(0)
                        floaters.add(Floater((nextId++).toLong(), currentTapText, pos))
                    }
                }
        ) {
            TreeCanvas(
                stage = stage,
                bounce = bounce.value,
                modifier = Modifier.fillMaxSize(),
                species = engine.species(state),
                festivalFruit = world.festival?.fruitColor,
            )
            floaters.toList().forEach { f ->
                key(f.id) { FloaterText(f) { id -> floaters.removeAll { it.id == id } } }
            }

            if (state.fruitReady) {
                Button(
                    onClick = onHarvest,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp).heightIn(min = 48.dp),
                ) { Text("🍎 Fruit is ripe! Tap to harvest") }
            }

            val hazard = engine.hazard(state)
            if (hazard != null) {
                Card(
                    Modifier.align(Alignment.BottomCenter).padding(12.dp).fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(6.dp),
                ) {
                    Column(
                        Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            "${hazard.emoji} ${hazard.name}  ${state.hazardTapsLeft} taps left · ${state.hazardTimeLeft.toInt() + 1}s",
                            fontWeight = FontWeight.Bold,
                        )
                        if (hazard.incomePenalty > 0.0) {
                            Text(
                                "Income -${formatNumber(hazard.incomePenalty * 100)}% until resolved",
                                fontSize = 12.sp,
                            )
                        }
                        Button(
                            onClick = onHazardTap,
                            modifier = Modifier.padding(top = 6.dp).heightIn(min = 56.dp).fillMaxWidth(),
                        ) { Text("${hazard.emoji} Tap!", fontSize = 18.sp) }
                    }
                }
            }

            if (toast != null) {
                Card(
                    Modifier.align(Alignment.Center),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(8.dp),
                ) {
                    Text(toast, Modifier.padding(horizontal = 20.dp, vertical = 12.dp), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        }

        Text(
            "Tap the tree to water it",
            Modifier.fillMaxWidth().padding(12.dp),
            textAlign = TextAlign.Center,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
        )
    }
}

@Composable
private fun FloaterText(f: Floater, onDone: (Long) -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(f.id) {
        progress.animateTo(1f, tween(800))
        onDone(f.id)
    }
    val p = progress.value
    Text(
        f.text,
        color = Color(0xFFB8860B),
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        modifier = Modifier
            .offset { IntOffset(f.origin.x.roundToInt() - 20, (f.origin.y - p * 120.dp.toPx()).roundToInt() - 40) }
            .graphicsLayer { alpha = 1f - p },
    )
}
