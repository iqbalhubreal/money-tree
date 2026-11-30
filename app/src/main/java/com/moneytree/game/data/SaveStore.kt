package com.moneytree.game.data

import com.moneytree.game.engine.GameState
import java.io.File
import kotlinx.serialization.json.Json

/**
 * Saves the game as JSON with two protections against corruption:
 *  1. writes go to a temp file first, then replace the real save
 *  2. the last known-good save is copied to a backup that is used if the main file is damaged
 */
class SaveStore(dir: File) {
    private val main = File(dir, "save.json")
    private val backup = File(dir, "save.bak.json")
    private val temp = File(dir, "save.tmp")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun read(f: File): GameState? = try {
        if (f.exists()) json.decodeFromString(GameState.serializer(), f.readText()) else null
    } catch (e: Exception) {
        null
    }

    fun load(): GameState? = read(main) ?: read(backup)

    @Synchronized
    fun save(state: GameState) {
        val text = json.encodeToString(GameState.serializer(), state)
        temp.writeText(text)
        // Only refresh the backup from a main file that is itself valid.
        if (read(main) != null) main.copyTo(backup, overwrite = true)
        if (!temp.renameTo(main)) {
            main.writeText(text)
            temp.delete()
        }
    }
}
