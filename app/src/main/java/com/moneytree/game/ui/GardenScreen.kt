package com.moneytree.game.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.moneytree.game.engine.GameEngine
import com.moneytree.game.engine.GameState

/** Replant (prestige) and tree species together, so the nav bar stays at 5 tabs. */
@Composable
fun GardenScreen(
    state: GameState,
    engine: GameEngine,
    onReplant: () -> Unit,
    onSelect: (String) -> Unit,
) {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        ReplantScreen(state, engine, onReplant)
        SpeciesScreen(state, engine, onSelect)
    }
}
